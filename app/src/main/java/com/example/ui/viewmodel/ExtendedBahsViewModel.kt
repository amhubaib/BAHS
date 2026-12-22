package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ExtendedBahsRepository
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
import com.example.data.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExtendedBahsViewModel(
  private val repo: ExtendedBahsRepository,
  val currentUserId: String,
) : ViewModel() {

  private fun <T> Flow<T>.toSafeUiState(tag: String, fallback: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "$tag stream error", root)
        emit(UiState.Error(root.message ?: fallback))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val routinesState = repo.observeRoutines(currentUserId).toSafeUiState("routines", "Failed to load routines")
  val homeworkState = repo.observeHomework(currentUserId).toSafeUiState("homework", "Failed to load homework")
  val leavesState = repo.observeLeaves(currentUserId).toSafeUiState("leaves", "Failed to load leaves")
  val conductState = repo.observeConductLogs(currentUserId).toSafeUiState("conduct", "Failed to load conduct logs")
  val ledgerState = repo.observeLedger(currentUserId).toSafeUiState("ledger", "Failed to load ledger")
  val libraryState = repo.observeLibrary(currentUserId).toSafeUiState("library", "Failed to load library")
  val calendarState = repo.observeCalendar(currentUserId).toSafeUiState("calendar", "Failed to load calendar")
  val certificatesState = repo.observeCertificates(currentUserId).toSafeUiState("certs", "Failed to load certificates")
  val roleLinksState = repo.observeRoleLinks(currentUserId).toSafeUiState("roleLinks", "Failed to load role links")

  private val _events = MutableSharedFlow<String>()
  val events: SharedFlow<String> = _events.asSharedFlow()

  fun notifyMessage(msg: String) {
    viewModelScope.launch { _events.emit(msg) }
  }

  fun addRoutine(item: ClassRoutineItem, onDone: () -> Unit = {}) = viewModelScope.launch {
    repo.addRoutine(item)
      .onSuccess { _events.emit("Routine period added"); onDone() }
      .onFailure { _events.emit(it.message ?: "Failed to save routine") }
  }

  fun toggleSubstitution(item: ClassRoutineItem, substituted: Boolean, subTeacher: String) = viewModelScope.launch {
    repo.toggleRoutineSubstitution(item, substituted, subTeacher)
      .onSuccess { _events.emit(if (substituted) "Substitution marked" else "Substitution cleared") }
      .onFailure { _events.emit(it.message ?: "Failed to update substitution") }
  }

  fun addHomework(item: HomeworkItem, onDone: () -> Unit = {}) = viewModelScope.launch {
    repo.addHomework(item)
      .onSuccess { _events.emit("Homework assigned"); onDone() }
      .onFailure { _events.emit(it.message ?: "Failed to save homework") }
  }

  fun addLeave(item: LeaveRequest, onDone: () -> Unit = {}) = viewModelScope.launch {
    repo.addLeave(item)
      .onSuccess { _events.emit("Leave request submitted"); onDone() }
      .onFailure { _events.emit(it.message ?: "Failed to submit leave") }
  }

  fun updateLeaveStatus(leave: LeaveRequest, status: String, approver: String) = viewModelScope.launch {
    repo.updateLeaveStatus(leave, status, approver)
      .onSuccess { _events.emit("Leave $status" + if (status == "APPROVED" && leave.applicantType == "STUDENT") " • Excused in today's attendance if present" else "") }
      .onFailure { _events.emit(it.message ?: "Failed to update leave") }
  }

  fun addConductLog(item: ConductLog, onDone: () -> Unit = {}) = viewModelScope.launch {
    repo.addConductLog(item)
      .onSuccess { _events.emit("Conduct note saved"); onDone() }
      .onFailure { _events.emit(it.message ?: "Failed to save conduct note") }
  }

  fun addLedgerEntry(item: LedgerEntry, onDone: () -> Unit = {}) = viewModelScope.launch {
    repo.addLedgerEntry(item)
      .onSuccess { _events.emit("Cashbook entry recorded"); onDone() }
      .onFailure { _events.emit(it.message ?: "Failed to save entry") }
  }

  fun issueBook(item: LibraryBook, onDone: () -> Unit = {}) = viewModelScope.launch {
    repo.issueLibraryBook(item)
      .onSuccess { _events.emit("Book issued"); onDone() }
      .onFailure { _events.emit(it.message ?: "Failed to issue book") }
  }

  fun returnBook(bookId: String) = viewModelScope.launch {
    repo.markBookReturned(bookId)
      .onSuccess { _events.emit("Book marked returned") }
      .onFailure { _events.emit(it.message ?: "Failed to return book") }
  }

  fun addCalendarEvent(item: CalendarEvent, onDone: () -> Unit = {}) = viewModelScope.launch {
    repo.addCalendarEvent(item)
      .onSuccess { _events.emit("Calendar event saved"); onDone() }
      .onFailure { _events.emit(it.message ?: "Failed to save event") }
  }

  fun issueCertificate(
    item: IssuedCertificate,
    onIssued: (IssuedCertificate) -> Unit = {},
  ) = viewModelScope.launch {
    repo.issueCertificate(item)
      .onSuccess { cert ->
        _events.emit("Certificate issued (${cert.serialNo})")
        onIssued(cert)
      }
      .onFailure { _events.emit(it.message ?: "Failed to issue certificate") }
  }

  fun addRoleLink(item: RoleLinkEntry, onDone: () -> Unit = {}) = viewModelScope.launch {
    repo.addRoleLink(item)
      .onSuccess { _events.emit("Role link saved"); onDone() }
      .onFailure { _events.emit(it.message ?: "Failed to save role link") }
  }

  fun deleteDoc(collection: String, docId: String) = viewModelScope.launch {
    repo.deleteDoc(collection, docId)
      .onSuccess { _events.emit("Record deleted") }
      .onFailure { _events.emit(it.message ?: "Delete failed") }
  }

  fun generateMonthlyInvoices(
    students: List<Student>,
    monthLabel: String,
    amount: Long,
    collector: String,
  ) = viewModelScope.launch {
    repo.generateMonthlyTuitionInvoices(students, monthLabel, amount, collector)
      .onSuccess { count -> _events.emit("Generated $count monthly tuition invoices for $monthLabel") }
      .onFailure { _events.emit(it.message ?: "Auto-billing failed") }
  }

  companion object {
    private const val TAG = "ExtendedBahsVM"
  }
}
