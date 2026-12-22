package com.example.domain

import com.example.data.model.MarkEntry
import com.example.data.model.Student
import kotlin.math.roundToInt

data class GradeInfo(
  val letter: String,
  val point: Double,
  val passed: Boolean,
)

data class EvaluatedSubject(
  val code: String,
  val titleBn: String,
  val titleEn: String,
  val theory: Int,
  val mcq: Int,
  val practical: Int,
  val obtained: Int,
  val maxTotal: Int,
  val grade: GradeInfo,
  val isCombinedPaper: Boolean = false,
)

data class StudentResult(
  val student: Student,
  val subjects: List<EvaluatedSubject>,
  val totalObtained: Int,
  val totalPossible: Int,
  val gpa: Double,
  val overallGrade: String,
  val passedAll: Boolean,
  val failedSubjects: List<EvaluatedSubject>,
  val sectionPosition: Int = 0,
  val teacherRemark: String = "",
)

object SscGradingEngine {

  /**
   * Standard Bangladesh SSC Grading Scale:
   * 80+ = A+ (5.00), 70-79 = A (4.00), 60-69 = A- (3.50),
   * 50-59 = B (3.00), 40-49 = C (2.00), 33-39 = D (1.00), 0-32 = F (0.00)
   */
  fun gradeForPercentage(percentage: Double): GradeInfo = when {
    percentage >= 80.0 -> GradeInfo("A+", 5.00, true)
    percentage >= 70.0 -> GradeInfo("A", 4.00, true)
    percentage >= 60.0 -> GradeInfo("A-", 3.50, true)
    percentage >= 50.0 -> GradeInfo("B", 3.00, true)
    percentage >= 40.0 -> GradeInfo("C", 2.00, true)
    percentage >= 33.0 -> GradeInfo("D", 1.00, true)
    else -> GradeInfo("F", 0.00, false)
  }

  fun gradeForPoint(gpa: Double, passedAll: Boolean): String {
    if (!passedAll) return "F"
    return when {
      gpa >= 5.00 -> "A+"
      gpa >= 4.00 -> "A"
      gpa >= 3.50 -> "A-"
      gpa >= 3.00 -> "B"
      gpa >= 2.00 -> "C"
      gpa >= 1.00 -> "D"
      else -> "F"
    }
  }

