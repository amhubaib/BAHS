package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PublicAdmission(
  @DocumentId val id: String = "",
  val applicantNameBn: String = "",
  val applicantNameEn: String = "",
  val gender: String = "BOY",
  val targetClass: Long = 6L,
  val groupName: String = "GENERAL",
  val parentName: String = "",
  val motherName: String = "",
  val dateOfBirth: String = "",
  val parentPhone: String = "",
  val address: String = "",
  val bloodGroup: String = "O+",
  val previousSchool: String = "",
  val status: String = "PENDING",
  val sourceSite: String = "bahslc.edu.bd",
  val trackingCode: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicResultSummary(
  @DocumentId val id: String = "",
  val studentCode: String = "",
  val studentName: String = "",
  val rollNumber: Long = 1L,
  val classLevel: Long = 6L,
  val section: String = "A",
  val examTerm: String = "ANNUAL",
  val academicYear: Long = 2026L,
  val totalObtained: Long = 0L,
  val totalPossible: Long = 0L,
  val gpa: Double = 0.0,
  val overallGrade: String = "F",
  val passedAll: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicTeacher(
  @DocumentId val id: String = "",
  val nameBn: String = "",
  val nameEn: String = "",
  val designation: String = "",
  val qualification: String = "",
  val staffType: String = "TEACHER",
  val phone: String = "",
  val assignedClass: Long = 0L,
  val assignedSection: String = "ALL",
  val subjects: String = "",
  val photoBase64: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicFeeSchedule(
  @DocumentId val id: String = "",
  val classLevel: Long = 6L,
  val tuitionFee: Long = 400L,
  val admissionFee: Long = 1500L,
  val examFee: Long = 500L,
  val sessionFee: Long = 800L,
  val sportsFee: Long = 250L,
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicAdmissionStatus(
  @DocumentId val id: String = "",
  val trackingCode: String = "",
  val applicantName: String = "",
  val targetClass: Long = 6L,
  val groupName: String = "GENERAL",
  val status: String = "PENDING",
  val remarks: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TeacherAccount(
  @DocumentId val id: String = "",
  val username: String = "",
  val displayName: String = "",
  val designation: String = "Assistant Teacher",
  val role: String = "TEACHER", // TEACHER | OFFICE_STAFF
  val assignedClass: Long = 0L,
  val assignedSection: String = "ALL",
  val linkedEmail: String = "",
  val passwordSalt: String = "",
  val passwordHash: String = "",
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ActiveStaffSession(
  val username: String,
  val displayName: String,
  val role: String, // TEACHER | OFFICE_STAFF
  val assignedClass: Long = 0L,
  val assignedSection: String = "ALL",
) {
  val isTeacher: Boolean get() = role == "TEACHER"
  val isOfficeStaff: Boolean get() = role == "OFFICE_STAFF"
  val isSectionLocked: Boolean
    get() = isTeacher && assignedClass in 6L..10L && assignedSection.uppercase() in listOf("A", "B")

  fun matchesSection(classLevel: Long, section: String): Boolean {
    if (!isSectionLocked) return true
    return classLevel == assignedClass && section.equals(assignedSection, ignoreCase = true)
  }

  fun matchesClassAndSection(classLevel: Int, section: String): Boolean =
    matchesSection(classLevel.toLong(), section)
}

@Keep
@IgnoreExtraProperties
data class PublicStudentSummary(
  @DocumentId val id: String = "",
  val studentCode: String = "",
  val studentName: String = "",
  val rollNumber: Long = 1L,
  val classLevel: Long = 6L,
  val section: String = "A",
  val groupName: String = "GENERAL",
  val academicYear: Long = 2026L,
  val examTerm: String = "ANNUAL",
  val totalObtained: Long = 0L,
  val totalPossible: Long = 0L,
  val gpa: Double = 0.0,
  val overallGrade: String = "N/A",
  val passedAll: Boolean = false,
  val subjectsText: String = "",
  val attendancePresent: Long = 0L,
  val attendanceTotal: Long = 0L,
  val attendancePercent: Double = 0.0,
  val tuitionPaid: Long = 0L,
  val tuitionDue: Long = 0L,
  val examFeePaid: Long = 0L,
  val otherFeesPaid: Long = 0L,
  val totalPaid: Long = 0L,
  val totalDue: Long = 0L,
  val paymentHistoryText: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class WebSyncCounts(
  val noticesCount: Int = 0,
  val calendarCount: Int = 0,
  val routinesCount: Int = 0,
  val resultsCount: Int = 0,
  val teachersCount: Int = 0,
  val feesCount: Int = 0,
  val summariesCount: Int = 0,
)
