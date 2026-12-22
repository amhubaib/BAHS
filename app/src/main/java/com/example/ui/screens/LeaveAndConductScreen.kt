package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.biText
import com.example.data.model.ConductLog
import com.example.data.model.LeaveRequest
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SuccessEmerald
import com.example.util.ExtendedPdfExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LeaveAndConductScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onBack: () -> Unit,
  students: List<Student>,
  leavesState: UiState<List<LeaveRequest>>,
  conductState: UiState<List<ConductLog>>,
  approverName: String,
  onAddLeave: (LeaveRequest, () -> Unit) -> Unit,
  onUpdateLeaveStatus: (LeaveRequest, String, String) -> Unit,
  onDeleteLeave: (String) -> Unit,
  onAddConduct: (ConductLog, () -> Unit) -> Unit,
  onDeleteConduct: (String) -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var tab by remember { mutableIntStateOf(0) }
  var showAddLeave by remember { mutableStateOf(false) }
  var showAddConduct by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      SchoolBrandHeader(
        language = language,
        title = biText(language, "ছুটি ও আচরণ রেকর্ড", "Leaves & Conduct Log"),
        subtitle = biText(language, "অনুমোদন ও অটো-এক্সকিউজড হাজিরা", "Approvals, counseling & merits"),
        onToggleLanguage = onToggleLanguage,
        onBack = onBack,
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { if (tab == 0) showAddLeave = true else showAddConduct = true },
        containerColor = AcademicNavy,
        contentColor = Color.White,
        modifier = Modifier.testTag("add_leave_conduct_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = biText(language, "যোগ করুন", "Add"))
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      TabRow(selectedTabIndex = tab) {
        Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(biText(language, "ছুটির আবেদন", "Leaves")) })
        Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(biText(language, "আচরণ ও কাউন্সেলিং", "Conduct Log")) })
      }

      if (tab == 0) {
        when (leavesState) {
          UiState.Loading -> LoadingStateBox(biText(language, "লোড হচ্ছে...", "Loading leaves..."))
          is UiState.Error -> ErrorStateCard(leavesState.message)
          is UiState.Success -> {
            val list = leavesState.data.sortedByDescending { it.fromDate }
            ExportActionBar(
              language = language,
              pdfLabelBn = "ছুটির রেজিস্টার PDF",
              pdfLabelEn = "Leave Register PDF",
              onDownloadPdf = {
                ExtendedPdfExporter.exportLeavesPdf(context, list)
                  .onSuccess { onMessage("Saved PDF: $it") }
                  .onFailure { onMessage("PDF failed: ${it.message}") }
              },
            )
            if (list.isEmpty()) {
              EmptyStateCard(
                title = biText(language, "কোনো ছুটির আবেদন নেই", "No leave requests"),
                message = biText(language, "ছাত্র বা শিক্ষকের ছুটির আবেদন করতে + ট্যাপ করুন।", "Tap + to submit a student or teacher leave request."),
                icon = Icons.Filled.EventBusy,
              )
            } else {
              LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(list, key = { it.id }) { leave ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text("${leave.applicantName} (${leave.applicantType})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                          Text(
                            "${leave.fromDate} → ${leave.toDate} • Class ${leave.classLevel}-${leave.section}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        StatusPill(text = leave.status, positive = leave.status == "APPROVED")
                      }
                      Text(leave.reason, style = MaterialTheme.typography.bodyMedium)
                      Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (leave.status == "PENDING") {
                          IconButton(onClick = { onUpdateLeaveStatus(leave, "APPROVED", approverName) }) {
                            Icon(Icons.Filled.Check, contentDescription = "Approve", tint = SuccessEmerald)
                          }
                          IconButton(onClick = { onUpdateLeaveStatus(leave, "REJECTED", approverName) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Reject", tint = CrimsonRed)
                          }
                        } else {
                          Text(
                            "By: ${leave.approvedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                          )
                        }
                        IconButton(onClick = { onDeleteLeave(leave.id) }) {
                          Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
                        }
                      }
                    }
                  }
                }
                item { Spacer(Modifier.height(72.dp)) }
              }
            }
          }
        }
      } else {
        when (conductState) {
          UiState.Loading -> LoadingStateBox(biText(language, "লোড হচ্ছে...", "Loading conduct log..."))
          is UiState.Error -> ErrorStateCard(conductState.message)
          is UiState.Success -> {
            val list = conductState.data.sortedByDescending { it.dateKey }
            ExportActionBar(
              language = language,
              pdfLabelBn = "আচরণ রিপোর্ট PDF",
              pdfLabelEn = "Conduct Log PDF",
              onDownloadPdf = {
                ExtendedPdfExporter.exportConductPdf(context, list)
                  .onSuccess { onMessage("Saved PDF: $it") }
                  .onFailure { onMessage("PDF failed: ${it.message}") }
              },
            )
            if (list.isEmpty()) {
              EmptyStateCard(
                title = biText(language, "কোনো আচরণ রেকর্ড নেই", "No conduct logs"),
                message = biText(language, "প্রশংসা, সতর্কতা, অর্জন বা অভিভাবক সভার নোট যোগ করুন।", "Tap + to record merits, warnings, achievements, or parent meetings."),
                icon = Icons.Filled.RecordVoiceOver,
              )
            } else {
              LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(list, key = { it.id }) { log ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                  ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                          StatusPill(text = log.logType, positive = log.logType != "WARNING")
                          Text(log.dateKey, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${log.studentName} (${log.classLevel}-${log.section})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(log.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (log.details.isNotBlank()) Text(log.details, style = MaterialTheme.typography.bodySmall)
                      }
                      IconButton(onClick = { onDeleteConduct(log.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
                      }
                    }
                  }
                }
                item { Spacer(Modifier.height(72.dp)) }
              }
            }
          }
        }
      }
    }
  }

  if (showAddLeave) {
    AddLeaveDialog(
      language = language,
      students = students,
      onDismiss = { showAddLeave = false },
      onSave = { req -> onAddLeave(req) { showAddLeave = false } },
    )
  }

  if (showAddConduct) {
    AddConductDialog(
      language = language,
      students = students,
      recorder = approverName,
      onDismiss = { showAddConduct = false },
      onSave = { log -> onAddConduct(log) { showAddConduct = false } },
    )
  }
}

