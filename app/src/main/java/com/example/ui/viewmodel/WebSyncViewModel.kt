package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.WebSyncRepository
import com.example.data.model.ActiveStaffSession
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
import com.example.data.model.UiState
import com.example.data.model.WebSyncCounts
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext

class WebSyncViewModel(
  private val repo: WebSyncRepository,
  private val currentUserId: String = "",
) : ViewModel() {

  val isBootstrapAdmin: Boolean = repo.isCurrentUserBootstrapAdmin()

  val publicCounts: StateFlow<WebSyncCounts> = repo.observePublicCounts()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WebSyncCounts())

  // Public Read-Only Student Portal streams (safe even when signed out)
  val publicNotices: StateFlow<List<SchoolNotice>> = repo.observePublicNotices()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
  val publicCalendar: StateFlow<List<CalendarEvent>> = repo.observePublicCalendar()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
  val publicRoutines: StateFlow<List<ClassRoutineItem>> = repo.observePublicRoutines()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
  val publicResults: StateFlow<List<PublicResultSummary>> = repo.observePublicResults()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
  val publicTeachers: StateFlow<List<PublicTeacher>> = repo.observePublicTeachers()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
  val publicFees: StateFlow<List<PublicFeeSchedule>> = repo.observePublicFees()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val teacherAccountsState: StateFlow<UiState<List<TeacherAccount>>> =
    if (currentUserId.isBlank()) {
      MutableStateFlow<UiState<List<TeacherAccount>>>(UiState.Success(emptyList())).asStateFlow()
    } else {
      repo.observeTeacherAccounts(currentUserId)
        .map<List<TeacherAccount>, UiState<List<TeacherAccount>>> { UiState.Success(it) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          emit(UiState.Error(error.message ?: "Unable to load teacher accounts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

  val webAdmissionsState: StateFlow<UiState<List<PublicAdmission>>> =
    if (!isBootstrapAdmin) {
      MutableStateFlow<UiState<List<PublicAdmission>>>(UiState.Success(emptyList())).asStateFlow()
    } else {
      repo.observePublicAdmissions()
        .map<List<PublicAdmission>, UiState<List<PublicAdmission>>> { UiState.Success(it) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val root = firestoreError ?: error
          Log.w(TAG, "publicAdmissions error", root)
          emit(UiState.Error(root.message ?: "Unable to load website admissions"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

  private val _activeStaffSession = MutableStateFlow<ActiveStaffSession?>(null)
  val activeStaffSession: StateFlow<ActiveStaffSession?> = _activeStaffSession.asStateFlow()

  private val _lookupResult = MutableStateFlow<PublicAdmissionStatus?>(null)
  val lookupResult: StateFlow<PublicAdmissionStatus?> = _lookupResult.asStateFlow()

  private val _lookupSearched = MutableStateFlow(false)
  val lookupSearched: StateFlow<Boolean> = _lookupSearched.asStateFlow()

  private val _studentSummaryResult = MutableStateFlow<PublicStudentSummary?>(null)
  val studentSummaryResult: StateFlow<PublicStudentSummary?> = _studentSummaryResult.asStateFlow()

  private val _studentSummarySearched = MutableStateFlow(false)
  val studentSummarySearched: StateFlow<Boolean> = _studentSummarySearched.asStateFlow()

  private val _isSyncing = MutableStateFlow(false)
  val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

  private val _events = MutableSharedFlow<String>()
  val events: SharedFlow<String> = _events.asSharedFlow()

  fun clearStaffSession() {
    _activeStaffSession.value = null
  }

  fun loginAsTeacher(username: String, password: String, onDone: (Boolean, String?) -> Unit) =
    viewModelScope.launch {
      val result = withContext(Dispatchers.Default) {
        repo.verifyTeacherLogin(username, password)
      }
      result
        .onSuccess { acct ->
          _activeStaffSession.value = ActiveStaffSession(
            username = acct.username,
            displayName = acct.displayName,
            role = acct.role,
            assignedClass = acct.assignedClass,
            assignedSection = acct.assignedSection,
          )
          _events.emit("Logged in as ${acct.displayName} (@${acct.username})")
          onDone(true, null)
        }
        .onFailure { err ->
          onDone(false, err.message ?: "Invalid username or password")
        }
    }

  fun createTeacherAccount(
    username: String,
    password: String,
    displayName: String,
    designation: String,
    role: String,
    assignedClass: Long,
    assignedSection: String,
    linkedEmail: String,
    onDone: () -> Unit,
  ) = viewModelScope.launch {
    val result = withContext(Dispatchers.Default) {
      repo.createTeacherAccount(username, password, displayName, designation, role, assignedClass, assignedSection, linkedEmail)
    }
    result
      .onSuccess { uname ->
        _events.emit("Teacher login created: @$uname")
        onDone()
      }
      .onFailure { _events.emit(it.message ?: "Failed to create login") }
  }

  fun resetTeacherPassword(username: String, newPassword: String, onDone: () -> Unit) = viewModelScope.launch {
    val result = withContext(Dispatchers.Default) {
      repo.resetTeacherPassword(username, newPassword)
    }
    result
      .onSuccess { _events.emit("Password updated for @$username"); onDone() }
      .onFailure { _events.emit(it.message ?: "Password reset failed") }
  }

  fun toggleTeacherActive(username: String, active: Boolean) = viewModelScope.launch {
    repo.toggleTeacherAccountActive(username, active)
      .onSuccess { _events.emit("@$username ${if (active) "activated" else "deactivated"}") }
      .onFailure { _events.emit(it.message ?: "Update failed") }
  }

  fun deleteTeacherAccount(username: String) = viewModelScope.launch {
    repo.deleteTeacherAccount(username)
      .onSuccess { _events.emit("Removed @$username") }
      .onFailure { _events.emit(it.message ?: "Delete failed") }
  }

  fun searchAdmissionStatus(trackingCode: String) = viewModelScope.launch {
    _lookupSearched.value = false
    repo.lookupAdmissionStatus(trackingCode)
      .onSuccess {
        _lookupResult.value = it
        _lookupSearched.value = true
      }
      .onFailure {
        _lookupResult.value = null
        _lookupSearched.value = true
        _events.emit(it.message ?: "Lookup failed")
      }
  }

  fun searchStudentSummary(
    academicYear: Long,
    classLevel: Int,
    section: String,
    rollNumber: Long,
  ) = viewModelScope.launch {
    _studentSummarySearched.value = false
    repo.lookupStudentSummary(academicYear, classLevel, section, rollNumber)
      .onSuccess {
        _studentSummaryResult.value = it
        _studentSummarySearched.value = true
      }
      .onFailure {
        _studentSummaryResult.value = null
        _studentSummarySearched.value = true
        _events.emit(it.message ?: "Summary lookup failed")
      }
  }

  fun syncNotices(notices: List<SchoolNotice>, silent: Boolean = false) = viewModelScope.launch {
    if (!isBootstrapAdmin) {
      if (!silent) _events.emit("Admin sign-in required to publish to bahslc.edu.bd")
      return@launch
    }
    if (!silent) _isSyncing.value = true
    repo.publishNoticesToWeb(notices)
      .onSuccess { if (!silent) _events.emit("Synced $it notices to bahslc.edu.bd") }
      .onFailure { if (!silent) _events.emit(it.message ?: "Notice sync failed") }
    if (!silent) _isSyncing.value = false
  }

  fun syncCalendar(events: List<CalendarEvent>, silent: Boolean = false) = viewModelScope.launch {
    if (!isBootstrapAdmin) return@launch
    if (!silent) _isSyncing.value = true
    repo.publishCalendarToWeb(events)
      .onSuccess { if (!silent) _events.emit("Synced $it calendar events to bahslc.edu.bd") }
      .onFailure { if (!silent) _events.emit(it.message ?: "Calendar sync failed") }
    if (!silent) _isSyncing.value = false
  }

  fun syncRoutines(routines: List<ClassRoutineItem>, silent: Boolean = false) = viewModelScope.launch {
    if (!isBootstrapAdmin) return@launch
    if (!silent) _isSyncing.value = true
    repo.publishRoutinesToWeb(routines)
      .onSuccess { if (!silent) _events.emit("Synced $it routine periods to bahslc.edu.bd") }
      .onFailure { if (!silent) _events.emit(it.message ?: "Routine sync failed") }
    if (!silent) _isSyncing.value = false
  }

  fun syncTeachers(teachers: List<Teacher>, silent: Boolean = false) = viewModelScope.launch {
    if (!isBootstrapAdmin) return@launch
    if (!silent) _isSyncing.value = true
    repo.publishTeachersToWeb(teachers)
      .onSuccess { if (!silent) _events.emit("Synced $it teachers (no private phones) to bahslc.edu.bd") }
      .onFailure { if (!silent) _events.emit(it.message ?: "Teacher sync failed") }
    if (!silent) _isSyncing.value = false
  }

  fun syncFees(schedules: List<PublicFeeSchedule> = WebSyncRepository.defaultFeeSchedules()) = viewModelScope.launch {
    if (!isBootstrapAdmin) {
      _events.emit("Admin sign-in required to publish fees")
      return@launch
    }
    _isSyncing.value = true
    repo.publishFeesToWeb(schedules)
      .onSuccess { _events.emit("Published fee schedule for $it classes to bahslc.edu.bd") }
      .onFailure { _events.emit(it.message ?: "Fee schedule sync failed") }
    _isSyncing.value = false
  }

  fun syncResults(
    students: List<Student>,
    marks: List<MarkEntry>,
    examTerm: String,
    academicYear: Long,
  ) = viewModelScope.launch {
    if (!isBootstrapAdmin) {
      _events.emit("Admin sign-in required to publish to bahslc.edu.bd")
      return@launch
    }
    _isSyncing.value = true
    repo.publishResultsToWeb(students, marks, examTerm, academicYear)
      .onSuccess { _events.emit("Published $it non-PII exam results to bahslc.edu.bd") }
      .onFailure { _events.emit(it.message ?: "Result publish failed") }
    _isSyncing.value = false
  }

  fun syncStudentSummaries(
    students: List<Student>,
    marks: List<MarkEntry>,
    attendance: List<AttendanceRecord>,
    payments: List<FeePayment>,
    examTerm: String,
    academicYear: Long,
  ) = viewModelScope.launch {
    if (!isBootstrapAdmin) {
      _events.emit("Admin sign-in required to publish student summaries")
      return@launch
    }
    _isSyncing.value = true
    repo.publishStudentSummariesToWeb(students, marks, attendance, payments, examTerm, academicYear)
      .onSuccess { _events.emit("Published $it student summary PDF records") }
      .onFailure { _events.emit(it.message ?: "Student summary sync failed") }
    _isSyncing.value = false
  }

  fun syncAll(
    notices: List<SchoolNotice>,
    events: List<CalendarEvent>,
    routines: List<ClassRoutineItem>,
    teachers: List<Teacher>,
    students: List<Student>,
    marks: List<MarkEntry>,
    examTerm: String,
    academicYear: Long,
    attendance: List<AttendanceRecord> = emptyList(),
    payments: List<FeePayment> = emptyList(),
  ) = viewModelScope.launch {
    if (!isBootstrapAdmin) {
      _events.emit("Admin sign-in required to publish to bahslc.edu.bd")
      return@launch
    }
    _isSyncing.value = true
    val r1 = repo.publishNoticesToWeb(notices)
    val r2 = repo.publishCalendarToWeb(events)
    val r3 = repo.publishRoutinesToWeb(routines)
    val r4 = repo.publishTeachersToWeb(teachers)
    val r5 = repo.publishFeesToWeb(WebSyncRepository.defaultFeeSchedules())
    val r6 = repo.publishResultsToWeb(students, marks, examTerm, academicYear)
    val r7 = repo.publishStudentSummariesToWeb(students, marks, attendance, payments, examTerm, academicYear)
    _isSyncing.value = false
    val total = listOf(r1, r2, r3, r4, r5, r6, r7).sumOf { it.getOrDefault(0) }
    val failed = listOf(r1, r2, r3, r4, r5, r6, r7).count { it.isFailure }
    if (failed == 0) {
      _events.emit("Live sync complete: $total items published to bahslc.edu.bd")
    } else {
      _events.emit("Synced $total items ($failed section(s) failed)")
    }
  }

  fun approveAndImportAdmission(app: PublicAdmission) = viewModelScope.launch {
    repo.importPublicAdmissionToWorkspace(app)
      .onSuccess { _events.emit("Imported ${app.applicantNameEn} & updated status tracker") }
      .onFailure { _events.emit(it.message ?: "Import failed") }
  }

  fun rejectAdmission(app: PublicAdmission) = viewModelScope.launch {
    repo.updatePublicAdmissionStatus(app, "REJECTED")
      .onSuccess { _events.emit("Web application marked REJECTED & tracker updated") }
      .onFailure { _events.emit(it.message ?: "Update failed") }
  }

  fun deleteAdmission(id: String) = viewModelScope.launch {
    repo.deletePublicAdmission(id)
      .onSuccess { _events.emit("Web application deleted") }
      .onFailure { _events.emit(it.message ?: "Delete failed") }
  }

  companion object {
    private const val TAG = "WebSyncVM"
  }
}
