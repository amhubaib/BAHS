package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatClassName
import com.example.core.formatNum
import com.example.core.formatSectionShort
import com.example.data.model.ClassRoutineItem
import com.example.data.model.HomeworkItem
import com.example.data.model.Teacher
import com.example.data.model.UiState
import com.example.domain.NctbCurriculum
import com.example.domain.RoutineSubstitutionEngine
import com.example.ui.components.ClassSectionFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.SoftBlueDark
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftGreenBorder
import com.example.ui.theme.SoftGreenDark
import com.example.ui.theme.SoftGreenPrimary
import com.example.ui.theme.SoftGreenSurface
import com.example.ui.theme.SoftRedBorder
import com.example.ui.theme.SoftRedDark
import com.example.ui.theme.SoftRedSurface
import com.example.ui.theme.SoftYellowBorder
import com.example.ui.theme.SoftYellowDark
import com.example.ui.theme.SoftYellowSurface
import com.example.util.ExtendedPdfExporter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val WEEK_DAYS = SchoolConstants.WEEK_DAYS
private val PERIOD_NUMBERS = (1..7).toList()

private fun todaySchoolDay(): String {
  return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
    Calendar.SUNDAY -> "SUN"
    Calendar.MONDAY -> "MON"
    Calendar.TUESDAY -> "TUE"
    Calendar.WEDNESDAY -> "WED"
    Calendar.THURSDAY -> "THU"
    else -> "SUN"
  }
}

