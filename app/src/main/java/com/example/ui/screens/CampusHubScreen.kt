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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.biText
import com.example.data.model.AttendanceRecord
import com.example.data.model.CalendarEvent
import com.example.data.model.ClassRoutineItem
import com.example.data.model.ConductLog
import com.example.data.model.FeePayment
import com.example.data.model.HomeworkItem
import com.example.data.model.IssuedCertificate
import com.example.data.model.LeaveRequest
import com.example.data.model.LedgerEntry
import com.example.data.model.LibraryBook
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.ui.components.ExportActionBar
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrestGoldDark
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.CsvExporter
import com.example.util.ExtendedPdfExporter

@Composable
fun CampusHubScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onBack: () -> Unit,
  onNavigate: (String) -> Unit,
  students: List<Student>,
  teachers: List<Teacher>,
  attendance: List<AttendanceRecord>,
  payments: List<FeePayment>,
  routines: List<ClassRoutineItem>,
  homework: List<HomeworkItem>,
  leaves: List<LeaveRequest>,
  conductLogs: List<ConductLog>,
  ledger: List<LedgerEntry>,
  library: List<LibraryBook>,
  calendar: List<CalendarEvent>,
  certificates: List<IssuedCertificate>,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val pendingLeaves = leaves.count { it.status == "PENDING" }
  val issuedBooks = library.count { it.status == "ISSUED" }
  val balance = ledger.filter { it.entryType == "INCOME" }.sumOf { it.amount } -
    ledger.filter { it.entryType == "EXPENSE" }.sumOf { it.amount }

  Scaffold(
    topBar = {
      SchoolBrandHeader(
        language = language,
        title = biText(language, "ক্যাম্পাস ও অফিস টুলস", "Campus & Office Suite"),
        subtitle = biText(language, "সকল অতিরিক্ত সুবিধা ও PDF এক্সপোর্ট", "Routine, Leaves, Ledger, Library & Certificates"),
        onToggleLanguage = onToggleLanguage,
        onBack = onBack,
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Spacer(Modifier.height(4.dp))
        ExportActionBar(
          language = language,
          pdfLabelBn = "পূর্ণ স্কুল রিপোর্ট PDF",
          pdfLabelEn = "Full School PDF",
          onDownloadPdf = {
            ExtendedPdfExporter.exportSchoolSummaryPdf(context, students, teachers, payments, attendance, ledger)
              .onSuccess { onMessage("Saved PDF: $it") }
              .onFailure { onMessage("PDF failed: ${it.message}") }
          },
          onExportCsv = {
            CsvExporter.exportStudents(context, students)
              .onSuccess { onMessage("Saved CSV: $it") }
              .onFailure { onMessage("CSV failed: ${it.message}") }
          },
        )
      }

      item {
        CampusModuleCard(
          title = biText(language, "ক্লাস রুটিন ও বাড়ির কাজ", "Class Routine & Homework Diary"),
          subtitle = biText(
            language,
            "${routines.size} পিরিয়ড • ${homework.size} বাড়ির কাজ • প্রক্সি অ্যালার্ট",
            "${routines.size} periods • ${homework.size} assignments • Substitutions"
          ),
          icon = Icons.Filled.Schedule,
          accent = AcademicNavy,
          testTag = "campus_routine_card",
          onClick = { onNavigate("routine") },
        )
      }

      item {
        CampusModuleCard(
          title = biText(language, "ছুটি ও আচরণ/কাউন্সেলিং লগ", "Leaves & Conduct Counseling"),
          subtitle = biText(
            language,
            "$pendingLeaves অপেক্ষমাণ ছুটি • ${conductLogs.size} আচরণ রেকর্ড",
            "$pendingLeaves pending leaves • ${conductLogs.size} conduct entries"
          ),
          icon = Icons.Filled.EventBusy,
          accent = CrimsonRed,
          testTag = "campus_leaves_card",
          onClick = { onNavigate("leaves") },
        )
      }

      item {
        CampusModuleCard(
          title = biText(language, "আয়-ব্যয়, বেতন ও লাইব্রেরি", "Cashbook, Payroll & Library"),
          subtitle = biText(
            language,
            "ব্যালেন্স ৳$balance • $issuedBooks টি বই ইস্যুকৃত",
            "Balance BDT $balance • $issuedBooks books issued"
          ),
          icon = Icons.Filled.AccountBalanceWallet,
          accent = SuccessEmerald,
          testTag = "campus_ledger_card",
          onClick = { onNavigate("ledger") },
        )
      }

      item {
        CampusModuleCard(
          title = biText(language, "একাডেমিক ক্যালেন্ডার ও সনদপত্র", "Academic Calendar & Certificates"),
          subtitle = biText(
            language,
            "${calendar.size} ইভেন্ট • ${certificates.size} ইস্যুকৃত সনদ (TC/প্রশংসাপত্র)",
            "${calendar.size} events • ${certificates.size} issued TC/Testimonials"
          ),
          icon = Icons.Filled.WorkspacePremium,
          accent = CrestGoldDark,
          testTag = "campus_calendar_card",
          onClick = { onNavigate("calendar") },
        )
      }

      item {
        CampusModuleCard(
          title = biText(language, "ওয়েবসাইট ও লাইভ সিঙ্ক (bahslc.edu.bd)", "Website & Live Sync (bahslc.edu.bd)"),
          subtitle = biText(
            language,
            "লাইভ ওয়েবভিউ • নোটিশ/রুটিন/ফলাফল প্রকাশ • ওয়েব ভর্তি ও HTML কোড",
            "Live WebView • Publish notices/results • Web inbox & HTML widget",
          ),
          icon = Icons.Filled.Language,
          accent = InfoIndigo,
          testTag = "campus_webportal_card",
          onClick = { onNavigate("webportal") },
        )
      }

      item {
        Text(
          text = biText(language, "দ্রুত এক্সপোর্ট (PDF / CSV)", "Quick Exports (PDF / CSV)"),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
      }

      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickExportChip(
            label = biText(language, "উপস্থিতি CSV", "Attendance CSV"),
            icon = Icons.Filled.Assignment,
            accent = InfoIndigo,
            modifier = Modifier.weight(1f),
            onClick = {
              CsvExporter.exportAttendance(context, attendance)
                .onSuccess { onMessage("Saved CSV: $it") }
                .onFailure { onMessage("CSV failed: ${it.message}") }
            },
          )
          QuickExportChip(
            label = biText(language, "রুটিন PDF", "Routine PDF"),
            icon = Icons.Filled.CalendarMonth,
            accent = AcademicNavy,
            modifier = Modifier.weight(1f),
            onClick = {
              ExtendedPdfExporter.exportRoutinePdf(context, routines, "All")
                .onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
          )
        }
      }

      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickExportChip(
            label = biText(language, "লাইব্রেরি PDF", "Library PDF"),
            icon = Icons.Filled.LocalLibrary,
            accent = WarningAmber,
            modifier = Modifier.weight(1f),
            onClick = {
              ExtendedPdfExporter.exportLibraryPdf(context, library)
                .onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
          )
          QuickExportChip(
            label = biText(language, "রোল ও অ্যাক্সেস", "Role Registry"),
            icon = Icons.Filled.VerifiedUser,
            accent = SuccessEmerald,
            modifier = Modifier.weight(1f),
            onClick = { onNavigate("notices") },
          )
        }
      }
    }
  }
}

@Composable
private fun CampusModuleCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
      }
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun QuickExportChip(
  label: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = accent.copy(alpha = 0.1f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
      Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accent)
    }
  }
}
