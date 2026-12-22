package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.AttendanceRecord
import com.example.data.model.FeePayment
import com.example.data.model.LedgerEntry
import com.example.data.model.Student
import com.example.domain.StudentResult
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.max

/**
 * Pure Kotlin Code 128B barcode encoder (ISO/IEC 15417) for real scannable student ID cards.
 */
object Code128Encoder {
  // Standard 11-module bar/space widths for Code 128 values 0..105 (and 13-module STOP = 106)
  private val PATTERNS = arrayOf(
    "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312", "132212", "221213",
    "221312", "231212", "112232", "122132", "122231", "113222", "123122", "123221", "223211", "221132",
    "221231", "213212", "223112", "312131", "311222", "321122", "321221", "312212", "322112", "322211",
    "212123", "212321", "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
    "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121", "313121", "211331",
    "231131", "213113", "213311", "213131", "311123", "311321", "331121", "312113", "312311", "332111",
    "314111", "221411", "431111", "111224", "111422", "121124", "121421", "141122", "141221", "112214",
    "112412", "122114", "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
    "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112", "421211", "212141",
    "214121", "412121", "111143", "111341", "131141", "114113", "114311", "411113", "411311", "113141",
    "114131", "311141", "411131", "211412", "211214", "211232", "2331112"
  )

  private const val START_B = 104
  private const val STOP = 106

  /**
   * Returns a BooleanArray where true = dark bar, false = white space.
   * Non-printable characters are replaced with '-' so any student code renders cleanly.
   */
  fun encode(rawText: String): BooleanArray {
    val clean = rawText.trim().ifEmpty { "BAHS-0000" }.map { ch ->
      if (ch.code in 32..126) ch else '-'
    }.joinToString("")

    val codes = mutableListOf(START_B)
    var checksum = START_B
    clean.forEachIndexed { idx, ch ->
      val value = ch.code - 32
      codes.add(value)
      checksum += value * (idx + 1)
    }
    codes.add(checksum % 103)
    codes.add(STOP)

    val quietZone = 8
    val bars = mutableListOf<Boolean>()
    repeat(quietZone) { bars.add(false) }
    for (code in codes) {
      val pattern = PATTERNS[code]
      pattern.forEachIndexed { i, digit ->
        val isBar = (i % 2 == 0)
        repeat(digit - '0') { bars.add(isBar) }
      }
    }
    repeat(quietZone) { bars.add(false) }
    return bars.toBooleanArray()
  }

  fun drawOnCanvas(canvas: Canvas, value: String, rect: RectF, barColor: Int = Color.BLACK) {
    val modules = encode(value)
    if (modules.isEmpty()) return
    val bgPaint = Paint().apply { color = Color.WHITE }
    canvas.drawRect(rect, bgPaint)
    val paint = Paint().apply { color = barColor; isAntiAlias = false }
    val moduleW = rect.width() / modules.size
    var i = 0
    while (i < modules.size) {
      if (modules[i]) {
        val start = i
        while (i < modules.size && modules[i]) i++
        canvas.drawRect(
          rect.left + start * moduleW,
          rect.top,
          rect.left + i * moduleW,
          rect.bottom,
          paint
        )
      } else {
        i++
      }
    }
  }
}

@Composable
fun BarcodeView(
  value: String,
  modifier: Modifier = Modifier,
) {
  val modules = remember(value) { Code128Encoder.encode(value) }
  ComposeCanvas(
    modifier = modifier
      .fillMaxWidth()
      .height(44.dp)
      .background(ComposeColor.White)
  ) {
    if (modules.isEmpty()) return@ComposeCanvas
    val moduleW = size.width / modules.size
    var i = 0
    while (i < modules.size) {
      if (modules[i]) {
        val start = i
        while (i < modules.size && modules[i]) i++
        drawRect(
          color = ComposeColor(0xFF0F2B5C),
          topLeft = Offset(start * moduleW, 0f),
          size = Size((i - start) * moduleW, size.height)
        )
      } else {
        i++
      }
    }
  }
}

