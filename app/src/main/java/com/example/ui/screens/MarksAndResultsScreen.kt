package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatClassName
import com.example.core.formatExamTerm
import com.example.core.formatGroupName
import com.example.core.formatNum
import com.example.core.formatSectionShort
import com.example.data.model.FeePayment
import com.example.data.model.MarkEntry
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.domain.NctbCurriculum
import com.example.domain.NctbSubject
import com.example.domain.SscGradingEngine
import com.example.domain.StudentResult
import com.example.ui.components.ClassSectionFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.CsvExporter
import com.example.util.ExtendedPdfExporter
import com.example.util.PdfExporter

@Composable
fun MarksAndResultsScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  studentsState: UiState<List<Student>>,
  marksState: UiState<List<MarkEntry>>,
  onSaveMark: (MarkEntry, () -> Unit) -> Unit,
  payments: List<FeePayment> = emptyList(),
  lockedClass: Int? = null,
  lockedSection: String? = null,
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val isSectionLocked = lockedClass != null && lockedSection != null
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedClass by remember(lockedClass) { mutableIntStateOf(lockedClass ?: 9) }
  var selectedSection by remember(lockedSection) { mutableStateOf(lockedSection ?: "A") }
  var selectedGroup by remember { mutableStateOf("ALL") }
  var selectedTerm by remember { mutableStateOf("ANNUAL") }
  val academicYear = 2026L

  val groups = remember(selectedClass) {
    if (selectedClass >= 9) listOf("ALL") + NctbCurriculum.groupsForClass(selectedClass)
    else NctbCurriculum.groupsForClass(selectedClass)
  }
  if (selectedGroup !in groups) selectedGroup = groups.first()

  val subjects = remember(selectedClass, selectedGroup) {
    if (selectedClass >= 9 && selectedGroup == "ALL") {
      NctbCurriculum.groupsForClass(selectedClass)
        .flatMap { NctbCurriculum.subjectsFor(selectedClass, it) }
        .distinctBy { it.code }
    } else {
      NctbCurriculum.subjectsFor(selectedClass, selectedGroup)
    }
  }
  var selectedSubjectCode by remember(subjects) { mutableStateOf(subjects.firstOrNull()?.code.orEmpty()) }
  val activeSubject = subjects.firstOrNull { it.code == selectedSubjectCode } ?: subjects.first()

  val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
  val allMarks = (marksState as? UiState.Success)?.data.orEmpty()

  val sectionStudents = remember(allStudents, selectedClass, selectedSection, selectedGroup, lockedClass, lockedSection) {
    val effCls = lockedClass ?: selectedClass
    val effSec = lockedSection ?: selectedSection
    allStudents
      .filter {
        it.classLevel.toInt() == effCls &&
          it.section.equals(effSec, true) &&
          (effCls <= 8 || selectedGroup == "ALL" || it.groupName.equals(selectedGroup, true)) &&
          it.status == "ACTIVE"
      }
      .sortedBy { it.rollNumber }
  }

  var optionalSubjectCode by remember(selectedClass, selectedGroup) { mutableStateOf<String?>(null) }
  val meritList = remember(sectionStudents, allMarks, selectedTerm, optionalSubjectCode) {
    SscGradingEngine.computeMeritList(sectionStudents, allMarks, selectedTerm, academicYear, optionalSubjectCode)
  }
  val failList = remember(meritList) { meritList.filter { !it.passedAll } }
  val analytics = remember(meritList) { SscGradingEngine.analyzeSubjects(meritList) }

  var markDialogStudent by remember { mutableStateOf<Student?>(null) }
  var bulkEntryMode by remember { mutableStateOf(false) }
  var resultDialogData by remember { mutableStateOf<StudentResult?>(null) }

  Column(modifier = Modifier.fillMaxSize()) {
    SchoolBrandHeader(
      language = language,
      title = biText(language, "নম্বর, ফলাফল ও মেধাতালিকা", "Marks, Results & Merit"),
      subtitle = "${formatExamTerm(language, selectedTerm)} • ${formatNum(language, academicYear)}",
      onToggleLanguage = onToggleLanguage,
    )

    PrimaryTabRow(selectedTabIndex = selectedTab) {
      Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(biText(language, "এন্ট্রি", "Entry"), maxLines = 1) })
      Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(biText(language, "মেধা", "Merit"), maxLines = 1) })
      Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(biText(language, "ফেল", "Fail"), maxLines = 1) })
      Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(biText(language, "বিশ্লেষণ", "Stats"), maxLines = 1) })
    }

    Spacer(Modifier.height(8.dp))

    // Term selector
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(SchoolConstants.EXAM_TERMS) { term ->
        FilterChip(
          selected = selectedTerm == term,
          onClick = { selectedTerm = term },
          label = { Text(formatExamTerm(language, term)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = AcademicNavy,
            selectedLabelColor = Color.White,
          ),
        )
      }
    }

    if (isSectionLocked && lockedClass != null && lockedSection != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = AcademicNavy.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, AcademicNavy.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      ) {
        Text(
          biText(
            language,
            "শ্রেণি শিক্ষক নির্ধারিত শাখা: ${formatClassName(language, lockedClass)} · ${formatSectionShort(language, lockedSection)}",
            "Locked Branch: ${formatClassName(language, lockedClass)} · ${formatSectionShort(language, lockedSection)}",
          ),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = AcademicNavy,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    } else {
      ClassSectionFilterBar(
        language = language,
        selectedClass = selectedClass,
        onSelectClass = { if (it != null) selectedClass = it },
        selectedSection = selectedSection,
        onSelectSection = { if (it != null) selectedSection = it },
        allowAll = false,
      )
    }

    if (selectedClass >= 9) {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(groups) { g ->
          FilterChip(
            selected = selectedGroup == g,
            onClick = { selectedGroup = g },
            label = { Text(formatGroupName(language, g)) },
          )
        }
      }
    }

    when (selectedTab) {
      0 -> {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(subjects, key = { it.code }) { sub ->
            FilterChip(
              selected = activeSubject.code == sub.code,
              onClick = { selectedSubjectCode = sub.code },
              label = { Text(biText(language, sub.nameBn, sub.nameEn)) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CrestGold.copy(alpha = 0.35f),
              ),
            )
          }
        }

        Surface(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${activeSubject.code} • Th:${activeSubject.maxTheory} MCQ:${activeSubject.maxMcq}" +
                if (activeSubject.hasPractical) " Pr:${activeSubject.maxPractical}" else "",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
            if (sectionStudents.isNotEmpty()) {
              TextButton(onClick = {
                bulkEntryMode = true
                markDialogStudent = sectionStudents.first()
              }) {
                Text(biText(language, "দ্রুত কিপ্যাড", "Quick Bulk"), fontWeight = FontWeight.Bold)
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              val groupLabel = formatGroupName(AppLanguage.EN, selectedGroup)
              ExtendedPdfExporter.exportBlankSubjectMarksheetPdf(
                context = context,
                students = sectionStudents,
                classLevel = selectedClass,
                section = selectedSection,
                groupLabel = groupLabel,
                subjectCode = activeSubject.code,
                subjectName = activeSubject.nameEn,
                examLabel = formatExamTerm(AppLanguage.EN, selectedTerm),
                academicYear = academicYear,
                maxTheory = activeSubject.maxTheory,
                maxMcq = activeSubject.maxMcq,
                maxPractical = activeSubject.maxPractical,
              ).onSuccess { onMessage("Saved Blank PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
            modifier = Modifier.weight(1f).testTag("export_blank_marksheet_pdf_button"),
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(biText(language, "ফাঁকা শিট PDF", "Blank Sheet"), maxLines = 1)
          }
          Button(
            onClick = {
              val subMarks = allMarks.filter {
                it.examTerm == selectedTerm && it.academicYear == academicYear &&
                  it.classLevel.toInt() == selectedClass && it.section == selectedSection &&
                  it.subjectCode == activeSubject.code
              }
              ExtendedPdfExporter.exportMarksSheetPdf(context, subMarks, sectionStudents, "C${selectedClass}${selectedSection}_${selectedGroup}_${activeSubject.code}")
                .onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
            colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy),
            modifier = Modifier.weight(1f).testTag("export_filled_marksheet_pdf_button"),
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(biText(language, "নম্বর শিট PDF", "Marks PDF"), maxLines = 1)
          }
        }

        if (sectionStudents.isEmpty()) {
          EmptyStateCard(
            title = biText(language, "নম্বর দেওয়ার মতো শিক্ষার্থী নেই", "No students in this group"),
            message = biText(language, "প্রথমে শিক্ষার্থী মডিউল থেকে এই শ্রেণি ও বিভাগে শিক্ষার্থী যোগ করুন।", "Add students for this class, section, and group first."),
            icon = Icons.Filled.Assessment,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(sectionStudents, key = { it.id }) { stu ->
              val existing = allMarks.firstOrNull {
                it.examTerm == selectedTerm &&
                  it.academicYear == academicYear &&
                  it.studentId == stu.id &&
                  it.subjectCode == activeSubject.code
              }
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().clickable { markDialogStudent = stu },
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                      modifier = Modifier.size(38.dp).clip(CircleShape).background(AcademicNavy),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(formatNum(language, stu.rollNumber), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column {
                      Text(biText(language, stu.nameBn, stu.nameEn), fontWeight = FontWeight.SemiBold)
                      Text(
                        if (existing != null) "Th ${existing.theory} • MCQ ${existing.mcq} • Pr ${existing.practical} = ${existing.total}"
                        else biText(language, "নম্বর যুক্ত হয়নি", "Marks not entered"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  OutlinedButton(onClick = { markDialogStudent = stu }) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (existing == null) biText(language, "এন্ট্রি", "Enter") else biText(language, "আপডেট", "Edit"))
                  }
                }
              }
            }
          }
        }
      }

      1 -> {
        if (selectedClass >= 9) {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            item {
              FilterChip(
                selected = optionalSubjectCode == null,
                onClick = { optionalSubjectCode = null },
                label = { Text(biText(language, "৪র্থ বিষয়: নেই", "4th Opt: None")) },
              )
            }
            items(subjects.filter { it.pairGroup == null && it.code !in setOf("MATH", "ICT", "REL") }) { sub ->
              FilterChip(
                selected = optionalSubjectCode == sub.code,
                onClick = { optionalSubjectCode = sub.code },
                label = { Text("4th: ${sub.code}") },
              )
            }
          }
        }
        if (meritList.isEmpty()) {
          EmptyStateCard(
            title = biText(language, "কোনো ফলাফল তৈরি হয়নি", "No results generated yet"),
            message = biText(language, "নম্বর এন্ট্রি ট্যাব থেকে নম্বর সংরক্ষণ করলে স্বয়ংক্রিয় মেধাতালিকা তৈরি হবে।", "Save marks in the Marks Entry tab to generate SSC merit lists and tabulation sheets."),
            icon = Icons.Filled.EmojiEvents,
          )
        } else {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                val grpSuffix = if (selectedClass >= 9 && selectedGroup != "ALL") " (${formatGroupName(AppLanguage.EN, selectedGroup)})" else " (All Groups)"
                PdfExporter.exportMeritOrTabulationPdf(
                  context,
                  "Merit List Class $selectedClass-$selectedSection",
                  "${formatExamTerm(AppLanguage.EN, selectedTerm)} $academicYear$grpSuffix",
                  meritList,
                ).onSuccess { onMessage("Saved PDF: $it") }
                  .onFailure { onMessage("PDF failed: ${it.message}") }
              },
              colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy),
              modifier = Modifier.weight(1f).testTag("export_merit_pdf_button"),
            ) {
              Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(biText(language, "মেধা PDF", "Merit PDF"), maxLines = 1)
            }
            OutlinedButton(
              onClick = {
                val grpSuffix = if (selectedClass >= 9 && selectedGroup != "ALL") " (${formatGroupName(AppLanguage.EN, selectedGroup)})" else " (All Groups)"
                PdfExporter.exportMeritOrTabulationPdf(
                  context,
                  "Tabulation Sheet Class $selectedClass-$selectedSection",
                  "${formatExamTerm(AppLanguage.EN, selectedTerm)} $academicYear$grpSuffix",
                  meritList,
                ).onSuccess { onMessage("Saved PDF: $it") }
                  .onFailure { onMessage("PDF failed: ${it.message}") }
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(biText(language, "ট্যাবুলেশন", "Sheet PDF"), maxLines = 1)
            }
          }
          ExportActionBar(
            language = language,
            pdfLabelBn = "আসন বিন্যাস PDF",
            pdfLabelEn = "Seat Plan PDF",
            onDownloadPdf = {
              ExtendedPdfExporter.exportSeatPlanPdf(
                context, sectionStudents, formatExamTerm(AppLanguage.EN, selectedTerm), "Room-${selectedClass}01"
              ).onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
            onExportCsv = {
              CsvExporter.exportTabulation(context, meritList, "C${selectedClass}${selectedSection}_${selectedGroup}")
                .onSuccess { onMessage("Saved CSV: $it") }
                .onFailure { onMessage("CSV failed: ${it.message}") }
            },
          )
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(meritList, key = { it.student.id }) { res ->
              ResultSummaryCard(language, res) { resultDialogData = res }
            }
          }
        }
      }

      2 -> {
        if (failList.isEmpty()) {
          EmptyStateCard(
            title = biText(language, "কোনো অকৃতকার্য শিক্ষার্থী নেই", "No failed students"),
            message = biText(language, "এই শ্রেণি ও শাখায় সকল পরীক্ষার্থী উত্তীর্ণ হয়েছে।", "All evaluated students passed their subjects in this term."),
            icon = Icons.Filled.Warning,
          )
        } else {
          ExportActionBar(
            language = language,
            pdfLabelBn = "ফেল তালিকা PDF",
            pdfLabelEn = "Fail List PDF",
            onDownloadPdf = {
              ExtendedPdfExporter.exportFailListPdf(context, meritList, "C${selectedClass}${selectedSection}_$selectedTerm")
                .onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
          )
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(failList, key = { "fail_${it.student.id}" }) { res ->
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().clickable { resultDialogData = res },
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${formatNum(language, res.student.rollNumber)}. ${biText(language, res.student.nameBn, res.student.nameEn)}", fontWeight = FontWeight.Bold)
                    StatusPill(biText(language, "অকৃতকার্য", "FAIL"), positive = false)
                  }
                  Text(
                    "${biText(language, "ফেল বিষয়সমূহ", "Failed Subjects")}: " +
                      res.failedSubjects.joinToString { biText(language, it.titleBn, it.titleEn) + " (${it.obtained}/${it.maxTotal})" },
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonRed,
                  )
                }
              }
            }
          }
        }
      }

      3 -> {
        if (analytics.isEmpty()) {
          EmptyStateCard(
            title = biText(language, "পরিসংখ্যান প্রস্তুত নয়", "No analytics yet"),
            message = biText(language, "নম্বর এন্ট্রি করলে বিষয়ভিত্তিক পাসের হার ও দুর্বল শিক্ষার্থী শনাক্ত হবে।", "Enter marks to view subject pass-rate bars and weak-subject alerts."),
            icon = Icons.Filled.Assessment,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(analytics, key = { it.code }) { stat ->
              val barColor = when {
                stat.passRatePct >= 80 -> SuccessEmerald
                stat.passRatePct >= 50 -> WarningAmber
                else -> CrimsonRed
              }
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, barColor.copy(alpha = 0.45f)),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(biText(language, stat.titleBn, stat.titleEn), fontWeight = FontWeight.Bold)
                    Text("${stat.passRatePct}% Pass", fontWeight = FontWeight.Bold, color = barColor)
                  }
                  androidx.compose.material3.LinearProgressIndicator(
                    progress = { (stat.passRatePct / 100f).coerceIn(0f, 1f) },
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                  )
                  Text(
                    "Avg: ${stat.avgObtained}/${stat.maxPossible} • Pass: ${stat.passedCount} • Fail: ${stat.failedCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  markDialogStudent?.let { stu ->
    val existing = allMarks.firstOrNull {
      it.examTerm == selectedTerm &&
        it.academicYear == academicYear &&
        it.studentId == stu.id &&
        it.subjectCode == activeSubject.code
    }
    MarkEntryDialog(
      language = language,
      student = stu,
      subject = activeSubject,
      existing = existing,
      onDismiss = { markDialogStudent = null },
      onSave = { th, mcq, pr, remark ->
        onSaveMark(
          MarkEntry(
            examTerm = selectedTerm,
            academicYear = academicYear,
            studentId = stu.id,
            classLevel = stu.classLevel,
            section = stu.section,
            groupName = stu.groupName,
            subjectCode = activeSubject.code,
            theory = th.toLong(),
            mcq = mcq.toLong(),
            practical = pr.toLong(),
            total = (th + mcq + pr).toLong(),
            teacherRemark = remark,
          )
        ) {
          if (bulkEntryMode) {
            val idx = sectionStudents.indexOfFirst { it.id == stu.id }
            val next = sectionStudents.getOrNull(idx + 1)
            if (next != null) markDialogStudent = next else {
              bulkEntryMode = false
              markDialogStudent = null
            }
          } else {
            markDialogStudent = null
          }
        }
      },
    )
  }

  resultDialogData?.let { res ->
    val studentDue = payments.filter { it.studentId == res.student.id && it.status != "PAID" }.sumOf { it.amount }
    MarksheetDialog(
      language = language,
      result = res,
      examTerm = selectedTerm,
      dueAmount = studentDue,
      onDismiss = { resultDialogData = null },
      onExportPdf = {
        PdfExporter.exportMarksheetPdf(
          context,
          res,
          formatExamTerm(AppLanguage.EN, selectedTerm),
          academicYear.toInt(),
        ).onSuccess { onMessage("Saved PDF: $it") }
          .onFailure { onMessage("PDF failed: ${it.message}") }
      },
      onExportAdmitPdf = {
        ExtendedPdfExporter.exportAdmitCardPdf(
          context,
          res.student,
          formatExamTerm(AppLanguage.EN, selectedTerm),
          academicYear.toInt(),
          studentDue,
          "Room-${res.student.classLevel}01",
        ).onSuccess { onMessage("Saved Admit PDF: $it") }
          .onFailure { onMessage("PDF failed: ${it.message}") }
      },
    )
  }
}

@Composable
private fun ResultSummaryCard(
  language: AppLanguage,
  result: StudentResult,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(if (result.sectionPosition == 1 && result.passedAll) CrestGold else AcademicNavy),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          "#${formatNum(language, result.sectionPosition)}",
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(biText(language, result.student.nameBn, result.student.nameEn), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          "${biText(language, "রোল", "Roll")}: ${formatNum(language, result.student.rollNumber)} • ${biText(language, "মোট", "Total")}: ${formatNum(language, result.totalObtained)}/${formatNum(language, result.totalPossible)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text("GPA ${"%.2f".format(result.gpa)}", fontWeight = FontWeight.Bold, color = if (result.passedAll) SuccessEmerald else CrimsonRed)
        StatusPill(result.overallGrade, positive = result.passedAll)
      }
    }
  }
}

