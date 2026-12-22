package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AdmissionApplication
import com.example.data.model.AttendanceRecord
import com.example.data.model.FeePayment
import com.example.data.model.MarkEntry
import com.example.data.model.SchoolNotice
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.UserProfile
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

class BahsRepository(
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

  private fun <T> observeSubcollection(
    uid: String,
    collection: String,
    clazz: Class<T>,
  ): Flow<List<T>> = flow {
    val path = "users/$uid/$collection"
    emitAll(
      userDoc(uid).collection(collection)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
    val path = "users/$uid"
    emitAll(
      userDoc(uid)
        .snapshots()
        .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeStudents(uid: String): Flow<List<Student>> =
    observeSubcollection(uid, "students", Student::class.java)

  fun observeAdmissions(uid: String): Flow<List<AdmissionApplication>> =
    observeSubcollection(uid, "admissions", AdmissionApplication::class.java)

  fun observeAttendance(uid: String): Flow<List<AttendanceRecord>> =
    observeSubcollection(uid, "attendance", AttendanceRecord::class.java)

  fun observeMarks(uid: String): Flow<List<MarkEntry>> =
    observeSubcollection(uid, "marks", MarkEntry::class.java)

  fun observePayments(uid: String): Flow<List<FeePayment>> =
    observeSubcollection(uid, "payments", FeePayment::class.java)

  fun observeNotices(uid: String): Flow<List<SchoolNotice>> =
    observeSubcollection(uid, "notices", SchoolNotice::class.java)

  fun observeTeachers(uid: String): Flow<List<Teacher>> =
    observeSubcollection(uid, "teachers", Teacher::class.java)

  suspend fun ensureUserProfile(languageCode: String): Result<Unit> {
    var path = "users/unknown"
    return try {
      val user = auth.currentUser ?: throw IllegalStateException("Not authenticated")
      val uid = user.uid
      path = "users/$uid"
      val ref = userDoc(uid)
      val existing = ref.get().await()
      if (!existing.exists()) {
        val email = (user.email ?: "user@bahs.edu.bd").take(150)
        val isBootstrapAdmin = email.equals("amhubaib@gmail.com", ignoreCase = true) && user.isEmailVerified
        val payload = mapOf(
          "userId" to uid,
          "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "BAHS Member").take(100),
          "email" to email,
          "role" to if (isBootstrapAdmin) "ADMIN" else "STUDENT_PARENT",
          "languageCode" to if (languageCode == "en") "en" else "bn",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateProfileLanguage(languageCode: String): Result<Unit> {
    var path = "users/unknown"
    return try {
      val uid = requireUserId()
      path = "users/$uid"
      val safeCode = if (languageCode == "en") "en" else "bn"
      val ref = userDoc(uid)
      val snap = ref.get().await()
      if (!snap.exists()) {
        return ensureUserProfile(safeCode)
      }
      if (snap.getString("languageCode") == safeCode) {
        return Result.success(Unit)
      }
      ref.update(
        mapOf(
          "languageCode" to safeCode,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveStudent(student: Student, existingId: String? = null): Result<String> {
    var path = "users/unknown/students"
    return try {
      val uid = requireUserId()
      require(student.nameBn.isNotBlank() || student.nameEn.isNotBlank()) { "Student name is required" }
      require(student.classLevel in 6L..10L) { "Class must be between 6 and 10" }
      require(student.rollNumber in 1L..999L) { "Roll must be between 1 and 999" }
      val section = if (student.gender.equals("GIRL", ignoreCase = true)) "B" else "A"
      val cleanNameBn = student.nameBn.ifBlank { student.nameEn }.trim().take(120)
      val cleanNameEn = student.nameEn.ifBlank { student.nameBn }.trim().take(120)
      val cleanParent = student.parentName.ifBlank { "Guardian" }.trim().take(120)
      val cleanPhone = student.parentPhone.ifBlank { "01700000000" }.trim().take(30)
      val admDate = student.admissionDate.ifBlank { todayIso() }.take(25)
      val col = userDoc(uid).collection("students")
      val ref = if (!existingId.isNullOrBlank()) col.document(existingId) else col.document()
      path = ref.path

      val existingDocs = col.get().await().documents
      val usedCodes = existingDocs
        .filter { it.id != ref.id }
        .mapNotNull { it.getString("studentCode")?.trim()?.uppercase() }
        .toSet()

      val rawRequested = student.studentCode.trim().uppercase()
      val code = when {
        rawRequested.isNotBlank() && rawRequested !in usedCodes -> rawRequested.take(40)
        rawRequested.isNotBlank() && !existingId.isNullOrBlank() ->
          throw IllegalArgumentException("Unique ID '$rawRequested' is already used by another student.")
        else -> generateUniqueStudentCode(usedCodes, todayIso().take(4))
      }

      val cleanPhoto = student.photoBase64.trim().take(36_000)
      if (existingId.isNullOrBlank()) {
        val payload = mapOf(
          "rollNumber" to student.rollNumber,
          "studentCode" to code,
          "nameBn" to cleanNameBn,
          "nameEn" to cleanNameEn,
          "gender" to if (student.gender.equals("GIRL", ignoreCase = true)) "GIRL" else "BOY",
          "classLevel" to student.classLevel,
          "section" to section,
          "groupName" to normalizeGroup(student.classLevel.toInt(), student.groupName),
          "parentName" to cleanParent,
          "motherName" to student.motherName.trim().take(120),
          "dateOfBirth" to student.dateOfBirth.trim().take(30),
          "parentPhone" to cleanPhone,
          "address" to student.address.trim().take(250),
          "admissionDate" to admDate,
          "bloodGroup" to student.bloodGroup.ifBlank { "O+" }.take(10),
          "status" to if (student.status == "INACTIVE") "INACTIVE" else "ACTIVE",
          "meritScore" to student.meritScore.coerceIn(0.0, 2000.0),
          "admissionFeePaid" to student.admissionFeePaid,
          "photoBase64" to cleanPhoto,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
      } else {
        val updates = mapOf(
          "rollNumber" to student.rollNumber,
          "studentCode" to code,
          "nameBn" to cleanNameBn,
          "nameEn" to cleanNameEn,
          "gender" to if (student.gender.equals("GIRL", ignoreCase = true)) "GIRL" else "BOY",
          "classLevel" to student.classLevel,
          "section" to section,
          "groupName" to normalizeGroup(student.classLevel.toInt(), student.groupName),
          "parentName" to cleanParent,
          "motherName" to student.motherName.trim().take(120),
          "dateOfBirth" to student.dateOfBirth.trim().take(30),
          "parentPhone" to cleanPhone,
          "address" to student.address.trim().take(250),
          "admissionDate" to admDate,
          "bloodGroup" to student.bloodGroup.ifBlank { "O+" }.take(10),
          "status" to if (student.status == "INACTIVE") "INACTIVE" else "ACTIVE",
          "meritScore" to student.meritScore.coerceIn(0.0, 2000.0),
          "admissionFeePaid" to student.admissionFeePaid,
          "photoBase64" to cleanPhoto,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.update(updates).await()
      }
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteStudent(studentId: String): Result<Unit> {
    var path = "users/unknown/students/$studentId"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("students").document(studentId)
      path = ref.path
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun promoteClassStudents(
    fromClass: Int,
    section: String,
    existingStudents: List<Student>,
  ): Result<Int> {
    var path = "users/unknown/students"
    return try {
      val uid = requireUserId()
      if (fromClass >= 10) return Result.success(0)
      val toClass = fromClass + 1
      val candidates = existingStudents
        .filter { it.classLevel.toInt() == fromClass && it.section == section && it.status == "ACTIVE" }
        .sortedByDescending { it.meritScore }
      var promoted = 0
      val year = todayIso().take(4)
      val usedCodes = existingStudents.mapNotNull { it.studentCode.trim().uppercase().takeIf(String::isNotBlank) }.toMutableSet()
      candidates.forEachIndexed { index, stu ->
        val newRoll = (index + 1).toLong()
        val ref = userDoc(uid).collection("students").document(stu.id)
        path = ref.path
        val newGroup = if (toClass >= 9 && stu.groupName == "GENERAL") "SCIENCE" else normalizeGroup(toClass, stu.groupName)
        val permanentCode = stu.studentCode.trim().uppercase().ifBlank {
          generateUniqueStudentCode(usedCodes, year).also { usedCodes.add(it) }
        }
        ref.update(
          mapOf(
            "classLevel" to toClass.toLong(),
            "rollNumber" to newRoll,
            "studentCode" to permanentCode,
            "groupName" to newGroup,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
        promoted++
      }
      Result.success(promoted)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitAdmission(application: AdmissionApplication): Result<String> {
    var path = "users/unknown/admissions"
    return try {
      val uid = requireUserId()
      require(application.applicantNameBn.isNotBlank() || application.applicantNameEn.isNotBlank()) { "Applicant name required" }
      require(application.targetClass in 6L..10L) { "Class must be 6-10" }
      val ref = userDoc(uid).collection("admissions").document()
      path = ref.path
      val cleanNameBn = application.applicantNameBn.ifBlank { application.applicantNameEn }.trim().take(120)
      val cleanNameEn = application.applicantNameEn.ifBlank { application.applicantNameBn }.trim().take(120)
      val payload = mapOf(
        "applicantNameBn" to cleanNameBn,
        "applicantNameEn" to cleanNameEn,
        "gender" to if (application.gender.equals("GIRL", ignoreCase = true)) "GIRL" else "BOY",
        "targetClass" to application.targetClass,
        "groupName" to normalizeGroup(application.targetClass.toInt(), application.groupName),
        "parentName" to application.parentName.ifBlank { "Guardian" }.trim().take(120),
        "motherName" to application.motherName.trim().take(120),
        "dateOfBirth" to application.dateOfBirth.trim().take(30),
        "parentPhone" to application.parentPhone.ifBlank { "01700000000" }.trim().take(30),
        "address" to application.address.trim().take(250),
        "bloodGroup" to application.bloodGroup.ifBlank { "O+" }.take(10),
        "previousSchool" to application.previousSchool.trim().take(150),
        "meritScore" to application.meritScore.coerceIn(0.0, 1000.0),
        "admissionFee" to application.admissionFee.coerceIn(0L, 100000L),
        "feePaid" to application.feePaid,
        "status" to "PENDING",
        "assignedSection" to "",
        "assignedRoll" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      ref.set(payload).await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun approveAdmission(
    application: AdmissionApplication,
    currentStudents: List<Student>,
    markFeePaid: Boolean,
  ): Result<Student> {
    var path = "users/unknown/admissions/${application.id}"
    return try {
      val uid = requireUserId()
      val section = if (application.gender.equals("GIRL", ignoreCase = true)) "B" else "A"
      val peers = currentStudents.filter {
        it.classLevel == application.targetClass && it.section == section
      }
      val nextRoll = ((peers.maxOfOrNull { it.rollNumber } ?: 0L) + 1L).coerceAtMost(999L)
      val year = todayIso().take(4)
      val usedCodes = currentStudents.mapNotNull { it.studentCode.trim().uppercase().takeIf(String::isNotBlank) }.toSet()
      val studentCode = generateUniqueStudentCode(usedCodes, year)

      val newStudent = Student(
        rollNumber = nextRoll,
        studentCode = studentCode,
        nameBn = application.applicantNameBn,
        nameEn = application.applicantNameEn,
        gender = application.gender,
        classLevel = application.targetClass,
        section = section,
        groupName = application.groupName,
        parentName = application.parentName,
        motherName = application.motherName,
        dateOfBirth = application.dateOfBirth,
        parentPhone = application.parentPhone,
        address = application.address,
        admissionDate = todayIso(),
        bloodGroup = application.bloodGroup,
        status = "ACTIVE",
        meritScore = application.meritScore,
        admissionFeePaid = markFeePaid || application.feePaid,
      )
      val stuId = saveStudent(newStudent).getOrThrow()

      val admRef = userDoc(uid).collection("admissions").document(application.id)
      path = admRef.path
      admRef.update(
        mapOf(
          "status" to "APPROVED",
          "feePaid" to (markFeePaid || application.feePaid),
          "assignedSection" to section,
          "assignedRoll" to nextRoll,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      if (markFeePaid && !application.feePaid) {
        recordPayment(
          FeePayment(
            receiptNo = generateReceiptNo(),
            studentId = stuId,
            studentName = application.applicantNameEn.ifBlank { application.applicantNameBn },
            studentRoll = nextRoll,
            classLevel = application.targetClass,
            section = section,
            feeType = "ADMISSION",
            monthLabel = "Admission $year",
            amount = application.admissionFee,
            method = "CASH",
            transactionRef = "ADM-${todayIso().replace("-", "")}",
            status = "PAID",
            collectedByName = auth.currentUser?.displayName ?: "Office Staff",
            paymentDate = todayIso(),
          )
        )
      }

      Result.success(newStudent.copy(id = stuId))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveAttendance(
    dateKey: String,
    classLevel: Int,
    section: String,
    entries: Map<String, String>,
    absentAlertSent: Boolean,
  ): Result<Unit> {
    val docId = "${dateKey}_${classLevel}_$section"
    var path = "users/unknown/attendance/$docId"
    return try {
      val uid = requireUserId()
      val safeSection = if (section.equals("B", ignoreCase = true)) "B" else "A"
      val ref = userDoc(uid).collection("attendance").document(docId)
      path = ref.path
      val presentCount = entries.values.count { it == "PRESENT" }.toLong()
      val absentCount = entries.values.count { it == "ABSENT" }.toLong()
      val takenBy = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Class Teacher").take(100)
      val snap = ref.get().await()
      if (!snap.exists()) {
        ref.set(
          mapOf(
            "dateKey" to dateKey.take(20),
            "classLevel" to classLevel.toLong(),
            "section" to safeSection,
            "entries" to entries,
            "presentCount" to presentCount,
            "absentCount" to absentCount,
            "absentAlertSent" to absentAlertSent,
            "takenByName" to takenBy,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        ref.update(
          mapOf(
            "entries" to entries,
            "presentCount" to presentCount,
            "absentCount" to absentCount,
            "absentAlertSent" to absentAlertSent,
            "takenByName" to takenBy,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun saveMarkEntry(entry: MarkEntry): Result<Unit> {
    val safeStudentId = entry.studentId.replace(Regex("[^a-zA-Z0-9_-]"), "")
    val docId = "${entry.examTerm}_${entry.academicYear}_${safeStudentId}_${entry.subjectCode}"
    var path = "users/unknown/marks/$docId"
    return try {
      val uid = requireUserId()
      val total = entry.theory + entry.mcq + entry.practical
      require(total in 0L..100L) { "Total marks must be between 0 and 100" }
      val ref = userDoc(uid).collection("marks").document(docId)
      path = ref.path
      val snap = ref.get().await()
      if (!snap.exists()) {
        ref.set(
          mapOf(
            "examTerm" to entry.examTerm.take(40),
            "academicYear" to entry.academicYear,
            "studentId" to entry.studentId.take(128),
            "classLevel" to entry.classLevel,
            "section" to if (entry.section == "B") "B" else "A",
            "groupName" to normalizeGroup(entry.classLevel.toInt(), entry.groupName),
            "subjectCode" to entry.subjectCode.take(40),
            "theory" to entry.theory,
            "mcq" to entry.mcq,
            "practical" to entry.practical,
            "total" to total,
            "teacherRemark" to entry.teacherRemark.trim().take(200),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        ref.update(
          mapOf(
            "theory" to entry.theory,
            "mcq" to entry.mcq,
            "practical" to entry.practical,
            "total" to total,
            "teacherRemark" to entry.teacherRemark.trim().take(200),
            "classLevel" to entry.classLevel,
            "section" to if (entry.section == "B") "B" else "A",
            "groupName" to normalizeGroup(entry.classLevel.toInt(), entry.groupName),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun recordPayment(payment: FeePayment): Result<FeePayment> {
    var path = "users/unknown/payments"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("payments").document()
      path = ref.path
      val receiptNo = payment.receiptNo.ifBlank { generateReceiptNo() }.take(50)
      val collectedBy = (payment.collectedByName.ifBlank { auth.currentUser?.displayName ?: "Office Staff" }).take(100)
      val payDate = payment.paymentDate.ifBlank { todayIso() }.take(25)
      val payload = mapOf(
        "receiptNo" to receiptNo,
        "studentId" to payment.studentId.take(128),
        "studentName" to payment.studentName.ifBlank { "Student" }.take(120),
        "studentRoll" to payment.studentRoll.coerceIn(1L, 999L),
        "classLevel" to payment.classLevel.coerceIn(6L, 10L),
        "section" to if (payment.section == "B") "B" else "A",
        "feeType" to payment.feeType.uppercase(),
        "monthLabel" to payment.monthLabel.ifBlank { "General" }.take(50),
        "amount" to payment.amount.coerceIn(0L, 500000L),
        "method" to payment.method.uppercase(),
        "transactionRef" to payment.transactionRef.trim().take(80),
        "status" to payment.status.uppercase(),
        "collectedByName" to collectedBy,
        "paymentDate" to payDate,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      ref.set(payload).await()
      Result.success(payment.copy(id = ref.id, receiptNo = receiptNo, collectedByName = collectedBy, paymentDate = payDate))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun postNotice(notice: SchoolNotice): Result<Unit> {
    var path = "users/unknown/notices"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("notices").document()
      path = ref.path
      val titleBn = notice.titleBn.ifBlank { notice.titleEn }.trim().take(140)
      val titleEn = notice.titleEn.ifBlank { notice.titleBn }.trim().take(140)
      val bodyBn = notice.bodyBn.ifBlank { notice.bodyEn }.trim().take(2000)
      val bodyEn = notice.bodyEn.ifBlank { notice.bodyBn }.trim().take(2000)
      val author = (notice.authorName.ifBlank { auth.currentUser?.displayName ?: "Headmaster" }).take(100)
      ref.set(
        mapOf(
          "titleBn" to titleBn,
          "titleEn" to titleEn,
          "bodyBn" to bodyBn,
          "bodyEn" to bodyEn,
          "category" to notice.category.uppercase(),
          "priority" to notice.priority.uppercase(),
          "authorName" to author,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteNotice(noticeId: String): Result<Unit> {
    var path = "users/unknown/notices/$noticeId"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("notices").document(noticeId)
      path = ref.path
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun saveTeacher(teacher: Teacher, existingId: String? = null): Result<Unit> {
    var path = "users/unknown/teachers"
    return try {
      val uid = requireUserId()
      val col = userDoc(uid).collection("teachers")
      val ref = if (!existingId.isNullOrBlank()) col.document(existingId) else col.document()
      path = ref.path
      val cleanStaffType = if (teacher.staffType.equals("STAFF", ignoreCase = true)) "STAFF" else "TEACHER"
      val cleanPhoto = teacher.photoBase64.trim().take(36_000)
      if (existingId.isNullOrBlank()) {
        ref.set(
          mapOf(
            "nameBn" to teacher.nameBn.ifBlank { teacher.nameEn }.trim().take(120),
            "nameEn" to teacher.nameEn.ifBlank { teacher.nameBn }.trim().take(120),
            "designation" to teacher.designation.ifBlank { if (cleanStaffType == "STAFF") "Office Staff" else "Assistant Teacher" }.trim().take(100),
            "qualification" to teacher.qualification.trim().take(160),
            "staffType" to cleanStaffType,
            "phone" to teacher.phone.ifBlank { "01700000000" }.trim().take(30),
            "email" to teacher.email.trim().take(150),
            "assignedClass" to teacher.assignedClass.coerceIn(0L, 10L),
            "assignedSection" to if (teacher.assignedSection in listOf("A", "B", "ALL")) teacher.assignedSection else "ALL",
            "subjects" to teacher.subjects.trim().take(200),
            "photoBase64" to cleanPhoto,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        ref.update(
          mapOf(
            "nameBn" to teacher.nameBn.ifBlank { teacher.nameEn }.trim().take(120),
            "nameEn" to teacher.nameEn.ifBlank { teacher.nameBn }.trim().take(120),
            "designation" to teacher.designation.ifBlank { if (cleanStaffType == "STAFF") "Office Staff" else "Assistant Teacher" }.trim().take(100),
            "qualification" to teacher.qualification.trim().take(160),
            "staffType" to cleanStaffType,
            "phone" to teacher.phone.ifBlank { "01700000000" }.trim().take(30),
            "email" to teacher.email.trim().take(150),
            "assignedClass" to teacher.assignedClass.coerceIn(0L, 10L),
            "assignedSection" to if (teacher.assignedSection in listOf("A", "B", "ALL")) teacher.assignedSection else "ALL",
            "subjects" to teacher.subjects.trim().take(200),
            "photoBase64" to cleanPhoto,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteTeacher(teacherId: String): Result<Unit> {
    var path = "users/unknown/teachers/$teacherId"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("teachers").document(teacherId)
      path = ref.path
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  companion object {
    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun generateReceiptNo(): String {
      val stamp = SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date())
      return "BAHS-$stamp"
    }

    fun normalizeGroup(classLevel: Int, group: String): String {
      if (classLevel <= 8) return "GENERAL"
      return when (group.uppercase()) {
        "SCIENCE", "ARTS", "COMMERCE" -> group.uppercase()
        else -> "SCIENCE"
      }
    }

    /** Generates a school-wide unique student ID in BAHS-YYYY-NNNN format guaranteed not in usedCodes. */
    fun generateUniqueStudentCode(usedCodes: Set<String>, year: String): String {
      val safeYear = year.filter(Char::isDigit).take(4).ifBlank { "2026" }
      val maxExisting = usedCodes.mapNotNull { code ->
        Regex("BAHS-$safeYear-(\\d+)$").find(code)?.groupValues?.getOrNull(1)?.toIntOrNull()
      }.maxOrNull() ?: 0
      var seq = maxExisting + 1
      var candidate = "BAHS-$safeYear-${"%04d".format(seq)}"
      while (candidate in usedCodes) {
        seq++
        candidate = "BAHS-$safeYear-${"%04d".format(seq)}"
      }
      return candidate
    }
  }
}