@Composable
private fun AddLeaveDialog(
  language: AppLanguage,
  students: List<Student>,
  onDismiss: () -> Unit,
  onSave: (LeaveRequest) -> Unit,
) {
  val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  var type by remember { mutableStateOf("STUDENT") }
  var pickedStudent by remember { mutableStateOf(students.firstOrNull()) }
  var manualName by remember { mutableStateOf("") }
  var fromDate by remember { mutableStateOf(today) }
  var toDate by remember { mutableStateOf(today) }
  var reason by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "ছুটির আবেদন", "Submit Leave Request")) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = type == "STUDENT", onClick = { type = "STUDENT" }, label = { Text("Student") })
          FilterChip(selected = type == "TEACHER", onClick = { type = "TEACHER" }, label = { Text("Teacher") })
        }
        if (type == "STUDENT" && students.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(students.take(20)) { s ->
              FilterChip(
                selected = pickedStudent?.id == s.id,
                onClick = { pickedStudent = s },
                label = { Text("${s.nameEn.take(12)} (${s.classLevel}-${s.section})") },
              )
            }
          }
        } else {
          OutlinedTextField(manualName, { manualName = it }, label = { Text("Applicant Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        OutlinedTextField(fromDate, { fromDate = it }, label = { Text("From (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(toDate, { toDate = it }, label = { Text("To (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(reason, { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
      }
    },
    confirmButton = {
      val name = if (type == "STUDENT" && pickedStudent != null) pickedStudent!!.nameEn else manualName
      Button(
        enabled = name.isNotBlank() && reason.isNotBlank(),
        onClick = {
          onSave(
            LeaveRequest(
              applicantType = type,
              applicantId = if (type == "STUDENT") pickedStudent?.id.orEmpty() else "",
              applicantName = name,
              classLevel = if (type == "STUDENT") pickedStudent?.classLevel ?: 6L else 0L,
              section = if (type == "STUDENT") pickedStudent?.section ?: "A" else "ALL",
              fromDate = fromDate.ifBlank { today },
              toDate = toDate.ifBlank { today },
              reason = reason,
            )
          )
        },
      ) { Text(biText(language, "জমা দিন", "Submit")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}

@Composable
private fun AddConductDialog(
  language: AppLanguage,
  students: List<Student>,
  recorder: String,
  onDismiss: () -> Unit,
  onSave: (ConductLog) -> Unit,
) {
  val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  var logType by remember { mutableStateOf("MERIT") }
  var pickedStudent by remember { mutableStateOf(students.firstOrNull()) }
  var manualName by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  var details by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "আচরণ/কাউন্সেলিং নোট", "Add Conduct Note")) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("MERIT", "WARNING", "ACHIEVEMENT", "MEETING")) { t ->
            FilterChip(selected = logType == t, onClick = { logType = t }, label = { Text(t) })
          }
        }
        if (students.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(students.take(20)) { s ->
              FilterChip(
                selected = pickedStudent?.id == s.id,
                onClick = { pickedStudent = s },
                label = { Text("${s.nameEn.take(12)} (${s.classLevel}-${s.section})") },
              )
            }
          }
        } else {
          OutlinedTextField(manualName, { manualName = it }, label = { Text("Student Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        OutlinedTextField(title, { title = it }, label = { Text("Title / Summary") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(details, { details = it }, label = { Text("Counseling / Meeting Notes") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
      }
    },
    confirmButton = {
      val s = pickedStudent
      val name = s?.nameEn ?: manualName
      Button(
        enabled = name.isNotBlank() && title.isNotBlank(),
        onClick = {
          onSave(
            ConductLog(
              studentId = s?.id ?: "manual",
              studentName = name,
              classLevel = s?.classLevel ?: 6L,
              section = s?.section ?: "A",
              logType = logType,
              title = title,
              details = details,
              dateKey = today,
              recordedBy = recorder.ifBlank { "Teacher" },
            )
          )
        },
      ) { Text(biText(language, "সংরক্ষণ", "Save")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}
