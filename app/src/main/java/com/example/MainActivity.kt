package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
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
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ComingSoonModuleScreen
import com.example.ui.screens.FeesScreen
import com.example.ui.screens.MultiTenantSchoolPickerScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.RoleDashboardScreen
import com.example.ui.screens.SchoolOnboardingScreen
import com.example.ui.screens.SchoolProfileScreen
import com.example.ui.screens.SchoolSettingsScreen
import com.example.ui.screens.SchoolSubscriptionScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.SuperAdminSaaSScreen
import com.example.ui.screens.TeachersScreen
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EduNexAppRoot()
        }
    }
}

@Composable
fun EduNexAppRoot() {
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
    onConsumePendingAuthAction: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val isHindi = settings.language == AppLanguage.HINDI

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
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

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
    var showSupportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(pendingAuthAction, mySchoolsState) {
        val action = pendingAuthAction
        val schoolsSuccess = mySchoolsState as? UiState.Success
        if (action != null && schoolsSuccess != null) {
            viewModel.executePendingAuthAction(
                action = action,
                mySchools = schoolsSuccess.data,
                onShowSchoolPicker = { showSchoolPicker = true },
                onOpenRegisterSchool = { schoolName, principalName ->
                    onboardingInitialMode = 0
                    prefillSchoolName = schoolName
                    prefillPrincipalName = principalName
                    showOnboarding = true
                }
            )
            onConsumePendingAuthAction()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val subscriptionPlans = (subscriptionPlansState as? UiState.Success)?.data.orEmpty()
    val mySchools = (mySchoolsState as? UiState.Success)?.data.orEmpty()
    val platformSchools = (platformSchoolsState as? UiState.Success)?.data.orEmpty()
    val activeRole = UserRole.fromRaw(profile?.activeRole).let { role ->
        if (role == UserRole.SUPER_ADMIN && !viewModel.isSuperAdminAccount) UserRole.SCHOOL_OWNER else role
    }
    val canEditSchoolSettings = activeRole in listOf(
        UserRole.SCHOOL_OWNER,
        UserRole.SCHOOL_ADMIN,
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

    when {
        drawerState.isOpen -> BackHandler { scope.launch { drawerState.close() } }
        showSchoolPicker -> BackHandler { showSchoolPicker = false }
        showOnboarding -> BackHandler {
            showOnboarding = false
            prefillSchoolName = ""
            prefillPrincipalName = ""
        }
        selectedTab == MainTab.PLATFORM && superAdminSection != SuperAdminSection.OVERVIEW ->
            BackHandler { viewModel.selectSuperAdminSection(SuperAdminSection.OVERVIEW) }
        selectedTab != MainTab.PLATFORM && schoolSection != SchoolNavSection.DASHBOARD ->
            BackHandler { viewModel.selectSchoolSection(SchoolNavSection.DASHBOARD) }
        selectedTab != MainTab.DASHBOARD ->
            BackHandler { viewModel.selectTab(MainTab.DASHBOARD) }
    }

    val navItems = remember(strings, activeRole, viewModel.isSuperAdminAccount) {
        buildList {
            if (viewModel.isSuperAdminAccount) {
                add(NavItem(MainTab.PLATFORM, strings.navSchools, Icons.Filled.AdminPanelSettings))
            }
            add(NavItem(MainTab.DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard))
            if (activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.PRINCIPAL, UserRole.TEACHER, UserRole.SUPER_ADMIN)) {
                add(NavItem(MainTab.STUDENTS, strings.navStudents, Icons.Filled.Groups))
            }
            if (activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.PRINCIPAL, UserRole.SUPER_ADMIN)) {
                add(NavItem(MainTab.TEACHERS, strings.navTeachers, Icons.Filled.School))
            }
            if (activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.PRINCIPAL, UserRole.TEACHER, UserRole.SUPER_ADMIN)) {
                add(NavItem(MainTab.ATTENDANCE, strings.navAttendance, Icons.Filled.FactCheck))
            }
            if (activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.ACCOUNTANT, UserRole.PARENT, UserRole.SUPER_ADMIN)) {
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
                SchoolNavSection.ATTENDANCE,
                SchoolNavSection.HOMEWORK,
                SchoolNavSection.TIMETABLE,
                SchoolNavSection.EXAMINATIONS,
                SchoolNavSection.NOTIFICATIONS,
                SchoolNavSection.PROFILE
            )
            UserRole.ACCOUNTANT -> listOf(
                SchoolNavSection.DASHBOARD,
                SchoolNavSection.FEES,
                SchoolNavSection.SALARY,
                SchoolNavSection.EXPENSES,
                SchoolNavSection.REPORTS,
                SchoolNavSection.NOTIFICATIONS,
                SchoolNavSection.PROFILE
            )
            UserRole.PARENT -> listOf(
                SchoolNavSection.DASHBOARD,
                SchoolNavSection.FEES,
                SchoolNavSection.NOTIFICATIONS,
                SchoolNavSection.PROFILE
            )
            UserRole.STUDENT -> listOf(
                SchoolNavSection.DASHBOARD,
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
                    if (!useRail && (showCampusShell || (viewModel.isSuperAdminAccount && selectedTab == MainTab.PLATFORM))) {
                        NavigationBar {
                            navItems.forEach { item ->
                                NavigationBarItem(
                                    selected = selectedTab == item.tab,
                                    onClick = {
                                        showOnboarding = false
                                        showSchoolPicker = false
                                        viewModel.selectTab(item.tab)
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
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
                    if (useRail && (showCampusShell || viewModel.isSuperAdminAccount)) {
                        NavigationRail {
                            navItems.forEach { item ->
                                NavigationRailItem(
                                    selected = selectedTab == item.tab,
                                    onClick = {
                                        showOnboarding = false
                                        showSchoolPicker = false
                                        viewModel.selectTab(item.tab)
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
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
                                    onRegisterSchool = { name, logo, type, reg, board, strength, addr, district, city, state, pin, principal, phone, email, doc, consent, plan, cycle ->
                                        viewModel.registerSchool(
                                            schoolName = name,
                                            schoolLogoName = logo,
                                            schoolType = type,
                                            registrationNumber = reg,
                                            affiliationBoard = board,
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
                                    prefillPrincipalName = prefillPrincipalName
                                )
                            }

                            else -> {
                                val school = activeSchool!!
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
                                        StudentsScreen(
                                            isHindi = isHindi,
                                            students = students,
                                            onAdmitStudent = { adm, name, cls, sec, roll, pName, pPhone, pEmail ->
                                                viewModel.admitStudent(school, adm, name, cls, sec, roll, pName, pPhone, pEmail)
                                            }
                                        )
                                    }

                                    SchoolNavSection.TEACHERS -> {
                                        TeachersScreen(
                                            isHindi = isHindi,
                                            teachers = teachers,
                                            onAddTeacher = { code, name, subj, cls, phone, email, sal ->
                                                viewModel.addTeacher(school, code, name, subj, cls, phone, email, sal)
                                            },
                                            onToggleStatus = { teacher -> viewModel.toggleTeacherStatus(school, teacher) }
                                        )
                                    }

                                    SchoolNavSection.ATTENDANCE -> {
                                        AttendanceScreen(
                                            isHindi = isHindi,
                                            todayDateKey = viewModel.todayDateKey,
                                            students = students,
                                            attendance = attendance,
                                            markedByName = userDisplayName,
                                            onMarkAttendance = { student, date, status, marker ->
                                                viewModel.markAttendance(school, student, date, status, marker)
                                            }
                                        )
                                    }

                                    SchoolNavSection.FEES -> {
                                        FeesScreen(
                                            isHindi = isHindi,
                                            activeRole = activeRole,
                                            students = students,
                                            fees = fees,
                                            onCreateFeeInvoice = { stu, title, amt, disc, late, due ->
                                                viewModel.createFeeInvoice(school, stu, title, amt, disc, late, due)
                                            },
                                            onSubmitPaymentRef = { fee, method, ref -> viewModel.submitPaymentReference(school, fee, method, ref) },
                                            onVerifyAndMarkPaid = { fee, method, ref -> viewModel.verifyAndMarkFeePaid(school, fee, method, ref) }
                                        )
                                    }

                                    SchoolNavSection.NOTIFICATIONS -> {
                                        NoticesScreen(
                                            isHindi = isHindi,
                                            notifications = notices,
                                            senderName = userDisplayName,
                                            onPublishNotice = { title, msg, cat, target, sender ->
                                                viewModel.publishNotice(school, title, msg, cat, target, sender)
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