@Composable
fun RoutineAndHomeworkScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onBack: () -> Unit,
  routinesState: UiState<List<ClassRoutineItem>>,
  homeworkState: UiState<List<HomeworkItem>>,
  teachers: List<Teacher> = emptyList(),
  authorName: String,
  onAddRoutine: (ClassRoutineItem, () -> Unit) -> Unit,
  onToggleSubstitution: (ClassRoutineItem, Boolean, String) -> Unit,
  onDeleteRoutine: (String) -> Unit,
  onAddHomework: (HomeworkItem, () -> Unit) -> Unit,
  onDeleteHomework: (String) -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var tab by remember { mutableIntStateOf(0) }
  var selectedClass by remember { mutableStateOf<Int?>(null) }
  var selectedSection by remember { mutableStateOf<String?>(null) }
  var selectedDay by remember { mutableStateOf<String?>(null) }
  var absentDay by remember { mutableStateOf(todaySchoolDay()) }
  var absentTeacherIds by remember { mutableStateOf(setOf<String>()) }

  var showAddRoutine by remember { mutableStateOf(false) }
  var presetPeriod by remember { mutableIntStateOf(1) }
  var presetDay by remember { mutableStateOf("SUN") }
  var showAddHomework by remember { mutableStateOf(false) }
  var subDialogItem by remember { mutableStateOf<ClassRoutineItem?>(null) }

  val allRoutines = (routinesState as? UiState.Success)?.data.orEmpty()

  Scaffold(
    topBar = {
      SchoolBrandHeader(
        language = language,
        title = biText(language, "৭ পিরিয়ড রুটিন ও বদলি সাজেশন", "7-Period Routine & Subs"),
        subtitle = biText(language, "বিষয় ও শিক্ষকভিত্তিক সময়সূচি ও বাড়ির কাজ", "Subject/Teacher timetable, absent gaps & homework"),
        onToggleLanguage = onToggleLanguage,
        onBack = onBack,
      )
    },
    floatingActionButton = {
      if (tab == 0 || tab == 2) {
        FloatingActionButton(
          onClick = {
            if (tab == 0) {
              presetDay = selectedDay ?: "SUN"
              presetPeriod = 1
              showAddRoutine = true
            } else {
              showAddHomework = true
            }
          },
          containerColor = SoftGreenPrimary,
          contentColor = CleanWhite,
          modifier = Modifier.testTag("add_routine_hw_fab"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = biText(language, "যোগ করুন", "Add"))
        }
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      TabRow(selectedTabIndex = tab) {
        Tab(
          selected = tab == 0,
          onClick = { tab = 0 },
          text = { Text(biText(language, "৭ পিরিয়ড রুটিন", "Routine (7P)"), maxLines = 1) },
          modifier = Modifier.testTag("routine_tab_timetable"),
        )
        Tab(
          selected = tab == 1,
          onClick = { tab = 1 },
          text = { Text(biText(language, "বদলি সাজেশন", "Absent & Sub"), maxLines = 1) },
          modifier = Modifier.testTag("routine_tab_substitution"),
        )
        Tab(
          selected = tab == 2,
          onClick = { tab = 2 },
          text = { Text(biText(language, "বাড়ির কাজ", "Homework"), maxLines = 1) },
          modifier = Modifier.testTag("routine_tab_homework"),
        )
      }

      when (tab) {
        0 -> {
          Spacer(Modifier.height(6.dp))
          ClassSectionFilterBar(
            language = language,
            selectedClass = selectedClass,
            onSelectClass = { selectedClass = it },
            selectedSection = selectedSection,
            onSelectSection = { selectedSection = it },
          )

          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            item {
              FilterChip(
                selected = selectedDay == null,
                onClick = { selectedDay = null },
                label = { Text(biText(language, "সব দিন", "All Days")) },
              )
            }
            items(WEEK_DAYS) { day ->
              FilterChip(
                selected = selectedDay == day,
                onClick = { selectedDay = day },
                label = { Text(day) },
              )
            }
          }

          when (routinesState) {
            UiState.Loading -> LoadingStateBox(biText(language, "রুটিন লোড হচ্ছে...", "Loading routine..."))
            is UiState.Error -> ErrorStateCard(routinesState.message)
            is UiState.Success -> {
              val filtered = routinesState.data.filter { item ->
                (selectedClass == null || item.classLevel.toInt() == selectedClass) &&
                  (selectedSection == null || item.section == selectedSection) &&
                  (selectedDay == null || item.dayOfWeek == selectedDay)
              }.sortedWith(compareBy({ WEEK_DAYS.indexOf(it.dayOfWeek) }, { it.periodNumber }))

              ExportActionBar(
                language = language,
                pdfLabelBn = "রুটিন PDF ডাউনলোড",
                pdfLabelEn = "Download Routine PDF",
                onDownloadPdf = {
                  val label = "${selectedClass?.let { "C$it" } ?: "All"}_${selectedSection ?: "All"}_${selectedDay ?: "All"}"
                  ExtendedPdfExporter.exportRoutinePdf(context, filtered, label)
                    .onSuccess { onMessage("Saved PDF: $it") }
                    .onFailure { onMessage("PDF failed: ${it.message}") }
                },
              )

              val show7PeriodGrid = selectedClass != null && selectedSection != null && selectedDay != null
              if (show7PeriodGrid) {
                val byPeriod = filtered.associateBy { it.periodNumber.toInt() }
                LazyColumn(
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  items(PERIOD_NUMBERS, key = { it }) { periodNo ->
                    val slotTime = SchoolConstants.PERIOD_SLOTS[periodNo] ?: ""
                    val entry = byPeriod[periodNo]
                    if (entry != null) {
                      RoutinePeriodCard(
                        language = language,
                        item = entry,
                        onSub = { subDialogItem = entry },
                        onDelete = { onDeleteRoutine(entry.id) },
                      )
                    } else {
                      Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SoftYellowSurface.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, SoftYellowBorder),
                        modifier = Modifier
                          .fillMaxWidth()
                          .clickable {
                            presetDay = selectedDay ?: "SUN"
                            presetPeriod = periodNo
                            showAddRoutine = true
                          },
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                          Column {
                            Text(
                              "${biText(language, "পিরিয়ড", "Period")} ${formatNum(language, periodNo)} • $slotTime",
                              style = MaterialTheme.typography.labelMedium,
                              fontWeight = FontWeight.Bold,
                              color = SoftYellowDark,
                            )
                            Text(
                              biText(language, "ফাঁকা পিরিয়ড — ট্যাপ করে বিষয় ও শিক্ষক যোগ করুন", "Empty slot — tap to assign subject & teacher"),
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                          Icon(Icons.Filled.Add, contentDescription = "Add period", tint = SoftYellowDark)
                        }
                      }
                    }
                  }
                  item { Spacer(Modifier.height(72.dp)) }
                }
              } else if (filtered.isEmpty()) {
                EmptyStateCard(
                  title = biText(language, "কোনো রুটিন নেই", "No routine periods"),
                  message = biText(
                    language,
                    "শ্রেণি, শাখা ও দিন বেছে ৭টি পিরিয়ডের স্লট দেখুন অথবা + বাটনে ট্যাপ করুন।",
                    "Select a Class, Section & Day to fill all 7 period slots, or tap +.",
                  ),
                  icon = Icons.Filled.Schedule,
                )
              } else {
                LazyColumn(
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  items(filtered, key = { it.id }) { item ->
                    RoutinePeriodCard(
                      language = language,
                      item = item,
                      onSub = { subDialogItem = item },
                      onDelete = { onDeleteRoutine(item.id) },
                    )
                  }
                  item { Spacer(Modifier.height(72.dp)) }
                }
              }
            }
          }
        }

        1 -> AbsentSubstitutionTab(
          language = language,
          day = absentDay,
          onSelectDay = { absentDay = it },
          teachers = teachers,
          routines = allRoutines,
          absentTeacherIds = absentTeacherIds,
          onToggleAbsentTeacher = { id ->
            absentTeacherIds = if (id in absentTeacherIds) absentTeacherIds - id else absentTeacherIds + id
          },
          onAssignSub = { routine, teacherName ->
            onToggleSubstitution(routine, true, teacherName)
          },
          onClearSub = { routine ->
            onToggleSubstitution(routine, false, "")
          },
          onDownloadPdf = { gapSuggestions ->
            val absentNames = teachers.filter { it.id in absentTeacherIds }.map { it.nameEn.ifBlank { it.nameBn } }
            val rows = gapSuggestions.map { g ->
              val r = g.routine
              val suggestedText = g.freeTeachers.take(4).joinToString(", ") { s ->
                val tag = if (s.subjectMatch) "*" else ""
                "${s.displayName}$tag(${s.classesThatDay}c)"
              }.ifBlank { "No free teacher" }
              listOf(
                "P${r.periodNumber}",
                r.timeSlot,
                "${r.classLevel}-${r.section}",
                r.subjectName,
                r.teacherName,
                suggestedText,
                if (r.substituted && r.substituteTeacher.isNotBlank()) r.substituteTeacher else "-",
              )
            }
            ExtendedPdfExporter.exportSubstitutionPlanPdf(context, absentDay, absentNames, rows)
              .onSuccess { onMessage("Saved PDF: $it") }
              .onFailure { onMessage("PDF failed: ${it.message}") }
          },
        )

        2 -> {
          Spacer(Modifier.height(6.dp))
          ClassSectionFilterBar(
            language = language,
            selectedClass = selectedClass,
            onSelectClass = { selectedClass = it },
            selectedSection = selectedSection,
            onSelectSection = { selectedSection = it },
          )
          when (homeworkState) {
            UiState.Loading -> LoadingStateBox(biText(language, "বাড়ির কাজ লোড হচ্ছে...", "Loading homework..."))
            is UiState.Error -> ErrorStateCard(homeworkState.message)
            is UiState.Success -> {
              val filtered = homeworkState.data.filter { item ->
                (selectedClass == null || item.classLevel.toInt() == selectedClass) &&
                  (selectedSection == null || item.section == selectedSection)
              }.sortedByDescending { it.dueDate }

              ExportActionBar(
                language = language,
                pdfLabelBn = "বাড়ির কাজ PDF",
                pdfLabelEn = "Download Homework PDF",
                onDownloadPdf = {
                  ExtendedPdfExporter.exportHomeworkPdf(context, filtered, "Class ${selectedClass ?: "All"}")
                    .onSuccess { onMessage("Saved PDF: $it") }
                    .onFailure { onMessage("PDF failed: ${it.message}") }
                },
              )

              if (filtered.isEmpty()) {
                EmptyStateCard(
                  title = biText(language, "কোনো বাড়ির কাজ নেই", "No homework assigned"),
                  message = biText(language, "নতুন অ্যাসাইনমেন্ট যোগ করতে + বাটনে ট্যাপ করুন।", "Tap + to post a homework assignment."),
                  icon = Icons.Filled.Assignment,
                )
              } else {
                LazyColumn(
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  items(filtered, key = { it.id }) { hw ->
                    Surface(
                      shape = RoundedCornerShape(16.dp),
                      color = MaterialTheme.colorScheme.surface,
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.Top,
                      ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                          Text(
                            "${formatClassName(language, hw.classLevel.toInt())} (${formatSectionShort(language, hw.section)}) • ${hw.subjectName} • Due: ${hw.dueDate}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftBlueDark,
                            fontWeight = FontWeight.Bold,
                          )
                          Text(hw.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                          if (hw.details.isNotBlank()) {
                            Text(hw.details, style = MaterialTheme.typography.bodySmall)
                          }
                          Text(
                            "Assigned by ${hw.assignedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        IconButton(onClick = { onDeleteHomework(hw.id) }) {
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
  }

  if (showAddRoutine) {
    AddRoutineDialog(
      language = language,
      defaultClass = selectedClass ?: 6,
      defaultSection = selectedSection ?: "A",
      defaultDay = presetDay,
      defaultPeriod = presetPeriod,
      teachers = teachers,
      allRoutines = allRoutines,
      onDismiss = { showAddRoutine = false },
      onSave = { item -> onAddRoutine(item) { showAddRoutine = false } },
    )
  }

  if (showAddHomework) {
    AddHomeworkDialog(
      language = language,
      defaultClass = selectedClass ?: 6,
      defaultSection = selectedSection ?: "A",
      authorName = authorName,
      onDismiss = { showAddHomework = false },
      onSave = { item -> onAddHomework(item) { showAddHomework = false } },
    )
  }

  subDialogItem?.let { item ->
    var subName by remember(item.id) { mutableStateOf(item.substituteTeacher) }
    val freeSuggestions = remember(item, teachers, allRoutines) {
      val busyIds = allRoutines
        .filter { it.dayOfWeek == item.dayOfWeek && it.periodNumber == item.periodNumber }
        .map { it.teacherName.trim().lowercase() }
        .toSet()
      teachers.filter { t ->
        !t.staffType.equals("STAFF", ignoreCase = true) &&
          t.nameEn.trim().lowercase() !in busyIds &&
          t.nameBn.trim().lowercase() !in busyIds
      }
    }
    AlertDialog(
      onDismissRequest = { subDialogItem = null },
      title = { Text(biText(language, "প্রক্সি শিক্ষক নির্ধারণ", "Assign Substitute Teacher")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "${item.dayOfWeek} • P${item.periodNumber} • ${item.subjectName} (Class ${item.classLevel}-${item.section})",
            style = MaterialTheme.typography.bodySmall,
            color = SoftBlueDark,
            fontWeight = FontWeight.SemiBold,
          )
          if (freeSuggestions.isNotEmpty()) {
            Text(
              biText(language, "ফাঁকা শিক্ষক সাজেশন:", "Free Teachers:"),
              style = MaterialTheme.typography.labelMedium,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(freeSuggestions, key = { it.id }) { t ->
                val label = t.nameEn.ifBlank { t.nameBn }
                FilterChip(
                  selected = subName == label,
                  onClick = { subName = label },
                  label = { Text(label) },
                )
              }
            }
          }
          OutlinedTextField(
            value = subName,
            onValueChange = { subName = it },
            label = { Text(biText(language, "বিকল্প শিক্ষকের নাম", "Substitute Teacher Name")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          onToggleSubstitution(item, subName.isNotBlank(), subName)
          subDialogItem = null
        }) { Text(biText(language, "সংরক্ষণ", "Save")) }
      },
      dismissButton = {
        TextButton(onClick = {
          onToggleSubstitution(item, false, "")
          subDialogItem = null
        }) { Text(biText(language, "প্রক্সি বাতিল", "Clear Sub")) }
      },
    )
  }
}

@Composable
private fun RoutinePeriodCard(
  language: AppLanguage,
  item: ClassRoutineItem,
  onSub: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (item.substituted) SoftRedSurface.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, if (item.substituted) SoftRedBorder else SoftBlueBorder.copy(alpha = 0.8f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SoftBlueSurface,
        border = BorderStroke(0.8.dp, SoftBlueBorder),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            "P${item.periodNumber}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SoftBlueDark,
          )
          Text(item.dayOfWeek, style = MaterialTheme.typography.labelSmall, color = SoftBlueDark)
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(item.timeSlot, style = MaterialTheme.typography.labelSmall, color = SoftBlueDark, fontWeight = FontWeight.SemiBold)
          if (item.substituted) {
            StatusPill(text = "SUB", positive = false)
          }
        }
        Text(item.subjectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val teacherLine = if (item.substituted && item.substituteTeacher.isNotBlank()) {
          "${item.substituteTeacher} (Sub for ${item.teacherName})"
        } else item.teacherName.ifBlank { biText(language, "শিক্ষক নির্ধারিত নয়", "Unassigned") }
        Text(
          "${formatClassName(language, item.classLevel.toInt())} (${formatSectionShort(language, item.section)}) • Room ${item.roomNumber.ifBlank { "-" }} • $teacherLine",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onSub) {
        Icon(Icons.Filled.SwapHoriz, contentDescription = "Substitution", tint = AcademicNavy)
      }
      IconButton(onClick = onDelete) {
        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
      }
    }
  }
}

@Composable
private fun AbsentSubstitutionTab(
  language: AppLanguage,
  day: String,
  onSelectDay: (String) -> Unit,
  teachers: List<Teacher>,
  routines: List<ClassRoutineItem>,
  absentTeacherIds: Set<String>,
  onToggleAbsentTeacher: (String) -> Unit,
  onAssignSub: (ClassRoutineItem, String) -> Unit,
  onClearSub: (ClassRoutineItem) -> Unit,
  onDownloadPdf: (List<com.example.domain.GapPeriodSuggestion>) -> Unit,
) {
  val teachingStaff = remember(teachers) {
    teachers.filter { !it.staffType.equals("STAFF", ignoreCase = true) }
  }
  val suggestions = remember(routines, teachers, day, absentTeacherIds) {
    RoutineSubstitutionEngine.computeSuggestions(routines, teachers, day, absentTeacherIds)
  }
  val coveredCount = suggestions.count { it.routine.substituted && it.routine.substituteTeacher.isNotBlank() }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftBlueSurface,
        border = BorderStroke(1.dp, SoftBlueBorder),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            biText(language, "অনুপস্থিত শিক্ষক ও বদলি সাজেশন", "Absent Teacher & Free-Period Suggester"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SoftBlueDark,
          )
          Text(
            biText(
              language,
              "দিন ও অনুপস্থিত শিক্ষক নির্বাচন করুন — কোন পিরিয়ড গ্যাপ যাচ্ছে এবং ওই পিরিয়ডে কোন শিক্ষকের ক্লাস নেই তা স্বয়ংক্রিয়ভাবে দেখাবে।",
              "Select the day and absent teacher(s) to see every gap period and ranked free teachers who have no class during that exact period.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(WEEK_DAYS) { d ->
              FilterChip(
                selected = day == d,
                onClick = { onSelectDay(d) },
                label = { Text(d) },
              )
            }
          }
        }
      }
    }

    item {
      Text(
        biText(language, "আজ অনুপস্থিত শিক্ষক নির্বাচন করুন:", "Mark Absent Teacher(s):"),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    if (teachingStaff.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "শিক্ষক তালিকা খালি", "No teachers added yet"),
          message = biText(
            language,
            "প্রথমে নোটিশ/শিক্ষক সেকশনে শিক্ষকদের যুক্ত করুন ও ৭ পিরিয়ড রুটিন পূরণ করুন।",
            "Add teachers in Notices & Staff and assign them to the 7-period routine first.",
          ),
          icon = Icons.Filled.PersonOff,
        )
      }
    } else {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(teachingStaff, key = { it.id }) { t ->
            val isAbs = t.id in absentTeacherIds
            FilterChip(
              selected = isAbs,
              onClick = { onToggleAbsentTeacher(t.id) },
              label = { Text(biText(language, t.nameBn.ifBlank { t.nameEn }, t.nameEn.ifBlank { t.nameBn })) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SoftRedSurface,
                selectedLabelColor = SoftRedDark,
              ),
              leadingIcon = if (isAbs) {
                { Icon(Icons.Filled.PersonOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = SoftRedDark) }
              } else null,
            )
          }
        }
      }
    }

    // KPI summary row
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = SoftRedSurface,
          border = BorderStroke(0.8.dp, SoftRedBorder),
        ) {
          Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(biText(language, "অনুপস্থিত", "Absent"), style = MaterialTheme.typography.labelSmall, color = SoftRedDark)
            Text(formatNum(language, absentTeacherIds.size), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SoftRedDark)
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = SoftYellowSurface,
          border = BorderStroke(0.8.dp, SoftYellowBorder),
        ) {
          Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(biText(language, "গ্যাপ পিরিয়ড", "Gap Periods"), style = MaterialTheme.typography.labelSmall, color = SoftYellowDark)
            Text(formatNum(language, suggestions.size), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SoftYellowDark)
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = SoftGreenSurface,
          border = BorderStroke(0.8.dp, SoftGreenBorder),
        ) {
          Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(biText(language, "কভার করা", "Covered"), style = MaterialTheme.typography.labelSmall, color = SoftGreenDark)
            Text(formatNum(language, coveredCount), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SoftGreenDark)
          }
        }
      }
    }

    if (absentTeacherIds.isNotEmpty() && suggestions.isNotEmpty()) {
      item {
        ExportActionBar(
          language = language,
          pdfLabelBn = "বদলি সাজেশন PDF",
          pdfLabelEn = "Substitution Plan PDF",
          modifier = Modifier.padding(0.dp),
          onDownloadPdf = { onDownloadPdf(suggestions) },
        )
      }
    }

    if (absentTeacherIds.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "কোনো শিক্ষক অনুপস্থিত নির্বাচিত হননি", "No absent teacher selected"),
          message = biText(
            language,
            "উপরের তালিকা থেকে এক বা একাধিক অনুপস্থিত শিক্ষক সিলেক্ট করুন।",
            "Tap one or more teachers above to detect gap periods and free teacher suggestions.",
          ),
          icon = Icons.Filled.CheckCircle,
        )
      }
    } else if (suggestions.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "$day দিনে কোনো গ্যাপ পিরিয়ড নেই", "No gap periods on $day"),
          message = biText(
            language,
            "নির্বাচিত শিক্ষকদের $day দিনে কোনো নির্ধারিত ক্লাস রুটিনে নেই।",
            "Selected absent teacher(s) have no scheduled routine periods on $day.",
          ),
          icon = Icons.Filled.CheckCircle,
        )
      }
    } else {
      items(suggestions, key = { it.routine.id }) { gap ->
        val r = gap.routine
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = CleanWhite,
          border = BorderStroke(1.dp, if (r.substituted) SoftGreenBorder else SoftRedBorder),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "${biText(language, "পিরিয়ড", "Period")} ${formatNum(language, r.periodNumber)} (${r.timeSlot}) • ${formatClassName(language, r.classLevel.toInt())} (${formatSectionShort(language, r.section)})",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (r.substituted) SoftGreenDark else SoftRedDark,
                )
                Text(
                  "${r.subjectName} — ${biText(language, "অনুপস্থিত", "Absent")}: ${r.teacherName}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              StatusPill(
                text = if (r.substituted) biText(language, "নির্ধারিত", "Covered") else biText(language, "গ্যাপ", "GAP"),
                positive = r.substituted,
              )
            }

            if (r.substituted && r.substituteTeacher.isNotBlank()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  "${biText(language, "নির্ধারিত বদলি শিক্ষক", "Assigned Sub")}: ${r.substituteTeacher}",
                  style = MaterialTheme.typography.bodySmall,
                  color = SoftGreenDark,
                  fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = { onClearSub(r) }) {
                  Text(biText(language, "বাতিল", "Clear"), color = SoftRedDark)
                }
              }
            }

            Text(
              biText(language, "এই পিরিয়ডে ফাঁকা শিক্ষক সাজেশন:", "Free teachers available this period:"),
              style = MaterialTheme.typography.labelMedium,
              color = SoftBlueDark,
              fontWeight = FontWeight.SemiBold,
            )

            if (gap.freeTeachers.isEmpty()) {
              Text(
                biText(language, "এই পিরিয়ডে কোনো ফাঁকা শিক্ষক পাওয়া যায়নি।", "All other teachers are busy during this period."),
                style = MaterialTheme.typography.bodySmall,
                color = SoftRedDark,
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                gap.freeTeachers.take(6).forEach { cand ->
                  val isAssigned = r.substituted && r.substituteTeacher.equals(cand.displayName, ignoreCase = true)
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAssigned) SoftGreenSurface else if (cand.subjectMatch) SoftGreenSurface.copy(alpha = 0.55f) else SoftBlueSurface.copy(alpha = 0.55f),
                    border = BorderStroke(0.8.dp, if (cand.subjectMatch || isAssigned) SoftGreenBorder else SoftBlueBorder),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          biText(language, cand.teacher.nameBn.ifBlank { cand.displayName }, cand.displayName),
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                          if (cand.subjectMatch) {
                            Text(
                              biText(language, "একই বিষয়", "Subject Match"),
                              style = MaterialTheme.typography.labelSmall,
                              color = SoftGreenDark,
                              fontWeight = FontWeight.Bold,
                            )
                          }
                          Text(
                            "${biText(language, "আজকের ক্লাস", "Today")}: ${formatNum(language, cand.classesThatDay)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftBlueDark,
                          )
                          if (!cand.isTeachingStaff) {
                            Text("STAFF", style = MaterialTheme.typography.labelSmall, color = SoftYellowDark)
                          }
                        }
                      }
                      OutlinedButton(
                        onClick = { onAssignSub(r, cand.displayName) },
                        enabled = !isAssigned,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, if (isAssigned) SoftGreenPrimary else SoftBlueBorder),
                      ) {
                        Text(
                          if (isAssigned) biText(language, "নির্ধারিত", "Assigned")
                          else biText(language, "নির্ধারণ", "Assign"),
                          style = MaterialTheme.typography.labelSmall,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
      item { Spacer(Modifier.height(32.dp)) }
    }
  }
}

