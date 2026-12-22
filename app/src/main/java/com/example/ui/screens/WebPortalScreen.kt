package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Announcement
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatClassName
import com.example.core.formatExamTerm
import com.example.core.formatNum
import com.example.data.model.CalendarEvent
import com.example.data.model.ClassRoutineItem
import com.example.data.model.MarkEntry
import com.example.data.model.PublicAdmission
import com.example.data.model.SchoolNotice
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.data.model.WebSyncCounts
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrestGoldDark
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.QrAndAppLinksExporter
import com.example.util.WebIntegrationExporter

@Composable
fun WebPortalScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onBack: () -> Unit,
  isBootstrapAdmin: Boolean,
  isSyncing: Boolean,
  publicCounts: WebSyncCounts,
  webAdmissionsState: UiState<List<PublicAdmission>>,
  notices: List<SchoolNotice>,
  calendarEvents: List<CalendarEvent>,
  routines: List<ClassRoutineItem>,
  students: List<Student>,
  marks: List<MarkEntry>,
  onSyncNotices: () -> Unit,
  onSyncCalendar: () -> Unit,
  onSyncRoutines: () -> Unit,
  onSyncResults: (String, Long) -> Unit,
  onSyncAll: (String, Long) -> Unit,
  onApproveImport: (PublicAdmission) -> Unit,
  onRejectAdmission: (PublicAdmission) -> Unit,
  onDeleteAdmission: (String) -> Unit,
  onMessage: (String) -> Unit,
  autoSyncEnabled: Boolean = true,
  onToggleAutoSync: (Boolean) -> Unit = {},
  teachersCount: Int = 0,
  onSyncTeachers: () -> Unit = {},
  onSyncFees: () -> Unit = {},
  onSyncSummaries: (String, Long) -> Unit = { _, _ -> },
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedExamTerm by remember { mutableStateOf("ANNUAL") }
  val academicYear = 2026L

  Scaffold(
    topBar = {
      SchoolBrandHeader(
        language = language,
        title = biText(language, "ওয়েবসাইট ও লাইভ সিঙ্ক", "Website & Live Sync"),
        subtitle = "bahslc.edu.bd • EIIN ${SchoolConstants.SCHOOL_EIIN} • MPO ${SchoolConstants.SCHOOL_MPO}",
        onToggleLanguage = onToggleLanguage,
        onBack = onBack,
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      PrimaryTabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text(biText(language, "লাইভ সাইট", "Live Site"), maxLines = 1) },
          modifier = Modifier.testTag("tab_web_live"),
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text(biText(language, "লাইভ সিঙ্ক", "Live Sync"), maxLines = 1) },
          modifier = Modifier.testTag("tab_web_sync"),
        )
        Tab(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          text = { Text(biText(language, "ওয়েব ভর্তি", "Web Inbox"), maxLines = 1) },
          modifier = Modifier.testTag("tab_web_inbox"),
        )
      }

      when (selectedTab) {
        0 -> LiveWebsiteTab(language = language, onBack = onBack)
        1 -> LiveSyncTab(
          language = language,
          isBootstrapAdmin = isBootstrapAdmin,
          isSyncing = isSyncing,
          publicCounts = publicCounts,
          noticesCount = notices.size,
          calendarCount = calendarEvents.size,
          routinesCount = routines.size,
          marksCount = marks.size,
          selectedExamTerm = selectedExamTerm,
          onSelectExamTerm = { selectedExamTerm = it },
          onSyncNotices = onSyncNotices,
          onSyncCalendar = onSyncCalendar,
          onSyncRoutines = onSyncRoutines,
          onSyncResults = { onSyncResults(selectedExamTerm, academicYear) },
          onSyncAll = { onSyncAll(selectedExamTerm, academicYear) },
          autoSyncEnabled = autoSyncEnabled,
          onToggleAutoSync = onToggleAutoSync,
          teachersCount = teachersCount,
          onSyncTeachers = onSyncTeachers,
          onSyncFees = onSyncFees,
          onSyncSummaries = { onSyncSummaries(selectedExamTerm, academicYear) },
          onMessage = onMessage,
        )
        2 -> WebAdmissionInboxTab(
          language = language,
          isBootstrapAdmin = isBootstrapAdmin,
          webAdmissionsState = webAdmissionsState,
          onApproveImport = onApproveImport,
          onRejectAdmission = onRejectAdmission,
          onDeleteAdmission = onDeleteAdmission,
          onMessage = onMessage,
        )
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveWebsiteTab(
  language: AppLanguage,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var progress by remember { mutableIntStateOf(0) }
  var isLoading by remember { mutableStateOf(true) }
  var hasError by remember { mutableStateOf(false) }

  BackHandler {
    val wv = webViewRef
    if (wv != null && wv.canGoBack()) {
      wv.goBack()
    } else {
      onBack()
    }
  }

  val openInBrowser: () -> Unit = {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SchoolConstants.WEBSITE_URL)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Filled.Lock, contentDescription = "HTTPS", tint = SuccessEmerald, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = SchoolConstants.WEBSITE_URL,
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        IconButton(
          onClick = {
            hasError = false
            webViewRef?.reload()
          },
          modifier = Modifier.testTag("web_reload_btn"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = biText(language, "রিলোড", "Reload"))
        }
        IconButton(
          onClick = openInBrowser,
          modifier = Modifier.testTag("web_open_external_btn"),
        ) {
          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = biText(language, "ব্রাউজারে খুলুন", "Open in browser"))
        }
      }
    }

    if (isLoading && progress in 1..99) {
      LinearProgressIndicator(
        progress = { progress / 100f },
        color = AcademicNavy,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
          WebView(ctx).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            webChromeClient = object : WebChromeClient() {
              override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress = newProgress
                isLoading = newProgress < 100
              }
            }
            webViewClient = object : WebViewClient() {
              override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val host = uri.host?.lowercase().orEmpty()
                val allowed = uri.scheme == "https" &&
                  (host == SchoolConstants.WEBSITE_HOST || host.endsWith(".${SchoolConstants.WEBSITE_HOST}"))
                return if (allowed) {
                  false
                } else {
                  runCatching {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                  }
                  true
                }
              }

              override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                hasError = false
                isLoading = true
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                isLoading = false
              }

              override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
              ) {
                if (request?.isForMainFrame == true) {
                  hasError = true
                  isLoading = false
                }
              }
            }
            loadUrl(SchoolConstants.WEBSITE_URL)
            webViewRef = this
          }
        },
      )

      if (hasError) {
        Surface(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(Icons.Filled.Web, contentDescription = null, tint = AcademicNavy, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(12.dp))
            Text(
              biText(language, "ওয়েবসাইট লোড করা যায়নি", "Could not load bahslc.edu.bd"),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              biText(
                language,
                "ইন্টারনেট সংযোগ পরীক্ষা করুন অথবা নিচের বাটন দিয়ে ব্রাউজারে খুলুন।",
                "Check your internet connection or open the official site in your browser.",
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(onClick = {
                hasError = false
                webViewRef?.loadUrl(SchoolConstants.WEBSITE_URL)
              }) {
                Text(biText(language, "পুনরায় চেষ্টা", "Retry"))
              }
              OutlinedButton(onClick = openInBrowser) {
                Text(biText(language, "ব্রাউজারে খুলুন", "Open Browser"))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LiveSyncTab(
  language: AppLanguage,
  isBootstrapAdmin: Boolean,
  isSyncing: Boolean,
  publicCounts: WebSyncCounts,
  noticesCount: Int,
  calendarCount: Int,
  routinesCount: Int,
  marksCount: Int,
  selectedExamTerm: String,
  onSelectExamTerm: (String) -> Unit,
  onSyncNotices: () -> Unit,
  onSyncCalendar: () -> Unit,
  onSyncRoutines: () -> Unit,
  onSyncResults: () -> Unit,
  onSyncAll: () -> Unit,
  onMessage: (String) -> Unit,
  autoSyncEnabled: Boolean = true,
  onToggleAutoSync: (Boolean) -> Unit = {},
  teachersCount: Int = 0,
  onSyncTeachers: () -> Unit = {},
  onSyncFees: () -> Unit = {},
  onSyncSummaries: () -> Unit = {},
) {
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = com.example.ui.theme.SoftGreenSurface,
        border = BorderStroke(1.dp, com.example.ui.theme.SoftGreenBorder),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = com.example.ui.theme.SoftGreenPrimary, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                biText(language, "bahslc.edu.bd লাইভ সিঙ্ক ব্রিজ", "bahslc.edu.bd Live Sync Bridge"),
                style = MaterialTheme.typography.titleMedium,
                color = com.example.ui.theme.InkPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                biText(
                  language,
                  "অ্যাপ ও ওয়েবসাইট একই Firestore ডেটাবেজে একসাথে কাজ করবে",
                  "App & website share the same real-time Firestore feed",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = com.example.ui.theme.SoftBlueDark,
              )
            }
          }
          Text(
            biText(
              language,
              "গোপনীয়তা সুরক্ষিত: শিক্ষার্থীর ফোন, ঠিকানা ও ব্যক্তিগত তথ্য কখনোই পাবলিক ওয়েবসাইটে প্রকাশিত হয় না।",
              "Privacy safe: student phones, addresses & private PII stay strictly private in the app.",
            ),
            style = MaterialTheme.typography.labelSmall,
            color = com.example.ui.theme.InkSecondary,
          )
          Button(
            onClick = onSyncAll,
            enabled = isBootstrapAdmin && !isSyncing,
            colors = ButtonDefaults.buttonColors(
              containerColor = com.example.ui.theme.SoftGreenPrimary,
              contentColor = com.example.ui.theme.CleanWhite,
            ),
            modifier = Modifier.fillMaxWidth().testTag("sync_all_web_button"),
          ) {
            if (isSyncing) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = com.example.ui.theme.CleanWhite)
              Spacer(Modifier.width(8.dp))
            } else {
              Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
            }
            Text(
              biText(language, "সব তথ্য একসাথে ওয়েবসাইটে সিঙ্ক করুন", "Sync All to Website Now"),
              fontWeight = FontWeight.Bold,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                biText(language, "লাইভ অটো-সিঙ্ক চালু", "Live Auto-Sync Enabled"),
                style = MaterialTheme.typography.labelLarge,
                color = com.example.ui.theme.InkPrimary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                biText(language, "নোটিশ/ক্যালেন্ডার/রুটিন/শিক্ষক সেভ হলেই আপডেট", "Auto-publishes notices, calendar, routine & teachers"),
                style = MaterialTheme.typography.labelSmall,
                color = com.example.ui.theme.SoftBlueDark,
              )
            }
            Switch(
              checked = autoSyncEnabled,
              onCheckedChange = onToggleAutoSync,
              enabled = isBootstrapAdmin,
              modifier = Modifier.testTag("auto_sync_web_switch"),
            )
          }
        }
      }
    }

    if (!isBootstrapAdmin) {
      item {
        ErrorStateCard(
          biText(
            language,
            "ওয়েবসাইটে তথ্য প্রকাশ করতে প্রধান অ্যাডমিন অ্যাকাউন্ট (amhubaib@gmail.com) দিয়ে সাইন ইন করুন।",
            "Sign in with the verified admin account (amhubaib@gmail.com) to publish updates to bahslc.edu.bd.",
          )
        )
      }
    }

    item {
      SyncItemCard(
        title = biText(language, "নোটিশ বোর্ড", "Digital Notice Board"),
        subtitle = biText(
          language,
          "অ্যাপে: ${formatNum(language, noticesCount)} • ওয়েবসাইটে লাইভ: ${formatNum(language, publicCounts.noticesCount)}",
          "In App: $noticesCount • Live on Web: ${publicCounts.noticesCount}",
        ),
        icon = Icons.Filled.Announcement,
        accent = CrimsonRed,
        enabled = isBootstrapAdmin && !isSyncing,
        testTag = "sync_notices_btn",
        onSync = onSyncNotices,
      )
    }

    item {
      SyncItemCard(
        title = biText(language, "একাডেমিক ক্যালেন্ডার", "Academic Calendar"),
        subtitle = biText(
          language,
          "অ্যাপে: ${formatNum(language, calendarCount)} • ওয়েবসাইটে লাইভ: ${formatNum(language, publicCounts.calendarCount)}",
          "In App: $calendarCount • Live on Web: ${publicCounts.calendarCount}",
        ),
        icon = Icons.Filled.CalendarMonth,
        accent = CrestGoldDark,
        enabled = isBootstrapAdmin && !isSyncing,
        testTag = "sync_calendar_btn",
        onSync = onSyncCalendar,
      )
    }

    item {
      SyncItemCard(
        title = biText(language, "ক্লাস রুটিন", "Class Routine"),
        subtitle = biText(
          language,
          "অ্যাপে: ${formatNum(language, routinesCount)} • ওয়েবসাইটে লাইভ: ${formatNum(language, publicCounts.routinesCount)}",
          "In App: $routinesCount • Live on Web: ${publicCounts.routinesCount}",
        ),
        icon = Icons.Filled.Schedule,
        accent = InfoIndigo,
        enabled = isBootstrapAdmin && !isSyncing,
        testTag = "sync_routines_btn",
        onSync = onSyncRoutines,
      )
    }

    item {
      SyncItemCard(
        title = biText(language, "শিক্ষক ও স্টাফ ডিরেক্টরি (ছবি ও বিবরণসহ)", "Teachers & Staff Directory (Full Details)"),
        subtitle = biText(
          language,
          "অ্যাপে: ${formatNum(language, teachersCount)} • ওয়েবসাইটে লাইভ: ${formatNum(language, publicCounts.teachersCount)}",
          "In App: $teachersCount • Live on Web: ${publicCounts.teachersCount}",
        ),
        icon = Icons.Filled.Groups,
        accent = AcademicNavy,
        enabled = isBootstrapAdmin && !isSyncing,
        testTag = "sync_teachers_btn",
        onSync = onSyncTeachers,
      )
    }

    item {
      SyncItemCard(
        title = biText(language, "অফিসিয়াল ফি কাঠামো (৬ষ্ঠ–১০ম)", "Official Fee Structure (6–10)"),
        subtitle = biText(
          language,
          "ওয়েবসাইটে প্রকাশিত শ্রেণি: ${formatNum(language, publicCounts.feesCount)}",
          "Class schedules live on Web: ${publicCounts.feesCount}",
        ),
        icon = Icons.Filled.Payments,
        accent = CrestGoldDark,
        enabled = isBootstrapAdmin && !isSyncing,
        testTag = "sync_fees_btn",
        onSync = onSyncFees,
      )
    }

    item {
      SyncItemCard(
        title = biText(language, "শিক্ষার্থীর সামারি PDF ডেটা প্রকাশ", "Publish Student Summary PDFs"),
        subtitle = biText(
          language,
          "রোল, শিক্ষাবর্ষ ও শ্রেণি দিয়ে শিক্ষার্থীরা ফলাফল, বেতন ও উপস্থিতির সামারি PDF ডাউনলোড করতে পারবে",
          "Enables Roll + Year + Class self-service Result, Fees & Attendance Summary PDF download",
        ),
        icon = Icons.Filled.PictureAsPdf,
        accent = SuccessEmerald,
        enabled = isBootstrapAdmin && !isSyncing,
        testTag = "sync_summaries_btn",
        onSync = onSyncSummaries,
      )
    }

    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SyncRowHeader(
            title = biText(language, "প্রকাশিত পরীক্ষার ফলাফল (নন-PII)", "Published Results Summary (Non-PII)"),
            subtitle = biText(
              language,
              "মার্ক এন্ট্রি: ${formatNum(language, marksCount)} • ওয়েবসাইটে প্রকাশিত: ${formatNum(language, publicCounts.resultsCount)}",
              "Mark entries: $marksCount • Live on Web: ${publicCounts.resultsCount}",
            ),
            icon = Icons.Filled.Assessment,
            accent = SuccessEmerald,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SchoolConstants.EXAM_TERMS) { term ->
              FilterChip(
                selected = selectedExamTerm == term,
                onClick = { onSelectExamTerm(term) },
                label = { Text(formatExamTerm(language, term)) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = AcademicNavy,
                  selectedLabelColor = Color.White,
                ),
              )
            }
          }
          Button(
            onClick = onSyncResults,
            enabled = isBootstrapAdmin && !isSyncing,
            modifier = Modifier.fillMaxWidth().testTag("sync_results_btn"),
          ) {
            Text(biText(language, "নির্বাচিত পরীক্ষার ফলাফল প্রকাশ করুন", "Publish Selected Exam Results"))
          }
        }
      }
    }

    item {
      Text(
        biText(language, "ওয়েবমাস্টার ইন্টিগ্রেশন ফাইল", "Webmaster Setup Files"),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(6.dp))
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = {
            WebIntegrationExporter.exportWebWidgetHtml(context)
              .onSuccess { onMessage("Saved HTML Widget: $it") }
              .onFailure { onMessage("Export failed: ${it.message}") }
          },
          colors = ButtonDefaults.buttonColors(containerColor = InfoIndigo),
          modifier = Modifier.fillMaxWidth().testTag("export_web_html_btn"),
        ) {
          Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(biText(language, "ওয়েবসাইট HTML কোড ডাউনলোড করুন", "Download bahslc.edu.bd HTML Widget"))
        }
        OutlinedButton(
          onClick = {
            WebIntegrationExporter.exportWebSyncGuidePdf(context)
              .onSuccess { onMessage("Saved PDF Guide: $it") }
              .onFailure { onMessage("PDF failed: ${it.message}") }
          },
          border = BorderStroke(1.dp, AcademicNavy),
          modifier = Modifier.fillMaxWidth().testTag("export_web_pdf_btn"),
        ) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(biText(language, "ওয়েবসাইট সেটআপ গাইড PDF ডাউনলোড", "Download Setup Guide PDF"), color = AcademicNavy)
        }
        OutlinedButton(
          onClick = {
            QrAndAppLinksExporter.exportWebsiteQrPosterPdf(context)
              .onSuccess { onMessage("Saved QR Poster PDF: $it") }
              .onFailure { onMessage("QR Poster failed: ${it.message}") }
          },
          border = BorderStroke(1.dp, CrestGoldDark),
          modifier = Modifier.fillMaxWidth().testTag("export_qr_poster_btn"),
        ) {
          Icon(Icons.Filled.QrCode2, contentDescription = null, tint = AcademicNavy, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(biText(language, "নোটিশবোর্ড QR পোস্টার PDF ডাউনলোড", "Download QR Noticeboard Poster PDF"), color = AcademicNavy)
        }
        OutlinedButton(
          onClick = {
            QrAndAppLinksExporter.exportAssetLinksJson(context)
              .onSuccess { onMessage("Saved assetlinks.json: $it") }
              .onFailure { onMessage("Export failed: ${it.message}") }
          },
          border = BorderStroke(1.dp, InfoIndigo),
          modifier = Modifier.fillMaxWidth().testTag("export_assetlinks_btn"),
        ) {
          Icon(Icons.Filled.Link, contentDescription = null, tint = InfoIndigo, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(biText(language, "App Links assetlinks.json ডাউনলোড", "Download assetlinks.json (App Links)"), color = InfoIndigo)
        }
        OutlinedButton(
          onClick = {
            QrAndAppLinksExporter.exportSmsGatewayGuidePdf(context)
              .onSuccess { onMessage("Saved SMS Blueprint PDF: $it") }
              .onFailure { onMessage("PDF failed: ${it.message}") }
          },
          border = BorderStroke(1.dp, AcademicNavy),
          modifier = Modifier.fillMaxWidth().testTag("export_sms_guide_btn"),
        ) {
          Icon(Icons.Filled.Sms, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(biText(language, "SMS গেটওয়ে সেটআপ ব্লুপ্রিন্ট PDF", "Download SMS Gateway Blueprint PDF"), color = AcademicNavy)
        }
      }
    }
  }
}

