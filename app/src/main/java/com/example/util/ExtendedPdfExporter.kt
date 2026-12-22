package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AdmissionApplication
import com.example.data.model.AttendanceRecord
import com.example.data.model.CalendarEvent
import com.example.data.model.ClassRoutineItem
import com.example.data.model.ConductLog
import com.example.data.model.FeePayment
import com.example.data.model.HomeworkItem
import com.example.data.model.IssuedCertificate
import com.example.data.model.LeaveRequest
import com.example.data.model.LedgerEntry
import com.example.data.model.LibraryBook
import com.example.data.model.MarkEntry
import com.example.data.model.SchoolNotice
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.domain.StudentResult

/**
 * Branded PDF generators for every BAHS ERP module.
 * All exports save to Downloads/BAHS_ERP/ (API 29+) and open a share/print chooser.
 */
object ExtendedPdfExporter {

  /** Generic multi-page tabular PDF generator for clean consistency across all modules. */
  fun exportTablePdf(
    context: Context,
    title: String,
    subtitle: String,
    fileName: String,
    columns: List<Pair<String, Float>>, // Header label to relative weight
    rows: List<List<String>>,
    summaryLine: String = "",
    landscape: Boolean = true,
  ): Result<String> {
    val doc = PdfDocument()
    val pageWidth = if (landscape) 842 else 595
    val pageHeight = if (landscape) 595 else 842
    val margin = 24f
    val usableWidth = pageWidth - margin * 2
    val totalWeight = columns.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)
    val colWidths = columns.map { (it.second / totalWeight) * usableWidth }
    val rowHeight = 21f
    val maxRowsPerPage = ((pageHeight - 205f) / rowHeight).toInt().coerceAtLeast(8)
    val chunks = if (rows.isEmpty()) listOf(emptyList()) else rows.chunked(maxRowsPerPage)