@Composable
private fun AddRoutineDialog(
  language: AppLanguage,
  defaultClass: Int,
  defaultSection: String,
  defaultDay: String,
  defaultPeriod: Int,
  teachers: List<Teacher>,
  allRoutines: List<ClassRoutineItem>,
  onDismiss: () -> Unit,
  onSave: (ClassRoutineItem) -> Unit,
) {
  var cls by remember { mutableIntStateOf(defaultClass.coerceIn(6, 10)) }
  var sec by remember { mutableStateOf(defaultSection) }
  var day by remember { mutableStateOf(defaultDay) }
  var period by remember { mutableIntStateOf(defaultPeriod.coerceIn(1, 7)) }
  var timeSlot by remember { mutableStateOf(SchoolConstants.PERIOD_SLOTS[period] ?: "09:00-09:45") }
  var subject by remember { mutableStateOf("") }
  var teacher by remember { mutableStateOf("") }
  var room by remember { mutableStateOf("101") }

  val classSubjects = remember(cls) {
    val g = if (cls >= 9) "SCIENCE" else "GENERAL"
    NctbCurriculum.subjectsFor(cls, g).map { it.nameEn }.distinct()
  }
  val teachingStaff = remember(teachers) {
    teachers.filter { !it.staffType.equals("STAFF", ignoreCase = true) }
  }
  val busyConflict = remember(teacher, day, period, allRoutines, teachingStaff) {
    val matchObj = teachingStaff.firstOrNull {
      it.nameEn.equals(teacher, true) || it.nameBn.equals(teacher, true)
    }
    if (matchObj != null) RoutineSubstitutionEngine.isTeacherBusy(allRoutines, matchObj, day, period.toLong()) else null
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "রুটিন পিরিয়ড যোগ করুন (১–৭)", "Add Routine Period (1–7)")) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(biText(language, "দিন", "Day"), style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(WEEK_DAYS) { d ->
            FilterChip(selected = day == d, onClick = { day = d }, label = { Text(d) })
          }
        }

        Text(biText(language, "শ্রেণি ও শাখা", "Class & Section"), style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(SchoolConstants.CLASSES) { c ->
            FilterChip(selected = cls == c, onClick = { cls = c }, label = { Text(formatNum(language, c)) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = sec == "A", onClick = { sec = "A" }, label = { Text(biText(language, "ক (ছেলে)", "A (Boys)")) })
          FilterChip(selected = sec == "B", onClick = { sec = "B" }, label = { Text(biText(language, "খ (মেয়ে)", "B (Girls)")) })
        }

        Text(biText(language, "পিরিয়ড নম্বর (১–৭)", "Period Number (1–7)"), style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(PERIOD_NUMBERS) { p ->
            FilterChip(
              selected = period == p,
              onClick = {
                period = p
                timeSlot = SchoolConstants.PERIOD_SLOTS[p] ?: timeSlot
              },
              label = { Text("P$p") },
            )
          }
        }
        OutlinedTextField(timeSlot, { timeSlot = it }, label = { Text(biText(language, "সময়", "Time Slot")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)

        if (classSubjects.isNotEmpty()) {
          Text(biText(language, "দ্রুত বিষয় নির্বাচন", "Quick Select Subject"), style = MaterialTheme.typography.labelMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(classSubjects) { sub ->
              FilterChip(selected = subject == sub, onClick = { subject = sub }, label = { Text(sub) })
            }
          }
        }
        OutlinedTextField(subject, { subject = it }, label = { Text(biText(language, "বিষয়ের নাম", "Subject")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)

        if (teachingStaff.isNotEmpty()) {
          Text(biText(language, "শিক্ষক নির্বাচন করুন", "Select Teacher"), style = MaterialTheme.typography.labelMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(teachingStaff, key = { it.id }) { t ->
              val label = t.nameEn.ifBlank { t.nameBn }
              FilterChip(
                selected = teacher == label,
                onClick = { teacher = label },
                label = { Text(label) },
              )
            }
          }
        }
        OutlinedTextField(teacher, { teacher = it }, label = { Text(biText(language, "শিক্ষকের নাম", "Teacher")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)

        if (busyConflict != null) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = SoftRedSurface,
            border = BorderStroke(1.dp, SoftRedBorder),
          ) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Warning, contentDescription = null, tint = SoftRedDark, modifier = Modifier.size(16.dp))
              Text(
                biText(
                  language,
                  "সতর্কতা: এই শিক্ষক $day P$period-এ Class ${busyConflict.classLevel}-${busyConflict.section} (${busyConflict.subjectName}) নিচ্ছেন!",
                  "Conflict: Teacher already has Class ${busyConflict.classLevel}-${busyConflict.section} (${busyConflict.subjectName}) on $day P$period!",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = SoftRedDark,
              )
            }
          }
        }

        OutlinedTextField(room, { room = it }, label = { Text(biText(language, "রুম নম্বর", "Room No")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
      }
    },
    confirmButton = {
      Button(
        enabled = subject.isNotBlank(),
        onClick = {
          onSave(
            ClassRoutineItem(
              classLevel = cls.toLong(),
              section = sec,
              dayOfWeek = day,
              periodNumber = period.toLong(),
              timeSlot = timeSlot.ifBlank { SchoolConstants.PERIOD_SLOTS[period] ?: "09:00-09:45" },
              subjectName = subject.trim(),
              teacherName = teacher.trim(),
              roomNumber = room.trim(),
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = SoftGreenPrimary, contentColor = CleanWhite),
      ) { Text(biText(language, "সংরক্ষণ", "Save")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}

@Composable
private fun AddHomeworkDialog(
  language: AppLanguage,
  defaultClass: Int,
  defaultSection: String,
  authorName: String,
  onDismiss: () -> Unit,
  onSave: (HomeworkItem) -> Unit,
) {
  val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  var cls by remember { mutableStateOf(defaultClass.toString()) }
  var sec by remember { mutableStateOf(defaultSection) }
  var subject by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  var details by remember { mutableStateOf("") }
  var dueDate by remember { mutableStateOf(today) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "নতুন বাড়ির কাজ দিন", "Assign Homework")) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(cls, { cls = it.filter(Char::isDigit) }, label = { Text("Class (6-10)") }, modifier = Modifier.weight(1f), singleLine = true)
          FilterChip(selected = sec == "A", onClick = { sec = "A" }, label = { Text("A") })
          FilterChip(selected = sec == "B", onClick = { sec = "B" }, label = { Text("B") })
        }
        OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(details, { details = it }, label = { Text("Details / Pages") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
        OutlinedTextField(dueDate, { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
      }
    },
    confirmButton = {
      Button(
        enabled = subject.isNotBlank() && title.isNotBlank(),
        onClick = {
          onSave(
            HomeworkItem(
              classLevel = (cls.toLongOrNull() ?: 6L).coerceIn(6L, 10L),
              section = sec,
              subjectName = subject,
              title = title,
              details = details,
              dueDate = dueDate.ifBlank { today },
              assignedBy = authorName.ifBlank { "Teacher" },
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = SoftGreenPrimary, contentColor = CleanWhite),
      ) { Text(biText(language, "সংরক্ষণ", "Save")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}
