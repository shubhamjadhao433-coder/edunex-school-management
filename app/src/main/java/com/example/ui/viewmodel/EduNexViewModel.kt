package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AuditLog
import com.example.data.model.BillingCycle
import com.example.data.model.FeeRecord
import com.example.data.model.MembershipStatus
import com.example.data.model.NotificationCategory
import com.example.data.model.PendingAuthAction
import com.example.data.model.SavedSchoolTenant
import com.example.data.model.School
import com.example.data.model.SchoolMembership
import com.example.data.model.SchoolNavSection
import com.example.data.model.SchoolNotification
import com.example.data.model.Student
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SuperAdminSection
import com.example.data.model.SupportTicket
import com.example.data.model.Teacher
import com.example.data.model.TenantAuthValidator
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.data.preferences.AppSettings
import com.example.data.preferences.UserPreferences
import com.example.data.repository.EduNexRepository
import com.example.localization.AppLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab {
    DASHBOARD,
    STUDENTS,
    TEACHERS,
    ATTENDANCE,
    FEES,
    NOTICES,
    PLATFORM
}

@OptIn(ExperimentalCoroutinesApi::class)
class EduNexViewModel(
    private val repository: EduNexRepository,
    private val preferences: UserPreferences,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "EduNexVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val isSuperAdminAccount: Boolean = repository.isVerifiedSuperAdmin()
    val todayDateKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

    private val _selectedTab = MutableStateFlow(MainTab.DASHBOARD)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _schoolSection = MutableStateFlow(SchoolNavSection.DASHBOARD)
    val schoolSection: StateFlow<SchoolNavSection> = _schoolSection.asStateFlow()

    private val _superAdminSection = MutableStateFlow(SuperAdminSection.OVERVIEW)
    val superAdminSection: StateFlow<SuperAdminSection> = _superAdminSection.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val appSettings: StateFlow<AppSettings> = preferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppSettings()
        )

    val savedTenants: StateFlow<List<SavedSchoolTenant>> = preferences.savedTenantsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private fun <T> Flow<T>.toUiStateFlow(errorFallback: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorFallback, rootError)
                emit(UiState.Error(rootError.message ?: errorFallback))
            }

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("Failed to load user profile")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val subscriptionPlansState: StateFlow<UiState<List<SubscriptionPlanConfig>>> =
        repository.observeSubscriptionPlans(currentUserId, isSuperAdminAccount)
            .toUiStateFlow("Failed to load subscription plans")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val mySchoolsState: StateFlow<UiState<List<School>>> =
        repository.observeMySchools(currentUserId)
            .toUiStateFlow("Failed to load schools")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val platformSchoolsState: StateFlow<UiState<List<School>>> =
        if (isSuperAdminAccount) {
            repository.observeAllSchoolsForSuperAdmin(currentUserId)
                .toUiStateFlow("Failed to load platform schools")
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        } else {
            mySchoolsState
        }

    val activeSchool: StateFlow<School?> =
        combine(userProfileState, mySchoolsState, platformSchoolsState) { profileState, mySchools, platformSchools ->
            val profile = (profileState as? UiState.Success)?.data
            val mine = (mySchools as? UiState.Success)?.data.orEmpty()
            val all = (platformSchools as? UiState.Success)?.data.orEmpty()
            val targetId = profile?.activeSchoolId
            mine.firstOrNull { it.id == targetId }
                ?: all.firstOrNull { it.id == targetId }
                ?: mine.firstOrNull()
                ?: all.firstOrNull()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    private val activeSchoolKeyFlow: Flow<Pair<String, String>?> =
        activeSchool.map { school ->
            if (school == null || school.id.isBlank()) null else school.id to school.schoolOwnerIdOrOwner()
        }.distinctUntilChanged()

    private fun School.schoolOwnerIdOrOwner(): String = ownerId

    private val activeSchoolIdFlow: Flow<String?> =
        activeSchool.map { it?.id }.distinctUntilChanged()

    val schoolMembersState: StateFlow<UiState<List<SchoolMembership>>> =
        activeSchoolKeyFlow.flatMapLatest { pair ->
            if (pair == null) flowOf(UiState.Success(emptyList()))
            else repository.observeSchoolMembers(pair.first, pair.second, currentUserId, isSuperAdminAccount)
                .toUiStateFlow("Failed to load campus members")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val studentsState: StateFlow<UiState<List<Student>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeStudents(schoolId, currentUserId).toUiStateFlow("Failed to load students")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val teachersState: StateFlow<UiState<List<Teacher>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeTeachers(schoolId, currentUserId).toUiStateFlow("Failed to load teachers")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeAttendance(schoolId, currentUserId).toUiStateFlow("Failed to load attendance")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val feesState: StateFlow<UiState<List<FeeRecord>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeFees(schoolId, currentUserId).toUiStateFlow("Failed to load fees")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val notificationsState: StateFlow<UiState<List<SchoolNotification>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeNotifications(schoolId, currentUserId).toUiStateFlow("Failed to load notices")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val platformStudentsState: StateFlow<UiState<List<Student>>> =
        if (isSuperAdminAccount) {
            repository.observeAllStudentsForSuperAdmin(currentUserId)
                .toUiStateFlow("Failed to load platform students")
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow<UiState<List<Student>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val platformTeachersState: StateFlow<UiState<List<Teacher>>> =
        if (isSuperAdminAccount) {
            repository.observeAllTeachersForSuperAdmin(currentUserId)
                .toUiStateFlow("Failed to load platform teachers")
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow<UiState<List<Teacher>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val platformFeesState: StateFlow<UiState<List<FeeRecord>>> =
        if (isSuperAdminAccount) {
            repository.observeAllFeesForSuperAdmin(currentUserId)
                .toUiStateFlow("Failed to load platform payments")
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow<UiState<List<FeeRecord>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        mySchoolsState
            .map { (it as? UiState.Success)?.data?.any { s -> s.ownerId == currentUserId } == true }
            .distinctUntilChanged()
            .flatMapLatest { isOwner ->
                repository.observeAuditLogs(currentUserId, isSuperAdminAccount, isOwner)
                    .toUiStateFlow("Failed to load audit logs")
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeSupportTickets(currentUserId, isSuperAdminAccount)
            .toUiStateFlow("Failed to load support tickets")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            val currentSettings = appSettings.value
            repository.ensureUserProfile(
                languageCode = currentSettings.language.code,
                darkMode = currentSettings.darkMode
            ).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Profile sync failed")
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        when (tab) {
            MainTab.DASHBOARD -> _schoolSection.value = SchoolNavSection.DASHBOARD
            MainTab.STUDENTS -> _schoolSection.value = SchoolNavSection.STUDENTS
            MainTab.TEACHERS -> _schoolSection.value = SchoolNavSection.TEACHERS
            MainTab.ATTENDANCE -> _schoolSection.value = SchoolNavSection.ATTENDANCE
            MainTab.FEES -> _schoolSection.value = SchoolNavSection.FEES
            MainTab.NOTICES -> _schoolSection.value = SchoolNavSection.NOTIFICATIONS
            MainTab.PLATFORM -> Unit
        }
    }

    fun selectSchoolSection(section: SchoolNavSection) {
        _schoolSection.value = section
        _selectedTab.value = when (section) {
            SchoolNavSection.STUDENTS -> MainTab.STUDENTS
            SchoolNavSection.TEACHERS -> MainTab.TEACHERS
            SchoolNavSection.ATTENDANCE -> MainTab.ATTENDANCE
            SchoolNavSection.FEES -> MainTab.FEES
            SchoolNavSection.NOTIFICATIONS -> MainTab.NOTICES
            else -> MainTab.DASHBOARD
        }
    }

    fun selectSuperAdminSection(section: SuperAdminSection) {
        _superAdminSection.value = section
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (appSettings.value.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
            preferences.setLanguage(next)
            repository.updateUserWorkspace(language = next.code)
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            val next = !appSettings.value.darkMode
            preferences.setDarkMode(next)
            repository.updateUserWorkspace(darkMode = next)
        }
    }

    fun switchRole(role: UserRole) {
        viewModelScope.launch {
            repository.updateUserWorkspace(activeRole = role)
                .onSuccess {
                    if (role == UserRole.SUPER_ADMIN && isSuperAdminAccount) {
                        _selectedTab.value = MainTab.PLATFORM
                    } else if (_selectedTab.value == MainTab.PLATFORM && role != UserRole.SUPER_ADMIN) {
                        _selectedTab.value = MainTab.DASHBOARD
                        _schoolSection.value = SchoolNavSection.DASHBOARD
                    }
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to switch role") }
        }
    }

    fun selectActiveSchool(school: School) {
        viewModelScope.launch {
            val mySchools = (mySchoolsState.value as? UiState.Success)?.data.orEmpty()
            val isAuthorizedMember = isSuperAdminAccount || mySchools.any { it.id == school.id }
            if (!isAuthorizedMember) {
                _snackbarEvents.tryEmit("Unauthorized school workspace switch blocked")
                return@launch
            }
            repository.updateUserWorkspace(
                activeSchoolId = school.id,
                activeSchoolName = school.schoolName,
                activeSchoolOwnerId = school.ownerId
            ).onSuccess {
                val roleName = (userProfileState.value as? UiState.Success)?.data?.activeRole
                    ?: UserRole.SCHOOL_OWNER.name
                preferences.recordSavedTenant(
                    SavedSchoolTenant(
                        schoolId = school.id,
                        schoolName = school.schoolName,
                        joinCode = school.joinCode,
                        roleName = roleName
                    )
                )
                _schoolSection.value = SchoolNavSection.DASHBOARD
            }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to switch school") }
        }
    }

    fun saveSubscriptionPlan(
        planId: String?,
        code: String,
        nameEn: String,
        nameHi: String,
        monthlyPriceInr: Long,
        annualPriceInr: Long,
        maxStudents: Long,
        maxStaff: Long,
        featuresSummaryEn: String,
        featuresSummaryHi: String,
        active: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveSubscriptionPlan(
                planId, code, nameEn, nameHi, monthlyPriceInr, annualPriceInr,
                maxStudents, maxStaff, featuresSummaryEn, featuresSummaryHi, active
            ).onSuccess {
                _snackbarEvents.tryEmit("Subscription plan $code saved")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save subscription plan")
            }
            _isBusy.value = false
        }
    }

    fun seedStarterPlans() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedStarterSubscriptionPlans()
                .onSuccess { _snackbarEvents.tryEmit("Starter subscription plans initialized") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to initialize plans") }
            _isBusy.value = false
        }
    }

    fun registerSchool(
        schoolName: String,
        schoolLogoName: String?,
        schoolType: String,
        registrationNumber: String,
        affiliationBoard: String,
        studentStrength: Long,
        address: String,
        district: String,
        city: String,
        state: String,
        pinCode: String,
        principalName: String,
        contactPhone: String,
        contactEmail: String,
        verificationDocName: String,
        dpdpConsentAccepted: Boolean,
        selectedPlan: SubscriptionPlanConfig?,
        billingCycle: BillingCycle,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.registerSchool(
                schoolName = schoolName,
                schoolLogoName = schoolLogoName,
                schoolType = schoolType,
                registrationNumber = registrationNumber,
                affiliationBoard = affiliationBoard,
                studentStrength = studentStrength,
                address = address,
                district = district,
                city = city,
                state = state,
                pinCode = pinCode,
                principalName = principalName,
                contactPhone = contactPhone,
                contactEmail = contactEmail,
                verificationDocName = verificationDocName,
                dpdpConsentAccepted = dpdpConsentAccepted,
                selectedPlan = selectedPlan,
                billingCycle = billingCycle
            ).onSuccess { school ->
                preferences.recordSavedTenant(
                    SavedSchoolTenant(
                        schoolId = school.id,
                        schoolName = school.schoolName,
                        joinCode = school.joinCode,
                        roleName = UserRole.SCHOOL_OWNER.name
                    )
                )
                _snackbarEvents.tryEmit("Submitted ${school.schoolName} (Code: ${school.joinCode})")
                _selectedTab.value = MainTab.DASHBOARD
                onComplete()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Registration failed")
            }
            _isBusy.value = false
        }
    }

    fun joinSchoolByCode(
        code: String,
        role: UserRole,
        fullName: String? = null,
        credentialId: String? = null,
        contactPhone: String? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinSchoolByCode(
                rawCode = code,
                role = role,
                fullNameOverride = fullName,
                credentialId = credentialId,
                contactPhone = contactPhone
            )
                .onSuccess { schoolId ->
                    val normalizedCode = TenantAuthValidator.normalizeJoinCode(code)
                    val matched = (mySchoolsState.value as? UiState.Success)?.data?.firstOrNull { it.id == schoolId }
                    preferences.recordSavedTenant(
                        SavedSchoolTenant(
                            schoolId = schoolId,
                            schoolName = matched?.schoolName ?: normalizedCode,
                            joinCode = normalizedCode,
                            roleName = TenantAuthValidator.sanitizeJoinRole(role).name,
                            credentialId = credentialId?.trim().orEmpty()
                        )
                    )
                    _snackbarEvents.tryEmit("Joined school workspace ($normalizedCode)")
                    _selectedTab.value = MainTab.DASHBOARD
                    _schoolSection.value = SchoolNavSection.DASHBOARD
                    onComplete()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not join school")
                }
            _isBusy.value = false
        }
    }

    fun executePendingAuthAction(
        action: PendingAuthAction,
        mySchools: List<School>,
        onShowSchoolPicker: () -> Unit,
        onOpenRegisterSchool: (schoolName: String, principalName: String) -> Unit
    ) {
        when (action) {
            is PendingAuthAction.DirectSignIn -> {
                if (!isSuperAdminAccount && mySchools.size >= 2) {
                    onShowSchoolPicker()
                }
            }
            is PendingAuthAction.SignInToSchool -> {
                val normalizedCode = TenantAuthValidator.normalizeJoinCode(action.joinCode)
                val existing = mySchools.firstOrNull { it.joinCode.equals(normalizedCode, ignoreCase = true) }
                if (existing != null) {
                    viewModelScope.launch {
                        val targetRole = if (action.role == UserRole.SUPER_ADMIN && !isSuperAdminAccount) {
                            UserRole.SCHOOL_OWNER
                        } else {
                            action.role
                        }
                        repository.updateUserWorkspace(
                            activeSchoolId = existing.id,
                            activeSchoolName = existing.schoolName,
                            activeSchoolOwnerId = existing.ownerId,
                            activeRole = targetRole
                        ).onSuccess {
                            preferences.recordSavedTenant(
                                SavedSchoolTenant(
                                    schoolId = existing.id,
                                    schoolName = existing.schoolName,
                                    joinCode = existing.joinCode,
                                    roleName = targetRole.name,
                                    credentialId = action.credentialId.trim()
                                )
                            )
                            _selectedTab.value = if (targetRole == UserRole.SUPER_ADMIN && isSuperAdminAccount) {
                                MainTab.PLATFORM
                            } else {
                                MainTab.DASHBOARD
                            }
                            _schoolSection.value = SchoolNavSection.DASHBOARD
                            _snackbarEvents.tryEmit("Signed in to ${existing.schoolName} (${existing.joinCode})")
                        }.onFailure { err ->
                            _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to open school workspace")
                        }
                    }
                } else {
                    joinSchoolByCode(
                        code = normalizedCode,
                        role = TenantAuthValidator.sanitizeJoinRole(action.role),
                        credentialId = action.credentialId.trim().takeIf { it.isNotEmpty() }
                    )
                }
            }
            is PendingAuthAction.RegisterWithSchool -> {
                joinSchoolByCode(
                    code = action.joinCode,
                    role = TenantAuthValidator.sanitizeJoinRole(action.role),
                    fullName = action.fullName,
                    credentialId = action.credentialId,
                    contactPhone = action.contactPhone.takeIf { it.isNotBlank() }
                )
            }
            is PendingAuthAction.StartNewSchoolRegistration -> {
                onOpenRegisterSchool(action.schoolName, action.principalName)
            }
        }
    }

    fun updateMemberStatus(school: School, member: SchoolMembership, status: MembershipStatus) {
        viewModelScope.launch {
            repository.updateSchoolMemberStatusAndRole(
                school = school,
                memberUid = member.memberUid,
                role = UserRole.fromRaw(member.role),
                status = status
            ).onSuccess {
                _snackbarEvents.tryEmit("${member.displayName}: ${status.name}")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not update member")
            }
        }
    }

    fun verifySchool(
        school: School,
        verificationStatus: VerificationStatus,
        subscriptionStatus: SubscriptionStatus,
        rejectionReason: String? = null,
        reviewNotes: String? = null,
        infoRequestMessage: String? = null,
        actionLabel: String? = null
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateSchoolVerificationAndPlan(
                school = school,
                verificationStatus = verificationStatus,
                subscriptionStatus = subscriptionStatus,
                rejectionReason = rejectionReason,
                reviewNotes = reviewNotes,
                infoRequestMessage = infoRequestMessage,
                actionLabel = actionLabel
            )
                .onSuccess { _snackbarEvents.tryEmit("Updated ${school.schoolName}: ${verificationStatus.name}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Update failed") }
            _isBusy.value = false
        }
    }

    fun updateSchoolProfileAndSettings(
        school: School,
        schoolName: String,
        schoolLogoName: String?,
        schoolType: String,
        studentStrength: Long,
        address: String,
        district: String,
        city: String,
        state: String,
        pinCode: String,
        principalName: String,
        contactPhone: String,
        contactEmail: String,
        academicYear: String,
        workingDays: String,
        timeZone: String,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateSchoolProfileAndSettings(
                school = school,
                schoolName = schoolName,
                schoolLogoName = schoolLogoName,
                schoolType = schoolType,
                studentStrength = studentStrength,
                address = address,
                district = district,
                city = city,
                state = state,
                pinCode = pinCode,
                principalName = principalName,
                contactPhone = contactPhone,
                contactEmail = contactEmail,
                academicYear = academicYear,
                workingDays = workingDays,
                timeZone = timeZone,
                notificationsEnabled = notificationsEnabled
            )
                .onSuccess { _snackbarEvents.tryEmit("Saved profile & settings for $schoolName") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save settings") }
            _isBusy.value = false
        }
    }

    fun resubmitVerificationInfo(school: School, verificationDocName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.resubmitVerificationInfo(school, verificationDocName)
                .onSuccess { _snackbarEvents.tryEmit("Updated verification document submitted for review") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Resubmission failed") }
            _isBusy.value = false
        }
    }

    fun admitStudent(
        school: School,
        admissionNo: String,
        fullName: String,
        className: String,
        section: String,
        rollNumber: Long,
        parentName: String,
        parentPhone: String,
        parentEmail: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addStudent(school, admissionNo, fullName, className, section, rollNumber, parentName, parentPhone, parentEmail)
                .onSuccess { _snackbarEvents.tryEmit("Student $fullName admitted") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Admission failed") }
            _isBusy.value = false
        }
    }

    fun addTeacher(
        school: School,
        employeeCode: String,
        fullName: String,
        subject: String,
        assignedClasses: String,
        phone: String,
        email: String,
        monthlySalaryInr: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addTeacher(school, employeeCode, fullName, subject, assignedClasses, phone, email, monthlySalaryInr)
                .onSuccess { _snackbarEvents.tryEmit("Teacher $fullName added") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to add teacher") }
            _isBusy.value = false
        }
    }

    fun toggleTeacherStatus(school: School, teacher: Teacher) {
        viewModelScope.launch {
            repository.toggleTeacherStatus(school, teacher)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Status update failed") }
        }
    }

    fun markAttendance(
        school: School,
        student: Student,
        dateKey: String,
        status: AttendanceStatus,
        markedByName: String
    ) {
        viewModelScope.launch {
            repository.markStudentAttendance(school, student, dateKey, status, markedByName)
                .onSuccess { _snackbarEvents.tryEmit("${student.fullName}: ${status.name}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Attendance update failed") }
        }
    }

    fun createFeeInvoice(
        school: School,
        student: Student,
        title: String,
        amountInr: Long,
        discountInr: Long,
        lateFeeInr: Long,
        dueDate: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createFeeInvoice(school, student, title, amountInr, discountInr, lateFeeInr, dueDate)
                .onSuccess { _snackbarEvents.tryEmit("Fee invoice issued for ${student.fullName}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to create invoice") }
            _isBusy.value = false
        }
    }

    fun submitPaymentReference(school: School, fee: FeeRecord, paymentMethod: String, paymentReference: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitParentPaymentReference(school, fee, paymentMethod, paymentReference)
                .onSuccess { _snackbarEvents.tryEmit("Payment reference submitted for verification") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Submission failed") }
            _isBusy.value = false
        }
    }

    fun verifyAndMarkFeePaid(school: School, fee: FeeRecord, paymentMethod: String, paymentReference: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.verifyAndMarkFeePaid(school, fee, paymentMethod, paymentReference)
                .onSuccess { receipt -> _snackbarEvents.tryEmit("Verified & Paid • Receipt $receipt") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Verification failed") }
            _isBusy.value = false
        }
    }

    fun publishNotice(
        school: School,
        title: String,
        message: String,
        category: NotificationCategory,
        targetRole: String,
        senderName: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.publishNotification(school, title, message, category, targetRole, senderName)
                .onSuccess { _snackbarEvents.tryEmit("Notice published") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to publish notice") }
            _isBusy.value = false
        }
    }

    fun raiseSupportTicket(schoolId: String, schoolName: String, subject: String, description: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createSupportTicket(schoolId, schoolName, subject, description)
                .onSuccess { _snackbarEvents.tryEmit("Support ticket submitted") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Ticket submission failed") }
            _isBusy.value = false
        }
    }

    fun resolveTicket(ticketId: String) {
        updateSupportTicketAdmin(ticketId, TicketStatus.RESOLVED, null, null)
    }

    fun updateSupportTicketAdmin(
        ticketId: String,
        status: TicketStatus,
        assignedTo: String?,
        internalNotes: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateSupportTicketAdmin(ticketId, status, assignedTo, internalNotes)
                .onSuccess { _snackbarEvents.tryEmit("Ticket updated: ${status.titleEn}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not update ticket") }
            _isBusy.value = false
        }
    }

    fun loadSampleCampusData(school: School) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedSampleCampusData(school, todayDateKey)
                .onSuccess { _snackbarEvents.tryEmit("Sample campus records loaded") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to load sample data") }
            _isBusy.value = false
        }
    }
}
