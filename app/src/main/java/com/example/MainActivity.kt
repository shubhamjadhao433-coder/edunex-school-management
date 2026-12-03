package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.signOutUser
import com.example.data.model.InstitutionType
import com.example.data.model.PendingAuthAction
import com.example.data.model.SchoolNavSection
import com.example.data.model.SuperAdminSection
import com.example.data.model.UserRole
import com.example.data.preferences.AppSettings
import com.example.data.preferences.UserPreferences
import com.example.data.repository.EduNexRepository
import com.example.localization.AppLanguage
import com.example.localization.EnglishStrings
import com.example.localization.HindiStrings
import com.example.localization.LocalAppStrings
import com.example.notifications.LocalNotificationHelper
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ComingSoonModuleScreen
import com.example.ui.screens.MultiTenantSchoolPickerScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.Phase3AcademicsScreen
import com.example.ui.screens.Phase3StaffScreen
import com.example.ui.screens.Phase3StudentsScreen
import com.example.ui.screens.Phase3TeachersScreen
import com.example.ui.screens.Phase4AttendanceScreen
import com.example.ui.screens.Phase4FeesScreen
import com.example.ui.screens.Phase4bCalendarScreen
import com.example.ui.screens.Phase4bExamsResultsScreen
import com.example.ui.screens.Phase4bHomeworkScreen
import com.example.ui.screens.Phase4bMessagesScreen
import com.example.ui.screens.Phase4bTimetableScreen
import com.example.ui.screens.RoleDashboardScreen
import com.example.ui.screens.SchoolOnboardingScreen
import com.example.ui.screens.SchoolProfileScreen
import com.example.ui.screens.SchoolSettingsScreen
import com.example.ui.screens.SchoolSubscriptionScreen
import com.example.ui.screens.StudentProfileScreen
import com.example.ui.screens.SuperAdminSaaSScreen
import com.example.ui.screens.WorkspaceSheet
import com.example.ui.theme.EduNexTheme
import com.example.ui.viewmodel.EduNexViewModel
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var deepLinkExtraState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkExtraState = intent?.getStringExtra("edunex_deep_link")
        enableEdgeToEdge()
        setContent {
            EduNexAppRoot(
                deepLinkHint = deepLinkExtraState,
                onConsumeDeepLink = { deepLinkExtraState = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val extra = intent.getStringExtra("edunex_deep_link")
        if (!extra.isNullOrBlank()) {
            deepLinkExtraState = extra
        }
    }
}

private fun mapDeepLinkToSection(raw: String): SchoolNavSection =
    when (raw.trim().uppercase()) {
        "ATTENDANCE" -> SchoolNavSection.ATTENDANCE
        "FEE_ALERT", "FEES" -> SchoolNavSection.FEES
        "HOMEWORK" -> SchoolNavSection.HOMEWORK
        "EXAM", "EXAMINATIONS", "RESULT", "RESULTS" -> SchoolNavSection.EXAMINATIONS
        "TIMETABLE" -> SchoolNavSection.TIMETABLE
        "CALENDAR" -> SchoolNavSection.CALENDAR
        "MESSAGE", "MESSAGES" -> SchoolNavSection.MESSAGES
        "VERIFICATION" -> SchoolNavSection.PROFILE
        else -> SchoolNavSection.NOTIFICATIONS
    }

@Composable
fun EduNexAppRoot(
    deepLinkHint: String? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { UserPreferences(context.applicationContext) }
    val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
    val savedTenants by preferences.savedTenantsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingAuthAction by remember { mutableStateOf<PendingAuthAction?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
    }

    val localizedStrings = if (settings.language == AppLanguage.HINDI) HindiStrings else EnglishStrings

    CompositionLocalProvider(LocalAppStrings provides localizedStrings) {
        EduNexTheme(darkTheme = settings.darkMode) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    language = settings.language,
                    darkMode = settings.darkMode,
                    savedTenants = savedTenants,
                    onToggleLanguage = {
                        scope.launch {
                            val next = if (settings.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
                            preferences.setLanguage(next)
                        }
                    },
                    onToggleDarkMode = {
                        scope.launch {
                            preferences.setDarkMode(!settings.darkMode)
                        }
                    },
                    onSetPendingAction = { action -> pendingAuthAction = action },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                val uid = user.uid
                key(uid) {
                    val viewModel: EduNexViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(databaseId)
                                EduNexViewModel(
                                    repository = EduNexRepository(db),
                                    preferences = UserPreferences(app),
                                    currentUserId = uid
                                )
                            }
                        }
                    )
                    AuthenticatedShell(
                        viewModel = viewModel,
                        userDisplayName = user.displayName ?: "EduNex User",
                        userEmail = user.email ?: "",
                        pendingAuthAction = pendingAuthAction,
                        deepLinkHint = deepLinkHint,
                        onConsumeDeepLink = onConsumeDeepLink,
                        onConsumePendingAuthAction = { pendingAuthAction = null },
                        onSignOut = {
                            pendingAuthAction = null
                            signOutUser(credentialManager, scope) {
                                currentUser = null
                            }
                        }
                    )
                }
            }
        }
    }
}

private data class NavItem(
    val tab: MainTab,
    val label: String,
    val icon: ImageVector
)

