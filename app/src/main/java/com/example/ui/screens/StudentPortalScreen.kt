package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Announcement
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatClassName
import com.example.core.formatNum
import com.example.core.formatSectionShort
import com.example.core.formatTaka
import com.example.data.model.CalendarEvent
import com.example.data.model.ClassRoutineItem
import com.example.data.model.PublicAdmissionStatus
import com.example.data.model.PublicFeeSchedule
import com.example.data.model.PublicResultSummary
import com.example.data.model.PublicStudentSummary
import com.example.data.model.PublicTeacher
import com.example.data.model.SchoolNotice
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.InfoIndigo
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
import com.example.ui.theme.SuccessEmerald
import com.example.ui.viewmodel.WebSyncViewModel
import com.example.util.ExtendedPdfExporter
import com.example.util.QrAndAppLinksExporter
import kotlinx.coroutines.launch

/**
 * Public Read-Only Student & Guardian Portal accessible with zero sign-in.
 * Strictly zero edit, create, or delete controls — reads only public Firestore feeds.
 */
@Composable
fun StudentPortalScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  webVm: WebSyncViewModel,
  onBackToLogin: () -> Unit,
) {
  BackHandler { onBackToLogin() }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val notices by webVm.publicNotices.collectAsStateWithLifecycle()
  val calendarEvents by webVm.publicCalendar.collectAsStateWithLifecycle()
  val routines by webVm.publicRoutines.collectAsStateWithLifecycle()
  val results by webVm.publicResults.collectAsStateWithLifecycle()
  val teachers by webVm.publicTeachers.collectAsStateWithLifecycle()
  val fees by webVm.publicFees.collectAsStateWithLifecycle()
  val lookupResult by webVm.lookupResult.collectAsStateWithLifecycle()
  val lookupSearched by webVm.lookupSearched.collectAsStateWithLifecycle()
  val summaryResult by webVm.studentSummaryResult.collectAsStateWithLifecycle()
  val summarySearched by webVm.studentSummarySearched.collectAsStateWithLifecycle()

  LaunchedEffect(webVm) {
    webVm.events.collect { snackbarHostState.showSnackbar(it) }
  }

  val notify: (String) -> Unit = { msg ->
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf(
    biText(language, "নোটিশ", "Notices"),
    biText(language, "সামারি PDF", "My Summary"),
    biText(language, "ফলাফল", "Results"),
    biText(language, "রুটিন", "Routine"),
    biText(language, "শিক্ষক", "Teachers"),
    biText(language, "বেতন/ফি", "Fees"),
    biText(language, "ভর্তি তথ্য", "Status"),
  )

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      Column {
        SchoolBrandHeader(
          language = language,
          title = biText(language, "শিক্ষার্থী ও অভিভাবক পোর্টাল", "Student & Guardian Portal"),
          subtitle = "${SchoolConstants.SCHOOL_NAME_EN} • EIIN ${SchoolConstants.SCHOOL_EIIN}",
          onToggleLanguage = onToggleLanguage,
          onBack = onBackToLogin,
        )
        // Read-only badge strip + official website shortcut
        Surface(
          color = AcademicNavy.copy(alpha = 0.08f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Filled.Lock, contentDescription = null, tint = AcademicNavy, modifier = Modifier.size(15.dp))
              Text(
                biText(language, "শুধুমাত্র দেখার জন্য (Read-Only)", "Read-Only Mode — No edits allowed"),
                style = MaterialTheme.typography.labelSmall,
                color = AcademicNavy,
                fontWeight = FontWeight.SemiBold,
              )
            }
            OutlinedButton(
              onClick = {
                runCatching {
                  context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(SchoolConstants.WEBSITE_URL)).apply {
                      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                  )
                }
              },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              border = BorderStroke(1.dp, CrestGold),
              modifier = Modifier.testTag("portal_open_website_btn"),
            ) {
              Text("bahslc.edu.bd", style = MaterialTheme.typography.labelSmall, color = AcademicNavy)
              Spacer(Modifier.width(4.dp))
              Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open website",
                tint = AcademicNavy,
                modifier = Modifier.size(13.dp),
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
        tabs.forEachIndexed { idx, label ->
          Tab(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            text = { Text(label, maxLines = 1, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
            modifier = Modifier.testTag("student_portal_tab_$idx"),
          )
        }
      }

      when (selectedTab) {
        0 -> PublicNoticesAndCalendarTab(language, notices, calendarEvents, notify)
        1 -> PublicStudentSummaryTab(
          language = language,
          summaryResult = summaryResult,
          searched = summarySearched,
          onSearch = { yr, cls, sec, roll -> webVm.searchStudentSummary(yr, cls, sec, roll) },
          onMessage = notify,
        )
        2 -> PublicResultsTab(language, results, notify)
        3 -> PublicRoutineTab(language, routines, notify)
        4 -> PublicTeachersTab(language, teachers, notify)
        5 -> PublicFeesTab(language, fees, notify)
        6 -> PublicAdmissionStatusTab(
          language = language,
          lookupResult = lookupResult,
          lookupSearched = lookupSearched,
          onSearch = { webVm.searchAdmissionStatus(it) },
          onMessage = notify,
        )
      }
    }
  }
}

@Composable
private fun PublicNoticesAndCalendarTab(
  language: AppLanguage,
  notices: List<SchoolNotice>,
  events: List<CalendarEvent>,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      ExportActionBar(
        language = language,
        pdfLabelBn = "নোটিশ তালিকা PDF",
        pdfLabelEn = "Notices PDF",
        modifier = Modifier.padding(0.dp),
        onDownloadPdf = {
          ExtendedPdfExporter.exportNoticesPdf(context, notices)
            .onSuccess { onMessage("Saved PDF: $it") }
            .onFailure { onMessage("PDF failed: ${it.message}") }
        },
      )
    }

    item {
      Text(
        biText(language, "প্রকাশিত নোটিশ বোর্ড", "Official Notice Board"),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    if (notices.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "এখনো কোনো নোটিশ প্রকাশিত হয়নি", "No published notices yet"),
          message = biText(language, "বিদ্যালয় প্রশাসন নোটিশ প্রকাশ করলে তা এখানে দেখা যাবে।", "Official announcements published by the school will appear here."),
          icon = Icons.Filled.Announcement,
        )
      }
    } else {
      items(notices, key = { it.id.ifBlank { it.titleEn + it.bodyEn } }) { n ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            1.dp,
            if (n.priority == "HIGH") CrimsonRed.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
          ),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(n.category.ifBlank { "GENERAL" }, positive = n.priority != "HIGH")
            Text(biText(language, n.titleBn.ifBlank { n.titleEn }, n.titleEn.ifBlank { n.titleBn }), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(biText(language, n.bodyBn.ifBlank { n.bodyEn }, n.bodyEn.ifBlank { n.bodyBn }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
          biText(language, "একাডেমিক ক্যালেন্ডার ও ছুটি", "Academic Calendar & Holidays"),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        OutlinedButton(
          onClick = {
            ExtendedPdfExporter.exportCalendarPdf(context, events)
              .onSuccess { onMessage("Saved PDF: $it") }
              .onFailure { onMessage("PDF failed: ${it.message}") }
          },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("PDF", color = AcademicNavy)
        }
      }
    }

    if (events.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "কোনো ক্যালেন্ডার ইভেন্ট নেই", "No calendar events yet"),
          message = biText(language, "পরীক্ষা ও ছুটির তালিকা এখানে যুক্ত হবে।", "Upcoming exams and holidays will appear here."),
          icon = Icons.Filled.CalendarMonth,
        )
      }
    } else {
      items(events.sortedBy { it.dateKey }, key = { it.id.ifBlank { it.dateKey + it.titleEn } }) { e ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(AcademicNavy.copy(alpha = 0.1f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Text(e.dateKey, style = MaterialTheme.typography.labelSmall, color = AcademicNavy, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(biText(language, e.titleBn.ifBlank { e.titleEn }, e.titleEn.ifBlank { e.titleBn }), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              if (e.details.isNotBlank()) {
                Text(e.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PublicResultsTab(
  language: AppLanguage,
  results: List<PublicResultSummary>,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var query by remember { mutableStateOf("") }
  val filtered = remember(results, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) results
    else results.filter {
      it.studentCode.lowercase().contains(q) ||
        it.studentName.lowercase().contains(q) ||
        it.rollNumber.toString() == q
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text(biText(language, "আইডি, রোল বা নাম লিখুন", "Search by ID, Roll, or Name")) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("portal_result_search_input"),
      )
    }

    if (filtered.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "কোনো ফলাফল পাওয়া যায়নি", "No published results found"),
          message = biText(language, "সঠিক রোল নম্বর বা স্টুডেন্ট কোড দিয়ে আবার চেষ্টা করুন।", "Try another roll number or student code once results are published."),
          icon = Icons.Filled.Assessment,
        )
      }
    } else {
      items(filtered, key = { it.id.ifBlank { it.studentCode + it.examTerm } }) { r ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(r.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  "${r.studentCode} • ${formatClassName(language, r.classLevel.toInt())} (${formatSectionShort(language, r.section)}) • Roll ${formatNum(language, r.rollNumber)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusPill(if (r.passedAll) "PASS" else "FAIL", positive = r.passedAll)
            }
            Text(
              "${r.examTerm} ${r.academicYear}  •  GPA ${String.format("%.2f", r.gpa)} (${r.overallGrade})  •  ${r.totalObtained}/${r.totalPossible}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = if (r.passedAll) SuccessEmerald else CrimsonRed,
            )
            OutlinedButton(
              onClick = {
                QrAndAppLinksExporter.exportPublicResultCardPdf(context, r)
                  .onSuccess { onMessage("Saved PDF: $it") }
                  .onFailure { onMessage("PDF failed: ${it.message}") }
              },
              border = BorderStroke(1.dp, AcademicNavy),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(biText(language, "ফলাফল স্লিপ PDF ডাউনলোড", "Download Result PDF"), color = AcademicNavy)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PublicRoutineTab(
  language: AppLanguage,
  routines: List<ClassRoutineItem>,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var cls by remember { mutableIntStateOf(6) }
  var sec by remember { mutableStateOf("A") }
  val filtered = remember(routines, cls, sec) {
    routines.filter { it.classLevel.toInt() == cls && it.section == sec }
      .sortedWith(compareBy({ it.dayOfWeek }, { it.periodNumber }))
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SchoolConstants.CLASSES) { c ->
          FilterChip(
            selected = cls == c,
            onClick = { cls = c },
            label = { Text(formatClassName(language, c)) },
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AcademicNavy, selectedLabelColor = Color.White),
          )
        }
      }
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SchoolConstants.SECTIONS.forEach { s ->
          FilterChip(
            selected = sec == s,
            onClick = { sec = s },
            label = { Text(formatSectionShort(language, s)) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = if (s == "A") InfoIndigo else CrimsonRed,
              selectedLabelColor = Color.White,
            ),
          )
        }
      }
    }

    item {
      ExportActionBar(
        language = language,
        pdfLabelBn = "ক্লাস রুটিন PDF",
        pdfLabelEn = "Class Routine PDF",
        modifier = Modifier.padding(0.dp),
        onDownloadPdf = {
          ExtendedPdfExporter.exportRoutinePdf(context, filtered, "Class${cls}_$sec")
            .onSuccess { onMessage("Saved PDF: $it") }
            .onFailure { onMessage("PDF failed: ${it.message}") }
        },
      )
    }

    if (filtered.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "কোনো রুটিন প্রকাশিত হয়নি", "No routine published for this class"),
          message = biText(language, "অন্য শ্রেণি বা শাখা নির্বাচন করুন।", "Try selecting another class or section."),
          icon = Icons.Filled.Schedule,
        )
      }
    } else {
      items(filtered, key = { it.id.ifBlank { "${it.dayOfWeek}_${it.periodNumber}_${it.subjectName}" } }) { r ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)),
        ) {
          Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(InfoIndigo.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Text("${r.dayOfWeek} #${r.periodNumber}", style = MaterialTheme.typography.labelSmall, color = InfoIndigo, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("${r.subjectName} — ${r.timeSlot}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              val tName = if (r.substituted && r.substituteTeacher.isNotBlank()) "${r.substituteTeacher} (Sub)" else r.teacherName
              Text("$tName • Room ${r.roomNumber.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PublicTeachersTab(
  language: AppLanguage,
  teachers: List<PublicTeacher>,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      ExportActionBar(
        language = language,
        pdfLabelBn = "শিক্ষক তালিকা PDF",
        pdfLabelEn = "Faculty PDF",
        modifier = Modifier.padding(0.dp),
        onDownloadPdf = {
          QrAndAppLinksExporter.exportPublicTeachersPdf(context, teachers)
            .onSuccess { onMessage("Saved PDF: $it") }
            .onFailure { onMessage("PDF failed: ${it.message}") }
        },
      )
    }

    if (teachers.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "শিক্ষক তালিকা প্রকাশিত হয়নি", "No faculty listed yet"),
          message = biText(language, "গোপনীয়তার কারণে শিক্ষকদের ব্যক্তিগত ফোন নম্বর এখানে দেখানো হয় না।", "Private teacher contact numbers are omitted for privacy."),
          icon = Icons.Filled.Groups,
        )
      }
    } else {
      items(teachers, key = { it.id.ifBlank { it.nameEn + it.designation } }) { t ->
        val avatar = remember(t.photoBase64) { com.example.util.PhotoBase64Helper.decodeBitmap(t.photoBase64) }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(
              modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(AcademicNavy.copy(alpha = 0.12f)),
              contentAlignment = Alignment.Center,
            ) {
              if (avatar != null) {
                Image(
                  bitmap = avatar.asImageBitmap(),
                  contentDescription = t.nameEn.ifBlank { t.nameBn },
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Text(
                  t.nameEn.ifBlank { t.nameBn }.take(1).uppercase(),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = AcademicNavy,
                )
              }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  biText(language, t.nameBn.ifBlank { t.nameEn }, t.nameEn.ifBlank { t.nameBn }),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                StatusPill(
                  text = if (t.staffType == "STAFF") biText(language, "স্টাফ", "Staff") else biText(language, "শিক্ষক", "Teacher"),
                  positive = t.staffType != "STAFF",
                )
              }
              Text(t.designation, style = MaterialTheme.typography.bodySmall, color = AcademicNavy, fontWeight = FontWeight.SemiBold)
              if (t.qualification.isNotBlank()) {
                Text(
                  "${biText(language, "শিক্ষাগত যোগ্যতা", "Qualification")}: ${t.qualification}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (t.staffType != "STAFF") {
                Text(
                  "${biText(language, "দায়িত্ব", "Class")}: ${if (t.assignedClass > 0) formatClassName(language, t.assignedClass.toInt()) + " (" + formatSectionShort(language, t.assignedSection) + ")" else biText(language, "সকল শ্রেণি", "All Classes")}" +
                    if (t.subjects.isNotBlank()) "  •  ${t.subjects}" else "",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (t.phone.isNotBlank()) {
                Row(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                      val clean = t.phone.replace(Regex("[^0-9+]"), "")
                      if (clean.isNotBlank()) {
                        runCatching {
                          context.startActivity(
                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
                              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                          )
                        }
                      }
                    }
                    .padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(Icons.Filled.Call, contentDescription = "Call", tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                  Text(
                    t.phone,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SuccessEmerald,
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

@Composable
private fun PublicFeesTab(
  language: AppLanguage,
  fees: List<PublicFeeSchedule>,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val sorted = remember(fees) { fees.sortedBy { it.classLevel } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      ExportActionBar(
        language = language,
        pdfLabelBn = "বেতন ও ফি তালিকা PDF",
        pdfLabelEn = "Fee Structure PDF",
        modifier = Modifier.padding(0.dp),
        onDownloadPdf = {
          QrAndAppLinksExporter.exportPublicFeesPdf(context, sorted)
            .onSuccess { onMessage("Saved PDF: $it") }
            .onFailure { onMessage("PDF failed: ${it.message}") }
        },
      )
    }

    if (sorted.isEmpty()) {
      item {
        EmptyStateCard(
          title = biText(language, "ফি তালিকা প্রকাশিত হয়নি", "Official fee chart not published yet"),
          message = biText(language, "বিদ্যালয় অফিস কর্তৃক অনুমোদিত ফি কাঠামো এখানে দেখা যাবে।", "Approved Class 6–10 fee schedules will appear here."),
          icon = Icons.Filled.Payments,
        )
      }
    } else {
      items(sorted, key = { it.id.ifBlank { it.classLevel.toString() } }) { f ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(formatClassName(language, f.classLevel.toInt()), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AcademicNavy)
              StatusPill("${formatTaka(language, f.tuitionFee.toInt())}/mo", positive = true)
            }
            Text(
              "${biText(language, "ভর্তি ফি", "Admission")}: ${formatTaka(language, f.admissionFee.toInt())}  •  ${biText(language, "পরীক্ষা", "Exam")}: ${formatTaka(language, f.examFee.toInt())}",
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              "${biText(language, "সেশন", "Session")}: ${formatTaka(language, f.sessionFee.toInt())}  •  ${biText(language, "ক্রীড়া", "Sports")}: ${formatTaka(language, f.sportsFee.toInt())}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (f.note.isNotBlank()) {
              Text(f.note, style = MaterialTheme.typography.labelSmall, color = AcademicNavy)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PublicAdmissionStatusTab(
  language: AppLanguage,
  lookupResult: PublicAdmissionStatus?,
  lookupSearched: Boolean,
  onSearch: (String) -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var code by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            biText(language, "অনলাইন ভর্তি আবেদনের অবস্থা যাচাই", "Track Online Admission Status"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            biText(
              language,
              "bahslc.edu.bd ওয়েবসাইটে আবেদন করার পর প্রাপ্ত ট্র্যাকিং কোড লিখুন (যেমন: BAHS7K2M9X)।",
              "Enter the tracking code you received after submitting on bahslc.edu.bd (e.g., BAHS7K2M9X).",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = code,
            onValueChange = { code = it.uppercase() },
            label = { Text(biText(language, "ট্র্যাকিং কোড", "Tracking Code")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("portal_tracking_code_input"),
          )
          Button(
            onClick = { onSearch(code) },
            colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("portal_tracking_search_btn"),
          ) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(biText(language, "অবস্থা দেখুন", "Check Status"))
          }
        }
      }
    }

    if (lookupSearched) {
      item {
        val status = lookupResult
        if (status == null) {
          EmptyStateCard(
            title = biText(language, "কোনো রেকর্ড পাওয়া যায়নি", "No status found for this code"),
            message = biText(
              language,
              "বিদ্যালয় অফিস আবেদন পর্যালোচনা করলে ট্র্যাকিং কোডের অবস্থা এখানে আপডেট হবে।",
              "Status updates appear here once the school office reviews your application.",
            ),
            icon = Icons.Filled.HowToReg,
          )
        } else {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, if (status.status == "APPROVED") SuccessEmerald else CrestGold),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(status.trackingCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AcademicNavy)
                StatusPill(status.status, positive = status.status == "APPROVED")
              }
              Text(status.applicantName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text("${formatClassName(language, status.targetClass.toInt())} • ${status.groupName}", style = MaterialTheme.typography.bodySmall)
              if (status.remarks.isNotBlank()) {
                Text(status.remarks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              OutlinedButton(
                onClick = {
                  QrAndAppLinksExporter.exportAdmissionSlipPdf(context, status)
                    .onSuccess { onMessage("Saved PDF: $it") }
                    .onFailure { onMessage("PDF failed: ${it.message}") }
                },
                border = BorderStroke(1.dp, AcademicNavy),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(biText(language, "ভর্তি স্ট্যাটাস স্লিপ PDF", "Download Tracking Slip PDF"), color = AcademicNavy)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PublicStudentSummaryTab(
  language: AppLanguage,
  summaryResult: PublicStudentSummary?,
  searched: Boolean,
  onSearch: (Long, Int, String, Long) -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var cls by remember { mutableIntStateOf(6) }
  var section by remember { mutableStateOf("A") }
  var yearText by remember { mutableStateOf("2026") }
  var rollText by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = SoftGreenSurface,
        border = BorderStroke(1.dp, SoftGreenBorder),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            biText(language, "নিজের সম্পূর্ণ সামারি PDF ডাউনলোড", "Download Your Complete Summary PDF"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SoftGreenDark,
          )
          Text(
            biText(
              language,
              "শ্রেণি, শাখা, শিক্ষাবর্ষ ও ক্লাস রোল দিয়ে নিজের ফলাফল, বেতন, পরীক্ষার ফি ও উপস্থিতির সামারি দেখুন।",
              "Enter Class, Section, Academic Year, and Roll to view and download your Result, Fees & Attendance Summary PDF.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Text(biText(language, "শ্রেণি নির্বাচন", "Class"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SchoolConstants.CLASSES) { c ->
              FilterChip(
                selected = cls == c,
                onClick = { cls = c },
                label = { Text(formatClassName(language, c)) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = SoftBlueSurface,
                  selectedLabelColor = SoftBlueDark,
                ),
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = section == "A",
              onClick = { section = "A" },
              label = { Text(biText(language, "ক শাখা (ছেলে)", "Sec A (Boys)")) },
            )
            FilterChip(
              selected = section == "B",
              onClick = { section = "B" },
              label = { Text(biText(language, "খ শাখা (মেয়ে)", "Sec B (Girls)")) },
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = yearText,
              onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
              label = { Text(biText(language, "শিক্ষাবর্ষ", "Academic Year")) },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("summary_year_input"),
            )
            OutlinedTextField(
              value = rollText,
              onValueChange = { rollText = it.filter(Char::isDigit).take(3) },
              label = { Text(biText(language, "ক্লাস রোল", "Class Roll")) },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("summary_roll_input"),
            )
          }

          Button(
            onClick = {
              val yr = (yearText.toLongOrNull() ?: 2026L).coerceIn(2020L, 2050L)
              val roll = rollText.toLongOrNull()
              if (roll == null || roll < 1L) {
                onMessage(biText(language, "সঠিক রোল নম্বর লিখুন", "Enter a valid roll number"))
              } else {
                onSearch(yr, cls, section, roll)
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = SoftGreenPrimary, contentColor = CleanWhite),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("summary_search_button"),
          ) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(biText(language, "সামারি খুঁজুন", "Search My Summary"), fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (searched) {
      val s = summaryResult
      if (s == null) {
        item {
          EmptyStateCard(
            title = biText(language, "তথ্য পাওয়া যায়নি", "No summary published yet"),
            message = biText(
              language,
              "সঠিক শিক্ষাবর্ষ, শ্রেণি, শাখা ও রোল দিয়ে চেষ্টা করুন অথবা বিদ্যালয় প্রশাসনের সাথে যোগাযোগ করুন।",
              "Check your Year, Class, Section, and Roll, or ask school admin to publish student summaries.",
            ),
            icon = Icons.Filled.Assessment,
          )
        }
      } else {
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = CleanWhite,
            border = BorderStroke(1.dp, SoftBlueBorder),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(s.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(
                    "Unique ID: ${s.studentCode} • ${formatClassName(language, s.classLevel.toInt())} (${formatSectionShort(language, s.section)}) • Roll ${formatNum(language, s.rollNumber)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftBlueDark,
                  )
                }
                StatusPill(if (s.passedAll) "PASS" else "FAIL", positive = s.passedAll)
              }

              // 3 soft pastel summary tiles
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  color = SoftBlueSurface,
                  border = BorderStroke(0.8.dp, SoftBlueBorder),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text(biText(language, "উপস্থিতি", "Attendance"), style = MaterialTheme.typography.labelSmall, color = SoftBlueDark)
                    Text("${String.format("%.1f", s.attendancePercent)}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SoftBlueDark)
                    Text("${s.attendancePresent}/${s.attendanceTotal}", style = MaterialTheme.typography.labelSmall)
                  }
                }
                Surface(
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  color = if (s.passedAll) SoftGreenSurface else SoftRedSurface,
                  border = BorderStroke(0.8.dp, if (s.passedAll) SoftGreenBorder else SoftRedBorder),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text(biText(language, "ফলাফল", "Result"), style = MaterialTheme.typography.labelSmall, color = if (s.passedAll) SoftGreenDark else SoftRedDark)
                    Text("GPA ${String.format("%.2f", s.gpa)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (s.passedAll) SoftGreenDark else SoftRedDark)
                    Text("${s.overallGrade} • ${s.totalObtained}/${s.totalPossible}", style = MaterialTheme.typography.labelSmall)
                  }
                }
                Surface(
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  color = SoftYellowSurface,
                  border = BorderStroke(0.8.dp, SoftYellowBorder),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text(biText(language, "বেতন/ফি", "Fees"), style = MaterialTheme.typography.labelSmall, color = SoftYellowDark)
                    Text("৳${s.totalPaid}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SoftYellowDark)
                    Text("Due: ৳${s.totalDue}", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }

              Text(
                "${biText(language, "মাসিক বেতন পরিশোধিত", "Tuition Paid")}: ${formatTaka(language, s.tuitionPaid.toInt())}  •  ${biText(language, "পরীক্ষার ফি", "Exam Fee")}: ${formatTaka(language, s.examFeePaid.toInt())}  •  ${biText(language, "অন্যান্য", "Other")}: ${formatTaka(language, s.otherFeesPaid.toInt())}",
                style = MaterialTheme.typography.bodySmall,
              )

              if (s.subjectsText.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = SoftGreenSurface.copy(alpha = 0.6f),
                ) {
                  Text(
                    s.subjectsText,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }

              Button(
                onClick = {
                  ExtendedPdfExporter.exportStudentSummaryPdf(context, s)
                    .onSuccess { onMessage("Saved Summary PDF: $it") }
                    .onFailure { onMessage("PDF failed: ${it.message}") }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy, contentColor = CleanWhite),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_student_summary_pdf_button"),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(biText(language, "সম্পূর্ণ সামারি PDF ডাউনলোড করুন", "Download Complete Summary PDF"), fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}