/**
 * Local zero-permission photo storage inside app-private filesDir.
 */
object StudentPhotoStore {
  private fun dir(context: Context): File = File(context.filesDir, "student_photos").apply { mkdirs() }
  private fun safeFile(context: Context, studentId: String): File {
    val safe = studentId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(dir(context), "$safe.jpg")
  }

  fun saveFromUri(context: Context, studentId: String, uri: Uri): Result<File> = runCatching {
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
      ?: error("Unable to open image")
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
      ?: error("Invalid image file")
    val maxDim = 420
    val scale = max(decoded.width, decoded.height).toFloat() / maxDim
    val scaled = if (scale > 1f) {
      Bitmap.createScaledBitmap(
        decoded,
        (decoded.width / scale).toInt().coerceAtLeast(1),
        (decoded.height / scale).toInt().coerceAtLeast(1),
        true
      )
    } else decoded
    val outFile = safeFile(context, studentId)
    FileOutputStream(outFile).use { fos ->
      scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
    }
    if (scaled !== decoded) decoded.recycle()
    decoded.recycle()
    outFile
  }

  fun loadBitmap(context: Context, studentId: String): Bitmap? {
    val f = safeFile(context, studentId)
    return if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
  }

  fun exists(context: Context, studentId: String): Boolean = safeFile(context, studentId).exists()

  fun delete(context: Context, studentId: String) {
    safeFile(context, studentId).delete()
  }
}

/**
 * Saves PDFs and CSVs directly to Downloads/BAHS_ERP/ on API 29+ (zero permission via MediaStore)
 * and opens a share/print chooser via FileProvider on all API levels.
 */
object DownloadHelper {
  private fun sanitize(name: String): String = name.replace(Regex("[^a-zA-Z0-9_.-]"), "_")

  fun saveAndSharePdf(
    context: Context,
    pdfDocument: PdfDocument,
    fileName: String,
    chooserTitle: String,
  ): Result<String> {
    val safeName = sanitize(if (fileName.endsWith(".pdf", true)) fileName else "$fileName.pdf")
    return try {
      val cacheDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
      val cacheFile = File(cacheDir, safeName)
      FileOutputStream(cacheFile).use { pdfDocument.writeTo(it) }
      pdfDocument.close()

      val savedMsg = saveToDownloads(context, cacheFile, safeName, "application/pdf")
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(shareIntent, chooserTitle).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      })
      Result.success(savedMsg)
    } catch (e: Exception) {
      runCatching { pdfDocument.close() }
      Result.failure(e)
    }
  }

  fun saveAndShareCsv(
    context: Context,
    csvContent: String,
    fileName: String,
    chooserTitle: String,
  ): Result<String> {
    val safeName = sanitize(if (fileName.endsWith(".csv", true)) fileName else "$fileName.csv")
    return runCatching {
      val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val cacheFile = File(cacheDir, safeName)
      // Write UTF-8 BOM so Microsoft Excel opens Bangla characters cleanly.
      FileOutputStream(cacheFile).use { fos ->
        fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        fos.write(csvContent.toByteArray(Charsets.UTF_8))
      }
      val savedMsg = saveToDownloads(context, cacheFile, safeName, "text/csv")
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      })
      savedMsg
    }
  }

  private fun saveToDownloads(context: Context, source: File, displayName: String, mimeType: String): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, displayName)
        put(MediaStore.Downloads.MIME_TYPE, mimeType)
        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BAHS_ERP")
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
      val resolver = context.contentResolver
      val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
      if (itemUri != null) {
        resolver.openOutputStream(itemUri)?.use { out: OutputStream ->
          source.inputStream().use { it.copyTo(out) }
        }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(itemUri, values, null, null)
        return "Downloads/BAHS_ERP/$displayName"
      }
    }
    return displayName
  }
}

