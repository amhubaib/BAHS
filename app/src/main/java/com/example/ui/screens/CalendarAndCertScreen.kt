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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WorkspacePremium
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
import com.example.data.model.CalendarEvent
import com.example.data.model.IssuedCertificate
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrimsonRed
import com.example.util.ExtendedPdfExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun CalendarAndCertScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onBack: () -> Unit,
  students: List<Student>,
  calendarState: UiState<List<CalendarEvent>>,
  certificatesState: UiState<List<IssuedCertificate>>,
  onAddEvent: (CalendarEvent, () -> Unit) -> Unit,
  onDeleteEvent: (String) -> Unit,
  onIssueCert: (IssuedCertificate, (IssuedCertificate) -> Unit) -> Unit,
  onDeleteCert: (String) -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var tab by remember { mutableIntStateOf(0) }
  var showAddEvent by remember { mutableStateOf(false) }
  var showIssueCert by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      SchoolBrandHeader(
        language = language,
        title = biText(language, "ক্যালেন্ডার ও সনদপত্র", "Calendar & Certificates"),
        subtitle = biText(language, "পরীক্ষার কাউন্টডাউন, ছুটি ও TC/প্রশংসাপত্র", "Holidays, exams & official certificates"),
        onToggleLanguage = onToggleLanguage,
        onBack = onBack,
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { if (tab == 0) showAddEvent = true else showIssueCert = true },
        containerColor = AcademicNavy,
        contentColor = Color.White,
        modifier = Modifier.testTag("add_calendar_cert_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = biText(language, "যোগ করুন", "Add"))
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      TabRow(selectedTabIndex = tab) {
        Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(biText(language, "ক্যালেন্ডার", "Calendar")) })
        Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(biText(language, "সনদপত্র (TC)", "Certificates")) })
      }

      if (tab == 0) {
        when (calendarState) {
          UiState.Loading -> LoadingStateBox(biText(language, "লোড হচ্ছে...", "Loading calendar..."))
          is UiState.Error -> ErrorStateCard(calendarState.message)
          is UiState.Success -> {
            val events = calendarState.data.sortedBy { it.dateKey }
            val nextExam = findNextExamEvent(events)
            if (nextExam != null) {
              Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(16.dp),
                color = AcademicNavy,
                border = BorderStroke(1.5.dp, CrestGold),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    biText(language, "আসন্ন পরীক্ষার কাউন্টডাউন", "Next Exam Countdown"),
                    style = MaterialTheme.typography.labelMedium,
                    color = CrestGold,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    "${nextExam.first.titleEn} — ${nextExam.second} ${biText(language, "দিন বাকি", "days left")}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(nextExam.first.dateKey, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                }
              }
            }

            ExportActionBar(
              language = language,
              pdfLabelBn = "ক্যালেন্ডার PDF",
              pdfLabelEn = "Calendar PDF",
              onDownloadPdf = {
                ExtendedPdfExporter.exportCalendarPdf(context, events)
                  .onSuccess { onMessage("Saved PDF: $it") }
                  .onFailure { onMessage("PDF failed: ${it.message}") }
              },
            )

            if (events.isEmpty()) {
              EmptyStateCard(
                title = biText(language, "কোনো ইভেন্ট নেই", "No calendar events"),
                message = biText(language, "পরীক্ষার তারিখ, ছুটি বা ক্রীড়া অনুষ্ঠান যোগ করতে + ট্যাপ করুন।", "Tap + to add exams, holidays, or meetings."),
                icon = Icons.Filled.CalendarMonth,
              )
            } else {
              LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(events, key = { it.id }) { ev ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                  ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                          StatusPill(text = ev.eventType, positive = ev.eventType != "EXAM")
                          Text(ev.dateKey, style = MaterialTheme.typography.labelSmall, color = AcademicNavy, fontWeight = FontWeight.Bold)
                        }
                        Text(if (language == AppLanguage.BN) ev.titleBn else ev.titleEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (ev.details.isNotBlank()) Text(ev.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      IconButton(onClick = { onDeleteEvent(ev.id) }) {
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
      } else {
        when (certificatesState) {
          UiState.Loading -> LoadingStateBox(biText(language, "লোড হচ্ছে...", "Loading certificates..."))
          is UiState.Error -> ErrorStateCard(certificatesState.message)
          is UiState.Success -> {
            val certs = certificatesState.data.sortedByDescending { it.issuedDate }
            if (certs.isEmpty()) {
              EmptyStateCard(
                title = biText(language, "কোনো সনদপত্র ইস্যু করা হয়নি", "No certificates issued"),
                message = biText(language, "প্রশংসাপত্র, ছাড়পত্র (TC) বা চারিত্রিক সনদ তৈরি করতে + ট্যাপ করুন।", "Tap + to generate serial-numbered Testimonial, TC, or Character Certificate PDFs."),
                icon = Icons.Filled.WorkspacePremium,
              )
            } else {
              LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(certs, key = { it.id }) { cert ->
                  val stu = students.firstOrNull { it.id == cert.studentId }
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                  ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${cert.certType} • ${cert.serialNo}", style = MaterialTheme.typography.labelMedium, color = AcademicNavy, fontWeight = FontWeight.Bold)
                        Text(cert.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Class ${cert.classLevel}-${cert.section} • Roll ${cert.rollNumber} • ${cert.issuedDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      IconButton(onClick = {
                        ExtendedPdfExporter.exportCertificatePdf(context, cert, stu)
                          .onSuccess { onMessage("Saved PDF: $it") }
                          .onFailure { onMessage("PDF failed: ${it.message}") }
                      }) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Download Certificate PDF", tint = AcademicNavy)
                      }
                      IconButton(onClick = { onDeleteCert(cert.id) }) {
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

  if (showAddEvent) {
    AddEventDialog(language, { showAddEvent = false }) { ev ->
      onAddEvent(ev) { showAddEvent = false }
    }
  }

  if (showIssueCert) {
    IssueCertDialog(language, students, { showIssueCert = false }) { draft ->
      onIssueCert(draft) { created ->
        showIssueCert = false
        val stu = students.firstOrNull { it.id == created.studentId }
        ExtendedPdfExporter.exportCertificatePdf(context, created, stu)
          .onSuccess { onMessage("Certificate PDF saved: $it") }
          .onFailure { onMessage("PDF failed: ${it.message}") }
      }
    }
  }
}

fun findNextExamEvent(events: List<CalendarEvent>): Pair<CalendarEvent, Long>? {
  val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  val now = fmt.parse(fmt.format(Date()))?.time ?: return null
  return events
    .filter { it.eventType == "EXAM" }
    .mapNotNull { ev ->
      val d = runCatching { fmt.parse(ev.dateKey) }.getOrNull() ?: return@mapNotNull null
      val diffDays = TimeUnit.MILLISECONDS.toDays(d.time - now)
      if (diffDays >= 0) ev to diffDays else null
    }
    .minByOrNull { it.second }
}

@Composable
private fun AddEventDialog(
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSave: (CalendarEvent) -> Unit,
) {
  val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  var type by remember { mutableStateOf("EXAM") }
  var titleEn by remember { mutableStateOf("") }
  var titleBn by remember { mutableStateOf("") }
  var dateKey by remember { mutableStateOf(today) }
  var details by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "নতুন ইভেন্ট যোগ করুন", "Add Calendar Event")) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("EXAM", "HOLIDAY", "MEETING", "SPORTS", "OTHER")) { t ->
            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
          }
        }
        OutlinedTextField(titleEn, { titleEn = it }, label = { Text("Title (English)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(titleBn, { titleBn = it }, label = { Text("শিরোনাম (বাংলা)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(dateKey, { dateKey = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(details, { details = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
      }
    },
    confirmButton = {
      Button(
        enabled = titleEn.isNotBlank() || titleBn.isNotBlank(),
        onClick = {
          onSave(CalendarEvent(titleBn = titleBn, titleEn = titleEn, dateKey = dateKey.ifBlank { today }, eventType = type, details = details))
        },
      ) { Text(biText(language, "সংরক্ষণ", "Save")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}

@Composable
private fun IssueCertDialog(
  language: AppLanguage,
  students: List<Student>,
  onDismiss: () -> Unit,
  onIssue: (IssuedCertificate) -> Unit,
) {
  var type by remember { mutableStateOf("TESTIMONIAL") }
  var picked by remember { mutableStateOf(students.firstOrNull()) }
  var manualName by remember { mutableStateOf("") }
  var remarks by remember { mutableStateOf("Good moral character and sincere student.") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "সনদপত্র তৈরি ও PDF", "Issue Certificate PDF")) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("TESTIMONIAL", "TC", "CHARACTER")) { t ->
            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
          }
        }
        if (students.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(students.take(25)) { s ->
              FilterChip(selected = picked?.id == s.id, onClick = { picked = s }, label = { Text("${s.nameEn.take(12)} (${s.classLevel}-${s.section})") })
            }
          }
        } else {
          OutlinedTextField(manualName, { manualName = it }, label = { Text("Student Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        OutlinedTextField(remarks, { remarks = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
      }
    },
    confirmButton = {
      val s = picked
      val name = s?.nameEn ?: manualName
      Button(
        enabled = name.isNotBlank(),
        onClick = {
          onIssue(
            IssuedCertificate(
              certType = type,
              studentId = s?.id ?: "manual",
              studentName = name,
              classLevel = s?.classLevel ?: 10L,
              section = s?.section ?: "A",
              rollNumber = s?.rollNumber ?: 1L,
              remarks = remarks,
            )
          )
        },
      ) { Text(biText(language, "ইস্যু ও PDF", "Issue & PDF")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}