    val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.NAVY; textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD
    }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.INK; textSize = 9.8f }
    val bg = Paint().apply { color = PdfExporter.LIGHT_BG }
    val line = Paint().apply { color = PdfExporter.LINE_COLOR; strokeWidth = 0.8f }

    chunks.forEachIndexed { pageIdx, chunk ->
      val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIdx + 1).create())
      val c = page.canvas
      var y = PdfExporter.drawSchoolHeader(context, c, pageWidth, "$title — $subtitle")

      if (pageIdx == 0 && summaryLine.isNotBlank()) {
        val sumBg = Paint().apply { color = 0xFFEBF1FA.toInt() }
        c.drawRoundRect(RectF(margin, y - 4f, pageWidth - margin, y + 20f), 6f, 6f, sumBg)
        c.drawText(summaryLine.take(120), margin + 8f, y + 12f, bold)
        y += 28f
      }

      // Header row
      c.drawRect(margin, y, pageWidth - margin, y + 24f, bg)
      var x = margin + 4f
      columns.forEachIndexed { i, (label, _) ->
        c.drawText(label, x, y + 16f, bold)
        x += colWidths[i]
      }
      y += 26f

      if (chunk.isEmpty()) {
        c.drawText("No records available for this report.", margin + 8f, y + 18f, body)
      } else {
        chunk.forEach { row ->
          var rx = margin + 4f
          row.forEachIndexed { i, cell ->
            val maxChars = (colWidths[i] / 5.4f).toInt().coerceAtLeast(4)
            val txt = if (cell.length > maxChars) cell.take(maxChars - 1) + "…" else cell
            c.drawText(txt, rx, y + 14f, body)
            rx += colWidths.getOrElse(i) { 40f }
          }
          y += rowHeight
          c.drawLine(margin, y, pageWidth - margin, y, line)
        }
      }
      PdfExporter.drawFooter(c, pageWidth, pageHeight, pageIdx + 1)
      doc.finishPage(page)
    }
    return DownloadHelper.saveAndSharePdf(context, doc, fileName, "Download $title PDF")
  }

  fun exportSchoolSummaryPdf(
    context: Context,
    students: List<Student>,
    teachers: List<Teacher>,
    payments: List<FeePayment>,
    attendance: List<AttendanceRecord>,
    ledger: List<LedgerEntry>,
  ): Result<String> {
    val active = students.count { it.status == "ACTIVE" }
    val boys = students.count { it.section == "A" }
    val girls = students.count { it.section == "B" }
    val paidFees = payments.filter { it.status == "PAID" }.sumOf { it.amount }
    val dueFees = payments.filter { it.status == "DUE" || it.status == "PARTIAL" }.sumOf { it.amount }
    val income = ledger.filter { it.entryType == "INCOME" }.sumOf { it.amount }
    val expense = ledger.filter { it.entryType == "EXPENSE" }.sumOf { it.amount }
    val totalPres = attendance.sumOf { it.presentCount }
    val totalAbs = attendance.sumOf { it.absentCount }
    val attRate = if (totalPres + totalAbs > 0) "${(totalPres * 100) / (totalPres + totalAbs)}%" else "N/A"

    val rows = listOf(
      listOf("Active Students", "$active (Total: ${students.size})"),
      listOf("Section Breakdown", "Section A (Boys): $boys  |  Section B (Girls): $girls"),
      listOf("Teachers & Staff", teachers.size.toString()),
      listOf("Overall Attendance Rate", "$attRate ($totalPres present / $totalAbs absent)"),
      listOf("Fees Collected (PAID)", "BDT $paidFees"),
      listOf("Fees Pending (DUE/PARTIAL)", "BDT $dueFees"),
      listOf("Cashbook Income", "BDT $income"),
      listOf("Cashbook Expense", "BDT $expense"),
      listOf("Net Cashbook Balance", "BDT ${income - expense}"),
    )
    return exportTablePdf(
      context,
      title = "School Overview Report",
      subtitle = "Executive Snapshot — Barahatia Adarsha High School",
      fileName = "BAHS_School_Summary.pdf",
      columns = listOf("Metric" to 2f, "Value" to 3f),
      rows = rows,
      landscape = false,
    )
  }

  fun exportStudentsPdf(context: Context, students: List<Student>, filterLabel: String): Result<String> =
    exportTablePdf(
      context,
      title = "Student Directory",
      subtitle = filterLabel,
      fileName = "BAHS_Students_$filterLabel.pdf",
      columns = listOf("Code" to 1.8f, "Roll" to 0.7f, "Name" to 2.5f, "Cls/Sec" to 0.9f, "Group" to 1.1f, "Blood" to 0.7f, "Phone" to 1.5f),
      rows = students.map {
        listOf(it.studentCode, it.rollNumber.toString(), it.nameEn, "${it.classLevel}-${it.section}", it.groupName, it.bloodGroup, it.parentPhone)
      },
      summaryLine = "Total Students: ${students.size}  |  Active: ${students.count { it.status == "ACTIVE" }}",
    )

  fun exportAdmissionsPdf(context: Context, list: List<AdmissionApplication>): Result<String> =
    exportTablePdf(
      context,
      title = "Admission Applications",
      subtitle = "Enrollment Register",
      fileName = "BAHS_Admissions.pdf",
      columns = listOf("Applicant" to 2.4f, "Class" to 0.8f, "Gender" to 0.9f, "Merit" to 0.8f, "Fee" to 1f, "Status" to 1.1f, "Phone" to 1.5f),
      rows = list.map {
        listOf(it.applicantNameEn, it.targetClass.toString(), it.gender, it.meritScore.toString(), if (it.feePaid) "PAID" else "BDT ${it.admissionFee}", it.status, it.parentPhone)
      },
      summaryLine = "Total: ${list.size}  |  Pending: ${list.count { it.status == "PENDING" }}  |  Approved: ${list.count { it.status == "APPROVED" }}",
    )

  fun exportAttendancePdf(context: Context, records: List<AttendanceRecord>, label: String): Result<String> =
    exportTablePdf(
      context,
      title = "Attendance Report",
      subtitle = label,
      fileName = "BAHS_Attendance_$label.pdf",
      columns = listOf("Date" to 1.4f, "Class" to 0.8f, "Sec" to 0.6f, "Present" to 0.9f, "Absent" to 0.9f, "Excused" to 0.9f, "Rate" to 0.9f, "Taken By" to 1.8f),
      rows = records.map { r ->
        val excused = r.entries.values.count { it == "EXCUSED" }
        val total = r.presentCount + r.absentCount
        val rate = if (total > 0) "${(r.presentCount * 100) / total}%" else "-"
        listOf(r.dateKey, r.classLevel.toString(), r.section, r.presentCount.toString(), r.absentCount.toString(), excused.toString(), rate, r.takenByName)
      },
      summaryLine = "Sheets: ${records.size}  |  Total Present: ${records.sumOf { it.presentCount }}  |  Total Absent: ${records.sumOf { it.absentCount }}",
    )

  fun exportMarksSheetPdf(context: Context, marks: List<MarkEntry>, students: List<Student>, label: String): Result<String> {
    val studentMap = students.associateBy { it.id }
    return exportTablePdf(
      context,
      title = "Raw Marks Entry Sheet",
      subtitle = label,
      fileName = "BAHS_Marks_$label.pdf",
      columns = listOf("Roll" to 0.7f, "Student" to 2.2f, "Subject" to 1.2f, "Theory" to 0.9f, "MCQ" to 0.8f, "Prac" to 0.8f, "Total" to 0.9f, "Remark" to 1.8f),
      rows = marks.sortedBy { studentMap[it.studentId]?.rollNumber ?: 999L }.map { m ->
        val s = studentMap[m.studentId]
        listOf(
          s?.rollNumber?.toString() ?: "-",
          s?.nameEn ?: m.studentId.take(10),
          m.subjectCode,
          m.theory.toString(),
          m.mcq.toString(),
          m.practical.toString(),
          m.total.toString(),
          m.teacherRemark
        )
      },
      summaryLine = "Entries: ${marks.size}",
    )
  }

  fun exportFailListPdf(context: Context, results: List<StudentResult>, label: String): Result<String> {
    val failed = results.filter { !it.passedAll }
    return exportTablePdf(
      context,
      title = "Failed Students Report",
      subtitle = label,
      fileName = "BAHS_FailList_$label.pdf",
      columns = listOf("Roll" to 0.7f, "Student" to 2.3f, "Cls/Sec" to 0.9f, "Total" to 1f, "Failed Subjects" to 3.2f, "Phone" to 1.4f),
      rows = failed.map { r ->
        listOf(
          r.student.rollNumber.toString(),
          r.student.nameEn,
          "${r.student.classLevel}-${r.student.section}",
          "${r.totalObtained}/${r.totalPossible}",
          r.failedSubjects.joinToString(", ") { "${it.titleEn} (${it.obtained})" },
          r.student.parentPhone
        )
      },
      summaryLine = "Total Failed: ${failed.size} of ${results.size} evaluated students",
    )
  }

  fun exportAdmitCardPdf(
    context: Context,
    student: Student,
    examLabel: String,
    year: Int,
    dueAmount: Long,
    roomLabel: String,
  ): Result<String> {
    val doc = PdfDocument()
    val w = 595
    val h = 420
    val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
    val c = page.canvas

    var y = PdfExporter.drawSchoolHeader(context, c, w, "EXAMINATION ADMIT CARD — $examLabel $year")
    val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.NAVY; textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.INK; textSize = 11.5f }

    // Photo box on right
    val pRect = RectF(w - 122f, y - 4f, w - 34f, y + 84f)
    val border = Paint().apply { color = PdfExporter.GOLD; style = Paint.Style.STROKE; strokeWidth = 2f }
    val photo = StudentPhotoStore.loadBitmap(context, student.id)
    if (photo != null) {
      c.drawBitmap(photo, null, pRect, null)
    } else {
      c.drawRect(pRect, Paint().apply { color = PdfExporter.LIGHT_BG })
      val t = Paint(body).apply { textAlign = Paint.Align.CENTER; textSize = 9.5f; color = PdfExporter.MUTED }
      c.drawText("PHOTO", pRect.centerX(), pRect.centerY() + 4f, t)
    }
    c.drawRect(pRect, border)

    c.drawText("Name: ${student.nameEn} (${student.nameBn})", 32f, y + 10f, bold)
    c.drawText("Student ID: ${student.studentCode}   |   Roll No: ${student.rollNumber}", 32f, y + 32f, body)
    c.drawText("Class: ${student.classLevel}   |   Section: ${student.section}   |   Group: ${student.groupName}", 32f, y + 54f, body)
    c.drawText("Exam Room / Seat: ${roomLabel.ifBlank { "Room 101" }}", 32f, y + 76f, bold)

    val eligPaint = Paint(bold).apply {
      color = if (dueAmount == 0L) PdfExporter.GREEN else PdfExporter.CRIMSON
    }
    val eligText = if (dueAmount == 0L) {
      "FEE STATUS: CLEARED — ELIGIBLE FOR EXAMINATION"
    } else {
      "FEE STATUS: BDT $dueAmount DUE — CLEAR BEFORE EXAM"
    }
    c.drawText(eligText, 32f, y + 108f, eligPaint)

    Code128Encoder.drawOnCanvas(c, student.studentCode, RectF(32f, y + 126f, 220f, y + 162f), PdfExporter.NAVY)

    val sigY = h - 68f
    val line = Paint().apply { color = PdfExporter.LINE_COLOR; strokeWidth = 1f }
    c.drawLine(36f, sigY, 190f, sigY, line)
    c.drawLine(w - 190f, sigY, w - 36f, sigY, line)
    c.drawText("Controller of Exams", 58f, sigY + 15f, body)
    c.drawText("Headmaster / Principal", w - 176f, sigY + 15f, body)

    PdfExporter.drawFooter(c, w, h, 1)
    doc.finishPage(page)
    return DownloadHelper.saveAndSharePdf(
      context, doc, "Admit_${student.studentCode}_${examLabel}.pdf", "Download Admit Card PDF"
    )
  }

  fun exportSeatPlanPdf(
    context: Context,
    students: List<Student>,
    examLabel: String,
    roomNumber: String,
    seatsPerBench: Int = 2,
  ): Result<String> {
    val rows = students.sortedBy { it.rollNumber }.mapIndexed { i, s ->
      val bench = (i / seatsPerBench) + 1
      val seat = (i % seatsPerBench) + 1
      listOf("Bench $bench - S$seat", roomNumber, s.rollNumber.toString(), s.studentCode, s.nameEn, "${s.classLevel}-${s.section}")
    }
    return exportTablePdf(
      context,
      title = "Room-Wise Exam Seat Plan",
      subtitle = "$examLabel • Room $roomNumber",
      fileName = "BAHS_SeatPlan_${roomNumber}_$examLabel.pdf",
      columns = listOf("Seat" to 1.2f, "Room" to 0.9f, "Roll" to 0.7f, "ID" to 1.6f, "Student Name" to 2.5f, "Cls/Sec" to 0.9f),
      rows = rows,
      summaryLine = "Total Seated: ${students.size}  |  Bench Capacity: $seatsPerBench students/bench",
    )
  }

  fun exportCertificatePdf(
    context: Context,
    cert: IssuedCertificate,
    student: Student?,
  ): Result<String> {
    val doc = PdfDocument()
    val w = 842
    val h = 595
    val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
    val c = page.canvas

    // Ornamental double border
    val navyStroke = Paint().apply { color = PdfExporter.NAVY; style = Paint.Style.STROKE; strokeWidth = 6f }
    val goldStroke = Paint().apply { color = PdfExporter.GOLD; style = Paint.Style.STROKE; strokeWidth = 2.5f }
    c.drawRect(18f, 18f, w - 18f, h - 18f, navyStroke)
    c.drawRect(28f, 28f, w - 28f, h - 28f, goldStroke)

    var y = PdfExporter.drawSchoolHeader(
      context, c, w,
      when (cert.certType) {
        "TC" -> "TRANSFER CERTIFICATE (ছাড়পত্র)"
        "CHARACTER" -> "CHARACTER CERTIFICATE (চারিত্রিক সনদ)"
        else -> "TESTIMONIAL (প্রশংসাপত্র)"
      }
    )

    val meta = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.INK; textSize = 12f }
    val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.NAVY; textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
    val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.CRIMSON; textSize = 22f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }

    c.drawText("Serial No: ${cert.serialNo}", 44f, y + 10f, bold)
    c.drawText("Date: ${cert.issuedDate}", w - 185f, y + 10f, meta)

    val headingText = when (cert.certType) {
      "TC" -> "TRANSFER CERTIFICATE"
      "CHARACTER" -> "CHARACTER CERTIFICATE"
      else -> "TESTIMONIAL"
    }
    c.drawText(headingText, w / 2f, y + 58f, heading)

    val bodyText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.INK; textSize = 14.5f }
    val guardian = student?.parentName ?: "Guardian"
    val group = student?.groupName ?: "GENERAL"
    val lines = when (cert.certType) {
      "TC" -> listOf(
        "This is to certify that ${cert.studentName}, child of $guardian,",
        "was a bonafide student of Barahatia Adarsha High School, studying in",
        "Class ${cert.classLevel}, Section ${cert.section}, Roll No. ${cert.rollNumber} ($group group).",
        "All school dues have been cleared up to the date of issue. We wish",
        "them every success in future studies. Remarks: ${cert.remarks.ifBlank { "Good conduct" }}"
      )
      "CHARACTER" -> listOf(
        "This is to certify that ${cert.studentName}, child of $guardian,",
        "is/was a student of Class ${cert.classLevel}, Section ${cert.section}, Roll No. ${cert.rollNumber}.",
        "To the best of my knowledge, they bear a good moral character and",
        "have never participated in any activity subversive of the school or state.",
        "Remarks: ${cert.remarks.ifBlank { "Exemplary discipline and honesty." }}"
      )
      else -> listOf(
        "I have great pleasure in certifying that ${cert.studentName}, child of $guardian,",
        "is a sincere student of Barahatia Adarsha High School in Class ${cert.classLevel},",
        "Section ${cert.section}, Roll No. ${cert.rollNumber} ($group group).",
        "They are obedient, hardworking, and well-behaved. I wish them a bright future.",
        "Remarks: ${cert.remarks.ifBlank { "Recommended warmly." }}"
      )
    }

    var ly = y + 108f
    lines.forEach { ln ->
      c.drawText(ln, 76f, ly, bodyText)
      ly += 30f
    }

    Code128Encoder.drawOnCanvas(c, cert.serialNo, RectF(76f, ly + 18f, 270f, ly + 56f), PdfExporter.NAVY)

    val sigY = h - 92f
    val line = Paint().apply { color = PdfExporter.NAVY; strokeWidth = 1f }
    c.drawLine(76f, sigY, 240f, sigY, line)
    c.drawLine(w - 260f, sigY, w - 76f, sigY, line)
    c.drawText("Office Assistant", 112f, sigY + 18f, meta)
    c.drawText("Headmaster / Principal", w - 236f, sigY + 18f, meta)

    doc.finishPage(page)
    return DownloadHelper.saveAndSharePdf(
      context, doc, "Certificate_${cert.certType}_${cert.serialNo}.pdf", "Download ${cert.certType} PDF"
    )
  }

  fun exportFeeSummaryPdf(context: Context, payments: List<FeePayment>): Result<String> {
    val paid = payments.filter { it.status == "PAID" }.sumOf { it.amount }
    val due = payments.filter { it.status != "PAID" }.sumOf { it.amount }
    return exportTablePdf(
      context,
      title = "Fee Collection & Due Ledger",
      subtitle = "Accounts Report",
      fileName = "BAHS_Fee_Summary.pdf",
      columns = listOf("Receipt" to 1.4f, "Student" to 2f, "Cls" to 0.7f, "Type" to 1.1f, "Month" to 1.2f, "Method" to 0.9f, "Amount" to 1f, "Status" to 0.9f),
      rows = payments.map {
        listOf(it.receiptNo, it.studentName, "${it.classLevel}-${it.section}", it.feeType, it.monthLabel, it.method, "BDT ${it.amount}", it.status)
      },
      summaryLine = "Total Collected: BDT $paid  |  Pending Dues: BDT $due  |  Records: ${payments.size}",
    )
  }

  fun exportCashbookPdf(context: Context, entries: List<LedgerEntry>): Result<String> {
    val income = entries.filter { it.entryType == "INCOME" }.sumOf { it.amount }
    val expense = entries.filter { it.entryType == "EXPENSE" }.sumOf { it.amount }
    return exportTablePdf(
      context,
      title = "Income, Expense & Payroll Cashbook",
      subtitle = "Institutional Ledger",
      fileName = "BAHS_Cashbook_Ledger.pdf",
      columns = listOf("Date" to 1.2f, "Type" to 1f, "Category" to 1.3f, "Title" to 2.5f, "Ref" to 1.2f, "Amount" to 1.2f),
      rows = entries.map {
        listOf(it.dateKey, it.entryType, it.category, it.title, it.reference, "BDT ${it.amount}")
      },
      summaryLine = "Income: BDT $income  |  Expense: BDT $expense  |  Net Balance: BDT ${income - expense}",
    )
  }

  fun exportRoutinePdf(context: Context, items: List<ClassRoutineItem>, label: String): Result<String> =
    exportTablePdf(
      context,
      title = "Class Routine & Timetable",
      subtitle = label,
      fileName = "BAHS_Routine_$label.pdf",
      columns = listOf("Day" to 0.8f, "Period" to 0.8f, "Time" to 1.3f, "Cls/Sec" to 0.9f, "Subject" to 2f, "Teacher" to 1.8f, "Room" to 0.9f, "Note" to 1.3f),
      rows = items.sortedWith(compareBy({ it.dayOfWeek }, { it.periodNumber })).map {
        listOf(
          it.dayOfWeek, "#${it.periodNumber}", it.timeSlot, "${it.classLevel}-${it.section}",
          it.subjectName,
          if (it.substituted && it.substituteTeacher.isNotBlank()) it.substituteTeacher else it.teacherName,
          it.roomNumber,
          if (it.substituted) "SUB" else "-"
        )
      },
    )

  fun exportHomeworkPdf(context: Context, items: List<HomeworkItem>, label: String): Result<String> =
    exportTablePdf(
      context,
      title = "Homework & Assignment Diary",
      subtitle = label,
      fileName = "BAHS_Homework.pdf",
      columns = listOf("Cls/Sec" to 0.9f, "Subject" to 1.5f, "Title" to 2.1f, "Details" to 2.7f, "Due" to 1.2f, "By" to 1.4f),
      rows = items.map { listOf("${it.classLevel}-${it.section}", it.subjectName, it.title, it.details, it.dueDate, it.assignedBy) },
    )

  fun exportLeavesPdf(context: Context, items: List<LeaveRequest>): Result<String> =
    exportTablePdf(
      context,
      title = "Leave Register",
      subtitle = "Student & Teacher Leave Applications",
      fileName = "BAHS_Leave_Register.pdf",
      columns = listOf("Type" to 1f, "Applicant" to 2f, "Cls/Sec" to 0.9f, "From" to 1.1f, "To" to 1.1f, "Reason" to 2.4f, "Status" to 1.1f),
      rows = items.map { listOf(it.applicantType, it.applicantName, "${it.classLevel}-${it.section}", it.fromDate, it.toDate, it.reason, it.status) },
    )

  fun exportConductPdf(context: Context, items: List<ConductLog>): Result<String> =
    exportTablePdf(
      context,
      title = "Student Conduct & Counseling Log",
      subtitle = "Merits, Warnings, Achievements & Meetings",
      fileName = "BAHS_Conduct_Log.pdf",
      columns = listOf("Date" to 1.1f, "Student" to 2f, "Cls/Sec" to 0.8f, "Type" to 1.2f, "Title" to 2f, "Details" to 2.6f),
      rows = items.map { listOf(it.dateKey, it.studentName, "${it.classLevel}-${it.section}", it.logType, it.title, it.details) },
    )

  fun exportLibraryPdf(context: Context, items: List<LibraryBook>): Result<String> =
    exportTablePdf(
      context,
      title = "Library Issue & Return Register",
      subtitle = "School Library Tracker",
      fileName = "BAHS_Library_Register.pdf",
      columns = listOf("Acc No" to 1f, "Book Title" to 2.4f, "Student" to 1.9f, "Issued" to 1.1f, "Due" to 1.1f, "Returned" to 1.1f, "Status" to 1f),
      rows = items.map { listOf(it.accessionNo, it.bookTitle, it.studentName, it.issueDate, it.dueDate, it.returnedDate.ifBlank { "-" }, it.status) },
    )

  fun exportCalendarPdf(context: Context, items: List<CalendarEvent>): Result<String> =
    exportTablePdf(
      context,
      title = "Academic Calendar & Holiday List",
      subtitle = "Yearly Schedule",
      fileName = "BAHS_Academic_Calendar.pdf",
      columns = listOf("Date" to 1.3f, "Type" to 1.1f, "Event (EN)" to 2.5f, "Event (BN)" to 2f, "Details" to 2.6f),
      rows = items.sortedBy { it.dateKey }.map { listOf(it.dateKey, it.eventType, it.titleEn, it.titleBn, it.details) },
    )

  fun exportNoticesPdf(context: Context, items: List<SchoolNotice>): Result<String> =
    exportTablePdf(
      context,
      title = "Digital Notice Board Archive",
      subtitle = "Official School Announcements",
      fileName = "BAHS_Notices.pdf",
      columns = listOf("Category" to 1f, "Priority" to 0.9f, "Title" to 2.5f, "Message" to 3.4f, "Author" to 1.4f),
      rows = items.map { listOf(it.category, it.priority, it.titleEn, it.bodyEn, it.authorName) },
    )

  fun exportTeachersPdf(context: Context, items: List<Teacher>): Result<String> =
    exportTablePdf(
      context,
      title = "Teacher & Staff Allocation Roster",
      subtitle = "Faculty & Staff Directory",
      fileName = "BAHS_Teachers_Roster.pdf",
      columns = listOf("Type" to 0.9f, "Name" to 2f, "Designation" to 1.6f, "Qualification" to 1.6f, "Cls/Sec" to 0.9f, "Subjects" to 1.8f, "Phone" to 1.3f),
      rows = items.map {
        listOf(
          it.staffType.ifBlank { "TEACHER" },
          it.nameEn,
          it.designation,
          it.qualification.ifBlank { "-" },
          if (it.assignedClass == 0L) "ALL" else "${it.assignedClass}-${it.assignedSection}",
          it.subjects.ifBlank { "-" },
          it.phone,
        )
      },
    )

  /**
   * Printable A4 Blank Subject-wise Marksheet PDF (ফাঁকা বিষয়ভিত্তিক মার্কশিট) for exam committee
   * and subject teachers. Pre-fills Roll, Student Name, and Group when students exist, or prints
   * 20 clean blank lines otherwise.
   */
  fun exportBlankSubjectMarksheetPdf(
    context: Context,
    students: List<Student>,
    classLevel: Int,
    section: String,
    groupLabel: String,
    subjectCode: String,
    subjectName: String,
    examLabel: String,
    academicYear: Long,
    maxTheory: Int,
    maxMcq: Int,
    maxPractical: Int,
  ): Result<String> {
    val doc = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 24f
    val rowHeight = 26f

    data class SheetRow(val roll: String, val name: String, val group: String)
    val sorted = students.sortedBy { it.rollNumber }
    val allRows = if (sorted.isNotEmpty()) {
      sorted.map { SheetRow(it.rollNumber.toString(), it.nameEn.ifBlank { it.nameBn }, it.groupName) } +
        (1..4).map { SheetRow("", "", "") }
    } else {
      (1..22).map { SheetRow(it.toString(), "", "") }
    }

    val colHeaders = listOf(
      "Roll" to 40f,
      "Student Name" to 180f,
      "Grp" to 52f,
      "CQ ($maxTheory)" to 52f,
      "MCQ ($maxMcq)" to 52f,
      "PR ($maxPractical)" to 48f,
      "Total" to 48f,
      "LG" to 34f,
      "Remark" to 41f,
    )
    val rowsPerPage = 21
    val chunks = allRows.chunked(rowsPerPage)

    val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.NAVY; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD
    }
    val meta = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.INK; textSize = 10f }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfExporter.INK; textSize = 9.5f }
    val bg = Paint().apply { color = PdfExporter.LIGHT_BG }
    val grid = Paint().apply { color = PdfExporter.NAVY; strokeWidth = 0.7f; style = Paint.Style.STROKE }

    val safeFile = "BAHS_Blank_Marksheet_${classLevel}${section}_${subjectCode}_$academicYear.pdf"
    chunks.forEachIndexed { idx, chunk ->
      val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, idx + 1).create())
      val c = page.canvas
      var y = PdfExporter.drawSchoolHeader(
        context, c, pageWidth, "Blank Subject-wise Marksheet ($subjectCode)"
      )

      c.drawRoundRect(RectF(margin, y - 6f, pageWidth - margin, y + 36f), 6f, 6f, bg)
      c.drawText("Exam: $examLabel ($academicYear)   |   Class: $classLevel   |   Section: $section", margin + 10f, y + 10f, bold)
      c.drawText("Subject: $subjectName ($subjectCode)   |   Group: $groupLabel   |   Full Marks: ${maxTheory + maxMcq + maxPractical}", margin + 10f, y + 26f, meta)
      y += 46f

      // Header row with grid cells
      var hx = margin
      colHeaders.forEach { (label, w) ->
        c.drawRect(hx, y, hx + w, y + 24f, bg)
        c.drawRect(hx, y, hx + w, y + 24f, grid)
        c.drawText(label, hx + 4f, y + 15f, bold)
        hx += w
      }
      y += 24f

      chunk.forEach { row ->
        var rx = margin
        val values = listOf(row.roll, row.name.take(28), row.group.take(7), "", "", "", "", "", "")
        colHeaders.forEachIndexed { ci, (_, w) ->
          c.drawRect(rx, y, rx + w, y + rowHeight, grid)
          val text = values[ci]
          if (text.isNotEmpty()) {
            c.drawText(text, rx + 4f, y + 17f, body)
          }
          rx += w
        }
        y += rowHeight
      }

      val sigY = pageHeight - 66f
      val line = Paint().apply { color = PdfExporter.NAVY; strokeWidth = 0.9f }
      c.drawLine(margin + 6f, sigY, margin + 170f, sigY, line)
      c.drawLine(pageWidth / 2f - 80f, sigY, pageWidth / 2f + 80f, sigY, line)
      c.drawLine(pageWidth - margin - 170f, sigY, pageWidth - margin - 6f, sigY, line)
      c.drawText("Subject Teacher", margin + 45f, sigY + 14f, body)
      c.drawText("Examiner / Scrutiny", pageWidth / 2f - 45f, sigY + 14f, body)
      c.drawText("Headmaster", pageWidth - margin - 118f, sigY + 14f, body)

      PdfExporter.drawFooter(c, pageWidth, pageHeight, idx + 1)
      doc.finishPage(page)
    }

    return DownloadHelper.saveAndSharePdf(context, doc, safeFile, "Download Blank Marksheet PDF")
  }

  /**
   * Generates a complete non-PII Student Self-Service Summary PDF containing
   * Unique ID, Attendance, Monthly Tuition & Exam Fees, Exam Result GPA/Grade,
   * Subject-wise marks, and recent payment history.
   */
  fun exportStudentSummaryPdf(
    context: Context,
    summary: com.example.data.model.PublicStudentSummary,
  ): Result<String> {
    val doc = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 36f
    val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
    val c = page.canvas

    var y = PdfExporter.drawSchoolHeader(
      context, c, pageWidth, "Student Academic & Accounts Summary (${summary.academicYear})"
    )

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.NAVY; textSize = 11f; typeface = Typeface.DEFAULT_BOLD
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.INK; textSize = 9.5f
    }
    val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = PdfExporter.INK; textSize = 8.8f
    }
    val mintBg = Paint().apply { color = android.graphics.Color.rgb(231, 246, 238) }
    val blueBg = Paint().apply { color = android.graphics.Color.rgb(232, 243, 252) }
    val yellowBg = Paint().apply { color = android.graphics.Color.rgb(255, 248, 220) }
    val redBg = Paint().apply { color = android.graphics.Color.rgb(253, 236, 236) }
    val border = Paint().apply {
      color = android.graphics.Color.rgb(180, 206, 200); strokeWidth = 0.8f; style = Paint.Style.STROKE
    }

    // Student Profile Box
    val profileRect = RectF(margin, y, pageWidth - margin, y + 66f)
    c.drawRoundRect(profileRect, 8f, 8f, mintBg)
    c.drawRoundRect(profileRect, 8f, 8f, border)
    val secLabel = if (summary.section == "B") "Section B (Girls)" else "Section A (Boys)"
    c.drawText("Student Name: ${summary.studentName}", margin + 12f, y + 18f, titlePaint)
    c.drawText("Unique ID: ${summary.studentCode}", margin + 12f, y + 36f, bodyPaint)
    c.drawText("Class: ${summary.classLevel}  |  $secLabel  |  Roll: ${summary.rollNumber}", margin + 12f, y + 52f, bodyPaint)
    c.drawText("Year: ${summary.academicYear}  |  Group: ${summary.groupName}", pageWidth - margin - 180f, y + 36f, bodyPaint)
    c.drawText("Exam: ${summary.examTerm}", pageWidth - margin - 180f, y + 52f, bodyPaint)
    y += 80f

    // 3 KPI Summary Cards (Attendance | Result | Fees)
    val boxGap = 10f
    val boxW = (pageWidth - 2 * margin - 2 * boxGap) / 3f
    val boxH = 58f

    val attRect = RectF(margin, y, margin + boxW, y + boxH)
    c.drawRoundRect(attRect, 8f, 8f, blueBg); c.drawRoundRect(attRect, 8f, 8f, border)
    c.drawText("ATTENDANCE", attRect.left + 10f, attRect.top + 18f, smallPaint)
    c.drawText("${String.format("%.1f", summary.attendancePercent)}%", attRect.left + 10f, attRect.top + 36f, titlePaint)
    c.drawText("${summary.attendancePresent}/${summary.attendanceTotal} days", attRect.left + 10f, attRect.top + 50f, smallPaint)

    val resRect = RectF(margin + boxW + boxGap, y, margin + 2 * boxW + boxGap, y + boxH)
    c.drawRoundRect(resRect, 8f, 8f, if (summary.passedAll) mintBg else redBg); c.drawRoundRect(resRect, 8f, 8f, border)
    c.drawText("EXAM RESULT", resRect.left + 10f, resRect.top + 18f, smallPaint)
    c.drawText("GPA ${String.format("%.2f", summary.gpa)} (${summary.overallGrade})", resRect.left + 10f, resRect.top + 36f, titlePaint)
    c.drawText("${summary.totalObtained}/${summary.totalPossible} • ${if (summary.passedAll) "PASS" else "FAIL"}", resRect.left + 10f, resRect.top + 50f, smallPaint)

    val feeRect = RectF(margin + 2 * (boxW + boxGap), y, pageWidth - margin, y + boxH)
    c.drawRoundRect(feeRect, 8f, 8f, yellowBg); c.drawRoundRect(feeRect, 8f, 8f, border)
    c.drawText("FEES & DUE", feeRect.left + 10f, feeRect.top + 18f, smallPaint)
    c.drawText("Paid: BDT ${summary.totalPaid}", feeRect.left + 10f, feeRect.top + 36f, titlePaint)
    c.drawText("Due: BDT ${summary.totalDue}", feeRect.left + 10f, feeRect.top + 50f, smallPaint)
    y += boxH + 18f

    // Fee Breakdown Table
    c.drawText("1. Tuition, Exam & Other Fees Summary", margin, y, titlePaint)
    y += 8f
    val feeLines = listOf(
      "Monthly Tuition Paid" to "BDT ${summary.tuitionPaid}",
      "Estimated Tuition Due" to "BDT ${summary.tuitionDue}",
      "Exam Fees Paid" to "BDT ${summary.examFeePaid}",
      "Session / Sports / Misc Paid" to "BDT ${summary.otherFeesPaid}",
    )
    feeLines.forEachIndexed { idx, (label, value) ->
      val ry = y + idx * 20f
      c.drawRect(margin, ry, pageWidth - margin, ry + 20f, if (idx % 2 == 0) blueBg else mintBg)
      c.drawRect(margin, ry, pageWidth - margin, ry + 20f, border)
      c.drawText(label, margin + 10f, ry + 13.5f, bodyPaint)
      c.drawText(value, pageWidth - margin - 110f, ry + 13.5f, bodyPaint)
    }
    y += feeLines.size * 20f + 18f

    // Subject-wise Marks Summary
    c.drawText("2. Subject-wise Result Breakdown (${summary.examTerm})", margin, y, titlePaint)
    y += 14f
    val subjEntries = summary.subjectsText.split("|").map { it.trim() }.filter { it.isNotBlank() }
    if (subjEntries.isEmpty()) {
      c.drawText("No subject marks published yet for this term.", margin + 8f, y, smallPaint)
      y += 18f
    } else {
      subjEntries.take(16).forEachIndexed { idx, line ->
        val colX = if (idx % 2 == 0) margin else pageWidth / 2f + 6f
        val rowY = y + (idx / 2) * 18f
        c.drawRect(colX, rowY - 10f, colX + (pageWidth - 2 * margin) / 2f - 6f, rowY + 8f, border)
        c.drawText(line.take(40), colX + 6f, rowY + 2f, smallPaint)
      }
      y += ((subjEntries.take(16).size + 1) / 2) * 18f + 14f
    }

    // Recent Payment History
    c.drawText("3. Recent Fee Payment History", margin, y, titlePaint)
    y += 14f
    val payLines = summary.paymentHistoryText.split("|").map { it.trim() }.filter { it.isNotBlank() }
    if (payLines.isEmpty()) {
      c.drawText("No payment records published yet.", margin + 8f, y, smallPaint)
      y += 18f
    } else {
      payLines.take(12).forEach { line ->
        if (y < pageHeight - 90f) {
          c.drawText("• ${line.take(92)}", margin + 6f, y, smallPaint)
          y += 15f
        }
      }
    }

    // Signature block
    val sigY = pageHeight - 66f
    val line = Paint().apply { color = PdfExporter.NAVY; strokeWidth = 0.8f }
    c.drawLine(margin + 10f, sigY, margin + 170f, sigY, line)
    c.drawLine(pageWidth - margin - 170f, sigY, pageWidth - margin - 10f, sigY, line)
    c.drawText("Class Teacher / Accounts", margin + 30f, sigY + 14f, smallPaint)
    c.drawText("Headmaster", pageWidth - margin - 115f, sigY + 14f, smallPaint)

    PdfExporter.drawFooter(c, pageWidth, pageHeight, 1)
    doc.finishPage(page)
    val safeFile = "BAHS_Summary_${summary.academicYear}_C${summary.classLevel}${summary.section}_R${summary.rollNumber}.pdf"
    return DownloadHelper.saveAndSharePdf(context, doc, safeFile, "Download Student Summary PDF")
  }

  fun exportSubstitutionPlanPdf(
    context: Context,
    day: String,
    absentTeachers: List<String>,
    rows: List<List<String>>,
  ): Result<String> = exportTablePdf(
    context = context,
    title = "Absent Teacher Gap & Substitution Plan",
    subtitle = "Day: $day  |  Absent: ${absentTeachers.joinToString(", ").ifBlank { "None" }}",
    fileName = "BAHS_Substitution_$day.pdf",
    columns = listOf(
      "Period" to 0.7f,
      "Time" to 1.2f,
      "Cls/Sec" to 0.9f,
      "Subject" to 1.7f,
      "Absent Teacher" to 1.7f,
      "Suggested Free Teachers" to 2.9f,
      "Assigned" to 1.1f,
    ),
    rows = rows,
    summaryLine = "Total gap periods: ${rows.size}  |  Generated from 7-Period Timetable",
  )
}
