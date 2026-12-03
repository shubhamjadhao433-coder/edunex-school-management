package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AcademicCalendarEvent
import com.example.data.model.AcademicYear
import com.example.data.model.AccountInviteRecord
import com.example.data.model.AssignmentSubmission
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.AuditLog
import com.example.data.model.BillingCycle
import com.example.data.model.ClassSection
import com.example.data.model.CourseProgram
import com.example.data.model.DepartmentItem
import com.example.data.model.ExamResult
import com.example.data.model.ExamSchedule
import com.example.data.model.FeeCategory
import com.example.data.model.FeeFrequency
import com.example.data.model.FeePaymentRecord
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.FeeStructure
import com.example.data.model.HomeworkAssignment
import com.example.data.model.IdCardRecord
import com.example.data.model.InstitutionType
import com.example.data.model.MembershipStatus
import com.example.data.model.NotificationCategory
import com.example.data.model.ParentLinkStatus
import com.example.data.model.ParentProfile
import com.example.data.model.ParentStudentLink
import com.example.data.model.PaymentMethodType
import com.example.data.model.PendingAuthAction
import com.example.data.model.PersonDocument
import com.example.data.model.Phase3Permissions
import com.example.data.model.Phase4Permissions
import com.example.data.model.SavedSchoolTenant
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolMembership
import com.example.data.model.SchoolNavSection
import com.example.data.model.SchoolNotification
import com.example.data.model.SemesterTerm
import com.example.data.model.StaffCategory
import com.example.data.model.StaffMember
import com.example.data.model.Student
import com.example.data.model.StudentEnrollment
import com.example.data.model.StudentMedicalNote
import com.example.data.model.StudentPromotionRecord
import com.example.data.model.StudentTransferRecord
import com.example.data.model.SubjectItem
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SuperAdminSection
import com.example.data.model.SupportTicket
import com.example.data.model.Teacher
import com.example.data.model.TeacherAttendanceRecord
import com.example.data.model.TeacherClassAssignment
import com.example.data.model.TeacherMessage
import com.example.data.model.TeacherSubjectAssignment
import com.example.data.model.TenantAuthValidator
import com.example.data.model.TicketStatus
import com.example.data.model.TimetableEntry
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.data.preferences.AppSettings
import com.example.data.preferences.UserPreferences
import com.example.data.repository.EduNexRepository
import com.example.data.repository.GeneratedAccountResult
import com.example.data.repository.Phase3Repository
import com.example.data.repository.Phase4Repository
import com.example.data.repository.Phase4bRepository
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
    private val currentUserId: String,
    private val phase3Repo: Phase3Repository = Phase3Repository(repository.firestoreInstance()),
    private val phase4Repo: Phase4Repository = Phase4Repository(repository.firestoreInstance(), repository.authInstance()),
    private val phase4bRepo: Phase4bRepository = Phase4bRepository(repository.firestoreInstance(), repository.authInstance())
) : ViewModel() {

    private companion object {
        const val TAG = "EduNexVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val actorUid: String get() = currentUserId
    private val _isSuperAdminVerified = MutableStateFlow(repository.isVerifiedSuperAdmin())
    val isSuperAdminVerified: StateFlow<Boolean> = _isSuperAdminVerified.asStateFlow()
    val isSuperAdminAccount: Boolean get() = _isSuperAdminVerified.value
    val todayDateKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

    private val _selectedTab = MutableStateFlow(MainTab.DASHBOARD)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _schoolSection = MutableStateFlow(SchoolNavSection.DASHBOARD)
    val schoolSection: StateFlow<SchoolNavSection> = _schoolSection.asStateFlow()

    private val _superAdminSection = MutableStateFlow(SuperAdminSection.OVERVIEW)
    val superAdminSection: StateFlow<SuperAdminSection> = _superAdminSection.asStateFlow()

    private val _selectedStudentIdForProfile = MutableStateFlow<String?>(null)
    val selectedStudentIdForProfile: StateFlow<String?> = _selectedStudentIdForProfile.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    fun emitSnackbar(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun openStudentProfile(studentId: String?) {
        _selectedStudentIdForProfile.value = studentId
    }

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
        isSuperAdminVerified.flatMapLatest { isSuper ->
            repository.observeSubscriptionPlans(currentUserId, isSuper)
                .toUiStateFlow("Failed to load subscription plans")
        }.stateIn(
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
        isSuperAdminVerified.flatMapLatest { isSuper ->
            if (isSuper) {
                repository.observeAllSchoolsForSuperAdmin(currentUserId)
                    .toUiStateFlow("Failed to load platform schools")
            } else {
                mySchoolsState
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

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

    private val activeRoleFlow: Flow<UserRole> =
        combine(userProfileState, isSuperAdminVerified) { state, isSuper ->
            val raw = (state as? UiState.Success)?.data?.activeRole
            val parsed = UserRole.fromRaw(raw)
            if (parsed == UserRole.SUPER_ADMIN && !isSuper) UserRole.SCHOOL_OWNER else parsed
        }.distinctUntilChanged()

    private val schoolAndRoleFlow: Flow<Pair<String?, UserRole>> =
        combine(activeSchoolIdFlow, activeRoleFlow) { id, role -> id to role }.distinctUntilChanged()

    // ==================== PHASE 4B STATE FLOWS ====================

    val accountInvitesState: StateFlow<UiState<List<AccountInviteRecord>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeAccountInvites(schoolId, currentUserId, Phase3Permissions.canManageStudents(role))
                .toUiStateFlow("Failed to load generated IDs")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val departmentsState: StateFlow<UiState<List<DepartmentItem>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeDepartments(schoolId, currentUserId).toUiStateFlow("Failed to load departments")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val coursesState: StateFlow<UiState<List<CourseProgram>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeCourses(schoolId, currentUserId).toUiStateFlow("Failed to load courses")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val semestersState: StateFlow<UiState<List<SemesterTerm>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeSemesters(schoolId, currentUserId).toUiStateFlow("Failed to load semesters")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val homeworkState: StateFlow<UiState<List<HomeworkAssignment>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeHomework(schoolId, currentUserId).toUiStateFlow("Failed to load homework")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val submissionsState: StateFlow<UiState<List<AssignmentSubmission>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeSubmissions(
                schoolId,
                currentUserId,
                Phase3Permissions.canManageStudents(role) || role == UserRole.TEACHER
            ).toUiStateFlow("Failed to load submissions")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val examsState: StateFlow<UiState<List<ExamSchedule>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeExams(schoolId, currentUserId).toUiStateFlow("Failed to load exams")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val examResultsState: StateFlow<UiState<List<ExamResult>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeExamResults(schoolId, currentUserId, role).toUiStateFlow("Failed to load exam results")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val timetableState: StateFlow<UiState<List<TimetableEntry>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeTimetable(schoolId, currentUserId).toUiStateFlow("Failed to load timetable")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val calendarState: StateFlow<UiState<List<AcademicCalendarEvent>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeCalendar(schoolId, currentUserId).toUiStateFlow("Failed to load calendar")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val messagesState: StateFlow<UiState<List<TeacherMessage>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4bRepo.observeMessages(schoolId, currentUserId, Phase3Permissions.canManageStudents(role))
                .toUiStateFlow("Failed to load messages")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val schoolMembersState: StateFlow<UiState<List<SchoolMembership>>> =
        combine(activeSchoolKeyFlow, isSuperAdminVerified) { pair, isSuper -> pair to isSuper }
            .flatMapLatest { (pair, isSuper) ->
                if (pair == null) flowOf(UiState.Success(emptyList()))
                else repository.observeSchoolMembers(pair.first, pair.second, currentUserId, isSuper)
                    .toUiStateFlow("Failed to load campus members")
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val studentsState: StateFlow<UiState<List<Student>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            when {
                schoolId.isNullOrBlank() -> flowOf(UiState.Success(emptyList()))
                role == UserRole.PARENT -> phase3Repo.observeLinkedStudentsForParent(schoolId, currentUserId)
                    .toUiStateFlow("Failed to load linked students")
                role == UserRole.STUDENT -> repository.observeStudentsForStudent(schoolId, currentUserId)
                    .toUiStateFlow("Failed to load student profile")
                else -> repository.observeStudents(schoolId, currentUserId)
                    .toUiStateFlow("Failed to load students")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val teachersState: StateFlow<UiState<List<Teacher>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            when {
                schoolId.isNullOrBlank() -> flowOf(UiState.Success(emptyList()))
                role in listOf(
                    UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN,
                    UserRole.PRINCIPAL, UserRole.ACCOUNTANT, UserRole.SUPER_ADMIN
                ) -> repository.observeTeachers(schoolId, currentUserId).toUiStateFlow("Failed to load teachers")
                role == UserRole.TEACHER -> phase3Repo.observeSelfTeacherRecord(schoolId, currentUserId)
                    .toUiStateFlow("Failed to load teacher profile")
                else -> flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val staffState: StateFlow<UiState<List<StaffMember>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeStaff(schoolId, currentUserId, Phase3Permissions.canViewStaffDirectory(role))
                .toUiStateFlow("Failed to load staff")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val academicYearsState: StateFlow<UiState<List<AcademicYear>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeAcademicYears(schoolId, currentUserId).toUiStateFlow("Failed to load academic years")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val subjectsState: StateFlow<UiState<List<SubjectItem>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeSubjects(schoolId, currentUserId).toUiStateFlow("Failed to load subjects")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val classesState: StateFlow<UiState<List<SchoolClass>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeClasses(schoolId, currentUserId).toUiStateFlow("Failed to load classes")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val sectionsState: StateFlow<UiState<List<ClassSection>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeSections(schoolId, currentUserId).toUiStateFlow("Failed to load sections")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val enrollmentsState: StateFlow<UiState<List<StudentEnrollment>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeEnrollments(schoolId, currentUserId, Phase3Permissions.canManageStudents(role))
                .toUiStateFlow("Failed to load enrollments")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val teacherClassAssignmentsState: StateFlow<UiState<List<TeacherClassAssignment>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeTeacherClassAssignments(schoolId, currentUserId)
                .toUiStateFlow("Failed to load teacher class assignments")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val teacherSubjectAssignmentsState: StateFlow<UiState<List<TeacherSubjectAssignment>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeTeacherSubjectAssignments(schoolId, currentUserId)
                .toUiStateFlow("Failed to load teacher subject assignments")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val parentsState: StateFlow<UiState<List<ParentProfile>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeParents(schoolId, currentUserId, Phase3Permissions.canManageParentLinks(role))
                .toUiStateFlow("Failed to load parents")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val parentLinksState: StateFlow<UiState<List<ParentStudentLink>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeParentStudentLinks(schoolId, currentUserId, Phase3Permissions.canManageParentLinks(role))
                .toUiStateFlow("Failed to load parent links")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val medicalNotesState: StateFlow<UiState<List<StudentMedicalNote>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeMedicalNotes(schoolId, currentUserId, Phase3Permissions.canViewMedicalNotes(role))
                .toUiStateFlow("Failed to load medical notes")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val studentDocumentsState: StateFlow<UiState<List<PersonDocument>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeStudentDocuments(schoolId, currentUserId, Phase3Permissions.canManageStudents(role))
                .toUiStateFlow("Failed to load student documents")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val employeeDocumentsState: StateFlow<UiState<List<PersonDocument>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeEmployeeDocuments(schoolId, currentUserId, Phase3Permissions.canManageTeachers(role))
                .toUiStateFlow("Failed to load employee documents")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val transfersState: StateFlow<UiState<List<StudentTransferRecord>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeTransfers(schoolId, currentUserId, Phase3Permissions.canManageStudents(role))
                .toUiStateFlow("Failed to load transfer history")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val promotionsState: StateFlow<UiState<List<StudentPromotionRecord>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observePromotions(schoolId, currentUserId, Phase3Permissions.canManageStudents(role))
                .toUiStateFlow("Failed to load promotion history")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val idCardsState: StateFlow<UiState<List<IdCardRecord>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase3Repo.observeIdCards(schoolId, currentUserId, Phase3Permissions.canManageStudents(role))
                .toUiStateFlow("Failed to load ID cards")
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = UiState.Loading)

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4Repo.observeStudentAttendanceForRole(schoolId, currentUserId, role)
                .toUiStateFlow("Failed to load attendance")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val teacherAttendanceState: StateFlow<UiState<List<TeacherAttendanceRecord>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4Repo.observeTeacherAttendanceForRole(schoolId, currentUserId, role)
                .toUiStateFlow("Failed to load teacher attendance")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val feeStructuresState: StateFlow<UiState<List<FeeStructure>>> =
        activeSchoolIdFlow.flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4Repo.observeFeeStructures(schoolId)
                .toUiStateFlow("Failed to load fee structures")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val feesState: StateFlow<UiState<List<FeeRecord>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4Repo.observeFeesForRole(schoolId, currentUserId, role)
                .toUiStateFlow("Failed to load fees")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val feePaymentsState: StateFlow<UiState<List<FeePaymentRecord>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else phase4Repo.observeFeePaymentsForRole(schoolId, currentUserId, role)
                .toUiStateFlow("Failed to load payment receipts")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val notificationsState: StateFlow<UiState<List<SchoolNotification>>> =
        schoolAndRoleFlow.flatMapLatest { (schoolId, role) ->
            if (schoolId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else {
                val isLeadership = role in listOf(
                    UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN,
                    UserRole.PRINCIPAL, UserRole.SUPER_ADMIN
                )
                repository.observeNotifications(schoolId, currentUserId, isLeadership).toUiStateFlow("Failed to load notices")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val unreadNotificationCount: StateFlow<Int> =
        notificationsState.map { st ->
            val list = (st as? UiState.Success)?.data.orEmpty()
            list.count { currentUserId !in it.readByUids }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0
        )

    val platformStudentsState: StateFlow<UiState<List<Student>>> =
        isSuperAdminVerified.flatMapLatest { isSuper ->
            if (isSuper) {
                repository.observeAllStudentsForSuperAdmin(currentUserId)
                    .toUiStateFlow("Failed to load platform students")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val platformTeachersState: StateFlow<UiState<List<Teacher>>> =
        isSuperAdminVerified.flatMapLatest { isSuper ->
            if (isSuper) {
                repository.observeAllTeachersForSuperAdmin(currentUserId)
                    .toUiStateFlow("Failed to load platform teachers")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val platformFeesState: StateFlow<UiState<List<FeeRecord>>> =
        isSuperAdminVerified.flatMapLatest { isSuper ->
            if (isSuper) {
                repository.observeAllFeesForSuperAdmin(currentUserId)
                    .toUiStateFlow("Failed to load platform payments")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        combine(
            mySchoolsState.map { (it as? UiState.Success)?.data?.any { s -> s.ownerId == currentUserId } == true }.distinctUntilChanged(),
            isSuperAdminVerified
        ) { isOwner, isSuper -> isOwner to isSuper }
            .flatMapLatest { (isOwner, isSuper) ->
                repository.observeAuditLogs(currentUserId, isSuper, isOwner)
                    .toUiStateFlow("Failed to load audit logs")
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        isSuperAdminVerified.flatMapLatest { isSuper ->
            repository.observeSupportTickets(currentUserId, isSuper)
                .toUiStateFlow("Failed to load support tickets")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            _isSuperAdminVerified.value = repository.isVerifiedSuperAdminAsync()
            val currentSettings = appSettings.value
            repository.ensureUserProfile(
                languageCode = currentSettings.language.code,
                darkMode = currentSettings.darkMode
            ).onSuccess { profile ->
                profile.notificationPrefs?.let { prefs ->
                    preferences.setNotificationPrefs(
                        enabled = prefs.enabled,
                        attendanceAlerts = prefs.attendanceAlerts,
                        feeAlerts = prefs.feeAlerts,
                        announcements = prefs.announcements
                    )
                }
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Profile sync failed")
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedStudentIdForProfile.value = null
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
        _selectedStudentIdForProfile.value = null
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
        onOpenRegisterSchool: (schoolName: String, principalName: String, institutionType: InstitutionType) -> Unit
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
                onOpenRegisterSchool(action.schoolName, action.principalName, action.institutionType)
            }
            is PendingAuthAction.ClaimGeneratedAccount -> {
                claimAccountWithGeneratedId(action.generatedId, action.activationCode)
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

    fun markNotificationRead(schoolId: String, notification: SchoolNotification) {
        viewModelScope.launch {
            repository.markNotificationRead(schoolId, notification)
        }
    }

    fun markAllNotificationsRead(schoolId: String, notifications: List<SchoolNotification>) {
        viewModelScope.launch {
            repository.markAllNotificationsRead(schoolId, notifications)
                .onSuccess { count ->
                    if (count > 0) _snackbarEvents.tryEmit("Marked $count alert(s) as read")
                }
        }
    }

    fun updateNotificationPrefs(
        enabled: Boolean,
        attendanceAlerts: Boolean,
        feeAlerts: Boolean,
        announcements: Boolean
    ) {
        viewModelScope.launch {
            preferences.setNotificationPrefs(enabled, attendanceAlerts, feeAlerts, announcements)
            repository.updateNotificationPrefs(enabled, attendanceAlerts, feeAlerts, announcements)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to sync notification preferences") }
        }
    }

    fun syncOverdueFeeReminders(school: School, fees: List<FeeRecord>) {
        viewModelScope.launch {
            val count = phase4Repo.syncOverdueFeeReminders(school, fees, todayDateKey)
            if (count > 0) {
                _snackbarEvents.tryEmit("Sent $count overdue fee reminder(s)")
            }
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

    // ==================== PHASE 3 MUTATIONS ====================

    fun saveStudentFull(
        school: School,
        existingStudents: List<Student>,
        editingStudent: Student?,
        admissionNo: String,
        fullName: String,
        photoName: String?,
        photoUri: String?,
        dateOfBirth: String,
        gender: String,
        bloodGroup: String?,
        nationality: String,
        address: String,
        pinCode: String,
        admissionDate: String,
        academicYearId: String,
        academicYear: String,
        classId: String,
        className: String,
        sectionId: String,
        section: String,
        rollNumber: Long,
        previousSchool: String?,
        previousClass: String?,
        fatherName: String,
        motherName: String,
        guardianName: String?,
        parentPhone: String,
        secondaryPhone: String?,
        parentEmail: String?,
        relationship: String,
        guardianAddress: String,
        emergencyContact: String,
        medicalAllergies: String,
        medicalConditions: String,
        medicalInstructions: String,
        canWriteMedical: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.saveStudentFull(
                school, existingStudents, editingStudent, admissionNo, fullName, photoName, photoUri,
                dateOfBirth, gender, bloodGroup, nationality, address, pinCode, admissionDate,
                academicYearId, academicYear, classId, className, sectionId, section, rollNumber,
                previousSchool, previousClass, fatherName, motherName, guardianName, parentPhone,
                secondaryPhone, parentEmail, relationship, guardianAddress, emergencyContact,
                medicalAllergies, medicalConditions, medicalInstructions, canWriteMedical
            ).onSuccess { newId ->
                if (editingStudent == null) {
                    val cred = phase4bRepo.issueInviteForExistingMember(school, "STUDENT", newId, fullName).getOrNull()
                    if (cred != null) {
                        _snackbarEvents.tryEmit("Student $fullName admitted • ID: ${cred.generatedId} • Code: ${cred.activationCode}")
                    } else {
                        _snackbarEvents.tryEmit("Student $fullName admitted")
                    }
                } else {
                    _snackbarEvents.tryEmit("Updated $fullName")
                }
                onSuccess()
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save student")
            }
            _isBusy.value = false
        }
    }

    fun archiveOrRestoreStudent(school: School, student: Student, archive: Boolean, reason: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.archiveOrRestoreStudent(school, student, archive, reason)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (archive) "Archived ${student.fullName} (history preserved)" else "Restored ${student.fullName}"
                    )
                }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Action failed") }
            _isBusy.value = false
        }
    }

    fun saveMedicalNote(
        school: School,
        student: Student,
        allergies: String,
        conditions: String,
        emergencyInstructions: String,
        doctorContact: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.saveMedicalNote(school, student, allergies, conditions, emergencyInstructions, doctorContact)
                .onSuccess { _snackbarEvents.tryEmit("Saved restricted medical notes for ${student.fullName}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save medical notes") }
            _isBusy.value = false
        }
    }

    fun transferStudent(
        school: School,
        student: Student,
        newClassId: String,
        newClassName: String,
        newSectionId: String,
        newSectionName: String,
        newRollNumber: Long,
        transferType: String,
        reason: String,
        markAsTransferredOut: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.transferStudent(
                school, student, newClassId, newClassName, newSectionId, newSectionName,
                newRollNumber, transferType, reason, markAsTransferredOut
            ).onSuccess {
                _snackbarEvents.tryEmit("Transferred ${student.fullName} to $newClassName-$newSectionName")
            }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Transfer failed") }
            _isBusy.value = false
        }
    }

    fun promoteStudentsBatch(
        school: School,
        students: List<Student>,
        enrollments: List<StudentEnrollment>,
        targetYear: AcademicYear,
        targetClassId: String,
        targetClassName: String,
        targetSectionId: String,
        targetSectionName: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.promoteStudentsBatch(
                school, students, enrollments, targetYear, targetClassId, targetClassName, targetSectionId, targetSectionName
            ).onSuccess { count ->
                _snackbarEvents.tryEmit("Promoted $count student(s) to $targetClassName-$targetSectionName (${targetYear.name})")
                onComplete()
            }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Promotion failed") }
            _isBusy.value = false
        }
    }

    fun saveTeacherFull(
        school: School,
        existingTeachers: List<Teacher>,
        existingStaff: List<StaffMember>,
        editingTeacher: Teacher?,
        employeeCode: String,
        fullName: String,
        photoName: String?,
        photoUri: String?,
        dateOfBirth: String,
        gender: String,
        phone: String,
        email: String,
        address: String,
        qualification: String,
        specialization: String,
        experienceYears: Long,
        joiningDate: String,
        department: String,
        designation: String,
        assignedSubjects: String,
        assignedClasses: String,
        monthlySalaryInr: Long,
        status: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.saveTeacherFull(
                school, existingTeachers, existingStaff, editingTeacher, employeeCode, fullName,
                photoName, photoUri, dateOfBirth, gender, phone, email, address, qualification,
                specialization, experienceYears, joiningDate, department, designation, assignedSubjects,
                assignedClasses, monthlySalaryInr, status
            ).onSuccess { newId ->
                if (editingTeacher == null) {
                    val cred = phase4bRepo.issueInviteForExistingMember(school, "TEACHER", newId, fullName).getOrNull()
                    if (cred != null) {
                        _snackbarEvents.tryEmit("Teacher $fullName added • ID: ${cred.generatedId} • Code: ${cred.activationCode}")
                    } else {
                        _snackbarEvents.tryEmit("Teacher $fullName added")
                    }
                } else {
                    _snackbarEvents.tryEmit("Updated $fullName")
                }
                onSuccess()
            }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save teacher") }
            _isBusy.value = false
        }
    }

    fun archiveOrRestoreTeacher(school: School, teacher: Teacher, archive: Boolean) {
        viewModelScope.launch {
            phase3Repo.archiveOrRestoreTeacher(school, teacher, archive)
                .onSuccess { _snackbarEvents.tryEmit(if (archive) "Archived ${teacher.fullName}" else "Restored ${teacher.fullName}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun assignTeacherToClassAndSubjects(
        school: School,
        teacher: Teacher,
        schoolClass: SchoolClass,
        sectionName: String,
        subjects: List<SubjectItem>,
        isClassTeacher: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.assignTeacherToClassAndSubjects(school, teacher, schoolClass, sectionName, subjects, isClassTeacher)
                .onSuccess { _snackbarEvents.tryEmit("Assigned ${teacher.fullName} to ${schoolClass.name}-$sectionName") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Assignment failed") }
            _isBusy.value = false
        }
    }

    fun saveStaffMember(
        school: School,
        existingStaff: List<StaffMember>,
        existingTeachers: List<Teacher>,
        editingStaff: StaffMember?,
        employeeCode: String,
        fullName: String,
        category: StaffCategory,
        department: String,
        designation: String,
        phone: String,
        email: String,
        address: String,
        joiningDate: String,
        photoName: String?,
        photoUri: String?,
        monthlySalaryInr: Long,
        status: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.saveStaffMember(
                school, existingStaff, existingTeachers, editingStaff, employeeCode, fullName, category,
                department, designation, phone, email, address, joiningDate, photoName, photoUri, monthlySalaryInr, status
            ).onSuccess {
                _snackbarEvents.tryEmit(if (editingStaff == null) "Added ${fullName}" else "Updated $fullName")
                onSuccess()
            }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save staff") }
            _isBusy.value = false
        }
    }

    fun archiveOrRestoreStaff(school: School, staff: StaffMember, archive: Boolean) {
        viewModelScope.launch {
            phase3Repo.archiveOrRestoreStaff(school, staff, archive)
                .onSuccess { _snackbarEvents.tryEmit(if (archive) "Archived ${staff.fullName}" else "Restored ${staff.fullName}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun saveAcademicYear(
        school: School,
        existingYears: List<AcademicYear>,
        editingYear: AcademicYear?,
        name: String,
        startDate: String,
        endDate: String,
        markCurrent: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.saveAcademicYear(school, existingYears, editingYear, name, startDate, endDate, markCurrent)
                .onSuccess { _snackbarEvents.tryEmit("Academic year $name saved") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save academic year") }
            _isBusy.value = false
        }
    }

    fun archiveAcademicYear(school: School, year: AcademicYear) {
        viewModelScope.launch {
            phase3Repo.archiveAcademicYear(school, year)
                .onSuccess { _snackbarEvents.tryEmit("Archived ${year.name}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to archive academic year") }
        }
    }

    fun saveSubject(
        school: School,
        editingSubject: SubjectItem?,
        name: String,
        code: String,
        department: String,
        description: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.saveSubject(school, editingSubject, name, code, department, description)
                .onSuccess { _snackbarEvents.tryEmit("Subject $name saved") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save subject") }
            _isBusy.value = false
        }
    }

    fun saveSchoolClass(
        school: School,
        existingClasses: List<SchoolClass>,
        editingClass: SchoolClass?,
        academicYearId: String,
        academicYearName: String,
        name: String,
        code: String,
        classTeacher: Teacher?,
        capacity: Long,
        selectedSubjects: List<SubjectItem>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.saveSchoolClass(
                school, existingClasses, editingClass, academicYearId, academicYearName,
                name, code, classTeacher, capacity, selectedSubjects
            ).onSuccess { _snackbarEvents.tryEmit("Class $name saved") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save class") }
            _isBusy.value = false
        }
    }

    fun archiveSchoolClass(school: School, schoolClass: SchoolClass) {
        viewModelScope.launch {
            phase3Repo.archiveSchoolClass(school, schoolClass)
                .onSuccess { _snackbarEvents.tryEmit("Archived ${schoolClass.name}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Archive failed") }
        }
    }

    fun saveClassSection(
        school: School,
        existingSections: List<ClassSection>,
        editingSection: ClassSection?,
        schoolClass: SchoolClass,
        sectionName: String,
        classTeacher: Teacher?,
        capacity: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.saveClassSection(school, existingSections, editingSection, schoolClass, sectionName, classTeacher, capacity)
                .onSuccess { _snackbarEvents.tryEmit("Section ${schoolClass.name}-$sectionName saved") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save section") }
            _isBusy.value = false
        }
    }

    fun archiveClassSection(school: School, section: ClassSection) {
        viewModelScope.launch {
            phase3Repo.archiveClassSection(school, section)
                .onSuccess { _snackbarEvents.tryEmit("Archived ${section.className}-${section.name}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Archive failed") }
        }
    }

    fun linkParentToStudent(
        school: School,
        student: Student,
        existingLinks: List<ParentStudentLink>,
        parentFullName: String,
        parentPhone: String,
        parentEmail: String,
        secondaryGuardianName: String?,
        secondaryGuardianPhone: String?,
        parentUid: String?,
        relationship: String,
        isPrimaryGuardian: Boolean,
        verifiedImmediately: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.createOrLinkParentToStudent(
                school, student, existingLinks, parentFullName, parentPhone, parentEmail,
                secondaryGuardianName, secondaryGuardianPhone, parentUid, relationship,
                isPrimaryGuardian, verifiedImmediately
            ).onSuccess { _snackbarEvents.tryEmit("Linked $parentFullName to ${student.fullName}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Parent linking failed") }
            _isBusy.value = false
        }
    }

    fun updateParentLinkStatus(
        school: School,
        link: ParentStudentLink,
        student: Student?,
        newStatus: ParentLinkStatus
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.updateParentLinkStatus(school, link, student, newStatus)
                .onSuccess { _snackbarEvents.tryEmit("${link.parentName} -> ${link.studentName}: ${newStatus.name}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Status update failed") }
            _isBusy.value = false
        }
    }

    fun uploadPersonDocument(
        school: School,
        isStudentDocument: Boolean,
        ownerEntityId: String,
        ownerName: String,
        category: String,
        fileName: String,
        fileUri: String?,
        restrictedAccess: Boolean,
        extraAccessibleUids: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase3Repo.uploadPersonDocument(
                school, isStudentDocument, ownerEntityId, ownerName,
                category, fileName, fileUri, restrictedAccess, extraAccessibleUids
            ).onSuccess { _snackbarEvents.tryEmit("Uploaded document $fileName") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Document upload failed") }
            _isBusy.value = false
        }
    }

    fun recordIdCardIssuance(
        school: School,
        personType: String,
        personId: String,
        personName: String,
        identifierCode: String,
        subtitle: String,
        academicYear: String,
        contactPhone: String,
        parentUids: List<String> = emptyList(),
        studentUid: String? = null,
        onIssued: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            phase3Repo.recordIdCardIssuance(
                school, personType, personId, personName, identifierCode,
                subtitle, academicYear, contactPhone, parentUids, studentUid
            ).onSuccess { serial ->
                _snackbarEvents.tryEmit("ID Card issued: $serial")
                onIssued(serial)
            }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to record ID card") }
        }
    }

    // ==================== PHASE 4A ACTIONS ====================

    fun saveBatchStudentAttendance(
        school: School,
        entries: List<Triple<Student, AttendanceStatus, String?>>,
        dateKey: String,
        session: AttendanceSession,
        academicYearId: String,
        academicYearName: String,
        markedByName: String,
        markedByRole: UserRole,
        existingRecords: List<AttendanceRecord>
    ) {
        viewModelScope.launch {
            if (!Phase4Permissions.canMarkStudentAttendance(markedByRole)) {
                _snackbarEvents.tryEmit("Unauthorized to mark student attendance")
                return@launch
            }
            _isBusy.value = true
            phase4Repo.saveBatchStudentAttendance(
                school, entries, dateKey, session, academicYearId,
                academicYearName, markedByName, markedByRole, existingRecords
            ).onSuccess { count ->
                _snackbarEvents.tryEmit("Saved attendance for $count student(s) on $dateKey")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save attendance batch")
            }
            _isBusy.value = false
        }
    }

    fun markOrCorrectTeacherAttendance(
        school: School,
        teacher: Teacher,
        dateKey: String,
        status: AttendanceStatus,
        checkInTime: String?,
        remarks: String?,
        academicYearId: String,
        academicYearName: String,
        actorName: String,
        actorRole: UserRole,
        existingRecord: TeacherAttendanceRecord?
    ) {
        viewModelScope.launch {
            if (!Phase4Permissions.canManageTeacherAttendance(actorRole)) {
                _snackbarEvents.tryEmit("Only authorized school admins can mark or correct teacher attendance")
                return@launch
            }
            _isBusy.value = true
            phase4Repo.markOrCorrectTeacherAttendance(
                school, teacher, dateKey, status, checkInTime,
                remarks, academicYearId, academicYearName, actorName, existingRecord
            ).onSuccess {
                _snackbarEvents.tryEmit("${teacher.fullName}: ${status.name} ($dateKey)")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to mark teacher attendance")
            }
            _isBusy.value = false
        }
    }

    fun saveFeeStructure(
        school: School,
        actorRole: UserRole,
        editingStructure: FeeStructure?,
        name: String,
        category: FeeCategory,
        customCategoryName: String?,
        amountInr: Long,
        frequency: FeeFrequency,
        applicableClassId: String,
        applicableClassName: String,
        academicYearId: String,
        academicYearName: String,
        dueDate: String?,
        description: String?,
        active: Boolean,
        actorName: String
    ) {
        viewModelScope.launch {
            if (!Phase4Permissions.canManageFees(actorRole)) {
                _snackbarEvents.tryEmit("Unauthorized to manage fee structures")
                return@launch
            }
            _isBusy.value = true
            phase4Repo.saveFeeStructure(
                school, editingStructure, name, category, customCategoryName,
                amountInr, frequency, applicableClassId, applicableClassName,
                academicYearId, academicYearName, dueDate, description, active, actorName
            ).onSuccess {
                _snackbarEvents.tryEmit("Fee structure '$name' saved")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save fee structure")
            }
            _isBusy.value = false
        }
    }

    fun assignFeesToStudents(
        school: School,
        actorRole: UserRole,
        targetStudents: List<Student>,
        title: String,
        category: FeeCategory,
        customCategory: String?,
        amountInr: Long,
        discountInr: Long,
        lateFeeInr: Long,
        dueDate: String,
        academicYearId: String,
        academicYearName: String,
        feeStructureId: String?,
        existingFees: List<FeeRecord>
    ) {
        viewModelScope.launch {
            if (!Phase4Permissions.canManageFees(actorRole)) {
                _snackbarEvents.tryEmit("Unauthorized to assign fees")
                return@launch
            }
            _isBusy.value = true
            phase4Repo.assignFeesToStudents(
                school, targetStudents, title, category, customCategory,
                amountInr, discountInr, lateFeeInr, dueDate, academicYearId,
                academicYearName, feeStructureId, existingFees
            ).onSuccess { outcome ->
                val msg = if (outcome.skippedDuplicateCount > 0) {
                    "Assigned ${outcome.createdCount} invoice(s); skipped ${outcome.skippedDuplicateCount} duplicate(s)"
                } else {
                    "Assigned ${outcome.createdCount} fee invoice(s)"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Fee assignment failed")
            }
            _isBusy.value = false
        }
    }

    fun recordFeePaymentAndIssueReceipt(
        school: School,
        actorRole: UserRole,
        fee: FeeRecord,
        student: Student?,
        amountPaidInr: Long,
        paymentDate: String,
        paymentMethod: PaymentMethodType,
        customMethodName: String?,
        referenceNumber: String?,
        remarks: String?,
        recordedByName: String,
        clientRequestId: String? = null,
        onReceiptIssued: (FeePaymentRecord) -> Unit = {}
    ) {
        viewModelScope.launch {
            if (!Phase4Permissions.canManageFees(actorRole)) {
                _snackbarEvents.tryEmit("Unauthorized to record fee payments")
                return@launch
            }
            _isBusy.value = true
            phase4Repo.recordFeePaymentAndIssueReceipt(
                school, fee, student, amountPaidInr, paymentDate,
                paymentMethod, customMethodName, referenceNumber, remarks, recordedByName, clientRequestId
            ).onSuccess { payment ->
                _snackbarEvents.tryEmit("Receipt ${payment.receiptNumber} issued (₹${payment.amountPaidInr})")
                onReceiptIssued(payment)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to record payment")
            }
            _isBusy.value = false
        }
    }

    // ==================== PHASE 4B ACTIONS ====================

    fun registerInstitution(
        institutionType: InstitutionType,
        schoolName: String,
        schoolLogoName: String?,
        schoolType: String,
        registrationNumber: String,
        affiliationBoard: String,
        recognitionDetails: String,
        authorizedAdminName: String,
        website: String,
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
            phase4bRepo.registerInstitution(
                institutionType = institutionType,
                schoolName = schoolName,
                schoolLogoName = schoolLogoName,
                schoolType = schoolType,
                registrationNumber = registrationNumber,
                affiliationBoard = affiliationBoard,
                recognitionDetails = recognitionDetails,
                authorizedAdminName = authorizedAdminName,
                website = website,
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
            ).onSuccess { inst ->
                preferences.recordSavedTenant(
                    SavedSchoolTenant(
                        schoolId = inst.id,
                        schoolName = inst.schoolName,
                        joinCode = inst.joinCode,
                        roleName = if (institutionType == InstitutionType.COLLEGE) UserRole.COLLEGE_ADMIN.name else UserRole.SCHOOL_OWNER.name
                    )
                )
                _snackbarEvents.tryEmit("Submitted ${inst.schoolName} (${inst.institutionCode}) — Pending Super Admin verification")
                _selectedTab.value = MainTab.DASHBOARD
                onComplete()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Institution registration failed")
            }
            _isBusy.value = false
        }
    }

    fun resubmitInstitutionApplication(
        school: School,
        schoolName: String,
        affiliationBoard: String,
        recognitionDetails: String,
        authorizedAdminName: String,
        website: String,
        address: String,
        district: String,
        state: String,
        pinCode: String,
        principalName: String,
        contactPhone: String,
        contactEmail: String,
        verificationDocName: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.resubmitInstitutionApplication(
                school, schoolName, affiliationBoard, recognitionDetails, authorizedAdminName,
                website, address, district, state, pinCode, principalName, contactPhone, contactEmail, verificationDocName
            ).onSuccess {
                _snackbarEvents.tryEmit("Application updated and resubmitted for verification")
                onComplete()
            }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Resubmission failed") }
            _isBusy.value = false
        }
    }

    fun issueInviteForMember(
        school: School,
        role: String,
        entityId: String,
        fullName: String,
        existingGeneratedId: String? = null,
        onIssued: (GeneratedAccountResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.issueInviteForExistingMember(school, role, entityId, fullName, existingGeneratedId)
                .onSuccess { res ->
                    _snackbarEvents.tryEmit("ID: ${res.generatedId} • Invite Code: ${res.activationCode}")
                    onIssued(res)
                }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to generate credential") }
            _isBusy.value = false
        }
    }

    fun toggleMemberActivation(
        school: School,
        role: String,
        entityId: String,
        generatedId: String,
        activate: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.toggleMemberActivation(school, role, entityId, generatedId, activate)
                .onSuccess { _snackbarEvents.tryEmit(if (activate) "Activated $generatedId" else "Deactivated $generatedId") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Status update failed") }
            _isBusy.value = false
        }
    }

    fun claimAccountWithGeneratedId(generatedId: String, activationCode: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.claimAccountWithGeneratedId(generatedId, activationCode)
                .onSuccess { res ->
                    preferences.recordSavedTenant(
                        SavedSchoolTenant(
                            schoolId = res.schoolId,
                            schoolName = res.schoolName,
                            joinCode = res.generatedId,
                            roleName = res.role.name,
                            credentialId = res.generatedId
                        )
                    )
                    _selectedTab.value = MainTab.DASHBOARD
                    _schoolSection.value = SchoolNavSection.DASHBOARD
                    _snackbarEvents.tryEmit("Activated ${res.generatedId} at ${res.schoolName}")
                    onSuccess()
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not activate EduNex ID")
                }
            _isBusy.value = false
        }
    }

    fun saveDepartment(school: School, name: String, code: String, hodName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.saveDepartment(school, name, code, hodName)
                .onSuccess { _snackbarEvents.tryEmit("Saved department $name") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save department") }
            _isBusy.value = false
        }
    }

    fun saveCourse(school: School, department: DepartmentItem, name: String, code: String, durationSemesters: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.saveCourse(school, department, name, code, durationSemesters)
                .onSuccess { _snackbarEvents.tryEmit("Saved course $name") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save course") }
            _isBusy.value = false
        }
    }

    fun saveSemester(school: School, course: CourseProgram, name: String, semesterNumber: Long, academicYear: String) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.saveSemester(school, course, name, semesterNumber, academicYear)
                .onSuccess { _snackbarEvents.tryEmit("Saved semester $name") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save semester") }
            _isBusy.value = false
        }
    }

    fun saveHomework(
        school: School,
        title: String,
        description: String,
        className: String,
        section: String,
        subject: String,
        dueDate: String,
        maxMarks: Long,
        targetStudents: List<Student>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.saveHomework(school, title, description, className, section, subject, dueDate, maxMarks, targetStudents)
                .onSuccess {
                    _snackbarEvents.tryEmit("Assigned homework: $title")
                    onSuccess()
                }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to post homework") }
            _isBusy.value = false
        }
    }

    fun submitHomework(
        school: School,
        assignment: HomeworkAssignment,
        student: Student,
        note: String,
        attachmentName: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.submitHomework(school, assignment, student, note, attachmentName)
                .onSuccess {
                    _snackbarEvents.tryEmit("Submitted work for ${assignment.title}")
                    onSuccess()
                }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Submission failed") }
            _isBusy.value = false
        }
    }

    fun gradeSubmission(school: School, submission: AssignmentSubmission, marks: Long, feedback: String) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.gradeSubmission(school, submission, marks, feedback)
                .onSuccess { _snackbarEvents.tryEmit("Graded ${submission.studentName}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Grading failed") }
            _isBusy.value = false
        }
    }

    fun saveExamSchedule(
        school: School,
        examName: String,
        className: String,
        section: String,
        subject: String,
        examDate: String,
        startTime: String,
        endTime: String,
        room: String,
        maxMarks: Long,
        passingMarks: Long,
        targetStudents: List<Student>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.saveExamSchedule(
                school, examName, className, section, subject, examDate, startTime, endTime, room, maxMarks, passingMarks, targetStudents
            ).onSuccess {
                _snackbarEvents.tryEmit("Scheduled exam: $examName ($subject)")
                onSuccess()
            }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to schedule exam") }
            _isBusy.value = false
        }
    }

    fun saveExamResult(
        school: School,
        exam: ExamSchedule,
        student: Student,
        marksObtained: Double,
        remarks: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.saveExamResult(school, exam, student, marksObtained, remarks)
                .onSuccess { _snackbarEvents.tryEmit("Saved marks for ${student.fullName}") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save result") }
            _isBusy.value = false
        }
    }

    fun saveTimetableEntry(
        school: School,
        dayOfWeek: String,
        periodLabel: String,
        startTime: String,
        endTime: String,
        className: String,
        section: String,
        subject: String,
        teacherName: String,
        room: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.saveTimetableEntry(school, dayOfWeek, periodLabel, startTime, endTime, className, section, subject, teacherName, room)
                .onSuccess {
                    _snackbarEvents.tryEmit("Added timetable slot ($dayOfWeek • $subject)")
                    onSuccess()
                }.onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to save timetable slot") }
            _isBusy.value = false
        }
    }

    fun saveCalendarEvent(school: School, title: String, eventDate: String, category: String, description: String) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.saveCalendarEvent(school, title, eventDate, category, description)
                .onSuccess { _snackbarEvents.tryEmit("Added calendar event: $title") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to add event") }
            _isBusy.value = false
        }
    }

    fun sendTeacherMessage(
        school: School,
        senderRole: UserRole,
        recipientUid: String,
        recipientName: String,
        student: Student?,
        body: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            phase4bRepo.sendTeacherMessage(school, senderRole, recipientUid, recipientName, student, body)
                .onSuccess { _snackbarEvents.tryEmit("Message sent to $recipientName") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Message failed") }
            _isBusy.value = false
        }
    }
}
