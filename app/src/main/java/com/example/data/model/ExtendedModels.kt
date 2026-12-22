package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ClassRoutineItem(
  @DocumentId val id: String = "",
  val classLevel: Long = 6L,
  val section: String = "A",
  val dayOfWeek: String = "SUN", // SUN..THU (Bangladesh school week)
  val periodNumber: Long = 1L,
  val timeSlot: String = "09:00-09:45",
  val subjectName: String = "",
  val teacherName: String = "",
  val roomNumber: String = "",
  val substituted: Boolean = false,
  val substituteTeacher: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HomeworkItem(
  @DocumentId val id: String = "",
  val classLevel: Long = 6L,
  val section: String = "A",
  val subjectName: String = "",
  val title: String = "",
  val details: String = "",
  val dueDate: String = "",
  val assignedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
  @DocumentId val id: String = "",
  val applicantType: String = "STUDENT", // STUDENT | TEACHER
  val applicantId: String = "",
  val applicantName: String = "",
  val classLevel: Long = 6L,
  val section: String = "A",
  val fromDate: String = "",
  val toDate: String = "",
  val reason: String = "",
  val status: String = "PENDING", // PENDING | APPROVED | REJECTED
  val approvedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ConductLog(
  @DocumentId val id: String = "",
  val studentId: String = "",
  val studentName: String = "",
  val classLevel: Long = 6L,
  val section: String = "A",
  val logType: String = "MERIT", // MERIT | WARNING | ACHIEVEMENT | MEETING
  val title: String = "",
  val details: String = "",
  val dateKey: String = "",
  val recordedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
  @DocumentId val id: String = "",
  val entryType: String = "EXPENSE", // INCOME | EXPENSE
  val category: String = "SALARY", // SALARY | UTILITY | GRANT | MAINTENANCE | FEE | OTHER
  val title: String = "",
  val amount: Long = 0L,
  val dateKey: String = "",
  val reference: String = "",
  val recordedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LibraryBook(
  @DocumentId val id: String = "",
  val accessionNo: String = "",
  val bookTitle: String = "",
  val author: String = "",
  val studentId: String = "",
  val studentName: String = "",
  val issueDate: String = "",
  val dueDate: String = "",
  val returnedDate: String = "",
  val status: String = "ISSUED", // ISSUED | RETURNED
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CalendarEvent(
  @DocumentId val id: String = "",
  val titleBn: String = "",
  val titleEn: String = "",
  val dateKey: String = "",
  val eventType: String = "EXAM", // EXAM | HOLIDAY | MEETING | SPORTS | OTHER
  val details: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class IssuedCertificate(
  @DocumentId val id: String = "",
  val serialNo: String = "",
  val certType: String = "TESTIMONIAL", // TESTIMONIAL | TC | CHARACTER
  val studentId: String = "",
  val studentName: String = "",
  val classLevel: Long = 10L,
  val section: String = "A",
  val rollNumber: Long = 1L,
  val issuedDate: String = "",
  val remarks: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoleLinkEntry(
  @DocumentId val id: String = "",
  val memberEmail: String = "",
  val memberName: String = "",
  val memberRole: String = "TEACHER", // ADMIN | TEACHER | PARENT
  val assignedClass: Long = 0L,
  val assignedSection: String = "ALL",
  val linkedStudentCode: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
