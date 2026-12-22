package com.example.domain

import com.example.data.model.ClassRoutineItem
import com.example.data.model.Teacher

data class SuggestedSubstitute(
  val teacher: Teacher,
  val displayName: String,
  val subjectMatch: Boolean,
  val classesThatDay: Int,
  val isTeachingStaff: Boolean,
)

data class GapPeriodSuggestion(
  val routine: ClassRoutineItem,
  val freeTeachers: List<SuggestedSubstitute>,
)

/**
 * Analyzes a school day's 7-period routine against absent teachers, identifies every
 * gap/vacant period, and suggests available teachers with no class during that exact period.
 */
object RoutineSubstitutionEngine {

  private fun norm(raw: String): String = raw.trim().lowercase()

  fun matchesTeacherName(routineTeacherName: String, teacher: Teacher): Boolean {
    val r = norm(routineTeacherName)
    if (r.isBlank()) return false
    val en = norm(teacher.nameEn)
    val bn = norm(teacher.nameBn)
    return (en.isNotBlank() && (r == en || r.contains(en) || en.contains(r))) ||
      (bn.isNotBlank() && (r == bn || r.contains(bn) || bn.contains(r)))
  }

  private fun matchesSubject(teacherSubjects: String, periodSubject: String): Boolean {
    val sub = norm(periodSubject)
    val list = norm(teacherSubjects)
    if (sub.isBlank() || list.isBlank()) return false
    val tokens = sub.split(Regex("[\\s,&/()-]+")).filter { it.length >= 3 }
    return list.contains(sub) || tokens.any { list.contains(it) }
  }

  fun computeSuggestions(
    routines: List<ClassRoutineItem>,
    teachers: List<Teacher>,
    dayOfWeek: String,
    absentTeacherIds: Set<String>,
  ): List<GapPeriodSuggestion> {
    if (absentTeacherIds.isEmpty()) return emptyList()
    val absentTeachers = teachers.filter { it.id in absentTeacherIds }
    if (absentTeachers.isEmpty()) return emptyList()

    val dayRoutines = routines.filter { it.dayOfWeek.equals(dayOfWeek, ignoreCase = true) }
    val gapPeriods = dayRoutines
      .filter { r -> absentTeachers.any { matchesTeacherName(r.teacherName, it) } }
      .sortedWith(compareBy({ it.periodNumber }, { it.classLevel }, { it.section }))

    val candidatePool = teachers.filter { it.id !in absentTeacherIds }

    // Count total classes each teacher already teaches on this day (including active substitutions)
    val loadByTeacherId = candidatePool.associate { t ->
      val regular = dayRoutines.count { r -> !r.substituted && matchesTeacherName(r.teacherName, t) }
      val subCount = dayRoutines.count { r -> r.substituted && matchesTeacherName(r.substituteTeacher, t) }
      t.id to (regular + subCount)
    }

    return gapPeriods.map { gap ->
      val samePeriodRoutines = dayRoutines.filter { it.periodNumber == gap.periodNumber }
      val free = candidatePool.filter { candidate ->
        val busyRegular = samePeriodRoutines.any { r ->
          !r.substituted && matchesTeacherName(r.teacherName, candidate)
        }
        val busySub = samePeriodRoutines.any { r ->
          r.substituted && r.id != gap.id && matchesTeacherName(r.substituteTeacher, candidate)
        }
        !busyRegular && !busySub
      }.map { candidate ->
        val isTeaching = !candidate.staffType.equals("STAFF", ignoreCase = true)
        SuggestedSubstitute(
          teacher = candidate,
          displayName = candidate.nameEn.ifBlank { candidate.nameBn },
          subjectMatch = matchesSubject(candidate.subjects, gap.subjectName),
          classesThatDay = loadByTeacherId[candidate.id] ?: 0,
          isTeachingStaff = isTeaching,
        )
      }.sortedWith(
        compareByDescending<SuggestedSubstitute> { it.isTeachingStaff }
          .thenByDescending { it.subjectMatch }
          .thenBy { it.classesThatDay }
          .thenBy { it.displayName }
      )
      GapPeriodSuggestion(routine = gap, freeTeachers = free)
    }
  }

  /** Returns names of teachers who are already busy in the given day + period (for conflict warning). */
  fun isTeacherBusy(
    routines: List<ClassRoutineItem>,
    teacher: Teacher,
    dayOfWeek: String,
    periodNumber: Long,
  ): ClassRoutineItem? = routines.firstOrNull { r ->
    r.dayOfWeek.equals(dayOfWeek, ignoreCase = true) &&
      r.periodNumber == periodNumber &&
      (matchesTeacherName(r.teacherName, teacher) ||
        (r.substituted && matchesTeacherName(r.substituteTeacher, teacher)))
  }
}
