package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AuditLog
import com.example.data.model.BillingCycle
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.MembershipStatus
import com.example.data.model.NotificationCategory
import com.example.data.model.School
import com.example.data.model.SchoolMembership
import com.example.data.model.SchoolNotification
import com.example.data.model.Student
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SupportTicket
import com.example.data.model.Teacher
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EduNexRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val SUPER_ADMIN_EMAIL = "shubhamjadhao433@gmail.com"
    }

    fun isVerifiedSuperAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun isVerifiedSuperAdminAsync(): Boolean {
        val user = auth.currentUser ?: return false
        if (isVerifiedSuperAdmin()) return true
        val hasClaim = runCatching {
            val token = user.getIdToken(false).await()
            token.claims["superAdmin"] == true
        }.getOrDefault(false)
        if (hasClaim) return true
        return runCatching {
            db.collection("admins").document(user.uid).get().await().exists()
        }.getOrDefault(false)
    }

    fun firestoreInstance(): FirebaseFirestore = db
    fun authInstance(): FirebaseAuth = auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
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

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeSubscriptionPlans(uid: String, isSuperAdmin: Boolean): Flow<List<SubscriptionPlanConfig>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "subscription_plans"
        val query = if (isSuperAdmin) {
            db.collection("subscription_plans")
        } else {
            db.collection("subscription_plans").whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SubscriptionPlanConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.monthlyPriceInr }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMySchools(uid: String): Flow<List<School>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "schools"
        emitAll(
            db.collection("schools")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllSchoolsForSuperAdmin(uid: String): Flow<List<School>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "schools"
        emitAll(
            db.collection("schools")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSchoolMembers(
        schoolId: String,
        schoolOwnerId: String,
        uid: String,
        isSuperAdmin: Boolean
    ): Flow<List<SchoolMembership>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val path = "schools/$schoolId/members"
        val collection = db.collection("schools").document(schoolId).collection("members")
        val query = when {
            isSuperAdmin -> collection
            schoolOwnerId == uid -> collection.whereEqualTo("schoolOwnerId", uid)
            else -> collection.whereEqualTo("memberUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SchoolMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStudents(schoolId: String, uid: String): Flow<List<Student>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val path = "schools/$schoolId/students"
        emitAll(
            db.collection("schools").document(schoolId).collection("students")
                .whereArrayContains("accessibleUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.rollNumber }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStudentsForStudent(schoolId: String, uid: String): Flow<List<Student>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val path = "schools/$schoolId/students"
        emitAll(
            db.collection("schools").document(schoolId).collection("students")
                .whereEqualTo("studentUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.rollNumber }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTeachers(schoolId: String, uid: String): Flow<List<Teacher>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val path = "schools/$schoolId/teachers"
        emitAll(
            db.collection("schools").document(schoolId).collection("teachers")
                .whereArrayContains("accessibleUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Teacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAttendance(schoolId: String, uid: String): Flow<List<AttendanceRecord>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val path = "schools/$schoolId/attendance"
        emitAll(
            db.collection("schools").document(schoolId).collection("attendance")
                .whereArrayContains("accessibleUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeFees(schoolId: String, uid: String): Flow<List<FeeRecord>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val path = "schools/$schoolId/fees"
        emitAll(
            db.collection("schools").document(schoolId).collection("fees")
                .whereArrayContains("accessibleUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeNotifications(
        schoolId: String,
        uid: String,
        isLeadership: Boolean = false
    ): Flow<List<SchoolNotification>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val path = "schools/$schoolId/notifications"
        val col = db.collection("schools").document(schoolId).collection("notifications")
        val query = if (isLeadership) col else col.whereArrayContains("accessibleUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SchoolNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllStudentsForSuperAdmin(uid: String): Flow<List<Student>> = flow {
        require(uid.isNotBlank())
        if (!isVerifiedSuperAdminAsync()) {
            emit(emptyList())
            return@flow
        }
        val path = "collectionGroup/students"
        emitAll(
            db.collectionGroup("students")
                .snapshots()
                .map { snap -> snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllTeachersForSuperAdmin(uid: String): Flow<List<Teacher>> = flow {
        require(uid.isNotBlank())
        if (!isVerifiedSuperAdminAsync()) {
            emit(emptyList())
            return@flow
        }
        val path = "collectionGroup/teachers"
        emitAll(
            db.collectionGroup("teachers")
                .snapshots()
                .map { snap -> snap.toObjects(Teacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllFeesForSuperAdmin(uid: String): Flow<List<FeeRecord>> = flow {
        require(uid.isNotBlank())
        if (!isVerifiedSuperAdminAsync()) {
            emit(emptyList())
            return@flow
        }
        val path = "collectionGroup/fees"
        emitAll(
            db.collectionGroup("fees")
                .snapshots()
                .map { snap -> snap.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAuditLogs(uid: String, isSuperAdmin: Boolean, isSchoolOwner: Boolean = false): Flow<List<AuditLog>> = flow {
        require(uid.isNotBlank())
        val path = "audit_logs"
        val query = when {
            isSuperAdmin -> db.collection("audit_logs")
            isSchoolOwner -> db.collection("audit_logs").whereEqualTo("schoolOwnerId", uid)
            else -> db.collection("audit_logs").whereEqualTo("actorUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSupportTickets(uid: String, isSuperAdmin: Boolean): Flow<List<SupportTicket>> = flow {
        require(uid.isNotBlank())
        val path = "support_tickets"
        val query = if (isSuperAdmin) {
            db.collection("support_tickets")
        } else {
            db.collection("support_tickets").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun ensureUserProfile(
        languageCode: String,
        darkMode: Boolean
    ): Result<UserProfile> {
        var path = "users"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in")
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val profile = existingSnap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(userId = uid)
                Result.success(profile)
            } else {
                val defaultRole = if (isVerifiedSuperAdminAsync()) UserRole.SUPER_ADMIN else UserRole.SCHOOL_OWNER
                val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "EduNex User").take(80)
                val email = (user.email?.takeIf { it.isNotBlank() } ?: "user@edunexone.in").take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "activeRole" to defaultRole.name,
                    "language" to if (languageCode == "hi") "hi" else "en",
                    "darkMode" to darkMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val createdSnap = docRef.get().await()
                val profile = createdSnap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = displayName,
                    email = email,
                    activeRole = defaultRole.name,
                    language = languageCode,
                    darkMode = darkMode
                )
                Result.success(profile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserWorkspace(
        displayName: String? = null,
        activeSchoolId: String? = null,
        activeSchoolName: String? = null,
        activeSchoolOwnerId: String? = null,
        activeRole: UserRole? = null,
        language: String? = null,
        darkMode: Boolean? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanDisplay = displayName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            if (cleanDisplay != null) updates["displayName"] = cleanDisplay
            if (activeSchoolId != null) updates["activeSchoolId"] = activeSchoolId.take(128)
            if (activeSchoolName != null) updates["activeSchoolName"] = activeSchoolName.take(120)
            if (activeSchoolOwnerId != null) updates["activeSchoolOwnerId"] = activeSchoolOwnerId.take(128)
            if (activeRole != null) {
                val safeRole = if (activeRole == UserRole.SUPER_ADMIN && !isVerifiedSuperAdminAsync()) {
                    UserRole.SCHOOL_OWNER
                } else {
                    activeRole
                }
                updates["activeRole"] = safeRole.name
            }
            if (language != null) updates["language"] = if (language == "hi") "hi" else "en"
            if (darkMode != null) updates["darkMode"] = darkMode
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSubscriptionPlan(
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
    ): Result<Unit> {
        var path = "subscription_plans"
        return try {
            requireUserId()
            require(isVerifiedSuperAdminAsync()) { "Only Super Admin can configure subscription plans" }
            val cleanCode = code.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9_\\-]"), "_")
            require(cleanCode.length in 2..32) { "Plan code must be 2 to 32 characters" }
            require(nameEn.trim().length in 2..60) { "Plan name (English) must be 2 to 60 characters" }
            require(nameHi.trim().length in 2..60) { "Plan name (Hindi) must be 2 to 60 characters" }
            require(monthlyPriceInr in 0L..1000000L) { "Monthly price out of range" }
            require(annualPriceInr in 0L..10000000L) { "Annual price out of range" }
            require(maxStudents in 0L..1000000L) { "Student cap out of range" }
            require(maxStaff in 0L..100000L) { "Staff cap out of range" }
            require(featuresSummaryEn.trim().length in 2..200) { "Features summary required" }
            require(featuresSummaryHi.trim().length in 2..200) { "Hindi features summary required" }

            val docId = planId?.takeIf { it.isNotBlank() } ?: "plan_${cleanCode.lowercase(Locale.ROOT)}"
            val docRef = db.collection("subscription_plans").document(docId)
            path = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "code" to cleanCode,
                        "nameEn" to nameEn.trim(),
                        "nameHi" to nameHi.trim(),
                        "monthlyPriceInr" to monthlyPriceInr,
                        "annualPriceInr" to annualPriceInr,
                        "maxStudents" to maxStudents,
                        "maxStaff" to maxStaff,
                        "featuresSummaryEn" to featuresSummaryEn.trim(),
                        "featuresSummaryHi" to featuresSummaryHi.trim(),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "code" to cleanCode,
                        "nameEn" to nameEn.trim(),
                        "nameHi" to nameHi.trim(),
                        "monthlyPriceInr" to monthlyPriceInr,
                        "annualPriceInr" to annualPriceInr,
                        "maxStudents" to maxStudents,
                        "maxStaff" to maxStaff,
                        "featuresSummaryEn" to featuresSummaryEn.trim(),
                        "featuresSummaryHi" to featuresSummaryHi.trim(),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit("platform", "EduNexOne", "PLAN_CONFIGURED", "Configured $cleanCode (₹$monthlyPriceInr/mo, active=$active)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterSubscriptionPlans(): Result<Unit> {
        val path = "subscription_plans"
        return try {
            requireUserId()
            require(isVerifiedSuperAdminAsync()) { "Only Super Admin can initialize platform subscription plans" }
            val batch = db.batch()
            val starterPlans = listOf(
                mapOf(
                    "id" to "plan_basic",
                    "code" to "BASIC",
                    "nameEn" to "Basic Campus",
                    "nameHi" to "बेसिक कैंपस",
                    "monthlyPriceInr" to 999L,
                    "annualPriceInr" to 9990L,
                    "maxStudents" to 300L,
                    "maxStaff" to 35L,
                    "featuresSummaryEn" to "Up to 300 students • Attendance & student records",
                    "featuresSummaryHi" to "300 छात्र तक • उपस्थिति और छात्र रिकॉर्ड"
                ),
                mapOf(
                    "id" to "plan_standard",
                    "code" to "STANDARD",
                    "nameEn" to "Standard Growth",
                    "nameHi" to "स्टैंडर्ड ग्रोथ",
                    "monthlyPriceInr" to 1999L,
                    "annualPriceInr" to 19990L,
                    "maxStudents" to 1200L,
                    "maxStaff" to 120L,
                    "featuresSummaryEn" to "Up to 1,200 students • Fees, receipts & parent portal",
                    "featuresSummaryHi" to "1,200 छात्र तक • फीस, रसीद और अभिभावक पोर्टल"
                ),
                mapOf(
                    "id" to "plan_premium",
                    "code" to "PREMIUM",
                    "nameEn" to "Premium Pro",
                    "nameHi" to "प्रीमियम प्रो",
                    "monthlyPriceInr" to 3999L,
                    "annualPriceInr" to 39990L,
                    "maxStudents" to 5000L,
                    "maxStaff" to 500L,
                    "featuresSummaryEn" to "Up to 5,000 students • Full analytics, payroll & alerts",
                    "featuresSummaryHi" to "5,000 छात्र तक • पूर्ण रिपोर्ट, वेतन और सूचनाएँ"
                )
            )
            starterPlans.forEach { entry ->
                val id = entry["id"] as String
                val docRef = db.collection("subscription_plans").document(id)
                if (!docRef.get().await().exists()) {
                    batch.set(
                        docRef,
                        mapOf(
                            "code" to entry["code"]!!,
                            "nameEn" to entry["nameEn"]!!,
                            "nameHi" to entry["nameHi"]!!,
                            "monthlyPriceInr" to entry["monthlyPriceInr"]!!,
                            "annualPriceInr" to entry["annualPriceInr"]!!,
                            "maxStudents" to entry["maxStudents"]!!,
                            "maxStaff" to entry["maxStaff"]!!,
                            "featuresSummaryEn" to entry["featuresSummaryEn"]!!,
                            "featuresSummaryHi" to entry["featuresSummaryHi"]!!,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            logAudit("platform", "EduNexOne", "PLANS_INITIALIZED", "Initialized configurable starter plans")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun registerSchool(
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
        billingCycle: BillingCycle
    ): Result<School> {
        var path = "schools"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
            val uid = user.uid
            val cleanName = schoolName.trim()
            val cleanLogo = schoolLogoName?.trim()?.takeIf { it.isNotBlank() }?.take(120)
            val cleanType = schoolType.trim()
            val cleanReg = registrationNumber.trim()
            val cleanBoard = affiliationBoard.trim()
            val cleanAddress = address.trim()
            val cleanDistrict = district.trim()
            val cleanCity = city.trim().ifEmpty { cleanDistrict }
            val cleanState = state.trim()
            val cleanPin = pinCode.trim()
            val cleanPrincipal = principalName.trim()
            val cleanPhone = contactPhone.trim()
            val cleanEmail = contactEmail.trim()
            val cleanDoc = verificationDocName.trim().ifEmpty { "school_registration_doc.jpg" }

            require(dpdpConsentAccepted) { "DPDP Act 2023 data processing consent is required" }
            require(cleanName.length in 2..120) { "School name must be 2 to 120 characters" }
            require(cleanType.length in 2..40) { "School type must be 2 to 40 characters" }
            require(cleanReg.length in 2..60) { "Registration number must be 2 to 60 characters" }
            require(cleanBoard.length in 2..80) { "Affiliation board must be 2 to 80 characters" }
            require(studentStrength in 1L..100000L) { "Student strength must be 1 to 100,000" }
            require(cleanAddress.length in 3..200) { "Address must be 3 to 200 characters" }
            require(cleanDistrict.length in 2..80) { "District must be 2 to 80 characters" }
            require(cleanState.length in 2..80) { "State must be 2 to 80 characters" }
            require(cleanPin.length in 4..10) { "PIN code must be 4 to 10 characters" }
            require(cleanPrincipal.length in 2..80) { "Principal name must be 2 to 80 characters" }
            require(cleanPhone.length in 7..20) { "Contact phone must be 7 to 20 characters" }
            require(cleanEmail.length in 3..120) { "Contact email must be 3 to 120 characters" }

            val planId = selectedPlan?.id?.takeIf { it.isNotBlank() } ?: "TRIAL_REQUEST"
            val planCode = selectedPlan?.code?.takeIf { it.isNotBlank() } ?: "TRIAL_REQUEST"
            val monthlyPrice = selectedPlan?.monthlyPriceInr ?: 0L

            val schoolRef = db.collection("schools").document()
            path = schoolRef.path
            val prefix = cleanName.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }.take(3).padEnd(3, 'S')
            val suffix = (1000..9999).random().toString()
            val joinCode = "${prefix}${suffix}"
            val codeRef = db.collection("school_codes").document(joinCode)
            val ownerMemberRef = schoolRef.collection("members").document(uid)

            val ownerDisplayName = (user.displayName?.takeIf { it.isNotBlank() } ?: cleanPrincipal).take(80)
            val ownerMail = (user.email?.takeIf { it.isNotBlank() } ?: cleanEmail).take(120)

            val schoolPayload = mapOf(
                "ownerId" to uid,
                "ownerName" to ownerDisplayName,
                "ownerEmail" to ownerMail,
                "schoolName" to cleanName,
                "schoolLogoName" to cleanLogo,
                "schoolType" to cleanType,
                "registrationNumber" to cleanReg,
                "affiliationBoard" to cleanBoard,
                "studentStrength" to studentStrength,
                "address" to cleanAddress,
                "district" to cleanDistrict,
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
            ).filterValues { it != null } as Map<String, Any>

            val codePayload = mapOf(
                "schoolId" to schoolRef.id,
                "schoolName" to cleanName,
                "ownerId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val memberPayload = mapOf(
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

            val batch = db.batch()
            batch.set(schoolRef, schoolPayload)
            batch.set(codeRef, codePayload)
            batch.set(ownerMemberRef, memberPayload)
            batch.commit().await()

            updateUserWorkspace(
                activeSchoolId = schoolRef.id,
                activeSchoolName = cleanName,
                activeSchoolOwnerId = uid,
                activeRole = UserRole.SCHOOL_OWNER
            )

            logAudit(
                schoolId = schoolRef.id,
                schoolName = cleanName,
                action = "SCHOOL_REGISTERED",
                details = "Registered $cleanName ($cleanBoard, $cleanDistrict, $cleanPin) on $planCode (${billingCycle.name})",
                schoolOwnerId = uid,
                previousStatus = "NEW",
                newStatus = VerificationStatus.PENDING.name
            )

            val createdSnap = schoolRef.get().await()
            val createdSchool = createdSnap.toObject(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: School(id = schoolRef.id, ownerId = uid, schoolName = cleanName, joinCode = joinCode)
            Result.success(createdSchool)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinSchoolByCode(
        rawCode: String,
        role: UserRole,
        fullNameOverride: String? = null,
        credentialId: String? = null,
        contactPhone: String? = null
    ): Result<String> {
        var path = "school_codes"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
            val uid = user.uid
            val code = rawCode.trim().uppercase(Locale.ROOT).replace(" ", "")
            require(code.matches(Regex("^[A-Z0-9_\\-]{4,24}$"))) { "Invalid school join code format" }
            val codeRef = db.collection("school_codes").document(code)
            path = codeRef.path
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                throw IllegalArgumentException("No school found with join code $code")
            }
            val schoolId = codeSnap.getString("schoolId")
                ?: throw IllegalStateException("Malformed school code record")
            val schoolName = codeSnap.getString("schoolName") ?: "School"
            val ownerId = codeSnap.getString("ownerId") ?: ""

            val schoolRef = db.collection("schools").document(schoolId)
            path = schoolRef.path
            try {
                schoolRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    val existing = schoolRef.get().await()
                    val members = (existing.get("memberUids") as? List<*>) ?: emptyList<Any>()
                    if (!members.contains(uid)) throw e
                } else {
                    throw e
                }
            }

            val safeRole = when (role) {
                UserRole.SUPER_ADMIN, UserRole.SCHOOL_OWNER -> UserRole.TEACHER
                else -> role
            }
            val resolvedName = (
                fullNameOverride?.trim()?.takeIf { it.length >= 2 }
                    ?: user.displayName?.takeIf { it.isNotBlank() }
                    ?: "Campus Member"
                ).take(80)
            val cleanCredential = credentialId?.trim()?.takeIf { it.isNotBlank() }?.take(60)
            val cleanPhone = contactPhone?.trim()?.takeIf { it.isNotBlank() }?.take(20)

            val memberRef = schoolRef.collection("members").document(uid)
            path = memberRef.path
            val existingMember = memberRef.get().await()
            if (!existingMember.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "schoolId" to schoolId,
                    "schoolOwnerId" to ownerId,
                    "memberUid" to uid,
                    "displayName" to resolvedName,
                    "email" to (user.email?.takeIf { it.isNotBlank() } ?: "member@edunexone.in").take(120),
                    "role" to safeRole.name,
                    "status" to MembershipStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCredential != null) payload["credentialId"] = cleanCredential
                if (cleanPhone != null) payload["contactPhone"] = cleanPhone
                memberRef.set(payload).await()
            } else {
                val memberUpdates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (fullNameOverride?.trim()?.length ?: 0 >= 2) memberUpdates["displayName"] = resolvedName
                if (cleanCredential != null) memberUpdates["credentialId"] = cleanCredential
                if (cleanPhone != null) memberUpdates["contactPhone"] = cleanPhone
                if (memberUpdates.size > 1) {
                    memberRef.update(memberUpdates).await()
                }
            }

            updateUserWorkspace(
                displayName = if (!fullNameOverride.isNullOrBlank()) resolvedName else null,
                activeSchoolId = schoolId,
                activeSchoolName = schoolName,
                activeSchoolOwnerId = ownerId,
                activeRole = safeRole
            )

            val credSummary = cleanCredential?.let { " (ID: $it)" } ?: ""
            logAudit(
                schoolId = schoolId,
                schoolName = schoolName,
                action = "MEMBER_JOINED",
                details = "Access via code $code as ${safeRole.titleEn}$credSummary",
                schoolOwnerId = ownerId
            )

            Result.success(schoolId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSchoolMemberStatusAndRole(
        school: School,
        memberUid: String,
        role: UserRole,
        status: MembershipStatus
    ): Result<Unit> {
        val path = "schools/${school.id}/members/$memberUid"
        return try {
            requireUserId()
            val safeRole = if (role == UserRole.SUPER_ADMIN) UserRole.TEACHER else role
            val schoolDoc = db.collection("schools").document(school.id)
            val memberRef = schoolDoc.collection("members").document(memberUid)
            val memberSnap = memberRef.get().await()
            val credentialId = memberSnap.getString("credentialId")?.trim().orEmpty()

            memberRef.update(
                mapOf(
                    "role" to safeRole.name,
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            var linkedStudentName: String? = null
            if (safeRole == UserRole.STUDENT && status == MembershipStatus.ACTIVE && credentialId.isNotBlank()) {
                val studentSnap = schoolDoc.collection("students").get().await()
                val matched = studentSnap.documents.firstOrNull { doc ->
                    doc.getString("admissionNo")?.trim().equals(credentialId, ignoreCase = true)
                }
                if (matched != null) {
                    linkedStudentName = matched.getString("fullName")
                    val batch = db.batch()
                    batch.update(
                        matched.reference,
                        mapOf(
                            "studentUid" to memberUid,
                            "accessibleUids" to FieldValue.arrayUnion(memberUid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    // Propagate studentUid across attendance, fees, fee_payments, enrollments, and ID card
                    listOf("attendance", "fees", "fee_payments").forEach { subCol ->
                        val records = schoolDoc.collection(subCol)
                            .whereEqualTo("studentId", matched.id)
                            .get()
                            .await()
                        records.documents.forEach { rec ->
                            batch.update(
                                rec.reference,
                                mapOf(
                                    "studentUid" to memberUid,
                                    "accessibleUids" to FieldValue.arrayUnion(memberUid)
                                )
                            )
                        }
                    }
                    val enrollments = schoolDoc.collection("student_enrollments")
                        .whereEqualTo("studentId", matched.id)
                        .get()
                        .await()
                    enrollments.documents.forEach { enr ->
                        batch.update(enr.reference, mapOf("accessibleUids" to FieldValue.arrayUnion(memberUid)))
                    }
                    val idCardRef = schoolDoc.collection("student_id_cards").document("student_${matched.id}")
                    if (idCardRef.get().await().exists()) {
                        batch.update(idCardRef, mapOf("accessibleUids" to FieldValue.arrayUnion(memberUid)))
                    }
                    batch.commit().await()
                }
            }

            logAudit(
                schoolId = school.id,
                schoolName = school.schoolName,
                action = "MEMBER_${status.name}",
                details = "Updated member $memberUid to ${safeRole.titleEn} (${status.name})" +
                    (linkedStudentName?.let { " • Linked Student: $it" } ?: ""),
                schoolOwnerId = school.ownerId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSchoolVerificationAndPlan(
        school: School,
        verificationStatus: VerificationStatus,
        subscriptionStatus: SubscriptionStatus,
        rejectionReason: String? = null,
        reviewNotes: String? = null,
        infoRequestMessage: String? = null,
        actionLabel: String? = null
    ): Result<Unit> {
        val path = "schools/${school.id}"
        return try {
            val uid = requireUserId()
            require(isVerifiedSuperAdminAsync()) { "Only Super Admin can verify or update platform schools" }
            val updates = mutableMapOf<String, Any>(
                "verificationStatus" to verificationStatus.name,
                "subscriptionStatus" to subscriptionStatus.name,
                "reviewedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (verificationStatus == VerificationStatus.APPROVED) {
                updates["approvedAt"] = System.currentTimeMillis()
            } else if (verificationStatus == VerificationStatus.REJECTED) {
                updates["rejectedAt"] = System.currentTimeMillis()
            }
            if (!rejectionReason.isNullOrBlank()) {
                updates["rejectionReason"] = rejectionReason.trim().take(300)
            }
            if (!reviewNotes.isNullOrBlank()) {
                updates["reviewNotes"] = reviewNotes.trim().take(500)
            }
            if (!infoRequestMessage.isNullOrBlank()) {
                updates["infoRequestMessage"] = infoRequestMessage.trim().take(400)
            }
            db.collection("schools").document(school.id).update(updates).await()

            val auditAction = actionLabel?.takeIf { it.isNotBlank() } ?: "VERIFICATION_${verificationStatus.name}"
            val auditReason = rejectionReason?.takeIf { it.isNotBlank() }
                ?: infoRequestMessage?.takeIf { it.isNotBlank() }
                ?: reviewNotes?.takeIf { it.isNotBlank() }
            logAudit(
                schoolId = school.id,
                schoolName = school.schoolName,
                action = auditAction,
                details = "Status ${school.verificationStatus} -> ${verificationStatus.name}, subscription ${subscriptionStatus.name}",
                schoolOwnerId = school.ownerId,
                reason = auditReason,
                previousStatus = school.verificationStatus,
                newStatus = verificationStatus.name
            )
            upsertTargetedNotification(
                school = school,
                dedupKey = "verif_${school.id}_${verificationStatus.name}",
                title = "Institution Verification: ${verificationStatus.titleEn}",
                message = auditReason ?: "${school.schoolName} status updated to ${verificationStatus.titleEn}.",
                category = NotificationCategory.VERIFICATION,
                targetRole = "SCHOOL_OWNER",
                senderName = auth.currentUser?.displayName ?: "Super Admin",
                targetUids = listOf(school.ownerId),
                deepLinkSection = "PROFILE"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSchoolProfileAndSettings(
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
    ): Result<Unit> {
        val path = "schools/${school.id}"
        return try {
            requireUserId()
            val cleanName = schoolName.trim()
            val cleanType = schoolType.trim()
            val cleanAddr = address.trim()
            val cleanDistrict = district.trim()
            val cleanCity = city.trim().ifEmpty { cleanDistrict }
            val cleanState = state.trim()
            val cleanPin = pinCode.trim()
            val cleanPrincipal = principalName.trim()
            val cleanPhone = contactPhone.trim()
            val cleanEmail = contactEmail.trim()
            val cleanYear = academicYear.trim()
            val cleanDays = workingDays.trim()
            val cleanTz = timeZone.trim()

            require(cleanName.length in 2..120) { "School name must be 2 to 120 characters" }
            require(cleanType.length in 2..40) { "School type must be 2 to 40 characters" }
            require(studentStrength in 1L..100000L) { "Student strength must be 1 to 100,000" }
            require(cleanAddr.length in 3..200) { "Address must be 3 to 200 characters" }
            require(cleanDistrict.length in 2..80) { "District must be 2 to 80 characters" }
            require(cleanState.length in 2..80) { "State must be 2 to 80 characters" }
            require(cleanPin.length in 4..10) { "PIN code must be 4 to 10 characters" }
            require(cleanPrincipal.length in 2..80) { "Principal name must be 2 to 80 characters" }
            require(cleanPhone.length in 7..20) { "Contact phone must be 7 to 20 characters" }
            require(cleanEmail.length in 3..120) { "Contact email must be 3 to 120 characters" }
            require(cleanYear.length in 2..30) { "Academic year must be 2 to 30 characters" }
            require(cleanDays.length in 2..60) { "Working days must be 2 to 60 characters" }
            require(cleanTz.length in 2..60) { "Time zone must be 2 to 60 characters" }

            val updates = mutableMapOf<String, Any>(
                "schoolName" to cleanName,
                "schoolType" to cleanType,
                "studentStrength" to studentStrength,
                "address" to cleanAddr,
                "district" to cleanDistrict,
                "city" to cleanCity.take(80),
                "state" to cleanState,
                "pinCode" to cleanPin,
                "principalName" to cleanPrincipal,
                "contactPhone" to cleanPhone,
                "contactEmail" to cleanEmail,
                "academicYear" to cleanYear,
                "workingDays" to cleanDays,
                "timeZone" to cleanTz,
                "notificationsEnabled" to notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!schoolLogoName.isNullOrBlank()) {
                updates["schoolLogoName"] = schoolLogoName.trim().take(120)
            }
            db.collection("schools").document(school.id).update(updates).await()

            logAudit(
                schoolId = school.id,
                schoolName = cleanName,
                action = "SCHOOL_SETTINGS_UPDATED",
                details = "Updated school profile & academic settings ($cleanYear, $cleanDays)",
                schoolOwnerId = school.ownerId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resubmitVerificationInfo(
        school: School,
        verificationDocName: String
    ): Result<Unit> {
        val path = "schools/${school.id}"
        return try {
            requireUserId()
            require(school.verificationStatus == VerificationStatus.MORE_INFO_REQUIRED.name) {
                "Resubmission is only enabled when Super Admin requests more information"
            }
            val cleanDoc = verificationDocName.trim().take(120)
            require(cleanDoc.isNotBlank()) { "Please attach an updated verification document" }
            db.collection("schools").document(school.id).update(
                mapOf(
                    "verificationDocName" to cleanDoc,
                    "verificationStatus" to VerificationStatus.UNDER_REVIEW.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(
                schoolId = school.id,
                schoolName = school.schoolName,
                action = "VERIFICATION_RESUBMITTED",
                details = "Uploaded updated verification document: $cleanDoc",
                schoolOwnerId = school.ownerId,
                previousStatus = VerificationStatus.MORE_INFO_REQUIRED.name,
                newStatus = VerificationStatus.UNDER_REVIEW.name
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudent(
        school: School,
        admissionNo: String,
        fullName: String,
        className: String,
        section: String,
        rollNumber: Long,
        parentName: String,
        parentPhone: String,
        parentEmail: String?
    ): Result<Unit> {
        var path = "schools/${school.id}/students"
        return try {
            val uid = requireUserId()
            require(school.verificationStatus == VerificationStatus.APPROVED.name) {
                "Institution must be APPROVED by Super Admin before admitting students."
            }
            require(fullName.trim().length in 2..80) { "Student name must be 2 to 80 characters" }
            require(admissionNo.trim().length in 1..40) { "Admission number required" }
            require(className.trim().length in 1..30) { "Class name required" }
            require(section.trim().length in 1..10) { "Section required" }
            require(rollNumber in 1L..1000L) { "Roll number must be 1 to 1000" }
            require(parentName.trim().length in 2..80) { "Parent name must be 2 to 80 characters" }
            require(parentPhone.trim().length in 7..20) { "Parent phone must be 7 to 20 digits" }

            val docRef = db.collection("schools").document(school.id).collection("students").document()
            path = docRef.path
            val accessible = (school.memberUids + school.ownerId + uid).distinct().take(50)
            val payload = mapOf(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "accessibleUids" to accessible,
                "admissionNo" to admissionNo.trim(),
                "fullName" to fullName.trim(),
                "className" to className.trim(),
                "section" to section.trim().uppercase(Locale.ROOT),
                "rollNumber" to rollNumber,
                "parentName" to parentName.trim(),
                "parentPhone" to parentPhone.trim(),
                "parentEmail" to parentEmail?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            logAudit(school.id, school.schoolName, "STUDENT_ADMITTED", "Admitted ${fullName.trim()} (${className.trim()}-${section.trim()})", schoolOwnerId = school.ownerId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTeacher(
        school: School,
        employeeCode: String,
        fullName: String,
        subject: String,
        assignedClasses: String,
        phone: String,
        email: String,
        monthlySalaryInr: Long
    ): Result<Unit> {
        var path = "schools/${school.id}/teachers"
        return try {
            val uid = requireUserId()
            require(school.verificationStatus == VerificationStatus.APPROVED.name) {
                "Institution must be APPROVED by Super Admin before adding teachers."
            }
            require(fullName.trim().length in 2..80) { "Teacher name must be 2 to 80 characters" }
            require(employeeCode.trim().length in 1..40) { "Employee code required" }
            require(subject.trim().length in 1..60) { "Subject required" }
            require(assignedClasses.trim().length in 1..80) { "Assigned classes required" }
            require(phone.trim().length in 7..20) { "Phone must be 7 to 20 digits" }
            require(email.trim().length in 3..120) { "Email required" }
            require(monthlySalaryInr in 0L..1000000L) { "Salary must be between 0 and 10,00,000" }

            val docRef = db.collection("schools").document(school.id).collection("teachers").document()
            path = docRef.path
            val accessible = (school.memberUids + school.ownerId + uid).distinct().take(50)
            val payload = mapOf(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "accessibleUids" to accessible,
                "employeeCode" to employeeCode.trim(),
                "fullName" to fullName.trim(),
                "subject" to subject.trim(),
                "assignedClasses" to assignedClasses.trim(),
                "phone" to phone.trim(),
                "email" to email.trim(),
                "monthlySalaryInr" to monthlySalaryInr,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            logAudit(school.id, school.schoolName, "TEACHER_ADDED", "Added ${fullName.trim()} ($subject)", schoolOwnerId = school.ownerId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTeacherStatus(school: School, teacher: Teacher): Result<Unit> {
        val path = "schools/${school.id}/teachers/${teacher.id}"
        return try {
            requireUserId()
            val nextStatus = if (teacher.status == "ACTIVE") "ON_LEAVE" else "ACTIVE"
            db.collection("schools").document(school.id)
                .collection("teachers").document(teacher.id)
                .update(
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markStudentAttendance(
        school: School,
        student: Student,
        dateKey: String,
        status: AttendanceStatus,
        markedByName: String
    ): Result<Unit> {
        val docId = "${student.id}_${dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"
        val docRef = db.collection("schools").document(school.id).collection("attendance").document(docId)
        val path = docRef.path
        return try {
            val uid = requireUserId()
            val snap = docRef.get().await()
            val parentUids = (student.parentUids + listOfNotNull(student.parentUid)).distinct().take(10)
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "status" to status.name,
                    "markedByUid" to uid,
                    "markedByName" to markedByName.trim().take(80).ifEmpty { "Staff" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!student.studentUid.isNullOrBlank()) {
                    updates["studentUid"] = student.studentUid.take(128)
                }
                if (parentUids.isNotEmpty()) {
                    updates["parentUids"] = parentUids
                    updates["parentUid"] = parentUids.first()
                }
                docRef.update(updates).await()
            } else {
                val accessible = (school.memberUids + school.ownerId + uid).distinct().take(50)
                val payload = mutableMapOf<String, Any>(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "studentId" to student.id,
                    "studentName" to student.fullName,
                    "classId" to student.classId,
                    "className" to student.className,
                    "sectionId" to student.sectionId,
                    "section" to student.section,
                    "academicYearId" to student.academicYearId,
                    "academicYear" to student.academicYear.ifBlank { school.academicYear },
                    "dateKey" to dateKey,
                    "session" to "DAILY",
                    "status" to status.name,
                    "markedByUid" to uid,
                    "markedByName" to markedByName.trim().take(80).ifEmpty { "Staff" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!student.studentUid.isNullOrBlank()) {
                    payload["studentUid"] = student.studentUid.take(128)
                }
                if (parentUids.isNotEmpty()) {
                    payload["parentUid"] = parentUids.first()
                    payload["parentUids"] = parentUids
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createFeeInvoice(
        school: School,
        student: Student,
        title: String,
        amountInr: Long,
        discountInr: Long,
        lateFeeInr: Long,
        dueDate: String
    ): Result<Unit> {
        var path = "schools/${school.id}/fees"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 2..80) { "Fee title must be 2 to 80 characters" }
            require(amountInr in 1L..1000000L) { "Fee amount must be positive" }
            require(discountInr in 0L..500000L) { "Invalid discount" }
            require(lateFeeInr in 0L..100000L) { "Invalid late fee" }
            require(dueDate.trim().length in 4..30) { "Due date required" }

            val docRef = db.collection("schools").document(school.id).collection("fees").document()
            path = docRef.path
            val accessible = (school.memberUids + school.ownerId + uid).distinct().take(50)
            val parentUids = (student.parentUids + listOfNotNull(student.parentUid)).distinct().take(10)
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "accessibleUids" to accessible,
                "studentId" to student.id,
                "studentName" to student.fullName,
                "classId" to student.classId,
                "className" to "${student.className}-${student.section}".take(40),
                "section" to student.section,
                "sectionId" to student.sectionId,
                "academicYearId" to student.academicYearId,
                "academicYear" to student.academicYear.ifBlank { school.academicYear },
                "category" to "TUITION",
                "title" to title.trim(),
                "amountInr" to amountInr,
                "discountInr" to discountInr,
                "lateFeeInr" to lateFeeInr,
                "paidAmountInr" to 0L,
                "dueDate" to dueDate.trim(),
                "status" to FeeStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!student.studentUid.isNullOrBlank()) {
                payload["studentUid"] = student.studentUid.take(128)
            }
            if (parentUids.isNotEmpty()) {
                payload["parentUid"] = parentUids.first()
                payload["parentUids"] = parentUids
            }

            docRef.set(payload).await()
            logAudit(school.id, school.schoolName, "FEE_INVOICE_CREATED", "₹$amountInr for ${student.fullName}", schoolOwnerId = school.ownerId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitParentPaymentReference(
        school: School,
        fee: FeeRecord,
        paymentMethod: String,
        paymentReference: String
    ): Result<Unit> {
        val path = "schools/${school.id}/fees/${fee.id}"
        return try {
            requireUserId()
            require(fee.status != FeeStatus.PAID.name) { "Fee is already verified and paid" }
            val cleanRef = paymentReference.trim().take(80)
            require(cleanRef.length >= 4) { "Enter a valid UTR / transaction reference (at least 4 characters)" }
            db.collection("schools").document(school.id)
                .collection("fees").document(fee.id)
                .update(
                    mapOf(
                        "status" to FeeStatus.AWAITING_VERIFICATION.name,
                        "paymentMethod" to paymentMethod.trim().take(40).ifEmpty { "UPI_REFERENCE" },
                        "paymentReference" to cleanRef,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logAudit(
                school.id,
                school.schoolName,
                "FEE_REF_SUBMITTED",
                "Submitted payment ref $cleanRef for ${fee.studentName} (awaiting accountant verification)",
                schoolOwnerId = school.ownerId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyAndMarkFeePaid(
        school: School,
        fee: FeeRecord,
        paymentMethod: String,
        paymentReference: String? = null
    ): Result<String> {
        val path = "schools/${school.id}/fees/${fee.id}"
        return try {
            val uid = requireUserId()
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
            val normalizedMethod = when (paymentMethod.trim().uppercase(Locale.ROOT)) {
                "CASH" -> "CASH"
                "UPI", "UPI_REFERENCE" -> "UPI"
                "BANK_TRANSFER", "NEFT_IMPS" -> "BANK_TRANSFER"
                "CHEQUE" -> "CHEQUE"
                else -> "OTHER"
            }
            val schoolDoc = db.collection("schools").document(school.id)
            val feeRef = schoolDoc.collection("fees").document(fee.id)
            val payRef = schoolDoc.collection("fee_payments").document()
            val recorderName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Accounts Desk").take(80)

            var finalReceipt = ""
            var finalPaidDelta = 0L
            var finalParentUids: List<String> = emptyList()
            var finalStudentUid: String? = null
            var finalStudentId = fee.studentId
            var finalStudentName = fee.studentName
            var finalTitle = fee.title

            db.runTransaction { tx ->
                val snap = tx.get(feeRef)
                require(snap.exists()) { "Fee invoice no longer exists." }
                val latestFee = snap.toObject(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Could not parse fee invoice.")
                require(latestFee.status != FeeStatus.PAID.name) { "Receipt already issued for this fee" }

                val netPayable = latestFee.netPayableInr.coerceAtLeast(1L)
                val existingPaid = latestFee.effectivePaidAmountInr
                val remaining = (netPayable - existingPaid).coerceAtLeast(0L)
                require(remaining > 0L) { "No remaining fee balance to settle." }

                val receipt = "RCP-${SimpleDateFormat("yyMMdd", Locale.ROOT).format(Date())}-${(100000..999999).random()}"
                val resolvedRef = paymentReference?.trim()?.takeIf { it.isNotBlank() } ?: latestFee.paymentReference
                val parentUids = (latestFee.parentUids + listOfNotNull(latestFee.parentUid)).distinct().take(10)
                val accessible = (latestFee.accessibleUids + school.memberUids + school.ownerId + uid).distinct().take(50)

                val updates = mutableMapOf<String, Any>(
                    "status" to FeeStatus.PAID.name,
                    "paidAmountInr" to netPayable,
                    "lastPaymentDate" to today,
                    "receiptNumber" to receipt,
                    "paymentMethod" to normalizedMethod,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!resolvedRef.isNullOrBlank()) {
                    updates["paymentReference"] = resolvedRef.take(80)
                }
                tx.update(feeRef, updates)

                val payPayload = mutableMapOf<String, Any>(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "feeId" to fee.id,
                    "feeTitle" to latestFee.title.take(80),
                    "category" to latestFee.category.ifBlank { "TUITION" }.take(40),
                    "studentId" to latestFee.studentId,
                    "studentName" to latestFee.studentName.take(80),
                    "className" to latestFee.className.take(40),
                    "section" to latestFee.section.take(20),
                    "academicYearId" to latestFee.academicYearId.take(128),
                    "academicYear" to latestFee.academicYear.ifBlank { school.academicYear }.take(40),
                    "receiptNumber" to receipt,
                    "totalInvoiceAmountInr" to netPayable,
                    "amountPaidInr" to remaining,
                    "remainingBalanceInr" to 0L,
                    "paymentDate" to today,
                    "paymentMethod" to normalizedMethod,
                    "recordedByUid" to uid,
                    "recordedByName" to recorderName,
                    "schoolName" to school.schoolName.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (!resolvedRef.isNullOrBlank()) payPayload["referenceNumber"] = resolvedRef.take(80)
                if (!latestFee.studentUid.isNullOrBlank()) payPayload["studentUid"] = latestFee.studentUid.take(128)
                if (parentUids.isNotEmpty()) {
                    payPayload["parentUid"] = parentUids.first()
                    payPayload["parentUids"] = parentUids
                }
                tx.set(payRef, payPayload)

                finalReceipt = receipt
                finalPaidDelta = remaining
                finalParentUids = parentUids
                finalStudentUid = latestFee.studentUid
                finalStudentId = latestFee.studentId
                finalStudentName = latestFee.studentName
                finalTitle = latestFee.title
            }.await()

            logAudit(school.id, school.schoolName, "FEE_VERIFIED_PAID", "Receipt $finalReceipt for $finalStudentName (₹$finalPaidDelta)", schoolOwnerId = school.ownerId)
            val recipients = (finalParentUids + listOfNotNull(finalStudentUid)).distinct()
            if (recipients.isNotEmpty()) {
                upsertTargetedNotification(
                    school = school,
                    title = "Fee Receipt Issued: $finalReceipt",
                    message = "Payment of ₹$finalPaidDelta verified for $finalStudentName ($finalTitle). Digital receipt ready.",
                    category = NotificationCategory.FEE_ALERT,
                    targetRole = if (finalParentUids.isNotEmpty()) "PARENT" else "STUDENT",
                    senderName = recorderName,
                    targetUids = recipients,
                    studentId = finalStudentId,
                    dedupKey = "fee_rcp_${fee.id}_$finalReceipt",
                    deepLinkSection = "FEES"
                )
            }
            Result.success(finalReceipt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishNotification(
        school: School,
        title: String,
        message: String,
        category: NotificationCategory,
        targetRole: String,
        senderName: String,
        targetUids: List<String> = emptyList(),
        studentId: String? = null,
        dedupKey: String? = null,
        deepLinkSection: String? = null
    ): Result<Unit> {
        var path = "schools/${school.id}/notifications"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 2..100) { "Title must be 2 to 100 characters" }
            require(message.trim().length in 2..500) { "Message must be 2 to 500 characters" }

            val cleanTargetUids = targetUids.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(50)
            val col = db.collection("schools").document(school.id).collection("notifications")
            val docRef = if (!dedupKey.isNullOrBlank()) {
                val safeId = dedupKey.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
                col.document(safeId)
            } else {
                col.document()
            }
            path = docRef.path

            // If deterministic doc already exists, do not recreate/fail update rule
            if (!dedupKey.isNullOrBlank()) {
                val existing = docRef.get().await()
                if (existing.exists()) return Result.success(Unit)
            }

            // Strictly isolate targeted alerts so non-target members do not fail list queries
            val accessible = if (cleanTargetUids.isNotEmpty()) {
                (listOf(school.ownerId) + cleanTargetUids).distinct().take(50)
            } else {
                (school.memberUids + school.ownerId + uid).distinct().take(50)
            }
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "accessibleUids" to accessible,
                "title" to title.trim().take(100),
                "message" to message.trim().take(500),
                "category" to category.name,
                "targetRole" to targetRole,
                "senderName" to senderName.trim().take(80).ifEmpty { "School Admin" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanTargetUids.isNotEmpty()) payload["targetUids"] = cleanTargetUids
            if (!studentId.isNullOrBlank()) payload["studentId"] = studentId.trim().take(128)
            if (!dedupKey.isNullOrBlank()) payload["dedupKey"] = dedupKey.trim().take(160)
            if (!deepLinkSection.isNullOrBlank()) payload["deepLinkSection"] = deepLinkSection.trim().take(40)

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertTargetedNotification(
        school: School,
        title: String,
        message: String,
        category: NotificationCategory,
        targetRole: String,
        senderName: String,
        targetUids: List<String>,
        studentId: String? = null,
        dedupKey: String,
        deepLinkSection: String? = null
    ): Result<Unit> {
        val cleanRecipients = targetUids.filter { it.isNotBlank() }.distinct()
        val finalTargetUids = if (cleanRecipients.isNotEmpty()) cleanRecipients else listOf(school.ownerId)
        return publishNotification(
            school = school,
            title = title,
            message = message,
            category = category,
            targetRole = targetRole,
            senderName = senderName,
            targetUids = finalTargetUids,
            studentId = studentId,
            dedupKey = dedupKey,
            deepLinkSection = deepLinkSection
        )
    }

    suspend fun markNotificationRead(schoolId: String, notification: SchoolNotification): Result<Unit> {
        val path = "schools/$schoolId/notifications/${notification.id}"
        return try {
            val uid = requireUserId()
            if (uid in notification.readByUids || notification.readByUids.size >= 200) {
                return Result.success(Unit)
            }
            db.collection("schools").document(schoolId)
                .collection("notifications").document(notification.id)
                .update(
                    mapOf(
                        "readByUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(schoolId: String, notifications: List<SchoolNotification>): Result<Int> {
        return try {
            val uid = requireUserId()
            val unread = notifications.filter { uid !in it.readByUids && it.readByUids.size < 200 }
            unread.forEach { note ->
                runCatching {
                    db.collection("schools").document(schoolId)
                        .collection("notifications").document(note.id)
                        .update(
                            mapOf(
                                "readByUids" to FieldValue.arrayUnion(uid),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
            }
            Result.success(unread.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPrefs(
        enabled: Boolean,
        attendanceAlerts: Boolean,
        feeAlerts: Boolean,
        announcements: Boolean
    ): Result<Unit> {
        val path = "users"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "notificationPrefs" to mapOf(
                            "enabled" to enabled,
                            "attendanceAlerts" to attendanceAlerts,
                            "feeAlerts" to feeAlerts,
                            "announcements" to announcements
                        ),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createSupportTicket(
        schoolId: String,
        schoolName: String,
        subject: String,
        description: String
    ): Result<Unit> {
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            require(subject.trim().length in 2..100) { "Subject must be 2 to 100 characters" }
            require(description.trim().length in 2..500) { "Description must be 2 to 500 characters" }
            val docRef = db.collection("support_tickets").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "schoolId" to schoolId.ifBlank { "platform" },
                    "schoolName" to schoolName.ifBlank { "EduNexOne" },
                    "subject" to subject.trim(),
                    "description" to description.trim(),
                    "status" to TicketStatus.OPEN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveSupportTicket(ticketId: String): Result<Unit> =
        updateSupportTicketAdmin(ticketId, TicketStatus.RESOLVED, null, null)

    suspend fun updateSupportTicketAdmin(
        ticketId: String,
        status: TicketStatus,
        assignedTo: String?,
        internalNotes: String?
    ): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireUserId()
            require(isVerifiedSuperAdminAsync()) { "Only Super Admin can update support tickets" }
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (assignedTo != null) {
                updates["assignedTo"] = assignedTo.trim().take(80)
            }
            if (internalNotes != null) {
                updates["internalNotes"] = internalNotes.trim().take(500)
            }
            if (status == TicketStatus.RESOLVED || status == TicketStatus.CLOSED) {
                updates["resolvedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("support_tickets").document(ticketId).update(updates).await()
            logAudit(
                schoolId = "platform",
                schoolName = "EduNexOne Support",
                action = "TICKET_${status.name}",
                details = "Updated support ticket $ticketId -> ${status.name}${assignedTo?.takeIf { it.isNotBlank() }?.let { " (Assigned: $it)" } ?: ""}",
                newStatus = status.name
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleCampusData(school: School, todayKey: String): Result<Unit> {
        val path = "schools/${school.id}"
        return try {
            val uid = requireUserId()
            val accessible = (school.memberUids + school.ownerId + uid).distinct().take(50)
            val schoolDoc = db.collection("schools").document(school.id)
            val batch = db.batch()

            val ayId = "ay_2026_27"
            val ayName = school.academicYear.ifBlank { "2026-27" }
            batch.set(
                schoolDoc.collection("academic_years").document(ayId),
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "name" to ayName,
                    "startDate" to "2026-04-01",
                    "endDate" to "2027-03-31",
                    "isCurrent" to true,
                    "status" to "ACTIVE",
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            listOf(
                listOf("sub_math", "Mathematics", "MATH", "Science & Math"),
                listOf("sub_sci", "Science", "SCI", "Science & Math"),
                listOf("sub_eng", "English", "ENG", "Languages")
            ).forEach { sub ->
                batch.set(
                    schoolDoc.collection("subjects").document(sub[0]),
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "name" to sub[1],
                        "code" to sub[2],
                        "department" to sub[3],
                        "description" to "Core CBSE/State curriculum subject",
                        "status" to "ACTIVE",
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            listOf(
                listOf("cls_8", "Class 8", "C8", "sample_tch_1", "Kavita Joshi"),
                listOf("cls_9", "Class 9", "C9", "sample_tch_2", "Raghavendra Nair"),
                listOf("cls_10", "Class 10", "C10", "sample_tch_2", "Raghavendra Nair")
            ).forEach { cls ->
                batch.set(
                    schoolDoc.collection("classes").document(cls[0]),
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "academicYearId" to ayId,
                        "academicYearName" to ayName,
                        "name" to cls[1],
                        "code" to cls[2],
                        "classTeacherId" to cls[3],
                        "classTeacherName" to cls[4],
                        "capacity" to 45L,
                        "subjectIds" to listOf("sub_math", "sub_sci", "sub_eng"),
                        "subjectNames" to listOf("Mathematics", "Science", "English"),
                        "status" to "ACTIVE",
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            listOf(
                listOf("cls_8_a", "cls_8", "Class 8", "A", "a", "sample_tch_1", "Kavita Joshi"),
                listOf("cls_9_b", "cls_9", "Class 9", "B", "b", "sample_tch_2", "Raghavendra Nair"),
                listOf("cls_10_a", "cls_10", "Class 10", "A", "a", "sample_tch_2", "Raghavendra Nair")
            ).forEach { sec ->
                batch.set(
                    schoolDoc.collection("sections").document(sec[0]),
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "classId" to sec[1],
                        "className" to sec[2],
                        "academicYearId" to ayId,
                        "academicYearName" to ayName,
                        "name" to sec[3],
                        "normalizedName" to sec[4],
                        "classTeacherId" to sec[5],
                        "classTeacherName" to sec[6],
                        "capacity" to 40L,
                        "status" to "ACTIVE",
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val s1 = schoolDoc.collection("students").document("sample_stu_1")
            val s2 = schoolDoc.collection("students").document("sample_stu_2")
            val s3 = schoolDoc.collection("students").document("sample_stu_3")
            val s4 = schoolDoc.collection("students").document("sample_stu_4")

            val sampleStudents = listOf(
                s1 to listOf("ADM-2401", "Aarav Deshmukh", "Class 8", "A", 1L, "Sunil Deshmukh", "9823011223", "cls_8", "cls_8_a", "Male"),
                s2 to listOf("ADM-2402", "Ananya Sharma", "Class 8", "A", 2L, "Priya Sharma", "9823044556", "cls_8", "cls_8_a", "Female"),
                s3 to listOf("ADM-2403", "Kabir Verma", "Class 9", "B", 5L, "Rajesh Verma", "9823077889", "cls_9", "cls_9_b", "Male"),
                s4 to listOf("ADM-2404", "Diya Kulkarni", "Class 10", "A", 3L, "Meera Kulkarni", "9823099001", "cls_10", "cls_10_a", "Female")
            )
            sampleStudents.forEach { (ref, info) ->
                batch.set(
                    ref,
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "admissionNo" to info[0],
                        "fullName" to info[1],
                        "className" to info[2],
                        "section" to info[3],
                        "rollNumber" to info[4],
                        "parentName" to info[5],
                        "fatherName" to info[5],
                        "parentPhone" to info[6],
                        "academicYearId" to ayId,
                        "academicYear" to ayName,
                        "classId" to info[7],
                        "sectionId" to info[8],
                        "gender" to info[9],
                        "nationality" to "Indian",
                        "admissionDate" to todayKey,
                        "archived" to false,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    schoolDoc.collection("student_enrollments").document("${ref.id}_$ayId"),
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "studentId" to ref.id,
                        "studentName" to info[1],
                        "admissionNo" to info[0],
                        "academicYearId" to ayId,
                        "academicYearName" to ayName,
                        "classId" to info[7],
                        "className" to info[2],
                        "sectionId" to info[8],
                        "sectionName" to info[3],
                        "rollNumber" to info[4],
                        "status" to "ENROLLED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val t1 = schoolDoc.collection("teachers").document("sample_tch_1")
            val t2 = schoolDoc.collection("teachers").document("sample_tch_2")
            batch.set(
                t1,
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "employeeCode" to "TCH-101",
                    "fullName" to "Kavita Joshi",
                    "subject" to "Mathematics",
                    "assignedSubjects" to "Mathematics",
                    "assignedClasses" to "Class 8-A, Class 9-B",
                    "department" to "Science & Math",
                    "designation" to "Senior PGT",
                    "qualification" to "M.Sc., B.Ed.",
                    "experienceYears" to 8L,
                    "joiningDate" to "2020-06-15",
                    "phone" to "9811223344",
                    "email" to "kavita@school.edu.in",
                    "monthlySalaryInr" to 42000L,
                    "archived" to false,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                t2,
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "employeeCode" to "TCH-102",
                    "fullName" to "Raghavendra Nair",
                    "subject" to "Science",
                    "assignedSubjects" to "Science",
                    "assignedClasses" to "Class 9-B, Class 10-A",
                    "department" to "Science & Math",
                    "designation" to "HOD Science",
                    "qualification" to "M.Sc. Physics, B.Ed.",
                    "experienceYears" to 11L,
                    "joiningDate" to "2018-04-10",
                    "phone" to "9811556677",
                    "email" to "raghav@school.edu.in",
                    "monthlySalaryInr" to 45000L,
                    "archived" to false,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                schoolDoc.collection("staff").document("sample_stf_1"),
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "employeeCode" to "STF-201",
                    "fullName" to "Suresh Kulkarni",
                    "category" to "ACCOUNTANT",
                    "department" to "Finance & Accounts",
                    "designation" to "Senior Accountant",
                    "phone" to "9822001144",
                    "email" to "accounts@school.edu.in",
                    "joiningDate" to "2021-07-01",
                    "monthlySalaryInr" to 34000L,
                    "archived" to false,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                schoolDoc.collection("staff").document("sample_stf_2"),
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "employeeCode" to "STF-202",
                    "fullName" to "Meenakshi Iyer",
                    "category" to "LIBRARIAN",
                    "department" to "Library",
                    "designation" to "Chief Librarian",
                    "phone" to "9822005588",
                    "email" to "library@school.edu.in",
                    "joiningDate" to "2022-04-12",
                    "monthlySalaryInr" to 28000L,
                    "archived" to false,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            listOf(
                Triple(s1.id, "Aarav Deshmukh", AttendanceStatus.PRESENT),
                Triple(s2.id, "Ananya Sharma", AttendanceStatus.PRESENT),
                Triple(s3.id, "Kabir Verma", AttendanceStatus.LATE),
                Triple(s4.id, "Diya Kulkarni", AttendanceStatus.ABSENT)
            ).forEachIndexed { idx, (sid, sname, st) ->
                val cls = if (idx < 2) "Class 8" else if (idx == 2) "Class 9" else "Class 10"
                val sec = if (idx == 2) "B" else "A"
                batch.set(
                    schoolDoc.collection("attendance").document("${sid}_${todayKey}"),
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "studentId" to sid,
                        "studentName" to sname,
                        "className" to cls,
                        "section" to sec,
                        "dateKey" to todayKey,
                        "status" to st.name,
                        "markedByName" to "Kavita Joshi",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                schoolDoc.collection("fees").document("sample_fee_1"),
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "studentId" to s1.id,
                    "studentName" to "Aarav Deshmukh",
                    "className" to "Class 8-A",
                    "title" to "Term 2 Tuition Fee",
                    "amountInr" to 14500L,
                    "discountInr" to 1000L,
                    "lateFeeInr" to 0L,
                    "dueDate" to "2026-12-05",
                    "status" to FeeStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                schoolDoc.collection("fees").document("sample_fee_2"),
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "studentId" to s2.id,
                    "studentName" to "Ananya Sharma",
                    "className" to "Class 8-A",
                    "title" to "Term 2 Tuition & Lab Fee",
                    "amountInr" to 15500L,
                    "discountInr" to 0L,
                    "lateFeeInr" to 0L,
                    "dueDate" to "2026-11-15",
                    "status" to FeeStatus.PAID.name,
                    "receiptNumber" to "RCP-261115-4821",
                    "paymentMethod" to "Cash",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                schoolDoc.collection("notifications").document("sample_not_1"),
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "title" to "PTM & Half-Yearly Progress Review",
                    "message" to "Parent-Teacher Meeting is scheduled this Saturday from 9:30 AM to 1:00 PM.",
                    "category" to NotificationCategory.ANNOUNCEMENT.name,
                    "targetRole" to "PARENT",
                    "senderName" to school.principalName.ifBlank { "Principal" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            logAudit(school.id, school.schoolName, "SAMPLE_DATA_LOADED", "Loaded starter campus students, teachers, fees & attendance", schoolOwnerId = school.ownerId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun logAudit(
        schoolId: String,
        schoolName: String,
        action: String,
        details: String,
        schoolOwnerId: String = "",
        reason: String? = null,
        previousStatus: String? = null,
        newStatus: String? = null
    ) {
        try {
            val user = auth.currentUser ?: return
            val docRef = db.collection("audit_logs").document()
            val payload = mutableMapOf<String, Any>(
                "actorUid" to user.uid,
                "actorName" to (user.displayName?.takeIf { it.isNotBlank() } ?: user.email ?: "User").take(80),
                "schoolId" to schoolId.take(128),
                "schoolName" to schoolName.take(120),
                "action" to action.take(100),
                "details" to details.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (schoolOwnerId.isNotBlank()) payload["schoolOwnerId"] = schoolOwnerId.take(128)
            if (!reason.isNullOrBlank()) payload["reason"] = reason.trim().take(300)
            if (!previousStatus.isNullOrBlank()) payload["previousStatus"] = previousStatus.trim().take(40)
            if (!newStatus.isNullOrBlank()) payload["newStatus"] = newStatus.trim().take(40)
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking audit trail
        }
    }
}
