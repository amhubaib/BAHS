package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.core.SchoolConstants
import com.example.data.model.PublicAdmissionStatus
import com.example.data.model.PublicFeeSchedule
import com.example.data.model.PublicResultSummary
import com.example.data.model.PublicTeacher
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.abs

/**
 * Pure Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, ECC Level L, Versions 1–4).
 * Produces genuinely scannable QR matrices with zero external dependencies.
 */
object QrCodeEncoder {

  private data class VersionSpec(
    val version: Int,
    val dataCodewords: Int,
    val ecCodewords: Int,
    val alignmentCenters: IntArray,
  ) {
    val size: Int get() = 17 + version * 4
  }

  private val SPECS = listOf(
    VersionSpec(1, 19, 7, intArrayOf()),
    VersionSpec(2, 34, 10, intArrayOf(6, 18)),
    VersionSpec(3, 55, 15, intArrayOf(6, 22)),
    VersionSpec(4, 80, 20, intArrayOf(6, 26)),
  )

  private val GF_EXP = IntArray(512)
  private val GF_LOG = IntArray(256)

  init {
    var x = 1
    for (i in 0 until 255) {
      GF_EXP[i] = x
      GF_LOG[x] = i
      x = x shl 1
      if (x and 0x100 != 0) x = x xor 0x11D
    }
    for (i in 255 until 512) GF_EXP[i] = GF_EXP[i - 255]
  }

  private fun gfMul(a: Int, b: Int): Int {
    if (a == 0 || b == 0) return 0
    return GF_EXP[GF_LOG[a] + GF_LOG[b]]
  }

  private fun rsGeneratorPoly(degree: Int): IntArray {
    var poly = intArrayOf(1)
    for (i in 0 until degree) {
      val next = IntArray(poly.size + 1)
      val factor = GF_EXP[i]
      for (j in poly.indices) {
        next[j] = next[j] xor poly[j]
        next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
      }
      poly = next
    }
    return poly
  }

  private fun rsRemainder(data: IntArray, ecLen: Int): IntArray {
    val gen = rsGeneratorPoly(ecLen)
    val res = IntArray(ecLen)
    for (b in data) {
      val factor = b xor res[0]
      System.arraycopy(res, 1, res, 0, ecLen - 1)
      res[ecLen - 1] = 0
      for (i in 0 until ecLen) {
        res[i] = res[i] xor gfMul(gen[i + 1], factor)
      }
    }
    return res
  }

  private fun computeFormatBits(mask: Int): Int {
    // ECC Level L = 01 (binary) -> 2 bits, mask = 3 bits
    val data = (0b01 shl 3) or (mask and 0b111)
    var rem = data shl 10
    val gen = 0x537
    for (i in 14 downTo 10) {
      if ((rem shr i) and 1 != 0) {
        rem = rem xor (gen shl (i - 10))
      }
    }
    return ((data shl 10) or rem) xor 0x5412
  }

