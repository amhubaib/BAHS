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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Announcement
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatNum
import com.example.core.formatSectionShort
import com.example.core.formatTaka
import com.example.data.firebase.BahsRepository
import com.example.data.model.AdmissionApplication
import com.example.data.model.AttendanceRecord
import com.example.data.model.CalendarEvent
import com.example.data.model.DashboardViewMode
import com.example.data.model.FeePayment
import com.example.data.model.LedgerEntry
import com.example.data.model.MarkEntry
import com.example.data.model.SchoolNotice
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrestGoldDark
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.ExtendedPdfExporter

@Composable
fun DashboardScreen(
  language: AppLanguage,
  dashboardMode: DashboardViewMode,
  onSelectMode: (DashboardViewMode) -> Unit,
  onToggleLanguage: () -> Unit,
  studentsState: UiState<List<Student>>,
  admissionsState: UiState<List<AdmissionApplication>>,
  attendanceState: UiState<List<AttendanceRecord>>,
  marksState: UiState<List<MarkEntry>>,
  paymentsState: UiState<List<FeePayment>>,
  noticesState: UiState<List<SchoolNotice>>,
  teachersState: UiState<List<Teacher>>,
  onNavigate: (String) -> Unit,
  calendarEvents: List<CalendarEvent> = emptyList(),
  ledgerEntries: List<LedgerEntry> = emptyList(),
  isAdminMode: Boolean = true,
  onOpenTeacherLogin: () -> Unit = {},
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val students = (studentsState as? UiState.Success)?.data.orEmpty()
  val admissions = (admissionsState as? UiState.Success)?.data.orEmpty()
  val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
  val marks = (marksState as? UiState.Success)?.data.orEmpty()
  val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
  val notices = (noticesState as? UiState.Success)?.data.orEmpty()
  val teachers = (teachersState as? UiState.Success)?.data.orEmpty()

  val activeStudents = students.filter { it.status == "ACTIVE" }
  val boysCount = activeStudents.count { it.section == "A" }
  val girlsCount = activeStudents.count { it.section == "B" }
  val pendingAdmissions = admissions.count { it.status == "PENDING" }
  val totalCollection = payments.filter { it.status == "PAID" }.sumOf { it.amount }.toInt()
  val todayKey = BahsRepository.todayIso()
  val todayAtt = attendance.filter { it.dateKey == todayKey }
  val todayPresent = todayAtt.sumOf { it.presentCount }
  val todayAbsent = todayAtt.sumOf { it.absentCount }
  val attendanceRate = if (todayPresent + todayAbsent > 0) {
    ((todayPresent * 100f) / (todayPresent + todayAbsent)).toInt()
  } else 0

  Column(modifier = Modifier.fillMaxSize()) {
    SchoolBrandHeader(
      language = language,
      title = biText(language, SchoolConstants.SCHOOL_NAME_BN, SchoolConstants.SCHOOL_NAME_EN),
      subtitle = biText(
        language,
        "${SchoolConstants.SCHOOL_ESTD_BN} • EIIN: ${SchoolConstants.SCHOOL_EIIN} • bahslc.edu.bd",
        "${SchoolConstants.SCHOOL_ESTD_EN} • EIIN: ${SchoolConstants.SCHOOL_EIIN} • bahslc.edu.bd",
      ),
      onToggleLanguage = onToggleLanguage,
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Role Dashboard Switcher
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = biText(language, "ড্যাশবোর্ড ভিউ নির্বাচন করুন", "Switch Dashboard View"),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              DashboardModeChip(
                selected = dashboardMode == DashboardViewMode.ADMIN,
                label = biText(language, "প্রশাসন", "Admin"),
                onClick = { onSelectMode(DashboardViewMode.ADMIN) },
                modifier = Modifier.weight(1f).testTag("mode_admin_chip"),
              )
              DashboardModeChip(
                selected = dashboardMode == DashboardViewMode.TEACHER,
                label = biText(language, "শিক্ষক", "Teacher"),
                onClick = { onSelectMode(DashboardViewMode.TEACHER) },
                modifier = Modifier.weight(1f).testTag("mode_teacher_chip"),
              )
              DashboardModeChip(
                selected = dashboardMode == DashboardViewMode.STUDENT_PARENT,
                label = biText(language, "শিক্ষার্থী", "Parent"),
                onClick = { onSelectMode(DashboardViewMode.STUDENT_PARENT) },
                modifier = Modifier.weight(1f).testTag("mode_student_chip"),
              )
            }
            if (isAdminMode) {
              QuickActionTile(
                title = biText(language, "শিক্ষক / স্টাফ লগইন মোডে যান", "Switch to Teacher / Staff Login"),
                subtitle = biText(language, "ইউনিক ইউজারনেম ও পাসওয়ার্ড দিয়ে উপস্থিতি/নম্বর দিন", "Use unique username & password for attendance/marks"),
                icon = Icons.Filled.Key,
                color = CrestGoldDark,
                modifier = Modifier.fillMaxWidth().testTag("dashboard_teacher_login_btn"),
                onClick = onOpenTeacherLogin,
              )
            }
          }
        }
      }

      // PDF Summary download + Next Exam Countdown
      item {
        ExportActionBar(
          language = language,
          pdfLabelBn = "স্কুল সারাংশ PDF ডাউনলোড",
          pdfLabelEn = "School Summary PDF",
          modifier = Modifier.padding(0.dp),
          onDownloadPdf = {
            ExtendedPdfExporter.exportSchoolSummaryPdf(context, students, teachers, payments, attendance, ledgerEntries)
              .onSuccess { onMessage("Saved PDF: $it") }
              .onFailure { onMessage("PDF failed: ${it.message}") }
          },
        )
        val nextExam = findNextExamEvent(calendarEvents)
        if (nextExam != null) {
          Spacer(Modifier.height(8.dp))
          Surface(
            modifier = Modifier.fillMaxWidth().clickable { onNavigate("calendar") },
            shape = RoundedCornerShape(16.dp),
            color = com.example.ui.theme.SoftYellowSurface,
            border = BorderStroke(1.dp, com.example.ui.theme.SoftYellowBorder),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  biText(language, "আসন্ন পরীক্ষা", "Upcoming Exam"),
                  style = MaterialTheme.typography.labelSmall,
                  color = com.example.ui.theme.SoftYellowDark,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  biText(language, nextExam.first.titleBn, nextExam.first.titleEn),
                  style = MaterialTheme.typography.titleSmall,
                  color = com.example.ui.theme.InkPrimary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = com.example.ui.theme.SoftRedSurface,
                border = BorderStroke(1.dp, com.example.ui.theme.SoftRedBorder),
              ) {
                Text(
                  "${formatNum(language, nextExam.second)} ${biText(language, "দিন বাকি", "d left")}",
                  style = MaterialTheme.typography.labelMedium,
                  color = com.example.ui.theme.SoftRedDark,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }

      // KPI Grid tailored by Role Mode
      item {
        when (dashboardMode) {
          DashboardViewMode.ADMIN -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                  label = biText(language, "মোট শিক্ষার্থী", "Total Students"),
                  value = formatNum(language, activeStudents.size),
                  icon = Icons.Filled.Groups,
                  accentColor = AcademicNavy,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("students") },
                )
                KpiStatCard(
                  label = biText(language, "আজকের উপস্থিতি", "Today Attendance"),
                  value = "${formatNum(language, attendanceRate)}%",
                  icon = Icons.Filled.FactCheck,
                  accentColor = SuccessEmerald,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("attendance") },
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                  label = biText(language, "মোট আদায়", "Total Collected"),
                  value = formatTaka(language, totalCollection),
                  icon = Icons.Filled.Payments,
                  accentColor = CrestGoldDark,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("accounts") },
                )
                KpiStatCard(
                  label = biText(language, "নতুন ভর্তি আবেদন", "Pending Admissions"),
                  value = formatNum(language, pendingAdmissions),
                  icon = Icons.Filled.HowToReg,
                  accentColor = CrimsonRed,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("admissions") },
                )
              }
            }
          }

          DashboardViewMode.TEACHER -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                  label = biText(language, "ক শাখা (ছেলে)", "Sec A (Boys)"),
                  value = formatNum(language, boysCount),
                  icon = Icons.Filled.School,
                  accentColor = InfoIndigo,
                  modifier = Modifier.weight(1f),
                )
                KpiStatCard(
                  label = biText(language, "খ শাখা (মেয়ে)", "Sec B (Girls)"),
                  value = formatNum(language, girlsCount),
                  icon = Icons.Filled.School,
                  accentColor = CrimsonRed,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                  label = biText(language, "সংরক্ষিত নম্বর এন্ট্রি", "Marks Entries"),
                  value = formatNum(language, marks.size),
                  icon = Icons.Filled.Assessment,
                  accentColor = AcademicNavy,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("results") },
                )
                KpiStatCard(
                  label = biText(language, "উপস্থিতি শিট", "Attendance Logs"),
                  value = formatNum(language, attendance.size),
                  icon = Icons.Filled.FactCheck,
                  accentColor = SuccessEmerald,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("attendance") },
                )
              }
            }
          }

          DashboardViewMode.STUDENT_PARENT -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                  label = biText(language, "গড় উপস্থিতি", "Attendance Rate"),
                  value = "${formatNum(language, attendanceRate)}%",
                  icon = Icons.Filled.FactCheck,
                  accentColor = SuccessEmerald,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("attendance") },
                )
                KpiStatCard(
                  label = biText(language, "পরিশোধিত রিসিট", "Paid Receipts"),
                  value = formatNum(language, payments.count { it.status == "PAID" }),
                  icon = Icons.Filled.AccountBalanceWallet,
                  accentColor = CrestGoldDark,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("accounts") },
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                  label = biText(language, "ফলাফল কার্ড", "Result Cards"),
                  value = formatNum(language, students.size),
                  icon = Icons.Filled.Assessment,
                  accentColor = AcademicNavy,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("results") },
                )
                KpiStatCard(
                  label = biText(language, "ডিজিটাল নোটিশ", "Active Notices"),
                  value = formatNum(language, notices.size),
                  icon = Icons.Filled.Announcement,
                  accentColor = WarningAmber,
                  modifier = Modifier.weight(1f),
                  onClick = { onNavigate("notices") },
                )
              }
            }
          }
        }
      }

      // Section A vs Section B Breakdown Card
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = biText(language, "শাখাভিত্তিক শিক্ষার্থী বিন্যাস", "Section Distribution (A Boys / B Girls)"),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            val total = (boysCount + girlsCount).coerceAtLeast(1)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                "${formatSectionShort(language, "A")}: ${formatNum(language, boysCount)}",
                style = MaterialTheme.typography.labelMedium,
                color = InfoIndigo,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                "${formatSectionShort(language, "B")}: ${formatNum(language, girlsCount)}",
                style = MaterialTheme.typography.labelMedium,
                color = CrimsonRed,
                fontWeight = FontWeight.SemiBold,
              )
            }
            LinearProgressIndicator(
              progress = { boysCount.toFloat() / total.toFloat() },
              color = InfoIndigo,
              trackColor = CrimsonRed.copy(alpha = 0.25f),
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(8.dp)),
            )
          }
        }
      }

      // Quick Actions Grid
      item {
        Text(
          text = biText(language, "দ্রুত মডিউল প্রবেশ", "Quick Modules"),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile(
              title = biText(language, "ভর্তি ফর্ম", "Admissions"),
              subtitle = biText(language, "নতুন ভর্তি ও রোল", "Enroll & Auto Roll"),
              icon = Icons.Filled.HowToReg,
              color = CrimsonRed,
              modifier = Modifier.weight(1f).testTag("quick_admissions"),
              onClick = { onNavigate("admissions") },
            )
            QuickActionTile(
              title = biText(language, "শিক্ষক ও স্টাফ", "Teachers"),
              subtitle = "${formatNum(language, teachers.size)} ${biText(language, "জন শিক্ষক", "Allocated")}",
              icon = Icons.Filled.SupervisorAccount,
              color = AcademicNavy,
              modifier = Modifier.weight(1f).testTag("quick_staff"),
              onClick = { onNavigate("notices") },
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile(
              title = biText(language, "আইডি কার্ড ও তালিকা", "Students & ID"),
              subtitle = biText(language, "প্রোফাইল ও প্রমোশন", "Profiles & Promote"),
              icon = Icons.Filled.Badge,
              color = InfoIndigo,
              modifier = Modifier.weight(1f).testTag("quick_students"),
              onClick = { onNavigate("students") },
            )
            QuickActionTile(
              title = biText(language, "নম্বর ও ফলাফল", "Marks & Merit"),
              subtitle = biText(language, "SSC গ্রেড ও PDF", "SSC Grade & PDF"),
              icon = Icons.Filled.Assessment,
              color = SuccessEmerald,
              modifier = Modifier.weight(1f).testTag("quick_results"),
              onClick = { onNavigate("results") },
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile(
              title = biText(language, "ক্যাম্পাস টুলস ও রুটিন", "Campus Suite"),
              subtitle = biText(language, "রুটিন, ছুটি, লাইব্রেরি, TC", "Routine, Leave, TC, Ledger"),
              icon = Icons.Filled.School,
              color = AcademicNavy,
              modifier = Modifier.weight(1f).testTag("quick_campus"),
              onClick = { onNavigate("campus") },
            )
            QuickActionTile(
              title = biText(language, "ক্যালেন্ডার ও সনদ", "Calendar & TC"),
              subtitle = biText(language, "পরীক্ষার কাউন্টডাউন ও PDF", "Countdown & Cert PDF"),
              icon = Icons.Filled.AccountBalanceWallet,
              color = CrestGoldDark,
              modifier = Modifier.weight(1f).testTag("quick_calendar"),
              onClick = { onNavigate("calendar") },
            )
          }
          if (isAdminMode) {
            QuickActionTile(
              title = biText(language, "ওয়েবসাইট ও লাইভ সিঙ্ক (bahslc.edu.bd)", "Website & Live Sync (bahslc.edu.bd)"),
              subtitle = biText(
                language,
                "লাইভ ওয়েবসাইট, নোটিশ/রুটিন/ফলাফল সিঙ্ক ও অনলাইন ভর্তি ইনবক্স",
                "Live site, publish notices/results & online admission inbox",
              ),
              icon = Icons.Filled.Language,
              color = InfoIndigo,
              modifier = Modifier.fillMaxWidth().testTag("quick_webportal"),
              onClick = { onNavigate("webportal") },
            )
          }
        }
      }

      // Notice Board Preview
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = biText(language, "সাম্প্রতিক নোটিশ বোর্ড", "Digital Notice Board"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = biText(language, "সব দেখুন", "View All"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .clickable { onNavigate("notices") }
              .padding(8.dp),
          )
        }
      }

      if (notices.isEmpty()) {
        item {
          EmptyStateCard(
            title = biText(language, "এখনও কোনো নোটিশ নেই", "No notices published yet"),
            message = biText(
              language,
              "নোটিশ বোর্ড থেকে পরীক্ষা, ছুটি বা বেতন সংক্রান্ত ঘোষণা প্রকাশ করুন।",
              "Publish exam, holiday, or fee announcements from the Notices module.",
            ),
            icon = Icons.Filled.Announcement,
          )
        }
      } else {
        items(notices.take(3)) { notice ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onNavigate("notices") },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
              1.dp,
              if (notice.priority == "HIGH") CrimsonRed.copy(alpha = 0.5f)
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            ),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = biText(language, notice.titleBn, notice.titleEn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = biText(language, notice.bodyBn, notice.bodyEn),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun DashboardModeChip(
  selected: Boolean,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = {
      Text(
        text = label,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fontWeight = FontWeight.SemiBold,
      )
    },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = AcademicNavy,
      selectedLabelColor = Color.White,
    ),
    modifier = modifier,
  )
}

@Composable
private fun QuickActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  color: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(21.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}