object CsvExporter {
  private fun esc(value: String): String = "\"${value.replace("\"", "\"\"")}\""

  fun exportStudents(context: Context, students: List<Student>): Result<String> {
    val sb = StringBuilder()
    sb.appendLine("StudentCode,Roll,NameEn,NameBn,Gender,Class,Section,Group,ParentName,ParentPhone,BloodGroup,Status,AdmissionDate")
    students.forEach { s ->
      sb.appendLine(
        listOf(
          s.studentCode, s.rollNumber.toString(), s.nameEn, s.nameBn, s.gender,
          s.classLevel.toString(), s.section, s.groupName, s.parentName, s.parentPhone,
          s.bloodGroup, s.status, s.admissionDate
        ).joinToString(",") { esc(it) }
      )
    }
    return DownloadHelper.saveAndShareCsv(context, sb.toString(), "BAHS_Students.csv", "Export Students CSV")
  }

  fun exportAttendance(context: Context, records: List<AttendanceRecord>): Result<String> {
    val sb = StringBuilder()
    sb.appendLine("Date,Class,Section,Present,Absent,Excused,TakenBy,AlertSent")
    records.forEach { r ->
      val excused = r.entries.values.count { it == "EXCUSED" }
      sb.appendLine(
        listOf(
          r.dateKey, r.classLevel.toString(), r.section,
          r.presentCount.toString(), r.absentCount.toString(), excused.toString(),
          r.takenByName, r.absentAlertSent.toString()
        ).joinToString(",") { esc(it) }
      )
    }
    return DownloadHelper.saveAndShareCsv(context, sb.toString(), "BAHS_Attendance.csv", "Export Attendance CSV")
  }

  fun exportTabulation(context: Context, results: List<StudentResult>, label: String): Result<String> {
    val sb = StringBuilder()
    sb.appendLine("Position,Roll,StudentCode,NameEn,Class,Section,TotalObtained,TotalPossible,GPA,Grade,Status,FailedSubjects")
    results.forEach { r ->
      sb.appendLine(
        listOf(
          r.sectionPosition.toString(), r.student.rollNumber.toString(), r.student.studentCode,
          r.student.nameEn, r.student.classLevel.toString(), r.student.section,
          r.totalObtained.toString(), r.totalPossible.toString(),
          "%.2f".format(r.gpa), r.overallGrade,
          if (r.passedAll) "PASS" else "FAIL",
          r.failedSubjects.joinToString(";") { it.code }
        ).joinToString(",") { esc(it) }
      )
    }
    return DownloadHelper.saveAndShareCsv(context, sb.toString(), "BAHS_Tabulation_$label.csv", "Export Tabulation CSV")
  }

  fun exportPayments(context: Context, payments: List<FeePayment>): Result<String> {
    val sb = StringBuilder()
    sb.appendLine("ReceiptNo,Date,StudentName,Roll,Class,Section,FeeType,Month,Amount,Method,Ref,Status,CollectedBy")
    payments.forEach { p ->
      sb.appendLine(
        listOf(
          p.receiptNo, p.paymentDate, p.studentName, p.studentRoll.toString(),
          p.classLevel.toString(), p.section, p.feeType, p.monthLabel,
          p.amount.toString(), p.method, p.transactionRef, p.status, p.collectedByName
        ).joinToString(",") { esc(it) }
      )
    }
    return DownloadHelper.saveAndShareCsv(context, sb.toString(), "BAHS_Fee_Ledger.csv", "Export Fee Ledger CSV")
  }

  fun exportCashbook(context: Context, entries: List<LedgerEntry>): Result<String> {
    val sb = StringBuilder()
    sb.appendLine("Date,Type,Category,Title,Amount,Reference,RecordedBy")
    entries.forEach { e ->
      sb.appendLine(
        listOf(
          e.dateKey, e.entryType, e.category, e.title, e.amount.toString(), e.reference, e.recordedBy
        ).joinToString(",") { esc(it) }
      )
    }
    return DownloadHelper.saveAndShareCsv(context, sb.toString(), "BAHS_Cashbook.csv", "Export Cashbook CSV")
  }
}