  /**
   * Returns a square boolean matrix (side * side) where true = dark module.
   */
  fun encode(text: String): Pair<Int, BooleanArray> {
    val bytes = text.toByteArray(Charsets.UTF_8)
    val spec = SPECS.firstOrNull { bytes.size + 2 <= it.dataCodewords }
      ?: error("QR text too long (${bytes.size} bytes, max 78 bytes)")
    val size = spec.size

    // 1. Build data codeword bitstream (Byte mode)
    val bits = StringBuilder(spec.dataCodewords * 8)
    bits.append("0100") // Byte mode indicator
    bits.append(bytes.size.toString(2).padStart(8, '0'))
    for (b in bytes) {
      bits.append((b.toInt() and 0xFF).toString(2).padStart(8, '0'))
    }
    val maxBits = spec.dataCodewords * 8
    val termLen = minOf(4, maxBits - bits.length)
    repeat(termLen) { bits.append('0') }
    while (bits.length % 8 != 0) bits.append('0')

    val data = IntArray(spec.dataCodewords)
    var idx = 0
    var pos = 0
    while (pos < bits.length && idx < data.size) {
      data[idx++] = bits.substring(pos, pos + 8).toInt(2)
      pos += 8
    }
    var padToggle = true
    while (idx < data.size) {
      data[idx++] = if (padToggle) 0xEC else 0x11
      padToggle = !padToggle
    }

    val ec = rsRemainder(data, spec.ecCodewords)
    val allCodewords = data + ec
    val stream = BooleanArray(allCodewords.size * 8)
    for (i in allCodewords.indices) {
      val cw = allCodewords[i]
      for (b in 0 until 8) {
        stream[i * 8 + b] = ((cw shr (7 - b)) and 1) != 0
      }
    }

    // 2. Build function pattern template
    val isFunc = BooleanArray(size * size)
    val base = BooleanArray(size * size)

    fun setFunc(r: Int, c: Int, dark: Boolean) {
      if (r in 0 until size && c in 0 until size) {
        isFunc[r * size + c] = true
        base[r * size + c] = dark
      }
    }

    fun placeFinder(top: Int, left: Int) {
      for (dr in -1..7) {
        for (dc in -1..7) {
          val r = top + dr
          val c = left + dc
          if (r !in 0 until size || c !in 0 until size) continue
          val inOuter = dr in 0..6 && dc in 0..6
          val onRing = dr == 0 || dr == 6 || dc == 0 || dc == 6
          val inCenter = dr in 2..4 && dc in 2..4
          setFunc(r, c, inOuter && (onRing || inCenter))
        }
      }
    }

    placeFinder(0, 0)
    placeFinder(0, size - 7)
    placeFinder(size - 7, 0)

    // Timing patterns
    for (i in 8 until size - 8) {
      val dark = i % 2 == 0
      setFunc(6, i, dark)
      setFunc(i, 6, dark)
    }

    // Alignment patterns (Versions 2+)
    val centers = spec.alignmentCenters
    for (ar in centers) {
      for (ac in centers) {
        if ((ar == 6 && ac == 6) || (ar == 6 && ac == size - 7) || (ar == size - 7 && ac == 6)) {
          continue
        }
        for (dr in -2..2) {
          for (dc in -2..2) {
            val d = maxOf(abs(dr), abs(dc))
            setFunc(ar + dr, ac + dc, d != 1)
          }
        }
      }
    }

    // Reserve format info cells & dark module
    for (i in 0..8) {
      if (i != 6) {
        setFunc(8, i, false)
        setFunc(i, 8, false)
      }
    }
    for (i in 0 until 8) {
      setFunc(8, size - 1 - i, false)
    }
    for (i in 0 until 7) {
      setFunc(size - 1 - i, 8, false)
    }
    setFunc(size - 8, 8, true) // Dark module

    // 3. Place data bits in standard zigzag pattern
    val dataPlaced = base.copyOf()
    var bitIdx = 0
    var col = size - 1
    var upward = true
    while (col > 0) {
      if (col == 6) col-- // Skip vertical timing column
      val rows = if (upward) (size - 1 downTo 0) else (0 until size)
      for (r in rows) {
        for (dc in 0..1) {
          val c = col - dc
          if (!isFunc[r * size + c]) {
            dataPlaced[r * size + c] = if (bitIdx < stream.size) stream[bitIdx++] else false
          }
        }
      }
      upward = !upward
      col -= 2
    }

    // 4. Evaluate masks 0..7 and choose lowest penalty
    var bestMatrix = dataPlaced
    var bestPenalty = Int.MAX_VALUE
    for (mask in 0..7) {
      val cand = dataPlaced.copyOf()
      for (r in 0 until size) {
        for (c in 0 until size) {
          if (isFunc[r * size + c]) continue
          val invert = when (mask) {
            0 -> (r + c) % 2 == 0
            1 -> r % 2 == 0
            2 -> c % 3 == 0
            3 -> (r + c) % 3 == 0
            4 -> ((r / 2) + (c / 3)) % 2 == 0
            5 -> ((r * c) % 2) + ((r * c) % 3) == 0
            6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
            else -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
          }
          if (invert) cand[r * size + c] = !cand[r * size + c]
        }
      }
      applyFormatBits(cand, size, computeFormatBits(mask))
      val penalty = computePenalty(cand, size)
      if (penalty < bestPenalty) {
        bestPenalty = penalty
        bestMatrix = cand
      }
    }
    return size to bestMatrix
  }