private fun schoolSectionIcon(section: SchoolNavSection): ImageVector = when (section) {
    SchoolNavSection.DASHBOARD -> Icons.Filled.Dashboard
    SchoolNavSection.STUDENTS -> Icons.Filled.Groups
    SchoolNavSection.TEACHERS -> Icons.Filled.School
    SchoolNavSection.STAFF -> Icons.Filled.Badge
    SchoolNavSection.CLASSES -> Icons.Filled.Class
    SchoolNavSection.ATTENDANCE -> Icons.Filled.FactCheck
    SchoolNavSection.FEES -> Icons.Filled.CurrencyRupee
    SchoolNavSection.EXAMINATIONS -> Icons.Filled.EventNote
    SchoolNavSection.HOMEWORK -> Icons.AutoMirrored.Filled.Assignment
    SchoolNavSection.TIMETABLE -> Icons.Filled.CalendarMonth
    SchoolNavSection.CALENDAR -> Icons.Filled.Event
    SchoolNavSection.MESSAGES -> Icons.Filled.Message
    SchoolNavSection.TRANSPORT -> Icons.Filled.DirectionsBus
    SchoolNavSection.LIBRARY -> Icons.AutoMirrored.Filled.MenuBook
    SchoolNavSection.SALARY -> Icons.Filled.Payments
    SchoolNavSection.EXPENSES -> Icons.Filled.AccountBalanceWallet
    SchoolNavSection.REPORTS -> Icons.Filled.Analytics
    SchoolNavSection.NOTIFICATIONS -> Icons.Filled.Notifications
    SchoolNavSection.SETTINGS -> Icons.Filled.Settings
    SchoolNavSection.SUBSCRIPTION -> Icons.Filled.Subscriptions
    SchoolNavSection.PROFILE -> Icons.Filled.PersonOutline
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedShell(
    viewModel: EduNexViewModel,
    userDisplayName: String,
    userEmail: String,
    pendingAuthAction: PendingAuthAction? = null,
    deepLinkHint: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    onConsumePendingAuthAction: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val isHindi = settings.language == AppLanguage.HINDI
    val isSuperAdminVerified by viewModel.isSuperAdminVerified.collectAsStateWithLifecycle()
    val unreadNoticeCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(LocalNotificationHelper.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    LaunchedEffect(viewModel.actorUid) {
        LocalNotificationHelper.ensureNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        LocalNotificationHelper.registerFcmTokenIfSignedIn(db, Firebase.auth)
    }

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val subscriptionPlansState by viewModel.subscriptionPlansState.collectAsStateWithLifecycle()
    val mySchoolsState by viewModel.mySchoolsState.collectAsStateWithLifecycle()
    val platformSchoolsState by viewModel.platformSchoolsState.collectAsStateWithLifecycle()
    val activeSchool by viewModel.activeSchool.collectAsStateWithLifecycle()
    val schoolMembersState by viewModel.schoolMembersState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val teachersState by viewModel.teachersState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val feesState by viewModel.feesState.collectAsStateWithLifecycle()
    val noticesState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val ticketsState by viewModel.supportTicketsState.collectAsStateWithLifecycle()
    val platformStudentsState by viewModel.platformStudentsState.collectAsStateWithLifecycle()
    val platformTeachersState by viewModel.platformTeachersState.collectAsStateWithLifecycle()
    val platformFeesState by viewModel.platformFeesState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val schoolSection by viewModel.schoolSection.collectAsStateWithLifecycle()
    val superAdminSection by viewModel.superAdminSection.collectAsStateWithLifecycle()
    val selectedStudentIdForProfile by viewModel.selectedStudentIdForProfile.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val staffState by viewModel.staffState.collectAsStateWithLifecycle()
    val academicYearsState by viewModel.academicYearsState.collectAsStateWithLifecycle()
    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val sectionsState by viewModel.sectionsState.collectAsStateWithLifecycle()
    val enrollmentsState by viewModel.enrollmentsState.collectAsStateWithLifecycle()
    val teacherClassAssignmentsState by viewModel.teacherClassAssignmentsState.collectAsStateWithLifecycle()
    val teacherSubjectAssignmentsState by viewModel.teacherSubjectAssignmentsState.collectAsStateWithLifecycle()
    val parentsState by viewModel.parentsState.collectAsStateWithLifecycle()
    val parentLinksState by viewModel.parentLinksState.collectAsStateWithLifecycle()
    val medicalNotesState by viewModel.medicalNotesState.collectAsStateWithLifecycle()
    val studentDocumentsState by viewModel.studentDocumentsState.collectAsStateWithLifecycle()
    val employeeDocumentsState by viewModel.employeeDocumentsState.collectAsStateWithLifecycle()
    val transfersState by viewModel.transfersState.collectAsStateWithLifecycle()
    val promotionsState by viewModel.promotionsState.collectAsStateWithLifecycle()
    val idCardsState by viewModel.idCardsState.collectAsStateWithLifecycle()
    val teacherAttendanceState by viewModel.teacherAttendanceState.collectAsStateWithLifecycle()
    val feeStructuresState by viewModel.feeStructuresState.collectAsStateWithLifecycle()
    val feePaymentsState by viewModel.feePaymentsState.collectAsStateWithLifecycle()
    val accountInvitesState by viewModel.accountInvitesState.collectAsStateWithLifecycle()
    val departmentsState by viewModel.departmentsState.collectAsStateWithLifecycle()
    val coursesState by viewModel.coursesState.collectAsStateWithLifecycle()
    val semestersState by viewModel.semestersState.collectAsStateWithLifecycle()
    val homeworkState by viewModel.homeworkState.collectAsStateWithLifecycle()
    val submissionsState by viewModel.submissionsState.collectAsStateWithLifecycle()
    val examsState by viewModel.examsState.collectAsStateWithLifecycle()
    val examResultsState by viewModel.examResultsState.collectAsStateWithLifecycle()
    val timetableState by viewModel.timetableState.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var showWorkspaceSheet by remember { mutableStateOf(false) }
    var showOnboarding by remember { mutableStateOf(false) }
    var showSchoolPicker by remember { mutableStateOf(false) }
    var onboardingInitialMode by remember { mutableStateOf(0) }
    var prefillSchoolName by remember { mutableStateOf("") }
    var prefillPrincipalName by remember { mutableStateOf("") }
    var prefillInstitutionType by remember { mutableStateOf(InstitutionType.SCHOOL) }
    var showSupportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(pendingAuthAction, mySchoolsState) {
        val action = pendingAuthAction
        val schoolsSuccess = mySchoolsState as? UiState.Success
        if (action != null && schoolsSuccess != null) {
            viewModel.executePendingAuthAction(
                action = action,
                mySchools = schoolsSuccess.data,
                onShowSchoolPicker = { showSchoolPicker = true },
                onOpenRegisterSchool = { schoolName, principalName, institutionType ->
                    onboardingInitialMode = 0
                    prefillSchoolName = schoolName
                    prefillPrincipalName = principalName
                    prefillInstitutionType = institutionType
                    showOnboarding = true
                }
            )
            onConsumePendingAuthAction()
        }
    }

    LaunchedEffect(deepLinkHint, activeSchool) {
        val hint = deepLinkHint
        if (!hint.isNullOrBlank() && activeSchool != null) {
            viewModel.selectSchoolSection(mapDeepLinkToSection(hint))
            onConsumeDeepLink()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val subscriptionPlans = (subscriptionPlansState as? UiState.Success)?.data.orEmpty()
    val mySchools = (mySchoolsState as? UiState.Success)?.data.orEmpty()
    val platformSchools = (platformSchoolsState as? UiState.Success)?.data.orEmpty()
    val activeRole = UserRole.fromRaw(profile?.activeRole).let { role ->
        if (role == UserRole.SUPER_ADMIN && !isSuperAdminVerified) UserRole.SCHOOL_OWNER else role
    }
    val canEditSchoolSettings = activeRole in listOf(
        UserRole.SCHOOL_OWNER,
        UserRole.SCHOOL_ADMIN,
        UserRole.COLLEGE_ADMIN,
        UserRole.PRINCIPAL,
        UserRole.SUPER_ADMIN
    )

    val schoolMembers = (schoolMembersState as? UiState.Success)?.data.orEmpty()
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val teachers = (teachersState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val fees = (feesState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val platformStudents = (platformStudentsState as? UiState.Success)?.data.orEmpty()
    val platformTeachers = (platformTeachersState as? UiState.Success)?.data.orEmpty()
    val platformFees = (platformFeesState as? UiState.Success)?.data.orEmpty()

    val staffList = (staffState as? UiState.Success)?.data.orEmpty()
    val academicYears = (academicYearsState as? UiState.Success)?.data.orEmpty()
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val classesList = (classesState as? UiState.Success)?.data.orEmpty()
    val sectionsList = (sectionsState as? UiState.Success)?.data.orEmpty()
    val enrollments = (enrollmentsState as? UiState.Success)?.data.orEmpty()
    val teacherClassAssignments = (teacherClassAssignmentsState as? UiState.Success)?.data.orEmpty()
    val teacherSubjectAssignments = (teacherSubjectAssignmentsState as? UiState.Success)?.data.orEmpty()
    val parentsList = (parentsState as? UiState.Success)?.data.orEmpty()
    val parentLinks = (parentLinksState as? UiState.Success)?.data.orEmpty()
    val medicalNotes = (medicalNotesState as? UiState.Success)?.data.orEmpty()
    val studentDocuments = (studentDocumentsState as? UiState.Success)?.data.orEmpty()
    val employeeDocuments = (employeeDocumentsState as? UiState.Success)?.data.orEmpty()
    val transfers = (transfersState as? UiState.Success)?.data.orEmpty()
    val promotions = (promotionsState as? UiState.Success)?.data.orEmpty()
    val idCards = (idCardsState as? UiState.Success)?.data.orEmpty()
    val teacherAttendance = (teacherAttendanceState as? UiState.Success)?.data.orEmpty()
    val feeStructures = (feeStructuresState as? UiState.Success)?.data.orEmpty()
    val feePayments = (feePaymentsState as? UiState.Success)?.data.orEmpty()
    val accountInvites = (accountInvitesState as? UiState.Success)?.data.orEmpty()
    val departments = (departmentsState as? UiState.Success)?.data.orEmpty()
    val courses = (coursesState as? UiState.Success)?.data.orEmpty()
    val semesters = (semestersState as? UiState.Success)?.data.orEmpty()
    val homework = (homeworkState as? UiState.Success)?.data.orEmpty()
    val submissions = (submissionsState as? UiState.Success)?.data.orEmpty()
    val exams = (examsState as? UiState.Success)?.data.orEmpty()
    val examResults = (examResultsState as? UiState.Success)?.data.orEmpty()
    val timetable = (timetableState as? UiState.Success)?.data.orEmpty()
    val calendarEvents = (calendarState as? UiState.Success)?.data.orEmpty()
    val teacherMessages = (messagesState as? UiState.Success)?.data.orEmpty()

    when {
        drawerState.isOpen -> BackHandler { scope.launch { drawerState.close() } }
        showSchoolPicker -> BackHandler { showSchoolPicker = false }
        showOnboarding -> BackHandler {
            showOnboarding = false
            prefillSchoolName = ""
            prefillPrincipalName = ""
        }
        selectedStudentIdForProfile != null -> BackHandler { viewModel.openStudentProfile(null) }
        selectedTab == MainTab.PLATFORM && superAdminSection != SuperAdminSection.OVERVIEW ->
            BackHandler { viewModel.selectSuperAdminSection(SuperAdminSection.OVERVIEW) }
        selectedTab != MainTab.PLATFORM && schoolSection != SchoolNavSection.DASHBOARD ->
            BackHandler { viewModel.selectSchoolSection(SchoolNavSection.DASHBOARD) }
        selectedTab != MainTab.DASHBOARD ->
            BackHandler { viewModel.selectTab(MainTab.DASHBOARD) }
    }

    val shownAlertIds = remember { mutableSetOf<String>() }
    LaunchedEffect(notices, settings.notificationsEnabled, settings.attendanceAlerts, settings.feeAlerts, settings.announcements) {
        if (!settings.notificationsEnabled) return@LaunchedEffect
        val latestUnread = notices.firstOrNull { n ->
            viewModel.actorUid !in n.readByUids &&
                n.id !in shownAlertIds &&
                when (n.category) {
                    "ATTENDANCE" -> settings.attendanceAlerts
                    "FEE_ALERT" -> settings.feeAlerts
                    else -> settings.announcements
                }
        }
        if (latestUnread != null) {
            shownAlertIds.add(latestUnread.id)
            LocalNotificationHelper.showCampusAlertNotification(
                context = context,
                idSeed = latestUnread.id,
                title = latestUnread.title,
                message = latestUnread.message,
                category = latestUnread.category
            )
        }
    }

    val navItems = remember(strings, activeRole, isSuperAdminVerified) {
        buildList {
            if (isSuperAdminVerified) {
                add(NavItem(MainTab.PLATFORM, strings.navSchools, Icons.Filled.AdminPanelSettings))
            }
            add(NavItem(MainTab.DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard))
            if (activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL, UserRole.TEACHER, UserRole.STUDENT, UserRole.SUPER_ADMIN)) {
                add(
                    NavItem(
                        MainTab.STUDENTS,
                        if (activeRole == UserRole.STUDENT) (if (isHindi) "प्रोफ़ाइल" else "My ID") else strings.navStudents,
                        Icons.Filled.Groups
                    )
                )
            }
            if (activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL, UserRole.SUPER_ADMIN)) {
                add(NavItem(MainTab.TEACHERS, strings.navTeachers, Icons.Filled.School))
            }
            if (activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL, UserRole.TEACHER, UserRole.PARENT, UserRole.STUDENT, UserRole.SUPER_ADMIN)) {
                add(NavItem(MainTab.ATTENDANCE, strings.navAttendance, Icons.Filled.FactCheck))
            }
            if (activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.ACCOUNTANT, UserRole.PARENT, UserRole.STUDENT, UserRole.SUPER_ADMIN)) {
                add(NavItem(MainTab.FEES, strings.navFees, Icons.Filled.CurrencyRupee))
            }
            add(NavItem(MainTab.NOTICES, strings.navNotices, Icons.Filled.Notifications))
        }.take(5)
    }

    val drawerSections = remember(activeRole) {
        when (activeRole) {
            UserRole.TEACHER -> listOf(
                SchoolNavSection.DASHBOARD,
                SchoolNavSection.STUDENTS,
                SchoolNavSection.TEACHERS,
                SchoolNavSection.CLASSES,
                SchoolNavSection.ATTENDANCE,
                SchoolNavSection.HOMEWORK,
                SchoolNavSection.EXAMINATIONS,
                SchoolNavSection.TIMETABLE,
                SchoolNavSection.CALENDAR,
                SchoolNavSection.MESSAGES,
                SchoolNavSection.NOTIFICATIONS,
                SchoolNavSection.PROFILE
            )
            UserRole.ACCOUNTANT -> listOf(
                SchoolNavSection.DASHBOARD,
                SchoolNavSection.STAFF,
                SchoolNavSection.FEES,
                SchoolNavSection.SALARY,
                SchoolNavSection.EXPENSES,
                SchoolNavSection.REPORTS,
                SchoolNavSection.CALENDAR,
                SchoolNavSection.NOTIFICATIONS,
                SchoolNavSection.PROFILE
            )
            UserRole.PARENT -> listOf(
                SchoolNavSection.DASHBOARD,
                SchoolNavSection.ATTENDANCE,
                SchoolNavSection.FEES,
                SchoolNavSection.HOMEWORK,
                SchoolNavSection.EXAMINATIONS,
                SchoolNavSection.TIMETABLE,
                SchoolNavSection.CALENDAR,
                SchoolNavSection.MESSAGES,
                SchoolNavSection.NOTIFICATIONS,
                SchoolNavSection.PROFILE
            )
            UserRole.STUDENT -> listOf(
                SchoolNavSection.DASHBOARD,
                SchoolNavSection.STUDENTS,
                SchoolNavSection.ATTENDANCE,
                SchoolNavSection.FEES,
                SchoolNavSection.HOMEWORK,
                SchoolNavSection.EXAMINATIONS,
                SchoolNavSection.TIMETABLE,
                SchoolNavSection.CALENDAR,
                SchoolNavSection.MESSAGES,
                SchoolNavSection.NOTIFICATIONS,
                SchoolNavSection.PROFILE
            )
            else -> SchoolNavSection.entries.toList()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp
        val showCampusShell = activeSchool != null && !showOnboarding && !showSchoolPicker
        val showCampusDrawer = showCampusShell && selectedTab != MainTab.PLATFORM

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = showCampusDrawer,
            drawerContent = {
                ModalDrawerSheet(modifier = Modifier.width(292.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeSchool?.schoolName ?: strings.appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Text(
                            text = activeRole.label(isHindi),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        drawerSections.forEach { section ->
                            NavigationDrawerItem(
                                selected = schoolSection == section,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    viewModel.selectSchoolSection(section)
                                },
                                icon = {
                                    Icon(
                                        imageVector = schoolSectionIcon(section),
                                        contentDescription = section.label(isHindi)
                                    )
                                },
                                label = {
                                    Text(
                                        text = section.label(isHindi),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                badge = if (!section.isLiveInPhase2) {
                                    {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ) {
                                            Text(if (isHindi) "शीघ्र" else "Soon")
                                        }
                                    }
                                } else null,
                                modifier = Modifier.testTag("drawer_section_${section.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            if (showCampusDrawer) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_campus_drawer_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = if (isHindi) "स्कूल मेनू खोलें" else "Open school menu"
                                    )
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = if (selectedTab == MainTab.PLATFORM) strings.openSuperAdmin
                                    else activeSchool?.schoolName ?: strings.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (showCampusDrawer && schoolSection != SchoolNavSection.DASHBOARD) {
                                        "${activeRole.label(isHindi)} • ${schoolSection.label(isHindi)}"
                                    } else {
                                        activeRole.label(isHindi)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            val availableSchools = if (viewModel.isSuperAdminAccount) platformSchools else mySchools
                            if (availableSchools.size >= 2) {
                                Surface(
                                    onClick = { showSchoolPicker = true },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .testTag("switch_school_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.School, contentDescription = strings.switchSchoolBtn, modifier = Modifier.width(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.switchSchoolBtn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = { showWorkspaceSheet = true },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.testTag("workspace_role_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.SwapHoriz, contentDescription = strings.switchRole, modifier = Modifier.width(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isHindi) "भूमिका" else "Role",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showWorkspaceSheet = true },
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = strings.switchRole)
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail && (showCampusShell || (isSuperAdminVerified && selectedTab == MainTab.PLATFORM))) {
                        NavigationBar {
                            navItems.forEach { item ->
                                NavigationBarItem(
                                    selected = selectedTab == item.tab,
                                    onClick = {
                                        showOnboarding = false
                                        showSchoolPicker = false
                                        viewModel.selectTab(item.tab)
                                    },
                                    icon = {
                                        if (item.tab == MainTab.NOTICES && unreadNoticeCount > 0) {
                                            BadgedBox(badge = { Badge { Text(unreadNoticeCount.coerceAtMost(99).toString()) } }) {
                                                Icon(item.icon, contentDescription = item.label)
                                            }
                                        } else {
                                            Icon(item.icon, contentDescription = item.label)
                                        }
                                    },
                                    label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && (showCampusShell || isSuperAdminVerified)) {
                        NavigationRail {
                            navItems.forEach { item ->
                                NavigationRailItem(
                                    selected = selectedTab == item.tab,
                                    onClick = {
                                        showOnboarding = false
                                        showSchoolPicker = false
                                        viewModel.selectTab(item.tab)
                                    },
                                    icon = {
                                        if (item.tab == MainTab.NOTICES && unreadNoticeCount > 0) {
                                            BadgedBox(badge = { Badge { Text(unreadNoticeCount.coerceAtMost(99).toString()) } }) {
                                                Icon(item.icon, contentDescription = item.label)
                                            }
                                        } else {
                                            Icon(item.icon, contentDescription = item.label)
                                        }
                                    },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when {
                            mySchoolsState is UiState.Loading && activeSchool == null -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }

                            selectedTab == MainTab.PLATFORM && viewModel.isSuperAdminAccount -> {
                                SuperAdminSaaSScreen(
                                    isHindi = isHindi,
                                    darkMode = settings.darkMode,
                                    adminName = userDisplayName,
                                    adminEmail = userEmail,
                                    activeSection = superAdminSection,
                                    onSelectSection = viewModel::selectSuperAdminSection,
                                    schools = platformSchools,
                                    platformStudents = platformStudents,
                                    platformTeachers = platformTeachers,
                                    platformFees = platformFees,
                                    subscriptionPlans = subscriptionPlans,
                                    auditLogs = auditLogs,
                                    tickets = tickets,
                                    onToggleDarkMode = viewModel::toggleDarkMode,
                                    onOpenWorkspaceSheet = { showWorkspaceSheet = true },
                                    onVerifySchool = viewModel::verifySchool,
                                    onSaveSubscriptionPlan = viewModel::saveSubscriptionPlan,
                                    onSeedStarterPlans = viewModel::seedStarterPlans,
                                    onUpdateTicket = viewModel::updateSupportTicketAdmin,
                                    onInspectSchoolWorkspace = { school ->
                                        viewModel.selectActiveSchool(school)
                                        viewModel.selectTab(MainTab.DASHBOARD)
                                    }
                                )
                            }

                            showSchoolPicker && (if (viewModel.isSuperAdminAccount) platformSchools else mySchools).isNotEmpty() -> {
                                val pickerSchools = if (viewModel.isSuperAdminAccount) platformSchools else mySchools
                                MultiTenantSchoolPickerScreen(
                                    isHindi = isHindi,
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    schools = pickerSchools,
                                    activeSchoolId = activeSchool?.id,
                                    onSelectSchool = { chosen ->
                                        viewModel.selectActiveSchool(chosen)
                                        showSchoolPicker = false
                                        showOnboarding = false
                                        viewModel.selectTab(MainTab.DASHBOARD)
                                    },
                                    onJoinAnotherSchool = {
                                        showSchoolPicker = false
                                        onboardingInitialMode = 1
                                        prefillSchoolName = ""
                                        prefillPrincipalName = ""
                                        showOnboarding = true
                                    },
                                    onRegisterNewSchool = {
                                        showSchoolPicker = false
                                        onboardingInitialMode = 0
                                        prefillSchoolName = ""
                                        prefillPrincipalName = ""
                                        showOnboarding = true
                                    },
                                    onBack = if (activeSchool != null) {
                                        { showSchoolPicker = false }
                                    } else null
                                )
                            }

                            showOnboarding || activeSchool == null -> {
                                SchoolOnboardingScreen(
                                    isHindi = isHindi,
                                    isSuperAdminAccount = viewModel.isSuperAdminAccount,
                                    isBusy = isBusy,
                                    defaultEmail = userEmail,
                                    subscriptionPlans = subscriptionPlans,
                                    onRegisterSchool = { instType, name, logo, type, reg, board, strength, addr, district, city, state, pin, principal, authorizedAdmin, phone, email, website, recognition, doc, consent, plan, cycle ->
                                        viewModel.registerInstitution(
                                            institutionType = instType,
                                            schoolName = name,
                                            schoolLogoName = logo,
                                            schoolType = type,
                                            registrationNumber = reg,
                                            affiliationBoard = board,
                                            recognitionDetails = recognition,
                                            authorizedAdminName = authorizedAdmin,
                                            website = website,
                                            studentStrength = strength,
                                            address = addr,
                                            district = district,
                                            city = city,
                                            state = state,
                                            pinCode = pin,
                                            principalName = principal,
                                            contactPhone = phone,
                                            contactEmail = email,
                                            verificationDocName = doc,
                                            dpdpConsentAccepted = consent,
                                            selectedPlan = plan,
                                            billingCycle = cycle
                                        ) {
                                            showOnboarding = false
                                            prefillSchoolName = ""
                                            prefillPrincipalName = ""
                                        }
                                    },
                                    onJoinSchool = { code, role ->
                                        viewModel.joinSchoolByCode(code, role) {
                                            showOnboarding = false
                                            prefillSchoolName = ""
                                            prefillPrincipalName = ""
                                        }
                                    },
                                    onOpenSuperAdmin = if (viewModel.isSuperAdminAccount) {
                                        {
                                            showOnboarding = false
                                            viewModel.selectTab(MainTab.PLATFORM)
                                        }
                                    } else null,
                                    initialModeIndex = onboardingInitialMode,
                                    prefillSchoolName = prefillSchoolName,
                                    prefillPrincipalName = prefillPrincipalName,
                                    prefillInstitutionType = prefillInstitutionType
                                )
                            }

                            else -> {
                                val school = activeSchool!!
                                val profileStudent = selectedStudentIdForProfile?.let { sid ->
                                    students.firstOrNull { it.id == sid }
                                } ?: if (activeRole == UserRole.STUDENT && schoolSection == SchoolNavSection.STUDENTS) {
                                    students.firstOrNull()
                                } else null
                                if (profileStudent != null) {
                                    StudentProfileScreen(
                                        isHindi = isHindi,
                                        activeRole = activeRole,
                                        school = school,
                                        todayDateKey = viewModel.todayDateKey,
                                        student = profileStudent,
                                        allStudents = students,
                                        academicYears = academicYears,
                                        classes = classesList,
                                        sections = sectionsList,
                                        enrollments = enrollments,
                                        attendance = attendance,
                                        fees = fees,
                                        parentLinks = parentLinks,
                                        medicalNote = medicalNotes.firstOrNull { it.studentId == profileStudent.id },
                                        documents = studentDocuments,
                                        transfers = transfers,
                                        promotions = promotions,
                                        idCards = idCards,
                                        onBack = { viewModel.openStudentProfile(null) },
                                        onSaveStudentEdit = { ed, adm, name, pN, pU, dob, g, bg, nat, addr, pin, admD, ayId, ayN, cId, cN, sId, sN, roll, pSch, pCls, father, mother, guard, phone, sPhone, email, rel, gAddr, emerg, medA, medC, medI ->
                                            viewModel.saveStudentFull(
                                                school = school,
                                                existingStudents = students,
                                                editingStudent = ed,
                                                admissionNo = adm,
                                                fullName = name,
                                                photoName = pN,
                                                photoUri = pU,
                                                dateOfBirth = dob,
                                                gender = g,
                                                bloodGroup = bg,
                                                nationality = nat,
                                                address = addr,
                                                pinCode = pin,
                                                admissionDate = admD,
                                                academicYearId = ayId,
                                                academicYear = ayN,
                                                classId = cId,
                                                className = cN,
                                                sectionId = sId,
                                                section = sN,
                                                rollNumber = roll,
                                                previousSchool = pSch,
                                                previousClass = pCls,
                                                fatherName = father,
                                                motherName = mother,
                                                guardianName = guard,
                                                parentPhone = phone,
                                                secondaryPhone = sPhone,
                                                parentEmail = email,
                                                relationship = rel,
                                                guardianAddress = gAddr,
                                                emergencyContact = emerg,
                                                medicalAllergies = medA,
                                                medicalConditions = medC,
                                                medicalInstructions = medI,
                                                canWriteMedical = com.example.data.model.Phase3Permissions.canEditMedicalNotes(activeRole)
                                            )
                                        },
                                        onArchiveOrRestore = { stu, arch, reason -> viewModel.archiveOrRestoreStudent(school, stu, arch, reason) },
                                        onSaveMedicalNote = { stu, a, c, i, doc -> viewModel.saveMedicalNote(school, stu, a, c, i, doc) },
                                        onTransferStudent = { stu, cId, cN, sId, sN, roll, tType, reason, out ->
                                            viewModel.transferStudent(school, stu, cId, cN, sId, sN, roll, tType, reason, out)
                                        },
                                        onLinkParentToStudent = { stu, pName, pPhone, pEmail, sName, sPhone, pUid, rel, isPrim, ver ->
                                            viewModel.linkParentToStudent(school, stu, parentLinks, pName, pPhone, pEmail, sName, sPhone, pUid, rel, isPrim, ver)
                                        },
                                        onUploadDocument = { eid, eName, cat, fName, fUri, restr, extraUids ->
                                            viewModel.uploadPersonDocument(school, true, eid, eName, cat, fName, fUri, restr, extraUids)
                                        },
                                        onRecordIdCardIssuance = { pType, pId, pName, idCode, sub, ay, phone, pUids, onDone ->
                                            val linkedStuUid = students.firstOrNull { it.id == pId }?.studentUid
                                            viewModel.recordIdCardIssuance(school, pType, pId, pName, idCode, sub, ay, phone, pUids, studentUid = linkedStuUid, onIssued = onDone)
                                        },
                                        onNotify = viewModel::emitSnackbar
                                    )
                                } else {
                                    when (schoolSection) {
                                        SchoolNavSection.DASHBOARD -> {
                                            RoleDashboardScreen(
                                                isHindi = isHindi,
                                                activeRole = activeRole,
                                                school = school,
                                                todayDateKey = viewModel.todayDateKey,
                                                students = students,
                                                teachers = teachers,
                                                attendance = attendance,
                                                fees = fees,
                                                notifications = notices,
                                                schoolMembers = schoolMembers,
                                                auditLogs = auditLogs,
                                                onNavigateTab = viewModel::selectTab,
                                                onNavigateSection = viewModel::selectSchoolSection,
                                                onLoadSampleData = { viewModel.loadSampleCampusData(school) },
                                                onSubmitPaymentRef = { fee, method, ref -> viewModel.submitPaymentReference(school, fee, method, ref) },
                                                onUpdateMemberStatus = { member, status -> viewModel.updateMemberStatus(school, member, status) },
                                                onOpenSupportDialog = { showSupportDialog = true }
                                            )
                                        }

                                        SchoolNavSection.STUDENTS -> {
                                            Phase3StudentsScreen(
                                                isHindi = isHindi,
                                                activeRole = activeRole,
                                                school = school,
                                                todayDateKey = viewModel.todayDateKey,
                                                students = students,
                                                academicYears = academicYears,
                                                classes = classesList,
                                                sections = sectionsList,
                                                parents = parentsList,
                                                parentLinks = parentLinks,
                                                onOpenStudentProfile = { sid -> viewModel.openStudentProfile(sid) },
                                                onSaveStudentFull = { ed, adm, name, pN, pU, dob, g, bg, nat, addr, pin, admD, ayId, ayN, cId, cN, sId, sN, roll, pSch, pCls, father, mother, guard, phone, sPhone, email, rel, gAddr, emerg, medA, medC, medI ->
                                                    viewModel.saveStudentFull(
                                                        school = school,
                                                        existingStudents = students,
                                                        editingStudent = ed,
                                                        admissionNo = adm,
                                                        fullName = name,
                                                        photoName = pN,
                                                        photoUri = pU,
                                                        dateOfBirth = dob,
                                                        gender = g,
                                                        bloodGroup = bg,
                                                        nationality = nat,
                                                        address = addr,
                                                        pinCode = pin,
                                                        admissionDate = admD,
                                                        academicYearId = ayId,
                                                        academicYear = ayN,
                                                        classId = cId,
                                                        className = cN,
                                                        sectionId = sId,
                                                        section = sN,
                                                        rollNumber = roll,
                                                        previousSchool = pSch,
                                                        previousClass = pCls,
                                                        fatherName = father,
                                                        motherName = mother,
                                                        guardianName = guard,
                                                        parentPhone = phone,
                                                        secondaryPhone = sPhone,
                                                        parentEmail = email,
                                                        relationship = rel,
                                                        guardianAddress = gAddr,
                                                        emergencyContact = emerg,
                                                        medicalAllergies = medA,
                                                        medicalConditions = medC,
                                                        medicalInstructions = medI,
                                                        canWriteMedical = com.example.data.model.Phase3Permissions.canEditMedicalNotes(activeRole)
                                                    )
                                                },
                                                onLinkParentToStudent = { stu, pName, pPhone, pEmail, sName, sPhone, pUid, rel, isPrim, ver ->
                                                    viewModel.linkParentToStudent(school, stu, parentLinks, pName, pPhone, pEmail, sName, sPhone, pUid, rel, isPrim, ver)
                                                },
                                                onUpdateParentLinkStatus = { link, stu, st ->
                                                    viewModel.updateParentLinkStatus(school, link, stu, st)
                                                },
                                                accountInvites = accountInvites,
                                                onIssueInvite = { stu ->
                                                    viewModel.issueInviteForMember(
                                                        school = school,
                                                        role = "STUDENT",
                                                        entityId = stu.id,
                                                        fullName = stu.fullName,
                                                        existingGeneratedId = stu.generatedId.takeIf { it.isNotBlank() }
                                                    )
                                                },
                                                onToggleActivation = { stu, activate ->
                                                    viewModel.toggleMemberActivation(school, "STUDENT", stu.id, stu.generatedId, activate)
                                                },
                                                onNotify = viewModel::emitSnackbar
                                            )
                                        }

                                        SchoolNavSection.TEACHERS -> {
                                            Phase3TeachersScreen(
                                                isHindi = isHindi,
                                                activeRole = activeRole,
                                                school = school,
                                                todayDateKey = viewModel.todayDateKey,
                                                teachers = teachers,
                                                staffMembers = staffList,
                                                students = students,
                                                attendance = attendance,
                                                classes = classesList,
                                                sections = sectionsList,
                                                subjects = subjects,
                                                teacherClassAssignments = teacherClassAssignments,
                                                teacherSubjectAssignments = teacherSubjectAssignments,
                                                employeeDocuments = employeeDocuments,
                                                onSaveTeacherFull = { ed, code, name, pN, pU, dob, g, phone, email, addr, qual, spec, exp, joinD, dept, desig, subj, cls, sal, st ->
                                                    viewModel.saveTeacherFull(
                                                        school = school,
                                                        existingTeachers = teachers,
                                                        existingStaff = staffList,
                                                        editingTeacher = ed,
                                                        employeeCode = code,
                                                        fullName = name,
                                                        photoName = pN,
                                                        photoUri = pU,
                                                        dateOfBirth = dob,
                                                        gender = g,
                                                        phone = phone,
                                                        email = email,
                                                        address = addr,
                                                        qualification = qual,
                                                        specialization = spec,
                                                        experienceYears = exp,
                                                        joiningDate = joinD,
                                                        department = dept,
                                                        designation = desig,
                                                        assignedSubjects = subj,
                                                        assignedClasses = cls,
                                                        monthlySalaryInr = sal,
                                                        status = st
                                                    )
                                                },
                                                onArchiveOrRestoreTeacher = { tch, arch -> viewModel.archiveOrRestoreTeacher(school, tch, arch) },
                                                onAssignClassAndSubjects = { tch, cls, sec, subjs, isCt ->
                                                    viewModel.assignTeacherToClassAndSubjects(school, tch, cls, sec, subjs, isCt)
                                                },
                                                onUploadEmployeeDoc = { eid, eName, cat, fName, fUri, restr ->
                                                    viewModel.uploadPersonDocument(school, false, eid, eName, cat, fName, fUri, restr)
                                                },
                                                onRecordIdCard = { pType, pId, pName, idCode, sub, ay, phone, onDone ->
                                                    viewModel.recordIdCardIssuance(school, pType, pId, pName, idCode, sub, ay, phone, emptyList(), onIssued = onDone)
                                                },
                                                accountInvites = accountInvites,
                                                onIssueInvite = { tch ->
                                                    viewModel.issueInviteForMember(
                                                        school = school,
                                                        role = "TEACHER",
                                                        entityId = tch.id,
                                                        fullName = tch.fullName,
                                                        existingGeneratedId = tch.generatedId.takeIf { it.isNotBlank() }
                                                    )
                                                },
                                                onToggleActivation = { tch, activate ->
                                                    viewModel.toggleMemberActivation(school, "TEACHER", tch.id, tch.generatedId, activate)
                                                },
                                                onNotify = viewModel::emitSnackbar
                                            )
                                        }

                                        SchoolNavSection.STAFF -> {
                                            Phase3StaffScreen(
                                                isHindi = isHindi,
                                                activeRole = activeRole,
                                                school = school,
                                                todayDateKey = viewModel.todayDateKey,
                                                staffList = staffList,
                                                teachers = teachers,
                                                employeeDocuments = employeeDocuments,
                                                onSaveStaff = { ed, code, name, cat, dept, desig, phone, email, addr, joinD, pN, pU, sal, st ->
                                                    viewModel.saveStaffMember(
                                                        school = school,
                                                        existingStaff = staffList,
                                                        existingTeachers = teachers,
                                                        editingStaff = ed,
                                                        employeeCode = code,
                                                        fullName = name,
                                                        category = cat,
                                                        department = dept,
                                                        designation = desig,
                                                        phone = phone,
                                                        email = email,
                                                        address = addr,
                                                        joiningDate = joinD,
                                                        photoName = pN,
                                                        photoUri = pU,
                                                        monthlySalaryInr = sal,
                                                        status = st
                                                    )
                                                },
                                                onArchiveOrRestoreStaff = { stf, arch -> viewModel.archiveOrRestoreStaff(school, stf, arch) },
                                                onUploadEmployeeDoc = { eid, eName, cat, fName, fUri, restr ->
                                                    viewModel.uploadPersonDocument(school, false, eid, eName, cat, fName, fUri, restr)
                                                },
                                                onRecordIdCard = { pType, pId, pName, idCode, sub, ay, phone, onDone ->
                                                    viewModel.recordIdCardIssuance(school, pType, pId, pName, idCode, sub, ay, phone, emptyList(), onIssued = onDone)
                                                },
                                                onNotify = viewModel::emitSnackbar
                                            )
                                        }

                                        SchoolNavSection.CLASSES -> {
                                            Phase3AcademicsScreen(
                                                isHindi = isHindi,
                                                activeRole = activeRole,
                                                school = school,
                                                academicYears = academicYears,
                                                classes = classesList,
                                                sections = sectionsList,
                                                subjects = subjects,
                                                teachers = teachers,
                                                students = students,
                                                enrollments = enrollments,
                                                promotions = promotions,
                                                transfers = transfers,
                                                onOpenStudentProfile = { sid -> viewModel.openStudentProfile(sid) },
                                                onSaveAcademicYear = { ed, name, start, end, cur ->
                                                    viewModel.saveAcademicYear(school, academicYears, ed, name, start, end, cur)
                                                },
                                                onArchiveAcademicYear = { ay -> viewModel.archiveAcademicYear(school, ay) },
                                                onSaveSubject = { ed, name, code, dept, desc ->
                                                    viewModel.saveSubject(school, ed, name, code, dept, desc)
                                                },
                                                onSaveSchoolClass = { ed, ayId, ayName, name, code, ct, cap, subjs ->
                                                    viewModel.saveSchoolClass(school, classesList, ed, ayId, ayName, name, code, ct, cap, subjs)
                                                },
                                                onArchiveSchoolClass = { cls -> viewModel.archiveSchoolClass(school, cls) },
                                                onSaveClassSection = { ed, cls, secName, ct, cap ->
                                                    viewModel.saveClassSection(school, sectionsList, ed, cls, secName, ct, cap)
                                                },
                                                onArchiveClassSection = { sec -> viewModel.archiveClassSection(school, sec) },
                                                onPromoteStudentsBatch = { stus, ay, cId, cN, sId, sN, onDone ->
                                                    viewModel.promoteStudentsBatch(school, stus, enrollments, ay, cId, cN, sId, sN, onDone)
                                                },
                                                onTransferStudent = { stu, cId, cN, sId, sN, roll, tType, reason, out ->
                                                    viewModel.transferStudent(school, stu, cId, cN, sId, sN, roll, tType, reason, out)
                                                },
                                                departments = departments,
                                                courses = courses,
                                                semesters = semesters,
                                                onSaveDepartment = { name, code, hod ->
                                                    viewModel.saveDepartment(school, name, code, hod)
                                                },
                                                onSaveCourse = { dept, name, code, dur ->
                                                    viewModel.saveCourse(school, dept, name, code, dur)
                                                },
                                                onSaveSemester = { course, name, num, yr ->
                                                    viewModel.saveSemester(school, course, name, num, yr)
                                                }
                                            )
                                        }

                                    SchoolNavSection.ATTENDANCE -> {
                                        Phase4AttendanceScreen(
                                            isHindi = isHindi,
                                            activeRole = activeRole,
                                            actorUid = viewModel.actorUid,
                                            actorName = userDisplayName,
                                            school = school,
                                            todayDateKey = viewModel.todayDateKey,
                                            isBusy = isBusy,
                                            students = students,
                                            teachers = teachers,
                                            academicYears = academicYears,
                                            classes = classesList,
                                            sections = sectionsList,
                                            teacherClassAssignments = teacherClassAssignments,
                                            attendance = attendance,
                                            teacherAttendance = teacherAttendance,
                                            onSaveBatchStudentAttendance = { entries, dKey, sess, ayId, ayName ->
                                                viewModel.saveBatchStudentAttendance(
                                                    school = school,
                                                    entries = entries,
                                                    dateKey = dKey,
                                                    session = sess,
                                                    academicYearId = ayId,
                                                    academicYearName = ayName,
                                                    markedByName = userDisplayName,
                                                    markedByRole = activeRole,
                                                    existingRecords = attendance
                                                )
                                            },
                                            onMarkOrCorrectTeacherAttendance = { tch, dKey, st, checkIn, rem, ayId, ayName, existing ->
                                                viewModel.markOrCorrectTeacherAttendance(
                                                    school = school,
                                                    teacher = tch,
                                                    dateKey = dKey,
                                                    status = st,
                                                    checkInTime = checkIn,
                                                    remarks = rem,
                                                    academicYearId = ayId,
                                                    academicYearName = ayName,
                                                    actorName = userDisplayName,
                                                    actorRole = activeRole,
                                                    existingRecord = existing
                                                )
                                            },
                                            onNotify = viewModel::emitSnackbar,
                                            idCards = idCards,
                                            feePayments = feePayments
                                        )
                                    }

                                    SchoolNavSection.FEES -> {
                                        Phase4FeesScreen(
                                            isHindi = isHindi,
                                            activeRole = activeRole,
                                            actorName = userDisplayName,
                                            school = school,
                                            todayDateKey = viewModel.todayDateKey,
                                            isBusy = isBusy,
                                            students = students,
                                            academicYears = academicYears,
                                            classes = classesList,
                                            feeStructures = feeStructures,
                                            fees = fees,
                                            feePayments = feePayments,
                                            onSaveFeeStructure = { ed, name, cat, customCat, amt, freq, cId, cName, ayId, ayName, due, desc, act ->
                                                viewModel.saveFeeStructure(
                                                    school = school,
                                                    actorRole = activeRole,
                                                    editingStructure = ed,
                                                    name = name,
                                                    category = cat,
                                                    customCategoryName = customCat,
                                                    amountInr = amt,
                                                    frequency = freq,
                                                    applicableClassId = cId,
                                                    applicableClassName = cName,
                                                    academicYearId = ayId,
                                                    academicYearName = ayName,
                                                    dueDate = due,
                                                    description = desc,
                                                    active = act,
                                                    actorName = userDisplayName
                                                )
                                            },
                                            onAssignFeesToStudents = { targets, title, cat, customCat, amt, disc, late, due, ayId, ayName, structId ->
                                                viewModel.assignFeesToStudents(
                                                    school = school,
                                                    actorRole = activeRole,
                                                    targetStudents = targets,
                                                    title = title,
                                                    category = cat,
                                                    customCategory = customCat,
                                                    amountInr = amt,
                                                    discountInr = disc,
                                                    lateFeeInr = late,
                                                    dueDate = due,
                                                    academicYearId = ayId,
                                                    academicYearName = ayName,
                                                    feeStructureId = structId,
                                                    existingFees = fees
                                                )
                                            },
                                            onRecordPaymentAndIssueReceipt = { fee, stu, amt, pDate, method, customM, ref, rem, onIssued ->
                                                viewModel.recordFeePaymentAndIssueReceipt(
                                                    school = school,
                                                    actorRole = activeRole,
                                                    fee = fee,
                                                    student = stu,
                                                    amountPaidInr = amt,
                                                    paymentDate = pDate,
                                                    paymentMethod = method,
                                                    customMethodName = customM,
                                                    referenceNumber = ref,
                                                    remarks = rem,
                                                    recordedByName = userDisplayName,
                                                    clientRequestId = "pay_${fee.id}_${amt}_${pDate}_${System.currentTimeMillis()}",
                                                    onReceiptIssued = onIssued
                                                )
                                            },
                                            onSubmitPaymentRef = { fee, method, ref ->
                                                viewModel.submitPaymentReference(school, fee, method, ref)
                                            },
                                            onNotify = viewModel::emitSnackbar,
                                            idCards = idCards
                                        )
                                    }

                                    SchoolNavSection.NOTIFICATIONS -> {
                                        NoticesScreen(
                                            isHindi = isHindi,
                                            notifications = notices,
                                            senderName = userDisplayName,
                                            onPublishNotice = { title, msg, cat, target, sender ->
                                                viewModel.publishNotice(school, title, msg, cat, target, sender)
                                            },
                                            actorUid = viewModel.actorUid,
                                            activeRole = activeRole,
                                            appSettings = settings,
                                            hasDeviceNotificationPermission = hasNotificationPermission,
                                            onRequestDeviceNotificationPermission = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            },
                                            onMarkRead = { note -> viewModel.markNotificationRead(school.id, note) },
                                            onMarkAllRead = { viewModel.markAllNotificationsRead(school.id, notices) },
                                            onOpenDeepLink = { sec -> viewModel.selectSchoolSection(sec) },
                                            onUpdatePrefs = { en, att, fAlerts, ann ->
                                                viewModel.updateNotificationPrefs(en, att, fAlerts, ann)
                                            }
                                        )
                                    }

                                    SchoolNavSection.PROFILE -> {
                                        SchoolProfileScreen(
                                            isHindi = isHindi,
                                            school = school,
                                            isBusy = isBusy,
                                            canEdit = canEditSchoolSettings,
                                            onSaveProfileAndSettings = { name, logo, type, strength, addr, dist, city, st, pin, principal, phone, email, acadYear, workDays, tz, notifEnabled ->
                                                viewModel.updateSchoolProfileAndSettings(
                                                    school = school,
                                                    schoolName = name,
                                                    schoolLogoName = logo,
                                                    schoolType = type,
                                                    studentStrength = strength,
                                                    address = addr,
                                                    district = dist,
                                                    city = city,
                                                    state = st,
                                                    pinCode = pin,
                                                    principalName = principal,
                                                    contactPhone = phone,
                                                    contactEmail = email,
                                                    academicYear = acadYear,
                                                    workingDays = workDays,
                                                    timeZone = tz,
                                                    notificationsEnabled = notifEnabled
                                                )
                                            },
                                            onResubmitVerificationInfo = { docName ->
                                                viewModel.resubmitVerificationInfo(school, docName)
                                            },
                                            onResubmitFullApplication = { sName, brd, rec, adm, web, addr, dist, st, pin, prin, ph, em, doc ->
                                                viewModel.resubmitInstitutionApplication(
                                                    school = school,
                                                    schoolName = sName,
                                                    affiliationBoard = brd,
                                                    recognitionDetails = rec,
                                                    authorizedAdminName = adm,
                                                    website = web,
                                                    address = addr,
                                                    district = dist,
                                                    state = st,
                                                    pinCode = pin,
                                                    principalName = prin,
                                                    contactPhone = ph,
                                                    contactEmail = em,
                                                    verificationDocName = doc
                                                )
                                            }
                                        )
                                    }

                                    SchoolNavSection.SETTINGS -> {
                                        SchoolSettingsScreen(
                                            isHindi = isHindi,
                                            darkMode = settings.darkMode,
                                            school = school,
                                            isBusy = isBusy,
                                            canEdit = canEditSchoolSettings,
                                            onToggleLanguage = viewModel::toggleLanguage,
                                            onToggleDarkMode = viewModel::toggleDarkMode,
                                            onSaveSettings = { acadYear, workDays, tz, notifEnabled, addr, phone, email ->
                                                viewModel.updateSchoolProfileAndSettings(
                                                    school = school,
                                                    schoolName = school.schoolName,
                                                    schoolLogoName = school.schoolLogoName,
                                                    schoolType = school.schoolType,
                                                    studentStrength = school.studentStrength,
                                                    address = addr,
                                                    district = school.district,
                                                    city = school.city,
                                                    state = school.state,
                                                    pinCode = school.pinCode,
                                                    principalName = school.principalName,
                                                    contactPhone = phone,
                                                    contactEmail = email,
                                                    academicYear = acadYear,
                                                    workingDays = workDays,
                                                    timeZone = tz,
                                                    notificationsEnabled = notifEnabled
                                                )
                                            }
                                        )
                                    }

                                    SchoolNavSection.SUBSCRIPTION -> {
                                        SchoolSubscriptionScreen(
                                            isHindi = isHindi,
                                            school = school,
                                            plans = subscriptionPlans,
                                            studentCount = students.size,
                                            teacherCount = teachers.size,
                                            onRaiseSupportTicket = { showSupportDialog = true }
                                        )
                                    }

                                    SchoolNavSection.HOMEWORK -> {
                                        Phase4bHomeworkScreen(
                                            isHindi = isHindi,
                                            activeRole = activeRole,
                                            actorUid = viewModel.actorUid,
                                            school = school,
                                            todayDateKey = viewModel.todayDateKey,
                                            students = students,
                                            classes = classesList,
                                            parentLinks = parentLinks,
                                            homework = homework,
                                            submissions = submissions,
                                            isBusy = isBusy,
                                            onSaveHomework = { title, desc, cls, sec, subj, due, maxM, targets ->
                                                viewModel.saveHomework(school, title, desc, cls, sec, subj, due, maxM, targets)
                                            },
                                            onSubmitHomework = { hw, stu, note, attach ->
                                                viewModel.submitHomework(school, hw, stu, note, attach)
                                            },
                                            onGradeSubmission = { sub, marks, feedback ->
                                                viewModel.gradeSubmission(school, sub, marks, feedback)
                                            }
                                        )
                                    }

                                    SchoolNavSection.EXAMINATIONS -> {
                                        Phase4bExamsResultsScreen(
                                            isHindi = isHindi,
                                            activeRole = activeRole,
                                            actorUid = viewModel.actorUid,
                                            school = school,
                                            todayDateKey = viewModel.todayDateKey,
                                            students = students,
                                            parentLinks = parentLinks,
                                            exams = exams,
                                            results = examResults,
                                            isBusy = isBusy,
                                            onSaveExamSchedule = { exName, cls, sec, subj, d, st, en, rm, maxM, passM, targets ->
                                                viewModel.saveExamSchedule(school, exName, cls, sec, subj, d, st, en, rm, maxM, passM, targets)
                                            },
                                            onSaveExamResult = { ex, stu, marks, rem ->
                                                viewModel.saveExamResult(school, ex, stu, marks, rem)
                                            }
                                        )
                                    }

                                    SchoolNavSection.TIMETABLE -> {
                                        Phase4bTimetableScreen(
                                            isHindi = isHindi,
                                            activeRole = activeRole,
                                            actorUid = viewModel.actorUid,
                                            school = school,
                                            students = students,
                                            classes = classesList,
                                            parentLinks = parentLinks,
                                            timetable = timetable,
                                            isBusy = isBusy,
                                            onSaveTimetableEntry = { day, period, st, en, cls, sec, subj, tch, rm ->
                                                viewModel.saveTimetableEntry(school, day, period, st, en, cls, sec, subj, tch, rm)
                                            }
                                        )
                                    }

                                    SchoolNavSection.CALENDAR -> {
                                        Phase4bCalendarScreen(
                                            isHindi = isHindi,
                                            activeRole = activeRole,
                                            todayDateKey = viewModel.todayDateKey,
                                            events = calendarEvents,
                                            isBusy = isBusy,
                                            onSaveCalendarEvent = { title, d, cat, desc ->
                                                viewModel.saveCalendarEvent(school, title, d, cat, desc)
                                            }
                                        )
                                    }

                                    SchoolNavSection.MESSAGES -> {
                                        Phase4bMessagesScreen(
                                            isHindi = isHindi,
                                            activeRole = activeRole,
                                            actorUid = viewModel.actorUid,
                                            schoolMembers = schoolMembers,
                                            students = students,
                                            messages = teacherMessages,
                                            isBusy = isBusy,
                                            onSendMessage = { recUid, recName, stu, body ->
                                                viewModel.sendTeacherMessage(school, activeRole, recUid, recName, stu, body)
                                            }
                                        )
                                    }

                                    else -> {
                                        ComingSoonModuleScreen(
                                            isHindi = isHindi,
                                            section = schoolSection,
                                            icon = schoolSectionIcon(schoolSection),
                                            onBackToDashboard = { viewModel.selectSchoolSection(SchoolNavSection.DASHBOARD) }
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
    }

    if (showWorkspaceSheet) {
        WorkspaceSheet(
            isHindi = isHindi,
            darkMode = settings.darkMode,
            isSuperAdminAccount = viewModel.isSuperAdminAccount,
            userName = userDisplayName,
            userEmail = userEmail,
            activeRole = activeRole,
            activeSchool = activeSchool,
            schools = if (viewModel.isSuperAdminAccount) platformSchools else mySchools,
            onSelectRole = viewModel::switchRole,
            onSelectSchool = { school ->
                showOnboarding = false
                showSchoolPicker = false
                viewModel.selectActiveSchool(school)
            },
            onOpenSchoolPicker = {
                showOnboarding = false
                showSchoolPicker = true
            },
            onOpenOnboarding = {
                showSchoolPicker = false
                onboardingInitialMode = 0
                prefillSchoolName = ""
                prefillPrincipalName = ""
                showOnboarding = true
            },
            onToggleLanguage = viewModel::toggleLanguage,
            onToggleDarkMode = viewModel::toggleDarkMode,
            onRaiseTicket = { subj, desc ->
                viewModel.raiseSupportTicket(
                    schoolId = activeSchool?.id ?: "platform",
                    schoolName = activeSchool?.schoolName ?: "EduNexOne",
                    subject = subj,
                    description = desc
                )
            },
            onSignOut = onSignOut,
            onDismiss = { showWorkspaceSheet = false }
        )
    }

    if (showSupportDialog) {
        var subject by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text(strings.raiseSupportTicket) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text(if (isHindi) "विषय" else "Subject") }, singleLine = true)
                    OutlinedTextField(description, { description = it }, label = { Text(if (isHindi) "विवरण" else "Description") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.trim().length >= 2 && description.trim().length >= 2) {
                        viewModel.raiseSupportTicket(
                            schoolId = activeSchool?.id ?: "platform",
                            schoolName = activeSchool?.schoolName ?: "EduNexOne",
                            subject = subject,
                            description = description
                        )
                        showSupportDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showSupportDialog = false }) { Text(strings.cancel) } }
        )
    }
}