  /**
   * Evaluates a single student's marks applying:
   * - Combined pass/fail for Bangla 1st & 2nd Paper (Class 9-10)
   * - Combined pass/fail for English 1st & 2nd Paper (Class 9-10)
   * - Component pass check for subjects with Practical (ICT, Agriculture, Science group)
   */
  fun evaluateStudent(student: Student, studentMarks: List<MarkEntry>): StudentResult {
    val curriculum = NctbCurriculum.subjectsFor(student.classLevel.toInt(), student.groupName)
    val markByCode = studentMarks.associateBy { it.subjectCode.uppercase() }
    val evaluated = mutableListOf<EvaluatedSubject>()
    val consumedCodes = mutableSetOf<String>()

    // Dual-paper handling for Classes 9-10
    if (student.classLevel >= 9L) {
      val banglaPair = curriculum.filter { it.pairGroup == "BANGLA_PAIR" }
      if (banglaPair.size == 2) {
        val m1 = markByCode["BAN1"]
        val m2 = markByCode["BAN2"]
        if (m1 != null || m2 != null) {
          val th = ((m1?.theory ?: 0L) + (m2?.theory ?: 0L)).toInt()
          val mcq = ((m1?.mcq ?: 0L) + (m2?.mcq ?: 0L)).toInt()
          val obtained = th + mcq
          val maxTotal = banglaPair.sumOf { it.totalMarks }
          // SSC Combined rule: >= 33% of combined written/MCQ AND >= 33% total (66/200)
          val cqPass = th >= ((banglaPair.sumOf { it.maxTheory }) * 0.33).roundToInt()
          val mcqPass = mcq >= ((banglaPair.sumOf { it.maxMcq }) * 0.33).roundToInt()
          val pct = if (maxTotal > 0) (obtained * 100.0) / maxTotal else 0.0
          val grade = if (cqPass && mcqPass && obtained >= 66) {
            gradeForPercentage(pct)
          } else {
            GradeInfo("F", 0.00, false)
          }
          evaluated.add(
            EvaluatedSubject(
              code = "BAN_COMB",
              titleBn = "বাংলা (১ম ও ২য় পত্র)",
              titleEn = "Bangla (1st & 2nd)",
              theory = th,
              mcq = mcq,
              practical = 0,
              obtained = obtained,
              maxTotal = maxTotal,
              grade = grade,
              isCombinedPaper = true,
            )
          )
          consumedCodes.add("BAN1")
          consumedCodes.add("BAN2")
        }
      }

      val engPair = curriculum.filter { it.pairGroup == "ENGLISH_PAIR" }
      if (engPair.size == 2) {
        val m1 = markByCode["ENG1"]
        val m2 = markByCode["ENG2"]
        if (m1 != null || m2 != null) {
          val th = ((m1?.theory ?: 0L) + (m2?.theory ?: 0L)).toInt()
          val obtained = th
          val maxTotal = engPair.sumOf { it.totalMarks }
          val pct = if (maxTotal > 0) (obtained * 100.0) / maxTotal else 0.0
          val grade = if (obtained >= 66) {
            gradeForPercentage(pct)
          } else {
            GradeInfo("F", 0.00, false)
          }
          evaluated.add(
            EvaluatedSubject(
              code = "ENG_COMB",
              titleBn = "ইংরেজি (১ম ও ২য় পত্র)",
              titleEn = "English (1st & 2nd)",
              theory = th,
              mcq = 0,
              practical = 0,
              obtained = obtained,
              maxTotal = maxTotal,
              grade = grade,
              isCombinedPaper = true,
            )
          )
          consumedCodes.add("ENG1")
          consumedCodes.add("ENG2")
        }
      }
    }

    // Remaining single-paper subjects (including practical/theory separation)
    for (sub in curriculum) {
      if (sub.code in consumedCodes) continue
      val entry = markByCode[sub.code.uppercase()] ?: continue
      val th = entry.theory.toInt()
      val mcq = entry.mcq.toInt()
      val pr = entry.practical.toInt()
      val obtained = th + mcq + pr
      val pct = if (sub.totalMarks > 0) (obtained * 100.0) / sub.totalMarks else 0.0

      val theoryOk = sub.maxTheory == 0 || th >= (sub.maxTheory * 0.33).toInt()
      val mcqOk = sub.maxMcq == 0 || mcq >= (sub.maxMcq * 0.33).toInt()
      val pracOk = sub.maxPractical == 0 || pr >= (sub.maxPractical * 0.33).toInt()

      val grade = if (theoryOk && mcqOk && pracOk && pct >= 33.0) {
        gradeForPercentage(pct)
      } else {
        GradeInfo("F", 0.00, false)
      }

      evaluated.add(
        EvaluatedSubject(
          code = sub.code,
          titleBn = sub.nameBn,
          titleEn = sub.nameEn,
          theory = th,
          mcq = mcq,
          practical = pr,
          obtained = obtained,
          maxTotal = sub.totalMarks,
          grade = grade,
        )
      )
    }

    val totalObtained = evaluated.sumOf { it.obtained }
    val totalPossible = evaluated.sumOf { it.maxTotal }
    val failed = evaluated.filter { !it.grade.passed }
    val passedAll = evaluated.isNotEmpty() && failed.isEmpty()
    val rawGpa = if (evaluated.isNotEmpty() && passedAll) {
      (evaluated.sumOf { it.grade.point } / evaluated.size).coerceAtMost(5.00)
    } else 0.00
    val roundedGpa = (rawGpa * 100.0).roundToInt() / 100.0
    val overallGrade = if (evaluated.isEmpty()) "N/A" else gradeForPoint(roundedGpa, passedAll)
    val remark = studentMarks.map { it.teacherRemark.trim() }.firstOrNull { it.isNotEmpty() }
      ?: when {
        evaluated.isEmpty() -> "No marks entered yet"
        !passedAll -> "Needs improvement in failed subjects"
        roundedGpa >= 5.0 -> "Outstanding academic performance"
        roundedGpa >= 4.0 -> "Very good performance, keep it up"
        else -> "Satisfactory progress"
      }

    return StudentResult(
      student = student,
      subjects = evaluated,
      totalObtained = totalObtained,
      totalPossible = totalPossible,
      gpa = roundedGpa,
      overallGrade = overallGrade,
      passedAll = passedAll,
      failedSubjects = failed,
      teacherRemark = remark,
    )
  }