  private fun applyFormatBits(mat: BooleanArray, size: Int, formatBits: Int) {
    // Bit 14 (MSB) to Bit 0 (LSB)
    fun bit(i: Int): Boolean = ((formatBits shr i) and 1) != 0
    // Top-left copy
    for (i in 0..5) mat[8 * size + i] = bit(14 - i)
    mat[8 * size + 7] = bit(8)
    mat[8 * size + 8] = bit(7)
    mat[7 * size + 8] = bit(6)
    for (i in 0..5) mat[(5 - i) * size + 8] = bit(5 - i)

    // Bottom-left & top-right copy
    for (i in 0..6) mat[(size - 1 - i) * size + 8] = bit(14 - i)
    for (i in 0..7) mat[8 * size + (size - 8 + i)] = bit(7 - i)
  }

  private fun computePenalty(mat: BooleanArray, size: Int): Int {
    var penalty = 0
    // Rule 1: runs of 5+ same color in rows and cols
    for (r in 0 until size) {
      var run = 1
      for (c in 1 until size) {
        if (mat[r * size + c] == mat[r * size + c - 1]) {
          run++
        } else {
          if (run >= 5) penalty += 3 + (run - 5)
          run = 1
        }
      }
      if (run >= 5) penalty += 3 + (run - 5)
    }
    for (c in 0 until size) {
      var run = 1
      for (r in 1 until size) {
        if (mat[r * size + c] == mat[(r - 1) * size + c]) {
          run++
        } else {
          if (run >= 5) penalty += 3 + (run - 5)
          run = 1
        }
      }
      if (run >= 5) penalty += 3 + (run - 5)
    }
    // Rule 2: 2x2 blocks
    for (r in 0 until size - 1) {
      for (c in 0 until size - 1) {
        val v = mat[r * size + c]
        if (v == mat[r * size + c + 1] && v == mat[(r + 1) * size + c] && v == mat[(r + 1) * size + c + 1]) {
          penalty += 3
        }
      }
    }
    // Rule 4: dark ratio balance
    var darkCount = 0
    for (m in mat) if (m) darkCount++
    val pct = (darkCount * 100) / mat.size
    penalty += (abs(pct - 50) / 5) * 10
    return penalty
  }

  fun drawOnCanvas(
    canvas: Canvas,
    text: String,
    rect: RectF,
    darkColor: Int = PdfExporter.NAVY,
  ) {
    val (size, matrix) = encode(text)
    val quiet = 4
    val totalModules = size + quiet * 2
    val cellW = rect.width() / totalModules
    val cellH = rect.height() / totalModules
    val bgPaint = Paint().apply { color = Color.WHITE }
    canvas.drawRect(rect, bgPaint)
    val fgPaint = Paint().apply { color = darkColor; isAntiAlias = false }
    for (r in 0 until size) {
      for (c in 0 until size) {
        if (matrix[r * size + c]) {
          val left = rect.left + (c + quiet) * cellW
          val top = rect.top + (r + quiet) * cellH
          canvas.drawRect(left, top, left + cellW + 0.35f, top + cellH + 0.35f, fgPaint)
        }
      }
    }
  }
}

/**
 * Generates printable QR poster PDFs, Android App Links assetlinks.json,
 * SMS Gateway Cloud Function blueprint PDFs, and public Read-Only Portal PDFs.
 */
object QrAndAppLinksExporter {

