package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AcademicCalendarEvent
import com.example.data.model.AccountInviteRecord
import com.example.data.model.AssignmentSubmission
import com.example.data.model.BillingCycle
import com.example.data.model.CourseProgram
import com.example.data.model.DepartmentItem
import com.example.data.model.ExamResult
import com.example.data.model.ExamSchedule
import com.example.data.model.HomeworkAssignment
import com.example.data.model.InstitutionType
import com.example.data.model.MembershipStatus
import com.example.data.model.NotificationCategory
import com.example.data.model.Phase4bValidator
import com.example.data.model.School
import com.example.data.model.SemesterTerm
import com.example.data.model.Student
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.SubscriptionStatus
import com.example.data.model.Teacher
import com.example.data.model.TeacherMessage
import com.example.data.model.TimetableEntry
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class GeneratedAccountResult(
    val entityId: String,
    val generatedId: String,
    val activationCode: String
)

data class ClaimAccountResult(
    val schoolId: String,
    val schoolName: String,
    val schoolOwnerId: String,
    val role: UserRole,
    val generatedId: String
)

class Phase4bRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun schoolDoc(schoolId: String) = db.collection("schools").document(schoolId)

    private fun staffAccessibleUids(school: School, actorUid: String): List<String> =
        (listOf(school.ownerId, actorUid) + school.memberUids).distinct().take(50)

    private fun <T> Flow<T>.logErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    // ==================== OBSERVERS ====================

    fun observeAccountInvites(schoolId: String, uid: String, isAdmin: Boolean): Flow<List<AccountInviteRecord>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val path = "schools/$schoolId/account_invites"
        emitAll(
            schoolDoc(schoolId).collection("account_invites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AccountInviteRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.generatedId }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeDepartments(schoolId: String, uid: String): Flow<List<DepartmentItem>> = flow {
        val path = "schools/$schoolId/departments"
        emitAll(
            schoolDoc(schoolId).collection("departments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepartmentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCourses(schoolId: String, uid: String): Flow<List<CourseProgram>> = flow {
        val path = "schools/$schoolId/courses"
        emitAll(
            schoolDoc(schoolId).collection("courses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CourseProgram::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSemesters(schoolId: String, uid: String): Flow<List<SemesterTerm>> = flow {
        val path = "schools/$schoolId/semesters"
        emitAll(
            schoolDoc(schoolId).collection("semesters")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SemesterTerm::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.semesterNumber }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeHomework(schoolId: String, uid: String): Flow<List<HomeworkAssignment>> = flow {
        val path = "schools/$schoolId/homework_assignments"
        emitAll(
            schoolDoc(schoolId).collection("homework_assignments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HomeworkAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dueDate }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSubmissions(schoolId: String, uid: String, isStaff: Boolean): Flow<List<AssignmentSubmission>> = flow {
        val path = "schools/$schoolId/assignment_submissions"
        val col = schoolDoc(schoolId).collection("assignment_submissions")
        val query = if (isStaff) col else col.whereArrayContains("accessibleUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AssignmentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeExams(schoolId: String, uid: String): Flow<List<ExamSchedule>> = flow {
        val path = "schools/$schoolId/exams"
        emitAll(
            schoolDoc(schoolId).collection("exams")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.examDate }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeExamResults(schoolId: String, uid: String, role: UserRole): Flow<List<ExamResult>> = flow {
        val path = "schools/$schoolId/exam_results"
        val col = schoolDoc(schoolId).collection("exam_results")
        val query = when (role) {
            UserRole.STUDENT -> col.whereEqualTo("studentUid", uid)
            UserRole.PARENT -> col.whereArrayContains("parentUids", uid)
            else -> col
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTimetable(schoolId: String, uid: String): Flow<List<TimetableEntry>> = flow {
        val path = "schools/$schoolId/timetable_entries"
        emitAll(
            schoolDoc(schoolId).collection("timetable_entries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TimetableEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { "${it.dayOfWeek}_${it.startTime}" }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCalendar(schoolId: String, uid: String): Flow<List<AcademicCalendarEvent>> = flow {
        val path = "schools/$schoolId/academic_calendar"
        emitAll(
            schoolDoc(schoolId).collection("academic_calendar")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AcademicCalendarEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.eventDate }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMessages(schoolId: String, uid: String, isAdmin: Boolean): Flow<List<TeacherMessage>> = flow {
        val path = "schools/$schoolId/teacher_messages"
        val col = schoolDoc(schoolId).collection("teacher_messages")
        val query = if (isAdmin) col else col.whereArrayContains("participantUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(TeacherMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    // ==================== INSTITUTION REGISTRATION & APPROVAL ====================

    suspend fun registerInstitution(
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
        billingCycle: BillingCycle
    ): Result<School> {
        var path = "schools"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google before registering an institution.")
            val uid = user.uid
            val cleanName = schoolName.trim()
            val cleanReg = registrationNumber.trim()
            val cleanBoard = affiliationBoard.trim()
            val cleanAddr = address.trim()
            val cleanDist = district.trim()
            val cleanCity = city.trim().ifEmpty { cleanDist }
            val cleanState = state.trim()
            val cleanPin = pinCode.trim()
            val cleanPrincipal = principalName.trim()
            val cleanAdmin = authorizedAdminName.trim().ifEmpty { cleanPrincipal }
            val cleanPhone = contactPhone.trim()
            val cleanEmail = contactEmail.trim()
            val cleanDoc = verificationDocName.trim().ifEmpty { "institution_verification_doc.pdf" }

            require(dpdpConsentAccepted) { "DPDP Act 2023 consent is required." }
            require(cleanName.length in 2..120) { "Institution name must be 2 to 120 characters." }
            require(cleanReg.length in 2..60) { "Registration / affiliation number must be 2 to 60 characters." }
            require(cleanBoard.length in 2..80) { "Board / University affiliation is required." }
            require(studentStrength in 1L..200000L) { "Student capacity must be between 1 and 2,00,000." }
            require(cleanAddr.length in 3..200) { "Full address is required." }
            require(cleanDist.length in 2..80 && cleanState.length in 2..80) { "State and District are required." }
            require(cleanPin.length in 4..10) { "Valid PIN code is required." }
            require(cleanPrincipal.length in 2..80) { "Principal / Director name is required." }
            require(cleanPhone.length in 7..20) { "Valid contact mobile number is required." }
            require(cleanEmail.length in 3..120 && cleanEmail.contains("@")) { "Valid official email is required." }

            val schoolRef = db.collection("schools").document()
            path = schoolRef.path
            val prefix = cleanName.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }.take(3).padEnd(3, 'S')
            val joinCode = "${prefix}${(1000..9999).random()}"
            val institutionCode = Phase4bValidator.generateInstitutionCode(institutionType, cleanName)
            val regKey = Phase4bValidator.normalizeRegLockKey("reg", cleanReg)
            val emailKey = Phase4bValidator.normalizeRegLockKey("email", cleanEmail)
            val regLockRef = db.collection("institution_registrations").document(regKey)
            val emailLockRef = db.collection("institution_registrations").document(emailKey)

            val planId = selectedPlan?.id?.takeIf { it.isNotBlank() } ?: "TRIAL_REQUEST"
            val planCode = selectedPlan?.code?.takeIf { it.isNotBlank() } ?: "TRIAL_REQUEST"
            val monthlyPrice = selectedPlan?.monthlyPriceInr ?: 0L
            val ownerDisplayName = (user.displayName?.takeIf { it.isNotBlank() } ?: cleanAdmin).take(80)
            val ownerMail = (user.email?.takeIf { it.isNotBlank() } ?: cleanEmail).take(120)

            db.runTransaction { tx ->
                if (tx.get(regLockRef).exists()) {
                    throw IllegalStateException("An institution with registration number '$cleanReg' is already registered.")
                }
                if (tx.get(emailLockRef).exists()) {
                    throw IllegalStateException("An institution using official email '$cleanEmail' is already registered.")
                }

                val schoolPayload = mutableMapOf<String, Any>(
                    "ownerId" to uid,
                    "ownerName" to ownerDisplayName,
                    "ownerEmail" to ownerMail,
                    "schoolName" to cleanName,
                    "institutionType" to institutionType.name,
                    "institutionCode" to institutionCode,
                    "studentSeq" to 0L,
                    "teacherSeq" to 0L,
                    "schoolType" to schoolType.trim().ifEmpty { if (institutionType == InstitutionType.COLLEGE) "College" else "K-12" },
                    "registrationNumber" to cleanReg,
                    "affiliationBoard" to cleanBoard,
                    "recognitionDetails" to recognitionDetails.trim().take(160),
                    "authorizedAdminName" to cleanAdmin.take(80),
                    "website" to website.trim().take(160),
                    "studentStrength" to studentStrength,
                    "address" to cleanAddr,
                    "district" to cleanDist,
                    "city" to cleanCity.take(80),
                    "state" to cleanState,
                    "pinCode" to cleanPin,
                    "principalName" to cleanPrincipal,
                    "contactPhone" to cleanPhone,
                    "contactEmail" to cleanEmail,
                    "verificationDocName" to cleanDoc.take(120),
                    "dpdpConsentAccepted" to true,
                    "joinCode" to joinCode,
                    "subscriptionPlanId" to planId.take(64),
                    "subscriptionPlan" to planCode.take(40),
                    "billingCycle" to billingCycle.name,
                    "monthlyPriceInr" to monthlyPrice,
                    "subscriptionStatus" to SubscriptionStatus.TRIAL.name,
                    "verificationStatus" to VerificationStatus.PENDING.name,
                    "academicYear" to "2026-27",
                    "workingDays" to "Mon-Sat",
                    "timeZone" to "Asia/Kolkata",
                    "notificationsEnabled" to true,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                schoolLogoName?.trim()?.takeIf { it.isNotBlank() }?.let {
                    schoolPayload["schoolLogoName"] = it.take(120)
                }

                tx.set(schoolRef, schoolPayload)
                tx.set(
                    db.collection("school_codes").document(joinCode),
                    mapOf(
                        "schoolId" to schoolRef.id,
                        "schoolName" to cleanName,
                        "ownerId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    schoolRef.collection("members").document(uid),
                    mapOf(
                        "schoolId" to schoolRef.id,
                        "schoolOwnerId" to uid,
                        "memberUid" to uid,
                        "displayName" to ownerDisplayName,
                        "email" to ownerMail,
                        "role" to UserRole.SCHOOL_OWNER.name,
                        "status" to MembershipStatus.ACTIVE.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val lockPayload = mapOf(
                    "schoolId" to schoolRef.id,
                    "ownerId" to uid,
                    "institutionType" to institutionType.name,
                    "registrationNumber" to cleanReg,
                    "contactEmail" to cleanEmail,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                tx.set(regLockRef, lockPayload)
                tx.set(emailLockRef, lockPayload)
            }.await()

            val activeWorkspaceRole = if (institutionType == InstitutionType.COLLEGE) {
                UserRole.COLLEGE_ADMIN
            } else {
                UserRole.SCHOOL_OWNER
            }
            db.collection("users").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to ownerDisplayName,
                    "email" to ownerMail,
                    "activeSchoolId" to schoolRef.id,
                    "activeSchoolName" to cleanName,
                    "activeSchoolOwnerId" to uid,
                    "activeRole" to activeWorkspaceRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()

            val createdSnap = schoolRef.get().await()
            val schoolObj = createdSnap.toObject(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: School(
                    id = schoolRef.id,
                    ownerId = uid,
                    schoolName = cleanName,
                    institutionType = institutionType.name,
                    institutionCode = institutionCode,
                    joinCode = joinCode
                )
            Result.success(schoolObj)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resubmitInstitutionApplication(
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
        verificationDocName: String
    ): Result<Unit> {
        val ref = schoolDoc(school.id)
        return try {
            requireUserId()
            require(
                school.verificationStatus == VerificationStatus.REJECTED.name ||
                    school.verificationStatus == VerificationStatus.MORE_INFO_REQUIRED.name
            ) { "Only rejected or info-requested applications can be resubmitted." }
            ref.update(
                mapOf(
                    "schoolName" to schoolName.trim(),
                    "affiliationBoard" to affiliationBoard.trim(),
                    "recognitionDetails" to recognitionDetails.trim().take(160),
                    "authorizedAdminName" to authorizedAdminName.trim().take(80),
                    "website" to website.trim().take(160),
                    "address" to address.trim(),
                    "district" to district.trim(),
                    "state" to state.trim(),
                    "pinCode" to pinCode.trim(),
                    "principalName" to principalName.trim(),
                    "contactPhone" to contactPhone.trim(),
                    "contactEmail" to contactEmail.trim(),
                    "verificationDocName" to verificationDocName.trim().ifEmpty { school.verificationDocName },
                    "verificationStatus" to VerificationStatus.UNDER_REVIEW.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // ==================== GENERATED IDs & CLAIM WORKFLOW ====================

    suspend fun issueInviteForExistingMember(
        school: School,
        role: String, // "STUDENT" or "TEACHER"
        entityId: String,
        fullName: String,
        existingGeneratedId: String? = null
    ): Result<GeneratedAccountResult> {
        val sDocRef = schoolDoc(school.id)
        return try {
            requireUserId()
            require(school.verificationStatus == VerificationStatus.APPROVED.name) {
                "Institution must be APPROVED by Super Admin before generating active student/teacher credentials."
            }
            val cleanRole = if (role.uppercase(Locale.ROOT) == "TEACHER") "TEACHER" else "STUDENT"
            val activationCode = Phase4bValidator.generateOneTimeClaimCode(8)
            var resultObj: GeneratedAccountResult? = null

            db.runTransaction { tx ->
                val schoolSnap = tx.get(sDocRef)
                require(schoolSnap.getString("verificationStatus") == VerificationStatus.APPROVED.name) {
                    "Institution is awaiting Super Admin approval."
                }
                val instCode = schoolSnap.getString("institutionCode")?.takeIf { it.isNotBlank() }
                    ?: Phase4bValidator.generateInstitutionCode(
                        InstitutionType.fromRaw(schoolSnap.getString("institutionType")),
                        schoolSnap.getString("schoolName") ?: school.schoolName
                    )
                val genId = if (!existingGeneratedId.isNullOrBlank()) {
                    existingGeneratedId.trim().uppercase(Locale.ROOT)
                } else {
                    val seqField = if (cleanRole == "TEACHER") "teacherSeq" else "studentSeq"
                    val nextSeq = (schoolSnap.getLong(seqField) ?: 0L) + 1L
                    tx.update(
                        sDocRef,
                        mapOf(
                            "institutionCode" to instCode,
                            seqField to nextSeq,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    Phase4bValidator.formatMemberGeneratedId(instCode, if (cleanRole == "TEACHER") "TCH" else "STU", nextSeq)
                }

                val claimHash = Phase4bValidator.buildClaimHash(genId, activationCode)
                val claimRef = db.collection("id_claims").document(genId)
                val inviteRef = sDocRef.collection("account_invites").document(genId)
                val entityCol = if (cleanRole == "TEACHER") "teachers" else "students"
                val entityRef = sDocRef.collection(entityCol).document(entityId)
                val existingClaimSnap = tx.get(claimRef)
                val existingInviteSnap = tx.get(inviteRef)

                if (existingClaimSnap.exists()) {
                    tx.update(
                        claimRef,
                        mapOf(
                            "activationCodeHash" to claimHash,
                            "activationStatus" to "INVITED",
                            "claimedUid" to null,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        claimRef,
                        mapOf(
                            "generatedId" to genId,
                            "schoolId" to school.id,
                            "schoolOwnerId" to school.ownerId,
                            "role" to cleanRole,
                            "entityId" to entityId,
                            "activationCodeHash" to claimHash,
                            "activationStatus" to "INVITED",
                            "claimedUid" to null,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (existingInviteSnap.exists()) {
                    tx.update(
                        inviteRef,
                        mapOf(
                            "fullName" to fullName.trim().take(80),
                            "activationCode" to activationCode,
                            "activationStatus" to "INVITED",
                            "claimedUid" to null,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        inviteRef,
                        mapOf(
                            "generatedId" to genId,
                            "schoolId" to school.id,
                            "schoolOwnerId" to school.ownerId,
                            "role" to cleanRole,
                            "entityId" to entityId,
                            "fullName" to fullName.trim().take(80),
                            "activationCode" to activationCode,
                            "activationStatus" to "INVITED",
                            "claimedUid" to null,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    entityRef,
                    mapOf(
                        "generatedId" to genId,
                        "activationStatus" to "INVITED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                resultObj = GeneratedAccountResult(entityId, genId, activationCode)
            }.await()

            Result.success(resultObj ?: throw IllegalStateException("Failed to generate member ID"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, sDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemberActivation(
        school: School,
        role: String,
        entityId: String,
        generatedId: String,
        activate: Boolean
    ): Result<Unit> {
        val ref = db.collection("id_claims").document(generatedId)
        return try {
            requireUserId()
            val targetStatus = if (activate) "ACTIVE" else "DEACTIVATED"
            val batch = db.batch()
            if (ref.get().await().exists()) {
                batch.update(
                    ref,
                    mapOf("activationStatus" to targetStatus, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            val invRef = schoolDoc(school.id).collection("account_invites").document(generatedId)
            if (invRef.get().await().exists()) {
                batch.update(
                    invRef,
                    mapOf("activationStatus" to targetStatus, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            val entityCol = if (role.uppercase(Locale.ROOT) == "TEACHER") "teachers" else "students"
            batch.update(
                schoolDoc(school.id).collection(entityCol).document(entityId),
                mapOf("activationStatus" to targetStatus, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun claimAccountWithGeneratedId(
        rawGeneratedId: String,
        rawActivationCode: String
    ): Result<ClaimAccountResult> {
        val genId = Phase4bValidator.normalizeGeneratedId(rawGeneratedId)
        val cleanCode = Phase4bValidator.normalizeActivationCode(rawActivationCode)
        val claimRef = db.collection("id_claims").document(genId)
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Please sign in with Google first to activate your EduNex ID.")
            val uid = user.uid
            require(genId.length >= 8) { "Please enter your valid EduNex Generated ID (e.g. EDU-SCH001-STU-0001)." }
            require(cleanCode.length in 6..16) { "Please enter the one-time Activation Code provided by your institution." }

            val submittedHash = Phase4bValidator.buildClaimHash(genId, cleanCode)
            var claimed: ClaimAccountResult? = null

            db.runTransaction { tx ->
                val claimSnap = tx.get(claimRef)
                if (!claimSnap.exists()) {
                    throw IllegalArgumentException("No EduNex account credential found for ID '$genId'.")
                }
                val status = claimSnap.getString("activationStatus") ?: "INVITED"
                val storedHash = claimSnap.getString("activationCodeHash") ?: ""
                val existingClaimedUid = claimSnap.getString("claimedUid")
                if (status == "DEACTIVATED") {
                    throw IllegalStateException("This EduNex ID has been deactivated by your campus admin.")
                }
                if (!existingClaimedUid.isNullOrBlank() && existingClaimedUid != uid) {
                    throw IllegalStateException("This EduNex ID has already been claimed by another Google account.")
                }
                if (storedHash != submittedHash) {
                    throw IllegalArgumentException("Invalid Activation Code for ID '$genId'.")
                }

                val schoolId = claimSnap.getString("schoolId") ?: throw IllegalStateException("Missing school reference.")
                val ownerId = claimSnap.getString("schoolOwnerId") ?: ""
                val roleStr = claimSnap.getString("role") ?: "STUDENT"
                val role = if (roleStr == "TEACHER") UserRole.TEACHER else UserRole.STUDENT
                val entityId = claimSnap.getString("entityId") ?: throw IllegalStateException("Missing member record.")

                val sRef = db.collection("schools").document(schoolId)
                val sSnap = tx.get(sRef)
                val schoolName = sSnap.getString("schoolName") ?: "EduNex Campus"
                val currentMembers = (sSnap.get("memberUids") as? List<*>) ?: emptyList<Any>()
                val memberRef = sRef.collection("members").document(uid)
                val memberSnap = tx.get(memberRef)
                val entityRef = sRef.collection(if (role == UserRole.TEACHER) "teachers" else "students").document(entityId)

                tx.update(
                    claimRef,
                    mapOf(
                        "activationStatus" to "ACTIVE",
                        "claimedUid" to uid,
                        "submittedClaimHash" to submittedHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: genId).take(80)
                val email = (user.email?.takeIf { it.isNotBlank() } ?: "member@edunexone.in").take(120)
                if (!memberSnap.exists()) {
                    tx.set(
                        memberRef,
                        mapOf(
                            "schoolId" to schoolId,
                            "schoolOwnerId" to ownerId,
                            "memberUid" to uid,
                            "displayName" to displayName,
                            "email" to email,
                            "role" to role.name,
                            "status" to MembershipStatus.ACTIVE.name,
                            "credentialId" to genId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        memberRef,
                        mapOf(
                            "role" to role.name,
                            "status" to MembershipStatus.ACTIVE.name,
                            "credentialId" to genId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (!currentMembers.contains(uid)) {
                    tx.update(
                        sRef,
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val entityUpdates = mutableMapOf<String, Any>(
                    "activationStatus" to "ACTIVE",
                    "accessibleUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                entityUpdates[if (role == UserRole.TEACHER) "teacherUid" else "studentUid"] = uid
                tx.update(entityRef, entityUpdates)

                claimed = ClaimAccountResult(
                    schoolId = schoolId,
                    schoolName = schoolName,
                    schoolOwnerId = ownerId,
                    role = role,
                    generatedId = genId
                )
            }.await()

            val res = claimed ?: throw IllegalStateException("Activation did not complete.")
            db.collection("users").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "activeSchoolId" to res.schoolId,
                    "activeSchoolName" to res.schoolName,
                    "activeSchoolOwnerId" to res.schoolOwnerId,
                    "activeRole" to res.role.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()

            Result.success(res)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, claimRef.path)
            Result.failure(e)
        }
    }

    // ==================== COLLEGE ACADEMICS ====================

    suspend fun saveDepartment(school: School, name: String, code: String, hodName: String, editingId: String? = null): Result<String> {
        val col = schoolDoc(school.id).collection("departments")
        val docRef = if (editingId != null) col.document(editingId) else col.document()
        return try {
            requireUserId()
            require(name.trim().isNotEmpty() && code.trim().isNotEmpty()) { "Department name and code are required." }
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "name" to name.trim(),
                "code" to code.trim().uppercase(Locale.ROOT),
                "hodName" to hodName.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (editingId == null) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCourse(
        school: School,
        department: DepartmentItem,
        name: String,
        code: String,
        durationSemesters: Long,
        editingId: String? = null
    ): Result<String> {
        val col = schoolDoc(school.id).collection("courses")
        val docRef = if (editingId != null) col.document(editingId) else col.document()
        return try {
            requireUserId()
            require(name.trim().isNotEmpty() && code.trim().isNotEmpty()) { "Course name and code required." }
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "departmentId" to department.id,
                "departmentName" to department.name,
                "name" to name.trim(),
                "code" to code.trim().uppercase(Locale.ROOT),
                "durationSemesters" to durationSemesters.coerceIn(1L, 12L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (editingId == null) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSemester(
        school: School,
        course: CourseProgram,
        name: String,
        semesterNumber: Long,
        academicYear: String,
        editingId: String? = null
    ): Result<String> {
        val col = schoolDoc(school.id).collection("semesters")
        val docRef = if (editingId != null) col.document(editingId) else col.document()
        return try {
            requireUserId()
            require(name.trim().isNotEmpty()) { "Semester title required." }
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "courseId" to course.id,
                "courseName" to course.name,
                "name" to name.trim(),
                "semesterNumber" to semesterNumber.coerceIn(1L, 12L),
                "academicYear" to academicYear.trim().ifEmpty { school.academicYear },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (editingId == null) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // ==================== PORTALS: HOMEWORK, EXAMS, TIMETABLE, CALENDAR, MESSAGES ====================

    suspend fun saveHomework(
        school: School,
        title: String,
        description: String,
        className: String,
        section: String,
        subject: String,
        dueDate: String,
        maxMarks: Long,
        targetStudents: List<Student>
    ): Result<String> {
        val docRef = schoolDoc(school.id).collection("homework_assignments").document()
        return try {
            val uid = requireUserId()
            require(title.trim().isNotEmpty() && subject.trim().isNotEmpty() && dueDate.trim().isNotEmpty()) {
                "Title, subject, and due date are required."
            }
            val targetUids = targetStudents.flatMap {
                listOfNotNull(it.studentUid) + it.parentUids
            }.distinct()
            val accessible = (staffAccessibleUids(school, uid) + targetUids).distinct().take(50)
            val teacherName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Faculty"
            docRef.set(
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "className" to className.trim(),
                    "section" to section.trim().uppercase(Locale.ROOT).ifEmpty { "A" },
                    "subject" to subject.trim(),
                    "dueDate" to dueDate.trim(),
                    "teacherUid" to uid,
                    "teacherName" to teacherName,
                    "maxMarks" to maxMarks.coerceIn(1L, 500L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            emitPortalNotification(
                school = school,
                dedupId = "hw_${docRef.id}",
                title = "New Assignment: ${title.trim()}",
                message = "${subject.trim()} (${className.trim()}-${section.trim()}) due ${dueDate.trim()}",
                category = NotificationCategory.HOMEWORK,
                targetRole = "STUDENT",
                targetUids = targetUids,
                deepLinkSection = "HOMEWORK"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitHomework(
        school: School,
        assignment: HomeworkAssignment,
        student: Student,
        submissionNote: String,
        attachmentName: String?
    ): Result<String> {
        val docId = "${assignment.id}_${student.id}"
        val docRef = schoolDoc(school.id).collection("assignment_submissions").document(docId)
        return try {
            val uid = requireUserId()
            require(submissionNote.trim().isNotEmpty()) { "Please enter your assignment response or notes." }
            val accessible = (listOf(school.ownerId, uid, assignment.teacherUid) + student.parentUids).distinct().take(50)
            val existingSub = docRef.get().await()
            if (existingSub.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "submissionNote" to submissionNote.trim(),
                    "status" to "RESUBMITTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                attachmentName?.trim()?.takeIf { it.isNotBlank() }?.let { updates["attachmentName"] = it }
                docRef.update(updates).await()
            } else {
                docRef.set(
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "assignmentId" to assignment.id,
                        "studentId" to student.id,
                        "studentUid" to uid,
                        "studentName" to student.fullName,
                        "submissionNote" to submissionNote.trim(),
                        "attachmentName" to attachmentName?.trim()?.takeIf { it.isNotBlank() },
                        "status" to "SUBMITTED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun gradeSubmission(
        school: School,
        submission: AssignmentSubmission,
        marksObtained: Long,
        feedback: String
    ): Result<Unit> {
        val docRef = schoolDoc(school.id).collection("assignment_submissions").document(submission.id)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "status" to "GRADED",
                    "marksObtained" to marksObtained.coerceAtLeast(0L),
                    "teacherFeedback" to feedback.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveExamSchedule(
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
        targetStudents: List<Student>
    ): Result<String> {
        val docRef = schoolDoc(school.id).collection("exams").document()
        return try {
            val uid = requireUserId()
            require(examName.trim().isNotEmpty() && subject.trim().isNotEmpty() && examDate.trim().isNotEmpty()) {
                "Exam title, subject, and date are required."
            }
            val targetUids = targetStudents.flatMap { listOfNotNull(it.studentUid) + it.parentUids }.distinct()
            val accessible = (staffAccessibleUids(school, uid) + targetUids).distinct().take(50)
            docRef.set(
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "examName" to examName.trim(),
                    "className" to className.trim(),
                    "section" to section.trim().uppercase(Locale.ROOT).ifEmpty { "A" },
                    "subject" to subject.trim(),
                    "examDate" to examDate.trim(),
                    "startTime" to startTime.trim().ifEmpty { "09:00" },
                    "endTime" to endTime.trim().ifEmpty { "12:00" },
                    "room" to room.trim(),
                    "maxMarks" to maxMarks.coerceIn(1L, 500L),
                    "passingMarks" to passingMarks.coerceIn(0L, maxMarks.coerceAtLeast(1L)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            emitPortalNotification(
                school = school,
                dedupId = "exam_${docRef.id}",
                title = "Exam Scheduled: ${examName.trim()}",
                message = "${subject.trim()} (${className.trim()}) on ${examDate.trim()} (${startTime.trim()})",
                category = NotificationCategory.EXAM,
                targetRole = "ALL",
                targetUids = targetUids,
                deepLinkSection = "EXAMINATIONS"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveExamResult(
        school: School,
        exam: ExamSchedule,
        student: Student,
        marksObtained: Double,
        remarks: String
    ): Result<String> {
        val docId = "${exam.id}_${student.id}"
        val docRef = schoolDoc(school.id).collection("exam_results").document(docId)
        return try {
            val uid = requireUserId()
            val maxMarks = exam.maxMarks.toDouble().coerceAtLeast(1.0)
            require(marksObtained in 0.0..maxMarks) { "Marks must be between 0 and $maxMarks." }
            val (pct, grade) = Phase4bValidator.computeResultGrade(marksObtained, maxMarks)
            val targetUids = (listOfNotNull(student.studentUid) + student.parentUids).distinct()
            val accessible = (staffAccessibleUids(school, uid) + targetUids).distinct().take(50)

            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "accessibleUids" to accessible,
                "examId" to exam.id,
                "examName" to exam.examName,
                "studentId" to student.id,
                "studentName" to student.fullName,
                "parentUids" to student.parentUids,
                "className" to student.className,
                "subject" to exam.subject,
                "marksObtained" to marksObtained,
                "maxMarks" to maxMarks,
                "percentage" to pct,
                "grade" to grade,
                "remarks" to remarks.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            student.studentUid?.takeIf { it.isNotBlank() }?.let { payload["studentUid"] = it }
            docRef.set(payload).await()

            emitPortalNotification(
                school = school,
                dedupId = "res_${docRef.id}",
                title = "Exam Result Published: ${exam.examName}",
                message = "${student.fullName} scored $marksObtained/$maxMarks ($grade) in ${exam.subject}.",
                category = NotificationCategory.RESULT,
                targetRole = "PARENT",
                targetUids = targetUids,
                deepLinkSection = "EXAMINATIONS"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveTimetableEntry(
        school: School,
        dayOfWeek: String,
        periodLabel: String,
        startTime: String,
        endTime: String,
        className: String,
        section: String,
        subject: String,
        teacherName: String,
        room: String
    ): Result<String> {
        val docRef = schoolDoc(school.id).collection("timetable_entries").document()
        return try {
            val uid = requireUserId()
            require(subject.trim().isNotEmpty() && className.trim().isNotEmpty()) { "Class and subject are required." }
            docRef.set(
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to staffAccessibleUids(school, uid),
                    "dayOfWeek" to dayOfWeek.trim().uppercase(Locale.ROOT),
                    "periodLabel" to periodLabel.trim().ifEmpty { "Period 1" },
                    "startTime" to startTime.trim().ifEmpty { "09:00" },
                    "endTime" to endTime.trim().ifEmpty { "09:45" },
                    "className" to className.trim(),
                    "section" to section.trim().uppercase(Locale.ROOT).ifEmpty { "A" },
                    "subject" to subject.trim(),
                    "teacherName" to teacherName.trim(),
                    "room" to room.trim(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCalendarEvent(
        school: School,
        title: String,
        eventDate: String,
        category: String,
        description: String
    ): Result<String> {
        val docRef = schoolDoc(school.id).collection("academic_calendar").document()
        return try {
            val uid = requireUserId()
            require(title.trim().isNotEmpty() && eventDate.trim().isNotEmpty()) { "Event title and date required." }
            docRef.set(
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to staffAccessibleUids(school, uid),
                    "title" to title.trim(),
                    "eventDate" to eventDate.trim(),
                    "category" to category.trim().uppercase(Locale.ROOT),
                    "description" to description.trim(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendTeacherMessage(
        school: School,
        senderRole: UserRole,
        recipientUid: String,
        recipientName: String,
        student: Student?,
        body: String
    ): Result<String> {
        val docRef = schoolDoc(school.id).collection("teacher_messages").document()
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim()
            require(cleanBody.isNotEmpty()) { "Message cannot be empty." }
            require(recipientUid.isNotBlank()) { "Please select a valid verified recipient." }
            val senderName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: senderRole.titleEn
            val participants = listOf(uid, recipientUid, school.ownerId).distinct()
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "participantUids" to participants,
                "senderUid" to uid,
                "senderName" to senderName,
                "senderRole" to senderRole.name,
                "recipientUid" to recipientUid,
                "recipientName" to recipientName.trim().ifEmpty { "Recipient" },
                "body" to cleanBody,
                "readByUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (student != null) {
                payload["studentId"] = student.id
                payload["studentName"] = student.fullName
            }
            docRef.set(payload).await()
            emitPortalNotification(
                school = school,
                dedupId = "msg_${docRef.id}",
                title = "Message from $senderName",
                message = cleanBody.take(160),
                category = NotificationCategory.MESSAGE,
                targetRole = if (senderRole == UserRole.PARENT) "TEACHER" else "PARENT",
                targetUids = listOf(recipientUid),
                deepLinkSection = "MESSAGES"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun emitPortalNotification(
        school: School,
        dedupId: String,
        title: String,
        message: String,
        category: NotificationCategory,
        targetRole: String,
        targetUids: List<String>,
        deepLinkSection: String
    ) {
        try {
            val uid = auth.currentUser?.uid ?: return
            val accessible = if (targetUids.isNotEmpty()) {
                (listOf(school.ownerId, uid) + targetUids).distinct().take(50)
            } else {
                staffAccessibleUids(school, uid)
            }
            val cleanId = dedupId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
            val safeSender = (auth.currentUser?.displayName?.trim()?.takeIf { it.length >= 2 } ?: "EduNex Campus").take(80)
            schoolDoc(school.id).collection("notifications").document(cleanId).set(
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "title" to title.take(100),
                    "message" to message.take(500),
                    "category" to category.name,
                    "targetRole" to targetRole,
                    "senderName" to safeSender,
                    "targetUids" to targetUids,
                    "dedupKey" to cleanId,
                    "readByUids" to emptyList<String>(),
                    "deepLinkSection" to deepLinkSection,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking notification fan-out
        }
    }
}