@Composable
private fun SyncItemCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  enabled: Boolean,
  testTag: String,
  onSync: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Button(
        onClick = onSync,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.testTag(testTag),
      ) {
        Text("Sync")
      }
    }
  }
}

@Composable
private fun SyncRowHeader(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Box(
      modifier = Modifier
        .size(42.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(accent.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun WebAdmissionInboxTab(
  language: AppLanguage,
  isBootstrapAdmin: Boolean,
  webAdmissionsState: UiState<List<PublicAdmission>>,
  onApproveImport: (PublicAdmission) -> Unit,
  onRejectAdmission: (PublicAdmission) -> Unit,
  onDeleteAdmission: (String) -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current

  if (!isBootstrapAdmin) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      ErrorStateCard(
        biText(
          language,
          "ওয়েবসাইটের অনলাইন ভর্তি আবেদন দেখতে প্রধান অ্যাডমিন অ্যাকাউন্ট (amhubaib@gmail.com) দিয়ে সাইন ইন করুন।",
          "Sign in with the verified admin account (amhubaib@gmail.com) to view online admissions from bahslc.edu.bd.",
        )
      )
    }
    return
  }

  when (webAdmissionsState) {
    UiState.Loading -> LoadingStateBox(biText(language, "আবেদন লোড হচ্ছে...", "Loading web admissions..."))
    is UiState.Error -> ErrorStateCard(webAdmissionsState.message)
    is UiState.Success -> {
      val list = webAdmissionsState.data
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          ExportActionBar(
            language = language,
            pdfLabelBn = "ওয়েব ভর্তি তালিকা PDF",
            pdfLabelEn = "Web Admissions PDF",
            modifier = Modifier.padding(0.dp),
            onDownloadPdf = {
              WebIntegrationExporter.exportWebAdmissionsPdf(context, list)
                .onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
          )
        }

        if (list.isEmpty()) {
          item {
            EmptyStateCard(
              title = biText(language, "ওয়েবসাইট থেকে নতুন কোনো আবেদন নেই", "No web admissions yet"),
              message = biText(
                language,
                "bahslc.edu.bd ওয়েবসাইটে ভর্তি ফর্ম পূরণ করলে তা তাৎক্ষণিকভাবে এখানে চলে আসবে।",
                "Applications submitted from bahslc.edu.bd appear here instantly in real time.",
              ),
              icon = Icons.Filled.HowToReg,
            )
          }
        } else {
          items(list, key = { it.id }) { app ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      biText(language, app.applicantNameBn, app.applicantNameEn),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      "${formatClassName(language, app.targetClass.toInt())} • ${app.groupName} • ${app.parentPhone}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  StatusPill(text = app.status, positive = app.status == "APPROVED")
                }
                if (app.trackingCode.isNotBlank()) {
                  Text(
                    "${biText(language, "ট্র্যাকিং কোড", "Tracking")}: ${app.trackingCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AcademicNavy,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                if (app.previousSchool.isNotBlank()) {
                  Text(
                    "${biText(language, "পূর্ববর্তী স্কুল", "Previous")}: ${app.previousSchool}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (app.status == "PENDING") {
                    Button(
                      onClick = { onApproveImport(app) },
                      colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(biText(language, "অনুমোদন ও আমদানি", "Import"), maxLines = 1)
                    }
                    OutlinedButton(onClick = { onRejectAdmission(app) }) {
                      Icon(Icons.Filled.Close, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                    }
                  }
                  IconButton(onClick = { onDeleteAdmission(app.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
