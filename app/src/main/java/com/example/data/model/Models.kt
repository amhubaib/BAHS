package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
  ADMIN,
  TEACHER,
  STUDENT_PARENT;

  companion object {
    fun fromString(raw: String?): UserRole =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ADMIN
  }
}

enum class DashboardViewMode {
  ADMIN,
  TEACHER,
  STUDENT_PARENT
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val role: String = "STUDENT_PARENT",
  val languageCode: String = "bn",
  val assignedClass: String = "",
  val assignedSection: String = "",
  val linkedStudentRoll: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Student(
  @DocumentId val id: String = "",
  val rollNumber: Long = 1L,
  val studentCode: String = "",
  val nameBn: String = "",
  val nameEn: String = "",
  val gender: String = "BOY",
  val classLevel: Long = 6L,
  val section: String = "A",
  val groupName: String = "GENERAL",
  val parentName: String = "",
  val motherName: String = "",
  val dateOfBirth: String = "",
  val parentPhone: String = "",
  val address: String = "",
  val admissionDate: String = "",
  val bloodGroup: String = "O+",
  val status: String = "ACTIVE",
  val meritScore: Double = 0.0,
  val admissionFeePaid: Boolean = false,
  val photoBase64: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdmissionApplication(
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
  val meritScore: Double = 0.0,
  val admissionFee: Long = 1500L,
  val feePaid: Boolean = false,
  val status: String = "PENDING",
  val assignedSection: String = "",
  val assignedRoll: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
  @DocumentId val id: String = "",
  val dateKey: String = "",
  val classLevel: Long = 6L,
  val section: String = "A",
  val entries: Map<String, String> = emptyMap(),
  val presentCount: Long = 0L,
  val absentCount: Long = 0L,
  val absentAlertSent: Boolean = false,
  val takenByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MarkEntry(
  @DocumentId val id: String = "",
  val examTerm: String = "ANNUAL",
  val academicYear: Long = 2026L,
  val studentId: String = "",
  val classLevel: Long = 6L,
  val section: String = "A",
  val groupName: String = "GENERAL",
  val subjectCode: String = "",
  val theory: Long = 0L,
  val mcq: Long = 0L,
  val practical: Long = 0L,
  val total: Long = 0L,
  val teacherRemark: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FeePayment(
  @DocumentId val id: String = "",
  val receiptNo: String = "",
  val studentId: String = "",
  val studentName: String = "",
  val studentRoll: Long = 1L,
  val classLevel: Long = 6L,
  val section: String = "A",
  val feeType: String = "TUITION",
  val monthLabel: String = "",
  val amount: Long = 0L,
  val method: String = "CASH",
  val transactionRef: String = "",
  val status: String = "PAID",
  val collectedByName: String = "",
  val paymentDate: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SchoolNotice(
  @DocumentId val id: String = "",
  val titleBn: String = "",
  val titleEn: String = "",
  val bodyBn: String = "",
  val bodyEn: String = "",
  val category: String = "GENERAL",
  val priority: String = "NORMAL",
  val authorName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Teacher(
  @DocumentId val id: String = "",
  val nameBn: String = "",
  val nameEn: String = "",
  val designation: String = "",
  val qualification: String = "",
  val staffType: String = "TEACHER", // TEACHER | STAFF
  val phone: String = "",
  val email: String = "",
  val assignedClass: Long = 0L,
  val assignedSection: String = "ALL",
  val subjects: String = "",
  val photoBase64: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