@Composable
private fun MarkEntryDialog(
  language: AppLanguage,
  student: Student,
  subject: NctbSubject,
  existing: MarkEntry?,
  onDismiss: () -> Unit,
  onSave: (Int, Int, Int, String) -> Unit,
) {
  var theoryText by remember { mutableStateOf((existing?.theory ?: 0L).toString()) }
  var mcqText by remember { mutableStateOf((existing?.mcq ?: 0L).toString()) }
  var pracText by remember { mutableStateOf((existing?.practical ?: 0L).toString()) }
  var remark by remember { mutableStateOf(existing?.teacherRemark.orEmpty()) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(biText(language, subject.nameBn, subject.nameEn), fontWeight = FontWeight.Bold)
        Text(
          "${formatNum(language, student.rollNumber)}. ${biText(language, student.nameBn, student.nameEn)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = theoryText,
          onValueChange = { theoryText = it.filter(Char::isDigit).take(3) },
          label = { Text("${biText(language, "সৃজনশীল / লিখিত", "Theory / CQ")} (max ${subject.maxTheory})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("mark_theory_input"),
        )
        if (subject.maxMcq > 0) {
          OutlinedTextField(
            value = mcqText,
            onValueChange = { mcqText = it.filter(Char::isDigit).take(2) },
            label = { Text("${biText(language, "বহুনির্বাচনি (MCQ)", "MCQ")} (max ${subject.maxMcq})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("mark_mcq_input"),
          )
        }
        if (subject.maxPractical > 0) {
          OutlinedTextField(
            value = pracText,
            onValueChange = { pracText = it.filter(Char::isDigit).take(2) },
            label = { Text("${biText(language, "ব্যবহারিক", "Practical")} (max ${subject.maxPractical})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("mark_practical_input"),
          )
        }
        OutlinedTextField(
          value = remark,
          onValueChange = { remark = it },
          label = { Text(biText(language, "শিক্ষকের মন্তব্য (ঐচ্ছিক)", "Teacher Remark (Optional)")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        errorMsg?.let { Text(it, color = CrimsonRed, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val th = theoryText.toIntOrNull() ?: 0
          val mcq = if (subject.maxMcq > 0) mcqText.toIntOrNull() ?: 0 else 0
          val pr = if (subject.maxPractical > 0) pracText.toIntOrNull() ?: 0 else 0
          if (th !in 0..subject.maxTheory) {
            errorMsg = "Theory marks must be 0–${subject.maxTheory}"
            return@Button
          }
          if (mcq !in 0..subject.maxMcq) {
            errorMsg = "MCQ marks must be 0–${subject.maxMcq}"
            return@Button
          }
          if (pr !in 0..subject.maxPractical) {
            errorMsg = "Practical marks must be 0–${subject.maxPractical}"
            return@Button
          }
          onSave(th, mcq, pr, remark)
        },
        modifier = Modifier.testTag("save_marks_button"),
      ) {
        Text(biText(language, "সংরক্ষণ করুন", "Save Marks"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) }
    },
  )
}

@Composable
private fun MarksheetDialog(
  language: AppLanguage,
  result: StudentResult,
  examTerm: String,
  dueAmount: Long = 0L,
  onDismiss: () -> Unit,
  onExportPdf: () -> Unit,
  onExportAdmitPdf: () -> Unit = {},
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(biText(language, "একাডেমিক ট্রান্সক্রিপ্ট / মার্কশিট", "Academic Marksheet"), fontWeight = FontWeight.Bold)
        Text("${biText(language, result.student.nameBn, result.student.nameEn)} • ${formatExamTerm(language, examTerm)}", style = MaterialTheme.typography.bodySmall)
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("GPA: ${"%.2f".format(result.gpa)}", fontWeight = FontWeight.Bold, color = AcademicNavy)
          StatusPill(result.overallGrade, positive = result.passedAll)
          Text("${biText(language, "অবস্থান", "Pos")}: #${formatNum(language, result.sectionPosition)}", fontWeight = FontWeight.Bold)
        }
        HorizontalDivider()
        result.subjects.forEach { sub ->
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(biText(language, sub.titleBn, sub.titleEn), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
              Text(
                "Th ${sub.theory} • MCQ ${sub.mcq}" + if (sub.practical > 0) " • Pr ${sub.practical}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text("${sub.obtained}/${sub.maxTotal}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(10.dp))
            Text(
              sub.grade.letter,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Bold,
              color = if (sub.grade.passed) SuccessEmerald else CrimsonRed,
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Spacer(Modifier.height(4.dp))
        Text("${biText(language, "সর্বমোট", "Grand Total")}: ${result.totalObtained} / ${result.totalPossible}", fontWeight = FontWeight.Bold)
        Text("${biText(language, "মন্তব্য", "Remarks")}: ${result.teacherRemark}", style = MaterialTheme.typography.bodySmall)
        Text(
          if (dueAmount == 0L) biText(language, "ফি অবস্থা: পরিশোধিত (প্রবেশপত্রের যোগ্য)", "Fee Eligibility: Cleared for Exam")
          else biText(language, "ফি বকেয়া: ৳$dueAmount", "Fee Dues: BDT $dueAmount"),
          style = MaterialTheme.typography.labelSmall,
          color = if (dueAmount == 0L) SuccessEmerald else CrimsonRed,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    confirmButton = {
      Button(onClick = onExportPdf, colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy)) {
        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(biText(language, "মার্কশিট", "Marksheet"))
      }
    },
    dismissButton = {
      Row {
        TextButton(onClick = onExportAdmitPdf) { Text(biText(language, "প্রবেশপত্র PDF", "Admit PDF")) }
        TextButton(onClick = onDismiss) { Text(biText(language, "বন্ধ", "Close")) }
      }
    },
  )
}
