package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.data.firebase.BahsRepository
import com.example.data.model.AdmissionApplication
import com.example.data.model.AttendanceRecord
import com.example.data.model.DashboardViewMode
import com.example.data.model.FeePayment
import com.example.data.model.MarkEntry
import com.example.data.model.SchoolNotice
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BahsViewModel(
  private val repository: BahsRepository,
  val currentUserId: String,
) : ViewModel() {

  private fun <T> Flow<T>.toSafeUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "$tag stream error", rootError)
        emit(UiState.Error(rootError.message ?: fallbackError))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading,
      )

  val userProfile: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId)
      .toSafeUiState("userProfile", "Failed to load profile")

  val studentsState: StateFlow<UiState<List<Student>>> =
    repository.observeStudents(currentUserId)
      .toSafeUiState("students", "Failed to load students")

  val admissionsState: StateFlow<UiState<List<AdmissionApplication>>> =
    repository.observeAdmissions(currentUserId)
      .toSafeUiState("admissions", "Failed to load admissions")

  val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
    repository.observeAttendance(currentUserId)
      .toSafeUiState("attendance", "Failed to load attendance")

  val marksState: StateFlow<UiState<List<MarkEntry>>> =
    repository.observeMarks(currentUserId)
      .toSafeUiState("marks", "Failed to load marks")

  val paymentsState: StateFlow<UiState<List<FeePayment>>> =
    repository.observePayments(currentUserId)
      .toSafeUiState("payments", "Failed to load payments")

  val noticesState: StateFlow<UiState<List<SchoolNotice>>> =
    repository.observeNotices(currentUserId)
      .toSafeUiState("notices", "Failed to load notices")

  val teachersState: StateFlow<UiState<List<Teacher>>> =
    repository.observeTeachers(currentUserId)
      .toSafeUiState("teachers", "Failed to load teachers")

  private val _dashboardMode = MutableStateFlow(DashboardViewMode.ADMIN)
  val dashboardMode: StateFlow<DashboardViewMode> = _dashboardMode.asStateFlow()

  private val _events = MutableSharedFlow<String>()
  val events: SharedFlow<String> = _events.asSharedFlow()

  private val profileReady = kotlinx.coroutines.CompletableDeferred<Unit>()

  init {
    viewModelScope.launch {
      try {
        repository.ensureUserProfile(AppLanguage.BN.code)
      } finally {
        profileReady.complete(Unit)
      }
    }
  }

  fun setDashboardMode(mode: DashboardViewMode) {
    _dashboardMode.value = mode
  }

  fun syncLanguageToProfile(language: AppLanguage) {
    viewModelScope.launch {
      profileReady.await()
      repository.updateProfileLanguage(language.code)
    }
  }

  fun saveStudent(student: Student, existingId: String? = null, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      repository.saveStudent(student, existingId)
        .onSuccess {
          _events.emit("Student saved successfully")
          onDone()
        }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to save student") }
    }
  }

  fun deleteStudent(studentId: String) {
    viewModelScope.launch {
      repository.deleteStudent(studentId)
        .onSuccess { _events.emit("Student removed") }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to remove student") }
    }
  }

  fun promoteSection(fromClass: Int, section: String, students: List<Student>) {
    viewModelScope.launch {
      repository.promoteClassStudents(fromClass, section, students)
        .onSuccess { count -> _events.emit("Promoted $count students with updated rolls") }
        .onFailure { _events.emit(it.localizedMessage ?: "Promotion failed") }
    }
  }

  fun submitAdmission(application: AdmissionApplication, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      repository.submitAdmission(application)
        .onSuccess {
          _events.emit("Admission application submitted")
          onDone()
        }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to submit admission") }
    }
  }

  fun approveAdmission(
    application: AdmissionApplication,
    currentStudents: List<Student>,
    markFeePaid: Boolean,
    onApproved: (Student) -> Unit = {},
  ) {
    viewModelScope.launch {
      repository.approveAdmission(application, currentStudents, markFeePaid)
        .onSuccess { stu ->
          _events.emit("Approved & assigned Section ${stu.section}, Roll ${stu.rollNumber}")
          onApproved(stu)
        }
        .onFailure { _events.emit(it.localizedMessage ?: "Approval failed") }
    }
  }

  fun saveAttendance(
    dateKey: String,
    classLevel: Int,
    section: String,
    entries: Map<String, String>,
    absentAlertSent: Boolean,
  ) {
    viewModelScope.launch {
      repository.saveAttendance(dateKey, classLevel, section, entries, absentAlertSent)
        .onSuccess { _events.emit("Attendance saved for Class $classLevel-$section") }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to save attendance") }
    }
  }

  fun saveMarkEntry(entry: MarkEntry, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      repository.saveMarkEntry(entry)
        .onSuccess {
          _events.emit("Marks saved (${entry.subjectCode}: ${entry.theory + entry.mcq + entry.practical})")
          onDone()
        }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to save marks") }
    }
  }

  fun recordPayment(payment: FeePayment, onReceipt: (FeePayment) -> Unit = {}) {
    viewModelScope.launch {
      repository.recordPayment(payment)
        .onSuccess { saved ->
          _events.emit("Receipt ${saved.receiptNo} generated")
          onReceipt(saved)
        }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to save payment") }
    }
  }

  fun postNotice(notice: SchoolNotice, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      repository.postNotice(notice)
        .onSuccess {
          _events.emit("Notice published")
          onDone()
        }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to publish notice") }
    }
  }

  fun deleteNotice(noticeId: String) {
    viewModelScope.launch {
      repository.deleteNotice(noticeId)
        .onSuccess { _events.emit("Notice removed") }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to remove notice") }
    }
  }

  fun saveTeacher(teacher: Teacher, existingId: String? = null, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      repository.saveTeacher(teacher, existingId)
        .onSuccess {
          _events.emit(if (existingId.isNullOrBlank()) "Teacher / Staff added" else "Teacher / Staff updated")
          onDone()
        }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to save teacher") }
    }
  }

  fun deleteTeacher(teacherId: String) {
    viewModelScope.launch {
      repository.deleteTeacher(teacherId)
        .onSuccess { _events.emit("Teacher removed") }
        .onFailure { _events.emit(it.localizedMessage ?: "Failed to remove teacher") }
    }
  }

  companion object {
    private const val TAG = "BahsViewModel"
    private const val STOP_TIMEOUT_MS = 5000L
  }
}
