package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.R
import com.example.core.SchoolConstants
import com.example.data.model.FeePayment
import com.example.data.model.Student
import com.example.domain.StudentResult

object PdfExporter {

  internal const val NAVY = 0xFF0F2B5C.toInt()
  internal const val CRIMSON = 0xFFC8102E.toInt()
  internal const val GOLD = 0xFFD4AF37.toInt()
  internal const val GREEN = 0xFF127A4E.toInt()
  internal const val INK = 0xFF182235.toInt()
  internal const val MUTED = 0xFF55637A.toInt()
  internal const val LIGHT_BG = 0xFFF3F6FB.toInt()
  internal const val LINE_COLOR = 0xFFD4DBE8.toInt()

  internal fun drawSchoolHeader(context: Context, canvas: Canvas, pageWidth: Int, subtitle: String): Float {
    val headerPaint = Paint().apply { color = NAVY }
    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 106f, headerPaint)
    val goldPaint = Paint().apply { color = GOLD }
    canvas.drawRect(0f, 106f, pageWidth.toFloat(), 110f, goldPaint)

    runCatching {
      val crest = BitmapFactory.decodeResource(context.resources, R.drawable.bahs_crest_round)
      if (crest != null) {
        canvas.drawBitmap(crest, null, RectF(26f, 18f, 90f, 82f), null)
      }
    }

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 19f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText(SchoolConstants.SCHOOL_NAME_EN, 106f, 44f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = GOLD
      textSize = 11f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText(
      "${SchoolConstants.SCHOOL_ESTD_EN}  •  EIIN: ${SchoolConstants.SCHOOL_EIIN}  •  ${SchoolConstants.SCHOOL_LOCATION_EN}  •  bahslc.edu.bd",
      106f, 64f, subPaint
    )

    val docPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 12.5f
    }
    canvas.drawText(subtitle, 106f, 86f, docPaint)
    return 134f
  }

  internal fun drawFooter(canvas: Canvas, pageWidth: Int, pageHeight: Int, pageNum: Int) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 9.5f }
    val line = Paint().apply { color = LINE_COLOR; strokeWidth = 0.8f }
    canvas.drawLine(24f, pageHeight - 32f, pageWidth - 24f, pageHeight - 32f, line)
    canvas.drawText("${SchoolConstants.SCHOOL_NAME_EN}  •  EIIN ${SchoolConstants.SCHOOL_EIIN}  •  bahslc.edu.bd", 28f, pageHeight - 16f, p)
    p.textAlign = Paint.Align.RIGHT
    canvas.drawText("Page $pageNum", pageWidth - 28f, pageHeight - 16f, p)
  }

  fun exportMarksheetPdf(
    context: Context,
    result: StudentResult,
    examLabel: String,
    year: Int,
  ): Result<String> {
    val doc = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
    val c = page.canvas

    var y = drawSchoolHeader(context, c, pageWidth, "Academic Transcript / Marksheet — $examLabel $year")
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 11.5f }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = NAVY; textSize = 11.5f; typeface = Typeface.DEFAULT_BOLD
    }
    val linePaint = Paint().apply { color = LINE_COLOR; strokeWidth = 1f }

    c.drawText("Student: ${result.student.nameEn} (${result.student.nameBn})", 32f, y, boldPaint)
    y += 18f
    c.drawText(
      "ID: ${result.student.studentCode}   |   Class: ${result.student.classLevel}   |   Section: ${result.student.section}   |   Roll: ${result.student.rollNumber}",
      32f, y, bodyPaint
    )
    y += 18f
    c.drawText(
      "Group: ${result.student.groupName}   |   Position: #${result.sectionPosition}   |   GPA: ${"%.2f".format(result.gpa)} (${result.overallGrade})",
      32f, y, boldPaint
    )
    y += 22f

    val bgPaint = Paint().apply { color = LIGHT_BG }
    c.drawRect(28f, y, pageWidth - 28f, y + 26f, bgPaint)
    c.drawText("Subject", 36f, y + 17f, boldPaint)
    c.drawText("Th", 285f, y + 17f, boldPaint)
    c.drawText("MCQ", 328f, y + 17f, boldPaint)
    c.drawText("Prac", 375f, y + 17f, boldPaint)
    c.drawText("Total", 425f, y + 17f, boldPaint)
    c.drawText("Grade", 485f, y + 17f, boldPaint)
    c.drawText("GP", 535f, y + 17f, boldPaint)
    y += 30f

    for (sub in result.subjects) {
      c.drawText(sub.titleEn.take(36), 36f, y + 14f, bodyPaint)
      c.drawText(sub.theory.toString(), 285f, y + 14f, bodyPaint)
      c.drawText(sub.mcq.toString(), 328f, y + 14f, bodyPaint)
      c.drawText(sub.practical.toString(), 375f, y + 14f, bodyPaint)
      c.drawText("${sub.obtained}/${sub.maxTotal}", 425f, y + 14f, bodyPaint)
      val gPaint = Paint(bodyPaint).apply { color = if (sub.grade.passed) NAVY else CRIMSON }
      c.drawText(sub.grade.letter, 485f, y + 14f, gPaint)
      c.drawText("%.2f".format(sub.grade.point), 535f, y + 14f, bodyPaint)
      y += 22f
      c.drawLine(28f, y, pageWidth - 28f, y, linePaint)
    }

    y += 24f
    c.drawText("Grand Total: ${result.totalObtained} / ${result.totalPossible}", 32f, y, boldPaint)
    y += 18f
    c.drawText("Remarks: ${result.teacherRemark.take(92)}", 32f, y, bodyPaint)
    y += 24f

    // Barcode verification strip
    Code128Encoder.drawOnCanvas(c, result.student.studentCode, RectF(32f, y, 220f, y + 36f), NAVY)

    y += 88f
    c.drawLine(36f, y, 190f, y, linePaint)
    c.drawLine(pageWidth - 190f, y, pageWidth - 36f, y, linePaint)
    c.drawText("Class Teacher", 72f, y + 16f, bodyPaint)
    c.drawText("Headmaster / Principal", pageWidth - 178f, y + 16f, bodyPaint)

    drawFooter(c, pageWidth, pageHeight, 1)
    doc.finishPage(page)
    return DownloadHelper.saveAndSharePdf(
      context, doc, "Marksheet_${result.student.studentCode}_${examLabel}.pdf", "Download Marksheet PDF"
    )
  }

  fun exportMeritOrTabulationPdf(
    context: Context,
    title: String,
    subtitle: String,
    results: List<StudentResult>,
  ): Result<String> {
    val doc = PdfDocument()
    val pageWidth = 842
    val pageHeight = 595
    val rowsPerPage = 16
    val chunks = if (results.isEmpty()) listOf(emptyList()) else results.chunked(rowsPerPage)

    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = NAVY; textSize = 11f; typeface = Typeface.DEFAULT_BOLD
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 10.5f }
    val bgPaint = Paint().apply { color = LIGHT_BG }
    val linePaint = Paint().apply { color = LINE_COLOR; strokeWidth = 1f }

    chunks.forEachIndexed { pageIdx, chunk ->
      val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIdx + 1).create())
      val c = page.canvas
      var y = drawSchoolHeader(context, c, pageWidth, "$title — $subtitle")

      c.drawRect(24f, y, pageWidth - 24f, y + 24f, bgPaint)
      c.drawText("Pos", 30f, y + 16f, boldPaint)
      c.drawText("Roll", 64f, y + 16f, boldPaint)
      c.drawText("Student Name", 102f, y + 16f, boldPaint)
      c.drawText("Group", 292f, y + 16f, boldPaint)
      c.drawText("Total", 358f, y + 16f, boldPaint)
      c.drawText("GPA", 428f, y + 16f, boldPaint)
      c.drawText("Grade", 480f, y + 16f, boldPaint)
      c.drawText("Status / Failed Subjects", 538f, y + 16f, boldPaint)
      y += 28f

      if (chunk.isEmpty()) {
        c.drawText("No evaluated records found for this selection.", 32f, y + 18f, bodyPaint)
      } else {
        for (r in chunk) {
          c.drawText("#${r.sectionPosition}", 30f, y + 14f, bodyPaint)
          c.drawText(r.student.rollNumber.toString(), 64f, y + 14f, bodyPaint)
          c.drawText(r.student.nameEn.take(26), 102f, y + 14f, bodyPaint)
          c.drawText(r.student.groupName.take(8), 292f, y + 14f, bodyPaint)
          c.drawText("${r.totalObtained}/${r.totalPossible}", 358f, y + 14f, bodyPaint)
          c.drawText("%.2f".format(r.gpa), 428f, y + 14f, bodyPaint)
          c.drawText(r.overallGrade, 480f, y + 14f, bodyPaint)
          val status = if (r.passedAll) "PASS" else "FAIL (${r.failedSubjects.joinToString { it.code }})"
          val stPaint = Paint(bodyPaint).apply { color = if (r.passedAll) GREEN else CRIMSON }
          c.drawText(status.take(38), 538f, y + 14f, stPaint)
          y += 22f
          c.drawLine(24f, y, pageWidth - 24f, y, linePaint)
        }
      }
      drawFooter(c, pageWidth, pageHeight, pageIdx + 1)
      doc.finishPage(page)
    }

    return DownloadHelper.saveAndSharePdf(
      context, doc, "${title.replace(" ", "_")}.pdf", "Download $title PDF"
    )
  }

  fun exportReceiptPdf(context: Context, payment: FeePayment): Result<String> {
    val doc = PdfDocument()
    val pageWidth = 595
    val pageHeight = 470
    val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
    val c = page.canvas

    var y = drawSchoolHeader(context, c, pageWidth, "Official Fee Payment Receipt (টাকা আদায়ের রিসিট)")
    val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY; textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 12f }
    val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 10.5f }

    c.drawText("Receipt No: ${payment.receiptNo}", 32f, y, bold)
    c.drawText("Date: ${payment.paymentDate}", 430f, y, body)
    y += 26f
    c.drawText("Student: ${payment.studentName}", 32f, y, body)
    c.drawText("Roll: ${payment.studentRoll}   |   Class: ${payment.classLevel}-${payment.section}", 340f, y, body)
    y += 24f
    c.drawText("Fee Category: ${payment.feeType}   |   Month/Period: ${payment.monthLabel}", 32f, y, body)
    y += 24f
    c.drawText("Method: ${payment.method}   |   Ref: ${payment.transactionRef.ifBlank { "N/A" }}", 32f, y, body)
    y += 30f

    val boxPaint = Paint().apply { color = LIGHT_BG }
    c.drawRoundRect(RectF(28f, y, pageWidth - 28f, y + 54f), 8f, 8f, boxPaint)
    val amtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY; textSize = 20f; typeface = Typeface.DEFAULT_BOLD }
    c.drawText("Total Amount: BDT ${payment.amount}", 44f, y + 34f, amtPaint)
    val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (payment.status == "PAID") GREEN else CRIMSON
      textSize = 14f; typeface = Typeface.DEFAULT_BOLD
    }
    c.drawText("STATUS: ${payment.status}", 420f, y + 33f, statusPaint)
    y += 72f
    Code128Encoder.drawOnCanvas(c, payment.receiptNo, RectF(32f, y, 220f, y + 34f), NAVY)
    y += 58f
    c.drawText("Collected by: ${payment.collectedByName}", 32f, y, muted)
    c.drawText("Authorized Signature", 420f, y, muted)

    drawFooter(c, pageWidth, pageHeight, 1)
    doc.finishPage(page)
    return DownloadHelper.saveAndSharePdf(
      context, doc, "Receipt_${payment.receiptNo}.pdf", "Download Payment Receipt PDF"
    )
  }

  fun exportStudentIdCardPdf(context: Context, student: Student): Result<String> {
    val doc = PdfDocument()
    val w = 360
    val h = 560
    val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
    val c = page.canvas

    val navyPaint = Paint().apply { color = NAVY }
    val goldPaint = Paint().apply { color = GOLD }
    c.drawRect(0f, 0f, w.toFloat(), 116f, navyPaint)
    c.drawRect(0f, 116f, w.toFloat(), 122f, goldPaint)

    runCatching {
      val crest = BitmapFactory.decodeResource(context.resources, R.drawable.bahs_crest_round)
      if (crest != null) {
        c.drawBitmap(crest, null, RectF(20f, 18f, 82f, 80f), null)
      }
    }

    val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE; textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD
    }
    c.drawText("BARAHATIA ADARSHA HIGH SCHOOL", 96f, 48f, headerText)
    val estdText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; textSize = 10.5f }
    c.drawText("${SchoolConstants.SCHOOL_ESTD_EN} • Chattogram", 96f, 68f, estdText)
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE; textSize = 11f; typeface = Typeface.DEFAULT_BOLD
    }
    c.drawText("STUDENT IDENTITY CARD", 96f, 94f, titlePaint)

    // Local student photo (if captured/selected) or clean crest placeholder
    val photoBox = RectF(125f, 138f, 235f, 248f)
    val borderPaint = Paint().apply { color = GOLD; style = Paint.Style.STROKE; strokeWidth = 2.5f }
    val bgPaint = Paint().apply { color = LIGHT_BG }
    c.drawRoundRect(photoBox, 10f, 10f, bgPaint)
    val photo = StudentPhotoStore.loadBitmap(context, student.id)
    if (photo != null) {
      c.drawBitmap(photo, null, RectF(photoBox.left + 3f, photoBox.top + 3f, photoBox.right - 3f, photoBox.bottom - 3f), null)
    } else {
      val pText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MUTED; textSize = 10f; textAlign = Paint.Align.CENTER
      }
      c.drawText("STUDENT PHOTO", w / 2f, 198f, pText)
    }
    c.drawRoundRect(photoBox, 10f, 10f, borderPaint)

    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = NAVY; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    c.drawText(student.nameEn, w / 2f, 276f, namePaint)
    val subName = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = MUTED; textSize = 13f; textAlign = Paint.Align.CENTER
    }
    c.drawText(student.nameBn, w / 2f, 296f, subName)

    val detail = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 12f }
    var y = 326f
    listOf(
      "Student ID:  ${student.studentCode}",
      "Class & Sec: Class ${student.classLevel} — Section ${student.section}",
      "Roll No:     ${student.rollNumber}  |  Group: ${student.groupName}",
      "Blood Group: ${student.bloodGroup}",
      "Guardian:    ${student.parentName}",
      "Phone:       ${student.parentPhone}",
    ).forEach { line ->
      c.drawText(line, 28f, y, detail)
      y += 22f
    }

    // Real scannable Code 128B barcode
    Code128Encoder.drawOnCanvas(c, student.studentCode, RectF(40f, 464f, w - 40f, 508f), NAVY)
    val idCap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = MUTED; textSize = 9.5f; textAlign = Paint.Align.CENTER
    }
    c.drawText(student.studentCode, w / 2f, 519f, idCap)

    c.drawRect(0f, h - 32f, w.toFloat(), h.toFloat(), navyPaint)
    val foot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = GOLD; textSize = 9.5f; textAlign = Paint.Align.CENTER
    }
    c.drawText("${SchoolConstants.SCHOOL_ESTD_EN}  •  ${SchoolConstants.SCHOOL_LOCATION_EN}", w / 2f, h - 12f, foot)

    doc.finishPage(page)
    return DownloadHelper.saveAndSharePdf(
      context, doc, "ID_${student.studentCode}.pdf", "Download Student ID Card PDF"
    )
  }
}