  private fun saveAndShareTextFile(
    context: Context,
    fileName: String,
    mimeType: String,
    content: String,
    subject: String,
    chooserTitle: String,
  ): Result<String> = runCatching {
    val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val cacheFile = File(cacheDir, fileName)
    FileOutputStream(cacheFile).use { it.write(content.toByteArray(Charsets.UTF_8)) }

    val savedPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(MediaStore.Downloads.MIME_TYPE, mimeType)
        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BAHS_ERP")
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
      val resolver = context.contentResolver
      val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
      if (itemUri != null) {
        resolver.openOutputStream(itemUri)?.use { out: OutputStream ->
          cacheFile.inputStream().use { it.copyTo(out) }
        }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(itemUri, values, null, null)
        "Downloads/BAHS_ERP/$fileName"
      } else fileName
    } else fileName

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
    val share = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, subject)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, chooserTitle).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    })
    savedPath
  }

  /** Printable A4 noticeboard poster with a real scannable QR code pointing to https://bahslc.edu.bd. */
  fun exportWebsiteQrPosterPdf(context: Context): Result<String> = runCatching {
    val doc = PdfDocument()
    val w = 595
    val h = 842
    val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
    val c = page.canvas

    // Ornamental outer border
    val borderNavy = Paint().apply { color = PdfExporter.NAVY; style = Paint.Style.STROKE; strokeWidth = 5f }
    val borderGold = Paint().apply { color = PdfExporter.GOLD; style = Paint.Style.STROKE; strokeWidth = 2f }
    c.drawRect(16f, 16f, w - 16f, h - 16f, borderNavy)
    c.drawRect(24f, 24f, w - 24f, h - 24f, borderGold)

    var y = PdfExporter.drawSchoolHeader(context, c, w, "OFFICIAL DIGITAL PORTAL & LIVE NOTICE BOARD")

    val headline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.CRIMSON
      textSize = 20f
      typeface = Typeface.DEFAULT_BOLD
      textAlign = Paint.Align.CENTER
    }
    val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.NAVY
      textSize = 14f
      typeface = Typeface.DEFAULT_BOLD
      textAlign = Paint.Align.CENTER
    }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.INK
      textSize = 12f
      textAlign = Paint.Align.CENTER
    }

    c.drawText("SCAN TO OPEN SCHOOL PORTAL", w / 2f, y + 36f, headline)
    c.drawText("নোটিশ, ফলাফল, রুটিন ও অনলাইন ভর্তি দেখতে স্ক্যান করুন", w / 2f, y + 60f, sub)

    // Scannable QR frame
    val qrSize = 280f
    val qrLeft = (w - qrSize) / 2f
    val qrTop = y + 92f
    val qrRect = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
    val cardPaint = Paint().apply { color = Color.WHITE }
    c.drawRoundRect(RectF(qrLeft - 14f, qrTop - 14f, qrLeft + qrSize + 14f, qrTop + qrSize + 14f), 16f, 16f, cardPaint)
    c.drawRoundRect(RectF(qrLeft - 14f, qrTop - 14f, qrLeft + qrSize + 14f, qrTop + qrSize + 14f), 16f, 16f, borderGold)
    QrCodeEncoder.drawOnCanvas(c, SchoolConstants.WEBSITE_URL, qrRect, PdfExporter.NAVY)

    val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.NAVY
      textSize = 18f
      typeface = Typeface.DEFAULT_BOLD
      textAlign = Paint.Align.CENTER
    }
    var iy = qrTop + qrSize + 48f
    c.drawText(SchoolConstants.WEBSITE_URL, w / 2f, iy, urlPaint)
    iy += 24f
    c.drawText("EIIN: ${SchoolConstants.SCHOOL_EIIN}   •   MPO: ${SchoolConstants.SCHOOL_MPO}   •   ESTD. 1973", w / 2f, iy, sub)
    iy += 32f

    // Features box
    val boxPaint = Paint().apply { color = 0xFFF0F4FA.toInt() }
    val boxRect = RectF(58f, iy, w - 58f, iy + 128f)
    c.drawRoundRect(boxRect, 12f, 12f, boxPaint)
    val listPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.INK; textSize = 11.8f }
    val items = listOf(
      "•  Live Notice Board & Academic Holiday Calendar",
      "•  Published SSC-Standard Exam Results & Merit Lookup",
      "•  Class 6–10 Routine (Section A Boys / Section B Girls)",
      "•  Teacher Directory & Official Fee Structure",
      "•  Online Admission Form & Two-Way Status Tracker",
    )
    var ly = iy + 26f
    for (item in items) {
      c.drawText(item, 80f, ly, listPaint)
      ly += 22f
    }

    c.drawText("Students & Guardians can visit the BAHS ERP app in Read-Only mode without login.", w / 2f, h - 54f, body)
    PdfExporter.drawFooter(c, w, h, 1)
    doc.finishPage(page)
    DownloadHelper.saveAndSharePdf(context, doc, "BAHS_QR_Noticeboard_Poster.pdf", "Share QR Poster PDF").getOrThrow()
  }

  /**
   * Generates Android Digital Asset Links JSON for https://bahslc.edu.bd/.well-known/assetlinks.json.
   * Uses a placeholder for SHA-256 so no key/fingerprint is ever guessed or hardcoded.
   */
  fun exportAssetLinksJson(context: Context): Result<String> {
    val json = """[
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": {
      "namespace": "android_app",
      "package_name": "${context.packageName}",
      "sha256_cert_fingerprints": [
        "REPLACE_WITH_SHA256_CERT_FINGERPRINT"
      ]
    }
  }
]
"""
    return saveAndShareTextFile(
      context = context,
      fileName = "assetlinks.json",
      mimeType = "application/json",
      content = json,
      subject = "BAHS ERP Android App Links (assetlinks.json)",
      chooserTitle = "Share assetlinks.json",
    )
  }

  /** Printable setup guide for wiring real automated SMS gateway (BulkSMSBD / Alpha SMS) via Cloud Functions. */
  fun exportSmsGatewayGuidePdf(context: Context): Result<String> {
    val dbId = context.getString(R.string.firestore_database_id)
    val rows = listOf(
      listOf("1", "SMS Provider Account", "Create an account with BulkSMSBD / Alpha SMS / SSL Wireless & get Sender ID."),
      listOf("2", "Store API Key Safely", "Run: firebase functions:secrets:set SMS_API_KEY (never put key in APK)."),
      listOf("3", "Trigger Function", "Deploy a Cloud Function onCreate/onUpdate on attendance & admissionStatus docs."),
      listOf("4", "Database Target", "Listen to Firestore database ID: $dbId."),
      listOf("5", "Message Format", "Include Student Name, Date, Class/Section & school hotline (bahslc.edu.bd)."),
      listOf("6", "Current App Behavior", "Uses Android SMS app composer (smsto:) — teacher confirms & sends manually."),
    )
    return ExtendedPdfExporter.exportTablePdf(
      context = context,
      title = "SMS Alert Gateway Blueprint",
      subtitle = "Automated Absent & Admission Alert Setup (Cloud Functions)",
      fileName = "BAHS_SMS_Gateway_Blueprint.pdf",
      columns = listOf("Step" to 0.6f, "Component" to 2f, "Configuration Details" to 4.4f),
      rows = rows,
      summaryLine = "Zero hardcoded keys • Use Firebase Secrets Manager • School: ${SchoolConstants.SCHOOL_NAME_EN}",
      landscape = true,
    )
  }

  /** Opens device SMS composer with pre-filled bilingual alert template (no dangerous SEND_SMS permission). */
  fun openSmsComposer(context: Context, phone: String, message: String): Result<Unit> = runCatching {
    val cleaned = phone.replace(Regex("[^0-9+]"), "")
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleaned")).apply {
      putExtra("sms_body", message)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }

  fun exportAdmissionSlipPdf(context: Context, status: PublicAdmissionStatus): Result<String> =
    ExtendedPdfExporter.exportTablePdf(
      context = context,
      title = "Online Admission Status Slip",
      subtitle = "Tracking Code: ${status.trackingCode}",
      fileName = "BAHS_Admission_Status_${status.trackingCode}.pdf",
      columns = listOf("Field" to 1.8f, "Details" to 3.8f),
      rows = listOf(
        listOf("Tracking Code", status.trackingCode),
        listOf("Applicant Name", status.applicantName),
        listOf("Applied Class", "Class ${status.targetClass} (${status.groupName})"),
        listOf("Current Status", status.status),
        listOf("Office Remarks", status.remarks.ifBlank { "Under review by Admission Committee" }),
        listOf("School Portal", SchoolConstants.WEBSITE_URL),
      ),
      summaryLine = "Keep this slip & tracking code for office verification at Barahatia Adarsha High School.",
      landscape = false,
    )

  fun exportPublicTeachersPdf(context: Context, teachers: List<PublicTeacher>): Result<String> =
    ExtendedPdfExporter.exportTablePdf(
      context = context,
      title = "Teachers & Staff Directory (Public)",
      subtitle = "Barahatia Adarsha High School — bahslc.edu.bd",
      fileName = "BAHS_Public_Teachers_Staff.pdf",
      columns = listOf("Type" to 0.9f, "Name" to 2.0f, "Designation" to 1.5f, "Qualification" to 1.5f, "Cls/Sec" to 0.9f, "Subjects" to 1.7f, "Mobile" to 1.3f),
      rows = teachers.map {
        listOf(
          it.staffType.ifBlank { "TEACHER" },
          it.nameEn.ifBlank { it.nameBn },
          it.designation,
          it.qualification.ifBlank { "-" },
          if (it.assignedClass > 0) "${it.assignedClass}-${it.assignedSection}" else "ALL",
          it.subjects.ifBlank { "-" },
          it.phone.ifBlank { "-" },
        )
      },
      summaryLine = "Total Teachers & Staff Listed: ${teachers.size}  •  Barahatia Adarsha High School (ESTD. 1973)",
    )

  fun exportPublicFeesPdf(context: Context, fees: List<PublicFeeSchedule>): Result<String> =
    ExtendedPdfExporter.exportTablePdf(
      context = context,
      title = "Official Fee Structure (Classes 6–10)",
      subtitle = "Approved Tuition & Annual Fees — EIIN ${SchoolConstants.SCHOOL_EIIN}",
      fileName = "BAHS_Official_Fee_Structure.pdf",
      columns = listOf("Class" to 0.9f, "Tuition/mo" to 1.1f, "Admission" to 1.1f, "Exam Fee" to 1.0f, "Session" to 1.0f, "Sports" to 0.9f, "Note" to 2.2f),
      rows = fees.sortedBy { it.classLevel }.map {
        listOf(
          "Class ${it.classLevel}",
          "BDT ${it.tuitionFee}",
          "BDT ${it.admissionFee}",
          "BDT ${it.examFee}",
          "BDT ${it.sessionFee}",
          "BDT ${it.sportsFee}",
          it.note,
        )
      },
      summaryLine = "Official published schedule from Barahatia Adarsha High School (bahslc.edu.bd).",
    )

  fun exportPublicResultCardPdf(context: Context, r: PublicResultSummary): Result<String> =
    ExtendedPdfExporter.exportTablePdf(
      context = context,
      title = "Published Exam Result Summary",
      subtitle = "${r.examTerm} ${r.academicYear} — Class ${r.classLevel}-${r.section}",
      fileName = "BAHS_Result_${r.studentCode}_${r.examTerm}.pdf",
      columns = listOf("Field" to 1.8f, "Result Details" to 3.6f),
      rows = listOf(
        listOf("Student Name", r.studentName),
        listOf("Student Code", r.studentCode),
        listOf("Class / Section / Roll", "Class ${r.classLevel}  |  Section ${r.section}  |  Roll ${r.rollNumber}"),
        listOf("Exam Term & Year", "${r.examTerm} ${r.academicYear}"),
        listOf("Total Marks", "${r.totalObtained} / ${r.totalPossible}"),
        listOf("GPA / Overall Grade", String.format("%.2f  (%s)", r.gpa, r.overallGrade)),
        listOf("Result Status", if (r.passedAll) "PASSED" else "NEEDS IMPROVEMENT / FAIL"),
      ),
      summaryLine = "Official Non-PII Result Summary published via bahslc.edu.bd Live Sync.",
      landscape = false,
    )
}