  /**
   * Computes ranked section-wise merit list (passed students first by GPA desc, then total marks desc).
   * Supports optional 4th subject bonus rule for Classes 9-10 (GP above 2.00 added to total, capped at 5.00).
   */
  fun computeMeritList(
    students: List<Student>,
    marks: List<MarkEntry>,
    examTerm: String,
    academicYear: Long,
    optionalSubjectCode: String? = null,
  ): List<StudentResult> {
    val filteredMarks = marks.filter {
      it.examTerm.equals(examTerm, ignoreCase = true) && it.academicYear == academicYear
    }
    val byStudent = filteredMarks.groupBy { it.studentId }
    val evaluated = students.mapNotNull { student ->
      val sm = byStudent[student.id].orEmpty()
      if (sm.isEmpty()) null else evaluateStudentWithOptional(student, sm, optionalSubjectCode)
    }
    val sorted = evaluated.sortedWith(
      compareByDescending<StudentResult> { it.passedAll }
        .thenByDescending { it.gpa }
        .thenByDescending { it.totalObtained }
        .thenBy { it.student.rollNumber }
    )
    return sorted.mapIndexed { idx, res -> res.copy(sectionPosition = idx + 1) }
  }

  fun evaluateStudentWithOptional(
    student: Student,
    studentMarks: List<MarkEntry>,
    optionalSubjectCode: String?,
  ): StudentResult {
    val base = evaluateStudent(student, studentMarks)
    if (optionalSubjectCode.isNullOrBlank() || student.classLevel < 9L || base.subjects.size <= 1) {
      return base
    }
    val opt = base.subjects.firstOrNull { it.code.equals(optionalSubjectCode, ignoreCase = true) }
      ?: return base
    val compulsory = base.subjects.filterNot { it.code.equals(opt.code, ignoreCase = true) }
    val compulsoryFailed = compulsory.filter { !it.grade.passed }
    val passedAll = compulsory.isNotEmpty() && compulsoryFailed.isEmpty()
    val bonus = (opt.grade.point - 2.00).coerceAtLeast(0.0)
    val rawGpa = if (passedAll) {
      ((compulsory.sumOf { it.grade.point } + bonus) / compulsory.size).coerceAtMost(5.00)
    } else 0.00
    val roundedGpa = (rawGpa * 100.0).roundToInt() / 100.0
    val overall = gradeForPoint(roundedGpa, passedAll)
    return base.copy(
      gpa = roundedGpa,
      overallGrade = overall,
      passedAll = passedAll,
      failedSubjects = compulsoryFailed,
      teacherRemark = "${base.teacherRemark} • 4th(${opt.code}): +${"%.2f".format(bonus)} GP",
    )
  }

  data class SubjectAnalytics(
    val code: String,
    val titleBn: String,
    val titleEn: String,
    val evaluatedCount: Int,
    val passedCount: Int,
    val failedCount: Int,
    val avgObtained: Double,
    val maxPossible: Int,
    val passRatePct: Int,
  )

  fun analyzeSubjects(results: List<StudentResult>): List<SubjectAnalytics> {
    val grouped = results.flatMap { it.subjects }.groupBy { it.code }
    return grouped.map { (code, list) ->
      val passed = list.count { it.grade.passed }
      val failed = list.size - passed
      val avg = if (list.isNotEmpty()) list.map { it.obtained }.average() else 0.0
      val maxTotal = list.firstOrNull()?.maxTotal ?: 100
      val pct = if (list.isNotEmpty()) (passed * 100) / list.size else 0
      SubjectAnalytics(
        code = code,
        titleBn = list.first().titleBn,
        titleEn = list.first().titleEn,
        evaluatedCount = list.size,
        passedCount = passed,
        failedCount = failed,
        avgObtained = (avg * 10.0).roundToInt() / 10.0,
        maxPossible = maxTotal,
        passRatePct = pct,
      )
    }.sortedBy { it.passRatePct }
  }
}
