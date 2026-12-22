package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CalendarEvent
import com.example.data.model.ClassRoutineItem
import com.example.data.model.ConductLog
import com.example.data.model.HomeworkItem
import com.example.data.model.IssuedCertificate
import com.example.data.model.LeaveRequest
import com.example.data.model.LedgerEntry
import com.example.data.model.LibraryBook
import com.example.data.model.RoleLinkEntry
import com.example.data.model.Student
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExtendedBahsRepository(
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
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun userDoc(uid: String) = db.collection("users").document(uid)

  private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  private fun <T> observeSub(uid: String, collection: String, clazz: Class<T>): Flow<List<T>> = flow {
    val path = "users/$uid/$collection"
    emitAll(
      userDoc(uid).collection(collection)
        .snapshots()
        .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val ex = firestoreError ?: (error as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  private suspend fun safeWrite(path: String, op: OperationType, block: suspend () -> Unit): Result<Unit> {
    return try {
      block()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, op, path)
      Result.failure(e)
    }
  }

  // --- Observation Streams ---
  fun observeRoutines(uid: String): Flow<List<ClassRoutineItem>> =
    observeSub(uid, "routines", ClassRoutineItem::class.java)

  fun observeHomework(uid: String): Flow<List<HomeworkItem>> =
    observeSub(uid, "homework", HomeworkItem::class.java)

  fun observeLeaves(uid: String): Flow<List<LeaveRequest>> =
    observeSub(uid, "leaves", LeaveRequest::class.java)

  fun observeConductLogs(uid: String): Flow<List<ConductLog>> =
    observeSub(uid, "conductLogs", ConductLog::class.java)

  fun observeLedger(uid: String): Flow<List<LedgerEntry>> =
    observeSub(uid, "ledger", LedgerEntry::class.java)

  fun observeLibrary(uid: String): Flow<List<LibraryBook>> =
    observeSub(uid, "library", LibraryBook::class.java)

  fun observeCalendar(uid: String): Flow<List<CalendarEvent>> =
    observeSub(uid, "calendar", CalendarEvent::class.java)

  fun observeCertificates(uid: String): Flow<List<IssuedCertificate>> =
    observeSub(uid, "certificates", IssuedCertificate::class.java)

  fun observeRoleLinks(uid: String): Flow<List<RoleLinkEntry>> =
    observeSub(uid, "roleLinks", RoleLinkEntry::class.java)

  // --- Class Routine ---
  suspend fun addRoutine(item: ClassRoutineItem): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("routines").document()
    return safeWrite(ref.path, OperationType.CREATE) {
      ref.set(
        mapOf(
          "classLevel" to item.classLevel.coerceIn(6L, 10L),
          "section" to item.section.take(1).ifBlank { "A" },
          "dayOfWeek" to item.dayOfWeek.ifBlank { "SUN" },
          "periodNumber" to item.periodNumber.coerceIn(1L, 10L),
          "timeSlot" to item.timeSlot.trim().take(30),
          "subjectName" to item.subjectName.trim().take(100),
          "teacherName" to item.teacherName.trim().take(100),
          "roomNumber" to item.roomNumber.trim().take(30),
          "substituted" to item.substituted,
          "substituteTeacher" to item.substituteTeacher.trim().take(100),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  suspend fun toggleRoutineSubstitution(item: ClassRoutineItem, substituted: Boolean, subTeacher: String): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("routines").document(item.id)
    return safeWrite(ref.path, OperationType.UPDATE) {
      ref.update(
        mapOf(
          "substituted" to substituted,
          "substituteTeacher" to subTeacher.trim().take(100),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  suspend fun deleteDoc(collection: String, docId: String): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection(collection).document(docId)
    return safeWrite(ref.path, OperationType.DELETE) {
      ref.delete().await()
    }
  }

  // --- Homework ---
  suspend fun addHomework(item: HomeworkItem): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("homework").document()
    return safeWrite(ref.path, OperationType.CREATE) {
      ref.set(
        mapOf(
          "classLevel" to item.classLevel.coerceIn(6L, 10L),
          "section" to item.section.ifBlank { "A" },
          "subjectName" to item.subjectName.trim().take(100),
          "title" to item.title.trim().take(160),
          "details" to item.details.trim().take(1000),
          "dueDate" to item.dueDate.ifBlank { todayKey() }.take(25),
          "assignedBy" to item.assignedBy.trim().ifBlank { "Teacher" }.take(100),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  // --- Leave Requests ---
  suspend fun addLeave(item: LeaveRequest): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("leaves").document()
    return safeWrite(ref.path, OperationType.CREATE) {
      ref.set(
        mapOf(
          "applicantType" to item.applicantType,
          "applicantId" to item.applicantId.take(128),
          "applicantName" to item.applicantName.trim().take(120),
          "classLevel" to item.classLevel.coerceIn(0L, 10L),
          "section" to item.section.ifBlank { "A" },
          "fromDate" to item.fromDate.ifBlank { todayKey() }.take(25),
          "toDate" to item.toDate.ifBlank { todayKey() }.take(25),
          "reason" to item.reason.trim().take(500),
          "status" to "PENDING",
          "approvedBy" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  /**
   * Approves/rejects a leave request; if a STUDENT leave is approved and covers today,
   * updates the existing attendance sheet (if already created) with EXCUSED.
   */
  suspend fun updateLeaveStatus(leave: LeaveRequest, newStatus: String, approverName: String): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("leaves").document(leave.id)
    return safeWrite(ref.path, OperationType.UPDATE) {
      ref.update(
        mapOf(
          "status" to newStatus,
          "approvedBy" to approverName.trim().ifBlank { "Admin" }.take(100),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      if (newStatus == "APPROVED" && leave.applicantType == "STUDENT" && leave.applicantId.isNotBlank()) {
        val today = todayKey()
        if (today >= leave.fromDate && today <= leave.toDate) {
          val attId = "${today}_${leave.classLevel}_${leave.section}"
          val attRef = userDoc(uid).collection("attendance").document(attId)
          val snap = attRef.get().await()
          if (snap.exists()) {
            @Suppress("UNCHECKED_CAST")
            val currentMap = (snap.get("entries") as? Map<String, String>).orEmpty().toMutableMap()
            currentMap[leave.applicantId] = "EXCUSED"
            val presentCount = currentMap.values.count { it == "PRESENT" }.toLong()
            val absentCount = currentMap.values.count { it == "ABSENT" }.toLong()
            attRef.update(
              mapOf(
                "entries" to currentMap,
                "presentCount" to presentCount,
                "absentCount" to absentCount,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            ).await()
          }
        }
      }
    }
  }

  // --- Conduct Logs ---
  suspend fun addConductLog(item: ConductLog): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("conductLogs").document()
    return safeWrite(ref.path, OperationType.CREATE) {
      ref.set(
        mapOf(
          "studentId" to item.studentId.take(128),
          "studentName" to item.studentName.trim().take(120),
          "classLevel" to item.classLevel.coerceIn(6L, 10L),
          "section" to item.section.ifBlank { "A" },
          "logType" to item.logType,
          "title" to item.title.trim().take(140),
          "details" to item.details.trim().take(800),
          "dateKey" to item.dateKey.ifBlank { todayKey() }.take(25),
          "recordedBy" to item.recordedBy.trim().ifBlank { "Teacher" }.take(100),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  // --- Cashbook Ledger ---
  suspend fun addLedgerEntry(item: LedgerEntry): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("ledger").document()
    return safeWrite(ref.path, OperationType.CREATE) {
      ref.set(
        mapOf(
          "entryType" to item.entryType,
          "category" to item.category,
          "title" to item.title.trim().take(160),
          "amount" to item.amount.coerceIn(0L, 10_000_000L),
          "dateKey" to item.dateKey.ifBlank { todayKey() }.take(25),
          "reference" to item.reference.trim().take(80),
          "recordedBy" to item.recordedBy.trim().ifBlank { "Office" }.take(100),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  // --- Library ---
  suspend fun issueLibraryBook(item: LibraryBook): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("library").document()
    return safeWrite(ref.path, OperationType.CREATE) {
      ref.set(
        mapOf(
          "accessionNo" to item.accessionNo.trim().take(40),
          "bookTitle" to item.bookTitle.trim().take(160),
          "author" to item.author.trim().take(120),
          "studentId" to item.studentId.take(128),
          "studentName" to item.studentName.trim().take(120),
          "issueDate" to item.issueDate.ifBlank { todayKey() }.take(25),
          "dueDate" to item.dueDate.ifBlank { todayKey() }.take(25),
          "returnedDate" to "",
          "status" to "ISSUED",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  suspend fun markBookReturned(bookId: String): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("library").document(bookId)
    return safeWrite(ref.path, OperationType.UPDATE) {
      ref.update(
        mapOf(
          "status" to "RETURNED",
          "returnedDate" to todayKey(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  // --- Calendar Events ---
  suspend fun addCalendarEvent(item: CalendarEvent): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("calendar").document()
    return safeWrite(ref.path, OperationType.CREATE) {
      ref.set(
        mapOf(
          "titleBn" to item.titleBn.trim().ifBlank { item.titleEn.trim() }.take(140),
          "titleEn" to item.titleEn.trim().ifBlank { item.titleBn.trim() }.take(140),
          "dateKey" to item.dateKey.ifBlank { todayKey() }.take(25),
          "eventType" to item.eventType,
          "details" to item.details.trim().take(600),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  // --- Certificates ---
  suspend fun issueCertificate(item: IssuedCertificate): Result<IssuedCertificate> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("certificates").document()
    val serial = item.serialNo.ifBlank {
      "BAHS-${item.certType.take(2)}-${(System.currentTimeMillis() % 100000).toString().padStart(5, '0')}"
    }
    val issuedDate = item.issuedDate.ifBlank { todayKey() }
    return try {
      ref.set(
        mapOf(
          "serialNo" to serial,
          "certType" to item.certType,
          "studentId" to item.studentId.take(128),
          "studentName" to item.studentName.trim().take(120),
          "classLevel" to item.classLevel.coerceIn(6L, 10L),
          "section" to item.section.ifBlank { "A" },
          "rollNumber" to item.rollNumber.coerceIn(1L, 999L),
          "issuedDate" to issuedDate,
          "remarks" to item.remarks.trim().take(300),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(item.copy(id = ref.id, serialNo = serial, issuedDate = issuedDate))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  // --- Role Links ---
  suspend fun addRoleLink(item: RoleLinkEntry): Result<Unit> {
    val uid = requireUserId()
    val ref = userDoc(uid).collection("roleLinks").document()
    return safeWrite(ref.path, OperationType.CREATE) {
      ref.set(
        mapOf(
          "memberEmail" to item.memberEmail.trim().lowercase(Locale.US).take(150),
          "memberName" to item.memberName.trim().take(120),
          "memberRole" to item.memberRole,
          "assignedClass" to item.assignedClass.coerceIn(0L, 10L),
          "assignedSection" to item.assignedSection.ifBlank { "ALL" },
          "linkedStudentCode" to item.linkedStudentCode.trim().take(50),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  /**
   * One-tap automated monthly tuition billing for all active students.
   * Writes deterministic document IDs so re-running never duplicates an invoice for the same month.
   */
  suspend fun generateMonthlyTuitionInvoices(
    students: List<Student>,
    monthLabel: String,
    amount: Long,
    collectorName: String,
  ): Result<Int> {
    val uid = requireUserId()
    val safeMonth = monthLabel.replace(Regex("[^a-zA-Z0-9]"), "_").take(24)
    val active = students.filter { it.status == "ACTIVE" }
    if (active.isEmpty()) return Result.success(0)
    val path = "users/$uid/payments"
    return try {
      var created = 0
      val today = todayKey()
      val collection = userDoc(uid).collection("payments")
      // Chunk into batches <= 450 docs (Firestore batch limit is 500)
      active.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { s ->
          val docId = "INV_${safeMonth}_${s.id}".take(120)
          val ref = collection.document(docId)
          val receiptNo = "INV-${safeMonth.take(8)}-${s.classLevel}${s.section}${s.rollNumber}".take(48)
          batch.set(
            ref,
            mapOf(
              "receiptNo" to receiptNo,
              "studentId" to s.id,
              "studentName" to s.nameEn.ifBlank { s.nameBn }.take(120),
              "studentRoll" to s.rollNumber.coerceIn(1L, 999L),
              "classLevel" to s.classLevel.coerceIn(6L, 10L),
              "section" to s.section.ifBlank { "A" },
              "feeType" to "TUITION",
              "monthLabel" to monthLabel.trim().take(50),
              "amount" to amount.coerceIn(0L, 500000L),
              "method" to "CASH",
              "transactionRef" to "AUTO-BILL",
              "status" to "DUE",
              "collectedByName" to collectorName.ifBlank { "Office" }.take(100),
              "paymentDate" to today,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          created++
        }
        batch.commit().await()
      }
      Result.success(created)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }
}
