package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.core.AppLanguage
import com.example.core.LanguagePreferences
import com.example.core.LocalAppLanguage
import com.example.core.biText
import com.example.data.firebase.BahsRepository
import com.example.data.firebase.ExtendedBahsRepository
import com.example.data.firebase.WebSyncRepository
import com.example.data.model.DashboardViewMode
import com.example.data.model.UiState
import com.example.ui.components.StaffSessionBanner
import com.example.ui.components.TeacherLoginDialog
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AdmissionScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarAndCertScreen
import com.example.ui.screens.CampusHubScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LeaveAndConductScreen
import com.example.ui.screens.LedgerAndLibraryScreen
import com.example.ui.screens.MarksAndResultsScreen
import com.example.ui.screens.NoticesAndStaffScreen
import com.example.ui.screens.RoutineAndHomeworkScreen
import com.example.ui.screens.StudentPortalScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.WebPortalScreen
import com.example.ui.theme.AcademicNavy
import com.example.ui.viewmodel.BahsViewModel
import com.example.ui.viewmodel.ExtendedBahsViewModel
import com.example.ui.viewmodel.WebSyncViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class NavDestination(
  val route: String,
  val labelBn: String,
  val labelEn: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val primaryDestinations = listOf(
  NavDestination("dashboard", "ড্যাশবোর্ড", "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
  NavDestination("students", "শিক্ষার্থী", "Students", Icons.Filled.Groups, Icons.Outlined.Groups),
  NavDestination("attendance", "উপস্থিতি", "Attend", Icons.Filled.FactCheck, Icons.Outlined.FactCheck),
  NavDestination("results", "ফলাফল", "Results", Icons.Filled.Assessment, Icons.Outlined.Assessment),
  NavDestination("accounts", "হিসাব", "Fees", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
)

@Composable
fun BahsApp(startOnWebPortal: Boolean = false) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val langPrefs = remember { LanguagePreferences(context.applicationContext) }
  val language by langPrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.BN)

  val toggleLanguage: () -> Unit = {
    val next = if (language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
    scope.launch { langPrefs.setLanguage(next) }
  }

  var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
  var showStudentPortal by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  CompositionLocalProvider(LocalAppLanguage provides language) {
    val user = currentUser
    if (user == null) {
      if (showStudentPortal) {
        val publicWebVm: WebSyncViewModel = viewModel(
          key = "public_student_portal",
          factory = viewModelFactory {
            initializer {
              val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
              val dbId = app.getString(R.string.firestore_database_id)
              val db = FirebaseFirestore.getInstance(dbId)
              WebSyncViewModel(WebSyncRepository(db), currentUserId = "")
            }
          },
        )
        StudentPortalScreen(
          language = language,
          onToggleLanguage = toggleLanguage,
          webVm = publicWebVm,
          onBackToLogin = { showStudentPortal = false },
        )
      } else {
        AuthScreen(
          language = language,
          onToggleLanguage = toggleLanguage,
          onAuthSuccess = {
            showStudentPortal = false
            currentUser = Firebase.auth.currentUser
          },
          onOpenStudentPortal = { showStudentPortal = true },
        )
      }
    } else {
      val uid = user.uid
      key(uid) {
        AuthenticatedShell(
          currentUser = user,
          language = language,
          langPrefs = langPrefs,
          onToggleLanguage = toggleLanguage,
          startOnWebPortal = startOnWebPortal,
        )
      }
    }
  }
}

@Composable
private fun AuthenticatedShell(
  currentUser: FirebaseUser,
  language: AppLanguage,
  langPrefs: LanguagePreferences,
  onToggleLanguage: () -> Unit,
  startOnWebPortal: Boolean = false,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }
  val uid = currentUser.uid

  val vm: BahsViewModel = viewModel(
    key = uid,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
        val dbId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)
        BahsViewModel(BahsRepository(db), uid)
      }
    },
  )

  val extVm: ExtendedBahsViewModel = viewModel(
    key = "ext_$uid",
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
        val dbId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)
        ExtendedBahsViewModel(ExtendedBahsRepository(db), uid)
      }
    },
  )

  val webVm: WebSyncViewModel = viewModel(
    key = "web_$uid",
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
        val dbId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)
        WebSyncViewModel(WebSyncRepository(db), currentUserId = uid)
      }
    },
  )

  val profileState by vm.userProfile.collectAsStateWithLifecycle()

  LaunchedEffect(language, profileState) {
    val existingProfile = (profileState as? UiState.Success)?.data
    if (existingProfile != null && existingProfile.languageCode != language.code) {
      vm.syncLanguageToProfile(language)
    }
  }

  LaunchedEffect(vm) {
    vm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }
  LaunchedEffect(extVm) {
    extVm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }
  LaunchedEffect(webVm) {
    webVm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  val studentsState by vm.studentsState.collectAsStateWithLifecycle()
  val admissionsState by vm.admissionsState.collectAsStateWithLifecycle()
  val attendanceState by vm.attendanceState.collectAsStateWithLifecycle()
  val marksState by vm.marksState.collectAsStateWithLifecycle()
  val paymentsState by vm.paymentsState.collectAsStateWithLifecycle()
  val noticesState by vm.noticesState.collectAsStateWithLifecycle()
  val teachersState by vm.teachersState.collectAsStateWithLifecycle()
  val dashboardMode by vm.dashboardMode.collectAsStateWithLifecycle()

  val routinesState by extVm.routinesState.collectAsStateWithLifecycle()
  val homeworkState by extVm.homeworkState.collectAsStateWithLifecycle()
  val leavesState by extVm.leavesState.collectAsStateWithLifecycle()
  val conductState by extVm.conductState.collectAsStateWithLifecycle()
  val ledgerState by extVm.ledgerState.collectAsStateWithLifecycle()
  val libraryState by extVm.libraryState.collectAsStateWithLifecycle()
  val calendarState by extVm.calendarState.collectAsStateWithLifecycle()
  val certificatesState by extVm.certificatesState.collectAsStateWithLifecycle()
  val roleLinksState by extVm.roleLinksState.collectAsStateWithLifecycle()

  val webCounts by webVm.publicCounts.collectAsStateWithLifecycle()
  val webAdmissionsState by webVm.webAdmissionsState.collectAsStateWithLifecycle()
  val isWebSyncing by webVm.isSyncing.collectAsStateWithLifecycle()
  val teacherAccountsState by webVm.teacherAccountsState.collectAsStateWithLifecycle()
  val activeStaffSession by webVm.activeStaffSession.collectAsStateWithLifecycle()
  val autoSyncEnabled by langPrefs.autoSyncWebFlow.collectAsStateWithLifecycle(initialValue = true)
  var showTeacherLoginDialog by remember { mutableStateOf(false) }

  val isAdminMode = activeStaffSession == null
  val lockedClass: Int? = activeStaffSession?.takeIf { it.isSectionLocked }?.assignedClass?.toInt()
  val lockedSection: String? = activeStaffSession?.takeIf { it.isSectionLocked }?.assignedSection
  val canEditOffice = activeStaffSession == null || activeStaffSession?.isOfficeStaff == true
  val denyAdminAction: () -> Unit = {
    extVm.notifyMessage(
      biText(language, "এই কাজের জন্য অ্যাডমিন আনলক প্রয়োজন।", "Admin unlock required for this action.")
    )
  }
  val denyBranchAction: () -> Unit = {
    extVm.notifyMessage(
      biText(
        language,
        "আপনি শুধুমাত্র আপনার নির্ধারিত শ্রেণি ও শাখার তথ্য পরিবর্তন করতে পারবেন।",
        "You can only modify records in your assigned class & section.",
      )
    )
  }
  val canEditBranch: (Long, String) -> Boolean = { cls, sec ->
    val session = activeStaffSession
    when {
      session == null || session.isOfficeStaff -> true
      session.isSectionLocked -> session.matchesSection(cls, sec)
      else -> false
    }
  }
  val canEditAcademicBranch: (Long, String) -> Boolean = { cls, sec ->
    val session = activeStaffSession
    when {
      session == null -> true
      session.isSectionLocked -> session.matchesSection(cls, sec)
      session.isTeacher -> true
      else -> false
    }
  }

  val studentList = (studentsState as? UiState.Success)?.data.orEmpty()
  val teacherList = (teachersState as? UiState.Success)?.data.orEmpty()
  val attendanceList = (attendanceState as? UiState.Success)?.data.orEmpty()
  val marksList = (marksState as? UiState.Success)?.data.orEmpty()
  val noticesList = (noticesState as? UiState.Success)?.data.orEmpty()
  val routinesList = (routinesState as? UiState.Success)?.data.orEmpty()
  val paymentList = (paymentsState as? UiState.Success)?.data.orEmpty()
  val leaveList = (leavesState as? UiState.Success)?.data.orEmpty()
  val ledgerList = (ledgerState as? UiState.Success)?.data.orEmpty()
  val calendarList = (calendarState as? UiState.Success)?.data.orEmpty()
  val roleLinkList = (roleLinksState as? UiState.Success)?.data.orEmpty()

  // Debounced Live Auto-Sync to bahslc.edu.bd whenever admin edits key public data
  LaunchedEffect(noticesList, autoSyncEnabled, isAdminMode) {
    if (autoSyncEnabled && webVm.isBootstrapAdmin && isAdminMode && noticesList.isNotEmpty()) {
      delay(1200L)
      webVm.syncNotices(noticesList, silent = true)
    }
  }
  LaunchedEffect(calendarList, autoSyncEnabled, isAdminMode) {
    if (autoSyncEnabled && webVm.isBootstrapAdmin && isAdminMode && calendarList.isNotEmpty()) {
      delay(1200L)
      webVm.syncCalendar(calendarList, silent = true)
    }
  }
  LaunchedEffect(routinesList, autoSyncEnabled, isAdminMode) {
    if (autoSyncEnabled && webVm.isBootstrapAdmin && isAdminMode && routinesList.isNotEmpty()) {
      delay(1200L)
      webVm.syncRoutines(routinesList, silent = true)
    }
  }
  LaunchedEffect(teacherList, autoSyncEnabled, isAdminMode) {
    if (autoSyncEnabled && webVm.isBootstrapAdmin && isAdminMode && teacherList.isNotEmpty()) {
      delay(1200L)
      webVm.syncTeachers(teacherList, silent = true)
    }
  }

  val handleAdminUnlock: () -> Unit = {
    onGoogleSignInClicked(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        webVm.clearStaffSession()
        extVm.notifyMessage(biText(language, "অ্যাডমিন মোড আনলক হয়েছে।", "Admin mode unlocked."))
      },
      onAuthError = { msg -> extVm.notifyMessage(msg) },
      scope = scope,
      onAuthCancelled = {},
    )
  }

  val navController = rememberNavController()
  LaunchedEffect(startOnWebPortal) {
    if (startOnWebPortal) {
      navController.navigate("webportal") { launchSingleTop = true }
    }
  }
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: "dashboard"
  val showBottomNav = primaryDestinations.any { it.route == currentRoute }

  val navigateTopLevel: (String) -> Unit = { route ->
    navController.navigate(route) {
      if (primaryDestinations.any { it.route == route }) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
        ) {
          primaryDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationRailItem(
              selected = selected,
              onClick = { navigateTopLevel(dest.route) },
              icon = {
                Icon(
                  imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = biText(language, dest.labelBn, dest.labelEn),
                )
              },
              label = { Text(biText(language, dest.labelBn, dest.labelEn), maxLines = 1) },
              modifier = Modifier.testTag("nav_${dest.route}"),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
          if (!useRail && showBottomNav) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface,
              modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
            ) {
              primaryDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTopLevel(dest.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = biText(language, dest.labelBn, dest.labelEn),
                    )
                  },
                  label = { Text(biText(language, dest.labelBn, dest.labelEn), maxLines = 1) },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = com.example.ui.theme.SoftGreenDark,
                    selectedTextColor = com.example.ui.theme.SoftGreenDark,
                    indicatorColor = com.example.ui.theme.SoftGreenSurface,
                  ),
                  modifier = Modifier.testTag("nav_${dest.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          val staffSession = activeStaffSession
          if (staffSession != null) {
            StaffSessionBanner(
              language = language,
              session = staffSession,
              onSwitchTeacher = { showTeacherLoginDialog = true },
              onAdminUnlock = handleAdminUnlock,
            )
          }
          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            NavHost(
              navController = navController,
              startDestination = "dashboard",
            ) {
            composable("dashboard") {
              DashboardScreen(
                language = language,
                dashboardMode = dashboardMode,
                onSelectMode = vm::setDashboardMode,
                onToggleLanguage = onToggleLanguage,
                studentsState = studentsState,
                admissionsState = admissionsState,
                attendanceState = attendanceState,
                marksState = marksState,
                paymentsState = paymentsState,
                noticesState = noticesState,
                teachersState = teachersState,
                onNavigate = navigateTopLevel,
                calendarEvents = calendarList,
                ledgerEntries = ledgerList,
                isAdminMode = isAdminMode,
                onOpenTeacherLogin = { showTeacherLoginDialog = true },
                onMessage = extVm::notifyMessage,
              )
            }
            composable("students") {
              StudentsScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                studentsState = studentsState,
                onSaveStudent = { s, existingId, done ->
                  if (canEditBranch(s.classLevel, s.section)) vm.saveStudent(s, existingId, done)
                  else if (activeStaffSession?.isSectionLocked == true) denyBranchAction() else denyAdminAction()
                },
                onDeleteStudent = { id -> if (isAdminMode) vm.deleteStudent(id) else denyAdminAction() },
                onPromoteSection = { list, cls, sec -> if (isAdminMode) vm.promoteSection(list, cls, sec) else denyAdminAction() },
                lockedClass = lockedClass,
                lockedSection = lockedSection,
                onDownloadSummary = { stu ->
                  val summary = com.example.data.firebase.WebSyncRepository.buildStudentSummary(
                    student = stu,
                    marks = marksList,
                    attendance = attendanceList,
                    payments = paymentList,
                    examTerm = "ANNUAL",
                    academicYear = 2026L,
                  )
                  com.example.util.ExtendedPdfExporter.exportStudentSummaryPdf(context, summary)
                    .onSuccess { extVm.notifyMessage("Saved Summary PDF: $it") }
                    .onFailure { extVm.notifyMessage("PDF failed: ${it.message}") }
                },
                onMessage = extVm::notifyMessage,
              )
            }
            composable("admissions") {
              AdmissionScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                onBack = { navController.popBackStack() },
                admissionsState = admissionsState,
                studentsState = studentsState,
                onSubmitApplication = { app, done ->
                  val sec = if (app.gender.equals("GIRL", true)) "B" else "A"
                  if (canEditBranch(app.targetClass, sec)) vm.submitAdmission(app, done)
                  else if (activeStaffSession?.isSectionLocked == true) denyBranchAction() else denyAdminAction()
                },
                onApproveApplication = { app, stuList, paid ->
                  val sec = app.assignedSection.ifBlank { if (app.gender.equals("GIRL", true)) "B" else "A" }
                  if (canEditBranch(app.targetClass, sec)) vm.approveAdmission(app, stuList, paid)
                  else if (activeStaffSession?.isSectionLocked == true) denyBranchAction() else denyAdminAction()
                },
                lockedClass = lockedClass,
                lockedSection = lockedSection,
                onMessage = extVm::notifyMessage,
              )
            }
            composable("attendance") {
              AttendanceScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                studentsState = studentsState,
                attendanceState = attendanceState,
                onSaveAttendance = { dateKey, cls, sec, entries, alertSent ->
                  if (canEditAcademicBranch(cls.toLong(), sec)) {
                    vm.saveAttendance(dateKey, cls, sec, entries, alertSent)
                  } else denyBranchAction()
                },
                approvedLeaves = leaveList,
                lockedClass = lockedClass,
                lockedSection = lockedSection,
                onMessage = extVm::notifyMessage,
              )
            }
            composable("results") {
              MarksAndResultsScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                studentsState = studentsState,
                marksState = marksState,
                onSaveMark = { entry, done ->
                  if (canEditAcademicBranch(entry.classLevel, entry.section)) {
                    vm.saveMarkEntry(entry, done)
                  } else denyBranchAction()
                },
                payments = paymentList,
                lockedClass = lockedClass,
                lockedSection = lockedSection,
                onMessage = extVm::notifyMessage,
              )
            }
            composable("accounts") {
              AccountsScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                studentsState = studentsState,
                paymentsState = paymentsState,
                onRecordPayment = { p, done ->
                  if (canEditBranch(p.classLevel, p.section)) vm.recordPayment(p, done)
                  else if (activeStaffSession?.isSectionLocked == true) denyBranchAction() else denyAdminAction()
                },
                onAutoBillMonth = { month, amt ->
                  if (canEditOffice) {
                    extVm.generateMonthlyInvoices(studentList, month, amt, currentUser.displayName.orEmpty())
                  } else denyAdminAction()
                },
                onOpenLedger = { navigateTopLevel("ledger") },
                lockedClass = lockedClass,
                lockedSection = lockedSection,
                onMessage = extVm::notifyMessage,
              )
            }
            composable("notices") {
              NoticesAndStaffScreen(
                language = language,
                userEmail = currentUser.email.orEmpty(),
                userName = activeStaffSession?.displayName ?: currentUser.displayName.orEmpty(),
                onToggleLanguage = onToggleLanguage,
                noticesState = noticesState,
                teachersState = teachersState,
                onPostNotice = { n, done -> if (isAdminMode) vm.postNotice(n, done) else denyAdminAction() },
                onDeleteNotice = { id -> if (isAdminMode) vm.deleteNotice(id) else denyAdminAction() },
                onSaveTeacher = { t, existingId, done -> if (isAdminMode) vm.saveTeacher(t, existingId, done) else denyAdminAction() },
                onDeleteTeacher = { id -> if (isAdminMode) vm.deleteTeacher(id) else denyAdminAction() },
                onSignOut = {
                  webVm.clearStaffSession()
                  signOutUser(credentialManager, scope)
                },
                roleLinks = roleLinkList,
                onAddRoleLink = { r, done -> if (isAdminMode) extVm.addRoleLink(r, done) else denyAdminAction() },
                onDeleteRoleLink = { id -> if (isAdminMode) extVm.deleteDoc("roleLinks", id) else denyAdminAction() },
                isAdminMode = isAdminMode,
                teacherAccountsState = teacherAccountsState,
                onCreateTeacherAccount = webVm::createTeacherAccount,
                onResetTeacherPassword = webVm::resetTeacherPassword,
                onToggleTeacherActive = webVm::toggleTeacherActive,
                onDeleteTeacherAccount = webVm::deleteTeacherAccount,
                onOpenTeacherLogin = { showTeacherLoginDialog = true },
                onMessage = extVm::notifyMessage,
              )
            }
            composable("campus") {
              CampusHubScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                onBack = { navController.popBackStack() },
                onNavigate = navigateTopLevel,
                students = studentList,
                teachers = teacherList,
                attendance = attendanceList,
                payments = paymentList,
                routines = (routinesState as? UiState.Success)?.data.orEmpty(),
                homework = (homeworkState as? UiState.Success)?.data.orEmpty(),
                leaves = leaveList,
                conductLogs = (conductState as? UiState.Success)?.data.orEmpty(),
                ledger = ledgerList,
                library = (libraryState as? UiState.Success)?.data.orEmpty(),
                calendar = calendarList,
                certificates = (certificatesState as? UiState.Success)?.data.orEmpty(),
                onMessage = extVm::notifyMessage,
              )
            }
            composable("routine") {
              RoutineAndHomeworkScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                onBack = { navController.popBackStack() },
                routinesState = routinesState,
                homeworkState = homeworkState,
                teachers = teacherList,
                authorName = activeStaffSession?.displayName ?: currentUser.displayName.orEmpty(),
                onAddRoutine = { r, done -> if (isAdminMode) extVm.addRoutine(r, done) else denyAdminAction() },
                onToggleSubstitution = extVm::toggleSubstitution,
                onDeleteRoutine = { id -> if (isAdminMode) extVm.deleteDoc("routines", id) else denyAdminAction() },
                onAddHomework = extVm::addHomework,
                onDeleteHomework = { extVm.deleteDoc("homework", it) },
                onMessage = extVm::notifyMessage,
              )
            }
            composable("leaves") {
              LeaveAndConductScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                onBack = { navController.popBackStack() },
                students = studentList,
                leavesState = leavesState,
                conductState = conductState,
                approverName = activeStaffSession?.displayName ?: currentUser.displayName.orEmpty().ifBlank { "Admin" },
                onAddLeave = extVm::addLeave,
                onUpdateLeaveStatus = { id, status, by ->
                  if (canEditOffice) extVm.updateLeaveStatus(id, status, by) else denyAdminAction()
                },
                onDeleteLeave = { id -> if (isAdminMode) extVm.deleteDoc("leaves", id) else denyAdminAction() },
                onAddConduct = extVm::addConductLog,
                onDeleteConduct = { id -> if (isAdminMode) extVm.deleteDoc("conductLogs", id) else denyAdminAction() },
                onMessage = extVm::notifyMessage,
              )
            }
            composable("ledger") {
              LedgerAndLibraryScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                onBack = { navController.popBackStack() },
                students = studentList,
                ledgerState = ledgerState,
                libraryState = libraryState,
                recorderName = activeStaffSession?.displayName ?: currentUser.displayName.orEmpty().ifBlank { "Office" },
                onAddLedger = { e, done -> if (canEditOffice) extVm.addLedgerEntry(e, done) else denyAdminAction() },
                onDeleteLedger = { id -> if (isAdminMode) extVm.deleteDoc("ledger", id) else denyAdminAction() },
                onIssueBook = { b, done -> if (canEditOffice) extVm.issueBook(b, done) else denyAdminAction() },
                onReturnBook = { id -> if (canEditOffice) extVm.returnBook(id) else denyAdminAction() },
                onDeleteBook = { id -> if (isAdminMode) extVm.deleteDoc("library", id) else denyAdminAction() },
                onMessage = extVm::notifyMessage,
              )
            }
            composable("calendar") {
              CalendarAndCertScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                onBack = { navController.popBackStack() },
                students = studentList,
                calendarState = calendarState,
                certificatesState = certificatesState,
                onAddEvent = { e, done -> if (isAdminMode) extVm.addCalendarEvent(e, done) else denyAdminAction() },
                onDeleteEvent = { id -> if (isAdminMode) extVm.deleteDoc("calendar", id) else denyAdminAction() },
                onIssueCert = { c, done -> if (canEditOffice) extVm.issueCertificate(c, done) else denyAdminAction() },
                onDeleteCert = { id -> if (isAdminMode) extVm.deleteDoc("certificates", id) else denyAdminAction() },
                onMessage = extVm::notifyMessage,
              )
            }
            composable("webportal") {
              WebPortalScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                onBack = { navController.popBackStack() },
                isBootstrapAdmin = webVm.isBootstrapAdmin && isAdminMode,
                isSyncing = isWebSyncing,
                publicCounts = webCounts,
                webAdmissionsState = webAdmissionsState,
                notices = noticesList,
                calendarEvents = calendarList,
                routines = routinesList,
                students = studentList,
                marks = marksList,
                onSyncNotices = { webVm.syncNotices(noticesList) },
                onSyncCalendar = { webVm.syncCalendar(calendarList) },
                onSyncRoutines = { webVm.syncRoutines(routinesList) },
                onSyncResults = { term, year -> webVm.syncResults(studentList, marksList, term, year) },
                onSyncSummaries = { term, year ->
                  webVm.syncStudentSummaries(studentList, marksList, attendanceList, paymentList, term, year)
                },
                onSyncAll = { term, year ->
                  webVm.syncAll(
                    noticesList,
                    calendarList,
                    routinesList,
                    teacherList,
                    studentList,
                    marksList,
                    term,
                    year,
                    attendanceList,
                    paymentList,
                  )
                },
                onApproveImport = webVm::approveAndImportAdmission,
                onRejectAdmission = webVm::rejectAdmission,
                onDeleteAdmission = webVm::deleteAdmission,
                autoSyncEnabled = autoSyncEnabled,
                onToggleAutoSync = { enabled -> scope.launch { langPrefs.setAutoSyncWeb(enabled) } },
                teachersCount = teacherList.size,
                onSyncTeachers = { webVm.syncTeachers(teacherList) },
                onSyncFees = { webVm.syncFees() },
                onMessage = extVm::notifyMessage,
              )
            }
          }
          }
        }
      }
    }
  }

  if (showTeacherLoginDialog) {
    TeacherLoginDialog(
      language = language,
      onDismiss = { showTeacherLoginDialog = false },
      onLogin = { user, pass, onDone ->
        webVm.loginAsTeacher(user, pass) { ok, err ->
          if (ok) {
            vm.setDashboardMode(DashboardViewMode.TEACHER)
          }
          onDone(ok, err)
        }
      },
    )
  }
}
