package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.core.PasswordHasher
import com.example.core.SchoolConstants
import com.example.data.model.AttendanceRecord
import com.example.data.model.CalendarEvent
import com.example.data.model.ClassRoutineItem
import com.example.data.model.FeePayment
import com.example.data.model.MarkEntry
import com.example.data.model.PublicAdmission
import com.example.data.model.PublicAdmissionStatus
import com.example.data.model.PublicFeeSchedule
import com.example.data.model.PublicResultSummary
import com.example.data.model.PublicStudentSummary
import com.example.data.model.PublicTeacher
import com.example.data.model.SchoolNotice
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.TeacherAccount
import com.example.data.model.WebSyncCounts
import com.example.domain.SscGradingEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Real-time sync bridge connecting BAHS ERP with bahslc.edu.bd and the Read-Only Student Portal,
 * plus admin-managed hashed Teacher/Office Staff login accounts stored privately in admin workspace.
 */
class WebSyncRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google first.")

  fun isCurrentUserBootstrapAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    return user.email.equals("amhubaib@gmail.com", ignoreCase = true) && user.isEmailVerified
  }

  private fun sanitizeDocId(raw: String, fallbackPrefix: String): String {
    val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(110)
    return cleaned.ifBlank { "${fallbackPrefix}_${System.currentTimeMillis()}" }
  }

  private fun <T> observePublicList(collection: String, clazz: Class<T>): Flow<List<T>> = flow {
    emitAll(
      db.collection(collection)
        .snapshots()
        .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val ex = firestoreError ?: (error as? Exception)
          if (ex != null) handleFirestoreError(ex, OperationType.LIST, collection)
          emit(emptyList())
        }
    )
  }

  private fun observeCount(collection: String): Flow<Int> = flow {
    emitAll(
      db.collection(collection)
        .snapshots()
        .map { it.size() }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          emit(0)
        }
    )
  }

  // --- Public Read-Only Portal Streams (no login required) ---
  fun observePublicNotices(): Flow<List<SchoolNotice>> =
    observePublicList("publicNotices", SchoolNotice::class.java)

  fun observePublicCalendar(): Flow<List<CalendarEvent>> =
    observePublicList("publicCalendar", CalendarEvent::class.java)

  fun observePublicRoutines(): Flow<List<ClassRoutineItem>> =
    observePublicList("publicRoutines", ClassRoutineItem::class.java)

  fun observePublicResults(): Flow<List<PublicResultSummary>> =
    observePublicList("publicResults", PublicResultSummary::class.java)

  fun observePublicTeachers(): Flow<List<PublicTeacher>> =
    observePublicList("publicTeachers", PublicTeacher::class.java)

  fun observePublicFees(): Flow<List<PublicFeeSchedule>> =
    observePublicList("publicFees", PublicFeeSchedule::class.java)

  suspend fun lookupAdmissionStatus(rawCode: String): Result<PublicAdmissionStatus?> = try {
    val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
    if (code.length < 4) return Result.success(null)
    val snap = db.collection("publicAdmissionStatus").document(code).get().await()
    val obj = if (snap.exists()) {
      snap.toObject(PublicAdmissionStatus::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } else null
    Result.success(obj)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.GET, "publicAdmissionStatus/$rawCode")
    Result.failure(e)
  }

  fun observePublicCounts(): Flow<WebSyncCounts> = combine(
    observeCount("publicNotices"),
    observeCount("publicCalendar"),
    observeCount("publicRoutines"),
    observeCount("publicResults"),
    combine(
      observeCount("publicTeachers"),
      observeCount("publicFees"),
    ) { teachers, fees -> teachers to fees },
  ) { notices, calendar, routines, results, (teachers, fees) ->
    WebSyncCounts(
      noticesCount = notices,
      calendarCount = calendar,
      routinesCount = routines,
      resultsCount = results,
      teachersCount = teachers,
      feesCount = fees,
    )
  }

  fun observePublicAdmissions(): Flow<List<PublicAdmission>> = flow {
    val path = "publicAdmissions"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(PublicAdmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val ex = firestoreError ?: (error as? Exception)
          if (ex != null) handleFirestoreError(ex, OperationType.LIST, path)
          throw error
        }
    )
  }

  // --- Admin Publish Methods ---
  suspend fun publishNoticesToWeb(notices: List<SchoolNotice>): Result<Int> = try {
    requireUserId()
    val col = db.collection("publicNotices")
    var count = 0
    notices.chunked(400).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { n ->
        val id = sanitizeDocId(n.id, "notice")
        batch.set(
          col.document(id),
          mapOf(
            "titleBn" to n.titleBn.ifBlank { n.titleEn }.trim().take(140),
            "titleEn" to n.titleEn.ifBlank { n.titleBn }.trim().take(140),
            "bodyBn" to n.bodyBn.ifBlank { n.bodyEn }.trim().take(2000),
            "bodyEn" to n.bodyEn.ifBlank { n.bodyBn }.trim().take(2000),
            "category" to n.category.takeIf { it in listOf("GENERAL", "EXAM", "HOLIDAY", "FEE") }.orEmpty().ifBlank { "GENERAL" },
            "priority" to if (n.priority == "HIGH") "HIGH" else "NORMAL",
            "authorName" to n.authorName.ifBlank { "Headmaster" }.trim().take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        count++
      }
      batch.commit().await()
    }
    Result.success(count)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.WRITE, "publicNotices")
    Result.failure(e)
  }

  suspend fun publishCalendarToWeb(events: List<CalendarEvent>): Result<Int> = try {
    requireUserId()
    val col = db.collection("publicCalendar")
    var count = 0
    events.chunked(400).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { ev ->
        val id = sanitizeDocId(ev.id, "event")
        batch.set(
          col.document(id),
          mapOf(
            "titleBn" to ev.titleBn.ifBlank { ev.titleEn }.trim().take(140),
            "titleEn" to ev.titleEn.ifBlank { ev.titleBn }.trim().take(140),
            "dateKey" to ev.dateKey.ifBlank { BahsRepository.todayIso() }.take(25),
            "eventType" to ev.eventType.takeIf { it in listOf("EXAM", "HOLIDAY", "MEETING", "SPORTS", "OTHER") }.orEmpty().ifBlank { "OTHER" },
            "details" to ev.details.trim().take(600),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        count++
      }
      batch.commit().await()
    }
    Result.success(count)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.WRITE, "publicCalendar")
    Result.failure(e)
  }

  suspend fun publishRoutinesToWeb(routines: List<ClassRoutineItem>): Result<Int> = try {
    requireUserId()
    val col = db.collection("publicRoutines")
    var count = 0
    routines.chunked(400).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { r ->
        val id = sanitizeDocId(r.id, "routine")
        batch.set(
          col.document(id),
          mapOf(
            "classLevel" to r.classLevel.coerceIn(6L, 10L),
            "section" to if (r.section == "B") "B" else "A",
            "dayOfWeek" to r.dayOfWeek.takeIf { it in listOf("SUN", "MON", "TUE", "WED", "THU") }.orEmpty().ifBlank { "SUN" },
            "periodNumber" to r.periodNumber.coerceIn(1L, 10L),
            "timeSlot" to r.timeSlot.ifBlank { "09:00-09:45" }.trim().take(30),
            "subjectName" to r.subjectName.ifBlank { "Subject" }.trim().take(100),
            "teacherName" to r.teacherName.trim().take(100),
            "roomNumber" to r.roomNumber.trim().take(30),
            "substituted" to r.substituted,
            "substituteTeacher" to r.substituteTeacher.trim().take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        count++
      }
      batch.commit().await()
    }
    Result.success(count)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.WRITE, "publicRoutines")
    Result.failure(e)
  }

  suspend fun publishTeachersToWeb(teachers: List<Teacher>): Result<Int> = try {
    requireUserId()
    val col = db.collection("publicTeachers")
    var count = 0
    teachers.chunked(400).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { t ->
        val id = sanitizeDocId(t.id, "teacher")
        val cleanStaffType = if (t.staffType.equals("STAFF", ignoreCase = true)) "STAFF" else "TEACHER"
        val cleanPhoto = t.photoBase64.trim().take(36_000)
        batch.set(
          col.document(id),
          mapOf(
            "nameBn" to t.nameBn.ifBlank { t.nameEn }.trim().take(120),
            "nameEn" to t.nameEn.ifBlank { t.nameBn }.trim().take(120),
            "designation" to t.designation.ifBlank { if (cleanStaffType == "STAFF") "Office Staff" else "Assistant Teacher" }.trim().take(100),
            "qualification" to t.qualification.trim().take(160),
            "staffType" to cleanStaffType,
            "phone" to t.phone.trim().take(30),
            "assignedClass" to t.assignedClass.coerceIn(0L, 10L),
            "assignedSection" to t.assignedSection.takeIf { it in listOf("A", "B", "ALL") }.orEmpty().ifBlank { "ALL" },
            "subjects" to t.subjects.trim().take(200),
            "photoBase64" to cleanPhoto,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        count++
      }
      batch.commit().await()
    }
    Result.success(count)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.WRITE, "publicTeachers")
    Result.failure(e)
  }

  suspend fun publishFeesToWeb(schedules: List<PublicFeeSchedule>): Result<Int> = try {
    requireUserId()
    val col = db.collection("publicFees")
    val batch = db.batch()
    schedules.forEach { f ->
      val docId = "class_${f.classLevel.coerceIn(6L, 10L)}"
      batch.set(
        col.document(docId),
        mapOf(
          "classLevel" to f.classLevel.coerceIn(6L, 10L),
          "tuitionFee" to f.tuitionFee.coerceIn(0L, 100000L),
          "admissionFee" to f.admissionFee.coerceIn(0L, 100000L),
          "examFee" to f.examFee.coerceIn(0L, 100000L),
          "sessionFee" to f.sessionFee.coerceIn(0L, 100000L),
          "sportsFee" to f.sportsFee.coerceIn(0L, 100000L),
          "note" to f.note.trim().take(300),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
    }
    batch.commit().await()
    Result.success(schedules.size)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.WRITE, "publicFees")
    Result.failure(e)
  }

  suspend fun publishResultsToWeb(
    students: List<Student>,
    marks: List<MarkEntry>,
    examTerm: String,
    academicYear: Long,
  ): Result<Int> = try {
    requireUserId()
    val results = SscGradingEngine.computeMeritList(students, marks, examTerm, academicYear)
    val col = db.collection("publicResults")
    var count = 0
    results.chunked(400).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { r ->
        val rawId = "${academicYear}_${examTerm}_${r.student.studentCode}"
        val id = sanitizeDocId(rawId, "res")
        batch.set(
          col.document(id),
          mapOf(
            "studentCode" to r.student.studentCode.ifBlank { "BAHS-${r.student.classLevel}${r.student.section}-${r.student.rollNumber}" }.take(40),
            "studentName" to r.student.nameEn.ifBlank { r.student.nameBn }.trim().take(120),
            "rollNumber" to r.student.rollNumber.coerceIn(1L, 999L),
            "classLevel" to r.student.classLevel.coerceIn(6L, 10L),
            "section" to if (r.student.section == "B") "B" else "A",
            "examTerm" to examTerm.trim().take(40),
            "academicYear" to academicYear.coerceIn(2020L, 2050L),
            "totalObtained" to r.totalObtained.toLong().coerceIn(0L, 2500L),
            "totalPossible" to r.totalPossible.toLong().coerceIn(0L, 2500L),
            "gpa" to r.gpa.coerceIn(0.0, 5.0),
            "overallGrade" to r.overallGrade.ifBlank { "N/A" }.take(10),
            "passedAll" to r.passedAll,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        count++
      }
      batch.commit().await()
    }
    Result.success(count)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.WRITE, "publicResults")
    Result.failure(e)
  }

  suspend fun lookupStudentSummary(
    academicYear: Long,
    classLevel: Int,
    section: String,
    rollNumber: Long,
  ): Result<PublicStudentSummary?> = try {
    val safeSec = if (section.equals("B", ignoreCase = true)) "B" else "A"
    val docId = studentSummaryDocId(academicYear, classLevel, safeSec, rollNumber)
    val snap = db.collection("publicStudentSummaries").document(docId).get().await()
    val obj = if (snap.exists()) {
      snap.toObject(PublicStudentSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } else null
    Result.success(obj)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.GET, "publicStudentSummaries/$academicYear/$classLevel/$section/$rollNumber")
    Result.failure(e)
  }

  suspend fun publishStudentSummariesToWeb(
    students: List<Student>,
    marks: List<MarkEntry>,
    attendance: List<AttendanceRecord>,
    payments: List<FeePayment>,
    examTerm: String,
    academicYear: Long,
  ): Result<Int> = try {
    requireUserId()
    val col = db.collection("publicStudentSummaries")
    var count = 0
    students.chunked(400).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { stu ->
        val s = buildStudentSummary(stu, marks, attendance, payments, examTerm, academicYear)
        val docId = studentSummaryDocId(s.academicYear, s.classLevel.toInt(), s.section, s.rollNumber)
        batch.set(
          col.document(docId),
          mapOf(
            "studentCode" to s.studentCode,
            "studentName" to s.studentName,
            "rollNumber" to s.rollNumber,
            "classLevel" to s.classLevel,
            "section" to s.section,
            "groupName" to s.groupName,
            "academicYear" to s.academicYear,
            "examTerm" to s.examTerm,
            "totalObtained" to s.totalObtained,
            "totalPossible" to s.totalPossible,
            "gpa" to s.gpa,
            "overallGrade" to s.overallGrade,
            "passedAll" to s.passedAll,
            "subjectsText" to s.subjectsText,
            "attendancePresent" to s.attendancePresent,
            "attendanceTotal" to s.attendanceTotal,
            "attendancePercent" to s.attendancePercent,
            "tuitionPaid" to s.tuitionPaid,
            "tuitionDue" to s.tuitionDue,
            "examFeePaid" to s.examFeePaid,
            "otherFeesPaid" to s.otherFeesPaid,
            "totalPaid" to s.totalPaid,
            "totalDue" to s.totalDue,
            "paymentHistoryText" to s.paymentHistoryText,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        count++
      }
      batch.commit().await()
    }
    Result.success(count)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.WRITE, "publicStudentSummaries")
    Result.failure(e)
  }

  private suspend fun upsertAdmissionStatus(
    trackingCode: String,
    applicantName: String,
    targetClass: Long,
    groupName: String,
    status: String,
    remarks: String,
  ) {
    val cleanCode = trackingCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
    if (cleanCode.length < 4) return
    val ref = db.collection("publicAdmissionStatus").document(cleanCode)
    val snap = ref.get().await()
    if (snap.exists()) {
      ref.update(
        mapOf(
          "applicantName" to applicantName.trim().take(120),
          "targetClass" to targetClass.coerceIn(6L, 10L),
          "groupName" to groupName.takeIf { it in listOf("GENERAL", "SCIENCE", "ARTS", "COMMERCE") }.orEmpty().ifBlank { "GENERAL" },
          "status" to status,
          "remarks" to remarks.trim().take(300),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    } else {
      ref.set(
        mapOf(
          "trackingCode" to cleanCode,
          "applicantName" to applicantName.trim().take(120),
          "targetClass" to targetClass.coerceIn(6L, 10L),
          "groupName" to groupName.takeIf { it in listOf("GENERAL", "SCIENCE", "ARTS", "COMMERCE") }.orEmpty().ifBlank { "GENERAL" },
          "status" to status,
          "remarks" to remarks.trim().take(300),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  suspend fun updatePublicAdmissionStatus(app: PublicAdmission, newStatus: String): Result<Unit> = try {
    requireUserId()
    val safeStatus = when (newStatus.uppercase()) {
      "APPROVED" -> "APPROVED"
      "REJECTED" -> "REJECTED"
      else -> "PENDING"
    }
    db.collection("publicAdmissions").document(app.id).update(
      mapOf(
        "status" to safeStatus,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    if (app.trackingCode.isNotBlank()) {
      upsertAdmissionStatus(
        trackingCode = app.trackingCode,
        applicantName = app.applicantNameEn.ifBlank { app.applicantNameBn },
        targetClass = app.targetClass,
        groupName = app.groupName,
        status = safeStatus,
        remarks = if (safeStatus == "APPROVED") "Approved — contact school office." else "Application could not be approved.",
      )
    }
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.UPDATE, "publicAdmissions/${app.id}")
    Result.failure(e)
  }

  suspend fun importPublicAdmissionToWorkspace(app: PublicAdmission): Result<Unit> = try {
    val uid = requireUserId()
    val docId = sanitizeDocId("web_${app.id}", "web_adm")
    val admRef = db.collection("users").document(uid).collection("admissions").document(docId)
    admRef.set(
      mapOf(
        "applicantNameBn" to app.applicantNameBn.ifBlank { app.applicantNameEn }.trim().take(120),
        "applicantNameEn" to app.applicantNameEn.ifBlank { app.applicantNameBn }.trim().take(120),
        "gender" to if (app.gender.equals("GIRL", true)) "GIRL" else "BOY",
        "targetClass" to app.targetClass.coerceIn(6L, 10L),
        "groupName" to app.groupName.takeIf { it in listOf("GENERAL", "SCIENCE", "ARTS", "COMMERCE") }.orEmpty().ifBlank { "GENERAL" },
        "parentName" to app.parentName.ifBlank { "Guardian" }.trim().take(120),
        "parentPhone" to app.parentPhone.ifBlank { "01700000000" }.trim().take(30),
        "address" to app.address.trim().take(250),
        "bloodGroup" to app.bloodGroup.ifBlank { "O+" }.take(10),
        "previousSchool" to app.previousSchool.ifBlank { SchoolConstants.WEBSITE_HOST }.trim().take(150),
        "meritScore" to 0.0,
        "admissionFee" to 1500L,
        "feePaid" to false,
        "status" to "PENDING",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    db.collection("publicAdmissions").document(app.id).update(
      mapOf(
        "status" to "APPROVED",
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    if (app.trackingCode.isNotBlank()) {
      upsertAdmissionStatus(
        trackingCode = app.trackingCode,
        applicantName = app.applicantNameEn.ifBlank { app.applicantNameBn },
        targetClass = app.targetClass,
        groupName = app.groupName,
        status = "APPROVED",
        remarks = "Imported to school office — please visit with birth certificate.",
      )
    }
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.WRITE, "publicAdmissions/${app.id}")
    Result.failure(e)
  }

  suspend fun deletePublicAdmission(admissionId: String): Result<Unit> = try {
    requireUserId()
    db.collection("publicAdmissions").document(admissionId).delete().await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.DELETE, "publicAdmissions/$admissionId")
    Result.failure(e)
  }

  // --- Admin-Managed Hashed Teacher/Staff Accounts (Private Workspace) ---
  fun observeTeacherAccounts(uid: String): Flow<List<TeacherAccount>> = flow {
    val path = "users/$uid/teacherAccounts"
    emitAll(
      db.collection("users").document(uid).collection("teacherAccounts")
        .snapshots()
        .map { snap -> snap.toObjects(TeacherAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val ex = firestoreError ?: (error as? Exception)
          if (ex != null) handleFirestoreError(ex, OperationType.LIST, path)
          emit(emptyList())
        }
    )
  }

  suspend fun createTeacherAccount(
    usernameRaw: String,
    passwordPlain: String,
    displayName: String,
    designation: String,
    role: String,
    assignedClass: Long,
    assignedSection: String,
    linkedEmail: String,
  ): Result<String> = try {
    val uid = requireUserId()
    val username = PasswordHasher.normalizeUsername(usernameRaw)
    require(username.length in 3..40) { "Username must be 3–40 letters/numbers (._- allowed)" }
    require(passwordPlain.length >= 6) { "Password must be at least 6 characters" }
    val hashed = PasswordHasher.hashNew(passwordPlain)
    val ref = db.collection("users").document(uid).collection("teacherAccounts").document(username)
    ref.set(
      mapOf(
        "username" to username,
        "displayName" to displayName.trim().ifBlank { username }.take(120),
        "designation" to designation.trim().take(100),
        "role" to if (role == "OFFICE_STAFF") "OFFICE_STAFF" else "TEACHER",
        "assignedClass" to assignedClass.coerceIn(0L, 10L),
        "assignedSection" to assignedSection.takeIf { it in listOf("A", "B", "ALL") }.orEmpty().ifBlank { "ALL" },
        "linkedEmail" to linkedEmail.trim().lowercase().take(150),
        "passwordSalt" to hashed.saltBase64,
        "passwordHash" to hashed.hashBase64,
        "active" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    Result.success(username)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.CREATE, "teacherAccounts/$usernameRaw")
    Result.failure(e)
  }

  suspend fun resetTeacherPassword(usernameRaw: String, newPassword: String): Result<Unit> = try {
    val uid = requireUserId()
    val username = PasswordHasher.normalizeUsername(usernameRaw)
    require(newPassword.length >= 6) { "Password must be at least 6 characters" }
    val hashed = PasswordHasher.hashNew(newPassword)
    db.collection("users").document(uid).collection("teacherAccounts").document(username).update(
      mapOf(
        "passwordSalt" to hashed.saltBase64,
        "passwordHash" to hashed.hashBase64,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.UPDATE, "teacherAccounts/$usernameRaw")
    Result.failure(e)
  }

  suspend fun toggleTeacherAccountActive(usernameRaw: String, active: Boolean): Result<Unit> = try {
    val uid = requireUserId()
    val username = PasswordHasher.normalizeUsername(usernameRaw)
    db.collection("users").document(uid).collection("teacherAccounts").document(username).update(
      mapOf(
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.UPDATE, "teacherAccounts/$usernameRaw")
    Result.failure(e)
  }

  suspend fun deleteTeacherAccount(usernameRaw: String): Result<Unit> = try {
    val uid = requireUserId()
    val username = PasswordHasher.normalizeUsername(usernameRaw)
    db.collection("users").document(uid).collection("teacherAccounts").document(username).delete().await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, OperationType.DELETE, "teacherAccounts/$usernameRaw")
    Result.failure(e)
  }

  suspend fun verifyTeacherLogin(usernameRaw: String, passwordPlain: String): Result<TeacherAccount> = try {
    val uid = requireUserId()
    val username = PasswordHasher.normalizeUsername(usernameRaw)
    require(username.length >= 3 && passwordPlain.isNotBlank()) { "Enter valid username and password" }
    val snap = db.collection("users").document(uid).collection("teacherAccounts").document(username).get().await()
    val account = snap.toObject(TeacherAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      ?: throw IllegalArgumentException("Invalid username or password")
    require(account.active) { "This teacher account is deactivated" }
    val ok = PasswordHasher.verify(passwordPlain, account.passwordSalt, account.passwordHash)
    require(ok) { "Invalid username or password" }
    Result.success(account)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Result.failure(e)
  }

  companion object {
    fun defaultFeeSchedules(): List<PublicFeeSchedule> = listOf(
      PublicFeeSchedule(classLevel = 6, tuitionFee = 350, admissionFee = 1500, examFee = 450, sessionFee = 800, sportsFee = 200, note = "Monthly tuition due by 10th of each month"),
      PublicFeeSchedule(classLevel = 7, tuitionFee = 380, admissionFee = 1500, examFee = 450, sessionFee = 800, sportsFee = 200, note = "Monthly tuition due by 10th of each month"),
      PublicFeeSchedule(classLevel = 8, tuitionFee = 400, admissionFee = 1600, examFee = 500, sessionFee = 900, sportsFee = 250, note = "Monthly tuition due by 10th of each month"),
      PublicFeeSchedule(classLevel = 9, tuitionFee = 500, admissionFee = 2000, examFee = 600, sessionFee = 1000, sportsFee = 300, note = "Science lab fee included in practical exams"),
      PublicFeeSchedule(classLevel = 10, tuitionFee = 550, admissionFee = 2000, examFee = 650, sessionFee = 1000, sportsFee = 300, note = "SSC registration/form fill-up billed separately"),
    )

    fun studentSummaryDocId(academicYear: Long, classLevel: Int, section: String, rollNumber: Long): String =
      "${academicYear.coerceIn(2020L, 2050L)}_C${classLevel.coerceIn(6, 10)}_${if (section.equals("B", true)) "B" else "A"}_R${rollNumber.coerceIn(1L, 999L)}"

    /** Computes a complete non-PII summary object from live student, marks, attendance, and payment records. */
    fun buildStudentSummary(
      student: Student,
      marks: List<MarkEntry>,
      attendance: List<AttendanceRecord>,
      payments: List<FeePayment>,
      examTerm: String,
      academicYear: Long,
    ): PublicStudentSummary {
      val studentMarks = marks.filter {
        it.studentId == student.id &&
          it.examTerm.equals(examTerm, ignoreCase = true) &&
          it.academicYear == academicYear
      }
      val computed = SscGradingEngine.evaluateStudent(student, studentMarks)
      val subjectsText = computed.subjects
        .joinToString(" | ") { sr -> "${sr.code}: ${sr.obtained}/${sr.maxTotal} (${sr.grade.letter})" }
        .take(1450)

      val stuAttendance = attendance.filter {
        it.classLevel == student.classLevel &&
          it.section.equals(student.section, ignoreCase = true) &&
          it.entries.containsKey(student.id)
      }
      val totalDays = stuAttendance.size.toLong().coerceIn(0L, 400L)
      val presentDays = stuAttendance.count { it.entries[student.id] == "PRESENT" }.toLong().coerceIn(0L, 400L)
      val attPercent = if (totalDays > 0L) (presentDays * 100.0) / totalDays else 0.0

      val stuPayments = payments.filter {
        it.studentId == student.id ||
          (it.classLevel == student.classLevel &&
            it.section.equals(student.section, ignoreCase = true) &&
            it.studentRoll == student.rollNumber)
      }
      val paidRows = stuPayments.filter { it.status == "PAID" }
      val dueRows = stuPayments.filter { it.status != "PAID" }
      val tuitionPaid = paidRows.filter { it.feeType == "TUITION" }.sumOf { it.amount }.coerceIn(0L, 1_000_000L)
      val examPaid = paidRows.filter { it.feeType == "EXAM" }.sumOf { it.amount }.coerceIn(0L, 1_000_000L)
      val otherPaid = paidRows.filter { it.feeType != "TUITION" && it.feeType != "EXAM" }.sumOf { it.amount }.coerceIn(0L, 1_000_000L)
      val tuitionDue = dueRows.filter { it.feeType == "TUITION" }.sumOf { it.amount }.coerceIn(0L, 1_000_000L)
      val totalPaid = (tuitionPaid + examPaid + otherPaid).coerceIn(0L, 2_000_000L)
      val totalDue = dueRows.sumOf { it.amount }.coerceIn(0L, 2_000_000L)
      val paymentHistoryText = stuPayments
        .sortedByDescending { it.paymentDate }
        .take(12)
        .joinToString(" | ") { p ->
          "${p.feeType} ${p.monthLabel.ifBlank { p.paymentDate }}: BDT ${p.amount} (${p.status})"
        }
        .take(1450)

      val safeSec = if (student.section.equals("B", true)) "B" else "A"
      val safeGrp = BahsRepository.normalizeGroup(student.classLevel.toInt(), student.groupName)
      return PublicStudentSummary(
        id = studentSummaryDocId(academicYear, student.classLevel.toInt(), safeSec, student.rollNumber),
        studentCode = student.studentCode.ifBlank { "BAHS-$academicYear-${student.classLevel}$safeSec-${student.rollNumber}" }.take(40),
        studentName = student.nameEn.ifBlank { student.nameBn }.trim().take(120),
        rollNumber = student.rollNumber.coerceIn(1L, 999L),
        classLevel = student.classLevel.coerceIn(6L, 10L),
        section = safeSec,
        groupName = safeGrp,
        academicYear = academicYear.coerceIn(2020L, 2050L),
        examTerm = examTerm.trim().ifBlank { "ANNUAL" }.take(40),
        totalObtained = computed.totalObtained.toLong().coerceIn(0L, 2500L),
        totalPossible = computed.totalPossible.toLong().coerceIn(0L, 2500L),
        gpa = computed.gpa.coerceIn(0.0, 5.0),
        overallGrade = computed.overallGrade.ifBlank { "N/A" }.take(10),
        passedAll = computed.passedAll,
        subjectsText = subjectsText,
        attendancePresent = presentDays,
        attendanceTotal = totalDays,
        attendancePercent = attPercent.coerceIn(0.0, 100.0),
        tuitionPaid = tuitionPaid,
        tuitionDue = tuitionDue,
        examFeePaid = examPaid,
        otherFeesPaid = otherPaid,
        totalPaid = totalPaid,
        totalDue = totalDue,
        paymentHistoryText = paymentHistoryText,
      )
    }
  }
}
