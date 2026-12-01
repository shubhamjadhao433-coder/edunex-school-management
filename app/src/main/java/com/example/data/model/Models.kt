package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String
) {
    SUPER_ADMIN(
        "Super Admin",
        "सुपर एडमिन",
        "Platform owner, school verification & SaaS revenue",
        "प्लेटफ़ॉर्म नियंत्रण, स्कूल सत्यापन और आय"
    ),
    SCHOOL_OWNER(
        "School Owner",
        "स्कूल मालिक",
        "Campus governance, subscriptions & executive overview",
        "स्कूल स्वामित्व, प्लान और समग्र संचालन"
    ),
    SCHOOL_ADMIN(
        "School Admin",
        "स्कूल एडमिन",
        "Students, teachers, attendance, fees & daily ops",
        "छात्र, शिक्षक, उपस्थिति, फीस और दैनिक कार्य"
    ),
    COLLEGE_ADMIN(
        "College Admin",
        "कॉलेज एडमिन",
        "Departments, courses, semesters, faculty & campus ops",
        "विभाग, पाठ्यक्रम, सेमेस्टर, संकाय और कैंपस संचालन"
    ),
    PRINCIPAL(
        "Principal",
        "प्रधानाचार्य",
        "Academic leadership, attendance & faculty oversight",
        "शैक्षणिक प्रशासन, उपस्थिति और शिक्षक निगरानी"
    ),
    TEACHER(
        "Teacher",
        "शिक्षक",
        "My classes, daily attendance & student notices",
        "मेरी कक्षाएँ, दैनिक उपस्थिति और सूचनाएँ"
    ),
    ACCOUNTANT(
        "Accountant",
        "लेखाकार",
        "Fee collection, discounts, late fees, receipts & payroll",
        "फीस संग्रह, छूट, विलंब शुल्क, रसीद और वेतन"
    ),
    PARENT(
        "Parent",
        "अभिभावक",
        "Children attendance, fee payments & receipts",
        "बच्चों की उपस्थिति, फीस भुगतान और रसीद"
    ),
    STUDENT(
        "Student",
        "छात्र",
        "Profile, attendance summary & school notices",
        "प्रोफ़ाइल, उपस्थिति विवरण और स्कूल सूचनाएँ"
    );

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
    fun subtitle(isHindi: Boolean): String = if (isHindi) subtitleHi else subtitleEn

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: SCHOOL_OWNER
    }
}

enum class InstitutionType(val titleEn: String, val titleHi: String) {
    SCHOOL("School", "स्कूल"),
    COLLEGE("College", "कॉलेज");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): InstitutionType =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: SCHOOL
    }
}

enum class BillingCycle(val titleEn: String, val titleHi: String) {
    MONTHLY("Monthly", "मासिक"),
    ANNUAL("Annual", "वार्षिक");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): BillingCycle =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class VerificationStatus(val titleEn: String, val titleHi: String) {
    PENDING("Pending", "सबमिट किया गया"),
    UNDER_REVIEW("Under Review", "समीक्षाधीन"),
    MORE_INFO_REQUIRED("More Info Required", "अतिरिक्त जानकारी आवश्यक"),
    APPROVED("Approved", "स्वीकृत"),
    REJECTED("Rejected", "अस्वीकृत"),
    SUSPENDED("Suspended", "निलंबित");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SubscriptionStatus {
    TRIAL, ACTIVE, EXPIRED;

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: TRIAL
    }
}

enum class MembershipStatus {
    PENDING, ACTIVE, SUSPENDED;

    companion object {
        fun fromRaw(raw: String?): MembershipStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AttendanceStatus {
    PRESENT, ABSENT, LATE, LEAVE;

    fun label(isHindi: Boolean): String = when (this) {
        PRESENT -> if (isHindi) "उपस्थित" else "Present"
        ABSENT -> if (isHindi) "अनुपस्थित" else "Absent"
        LATE -> if (isHindi) "देरी से" else "Late"
        LEAVE -> if (isHindi) "अवकाश" else "Leave"
    }

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class FeeStatus {
    PENDING, PARTIAL, AWAITING_VERIFICATION, PAID;

    fun label(isHindi: Boolean): String = when (this) {
        PENDING -> if (isHindi) "बकाया" else "Pending"
        PARTIAL -> if (isHindi) "आंशिक भुगतान" else "Partial"
        AWAITING_VERIFICATION -> if (isHindi) "सत्यापन प्रतीक्षित" else "Awaiting Verification"
        PAID -> if (isHindi) "भुगतान हो गया" else "Paid"
    }

    companion object {
        fun fromRaw(raw: String?): FeeStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NotificationCategory {
    ANNOUNCEMENT, FEE_ALERT, ATTENDANCE, VERIFICATION, HOMEWORK, EXAM, RESULT, ACCOUNT_ACTIVATION, MESSAGE;

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

enum class TicketStatus(val titleEn: String, val titleHi: String) {
    OPEN("Open", "खुला"),
    IN_PROGRESS("In Progress", "प्रगति पर"),
    WAITING_FOR_RESPONSE("Waiting for Response", "प्रतिक्रिया प्रतीक्षित"),
    RESOLVED("Resolved", "हल किया गया"),
    CLOSED("Closed", "बंद");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class SuperAdminSection(val titleEn: String, val titleHi: String) {
    OVERVIEW("Overview", "अवलोकन"),
    SCHOOLS("Schools", "स्कूल प्रबंधन"),
    VERIFICATION("Verification", "सत्यापन कतार"),
    SUBSCRIPTIONS("Subscriptions", "सब्सक्रिप्शन"),
    ANALYTICS("Analytics", "विश्लेषण"),
    SUPPORT("Support & Logs", "सहायता व लॉग");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
}

enum class SchoolNavSection(
    val titleEn: String,
    val titleHi: String,
    val isLiveInPhase2: Boolean
) {
    DASHBOARD("Dashboard", "डैशबोर्ड", true),
    STUDENTS("Students", "छात्र", true),
    TEACHERS("Teachers", "शिक्षक", true),
    STAFF("Staff", "कर्मचारी", true),
    CLASSES("Classes & Academics", "कक्षाएँ व अकादमिक", true),
    ATTENDANCE("Attendance", "उपस्थिति", true),
    FEES("Fees", "फीस", true),
    EXAMINATIONS("Examinations", "परीक्षाएँ", true),
    HOMEWORK("Homework", "गृहकार्य", true),
    TIMETABLE("Timetable", "समय-सारिणी", true),
    CALENDAR("Calendar", "कैलेंडर", true),
    MESSAGES("Messages", "संदेश", true),
    TRANSPORT("Transport", "परिवहन", false),
    LIBRARY("Library", "पुस्तकालय", false),
    SALARY("Salary", "वेतन", false),
    EXPENSES("Expenses", "व्यय", false),
    REPORTS("Reports", "रिपोर्ट्स", false),
    NOTIFICATIONS("Notifications", "सूचनाएँ", true),
    SETTINGS("School Settings", "स्कूल सेटिंग्स", true),
    SUBSCRIPTION("Subscription", "सब्सक्रिप्शन", true),
    PROFILE("School Profile", "स्कूल प्रोफ़ाइल", true);

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
}

@Keep
@IgnoreExtraProperties
data class NotificationPrefs(
    val enabled: Boolean = true,
    val attendanceAlerts: Boolean = true,
    val feeAlerts: Boolean = true,
    val announcements: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeSchoolId: String? = null,
    val activeSchoolName: String? = null,
    val activeSchoolOwnerId: String? = null,
    val activeRole: String = UserRole.SCHOOL_OWNER.name,
    val language: String = "en",
    val darkMode: Boolean = false,
    val notificationPrefs: NotificationPrefs? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPlanConfig(
    @DocumentId val id: String = "",
    val code: String = "",
    val nameEn: String = "",
    val nameHi: String = "",
    val monthlyPriceInr: Long = 0L,
    val annualPriceInr: Long = 0L,
    val maxStudents: Long = 0L,
    val maxStaff: Long = 0L,
    val featuresSummaryEn: String = "",
    val featuresSummaryHi: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun priceForCycle(cycle: BillingCycle): Long =
        if (cycle == BillingCycle.ANNUAL) annualPriceInr else monthlyPriceInr
}

@Keep
@IgnoreExtraProperties
data class School(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerEmail: String = "",
    val schoolName: String = "",
    val schoolLogoName: String? = null,
    val institutionType: String = "SCHOOL",
    val institutionCode: String = "",
    val studentSeq: Long = 0L,
    val teacherSeq: Long = 0L,
    val schoolType: String = "K-12",
    val registrationNumber: String = "",
    val affiliationBoard: String = "CBSE",
    val recognitionDetails: String = "",
    val authorizedAdminName: String = "",
    val website: String = "",
    val studentStrength: Long = 100L,
    val address: String = "",
    val district: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val principalName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val verificationDocName: String = "",
    val dpdpConsentAccepted: Boolean = false,
    val joinCode: String = "",
    val subscriptionPlanId: String = "",
    val subscriptionPlan: String = "",
    val billingCycle: String = BillingCycle.MONTHLY.name,
    val monthlyPriceInr: Long = 0L,
    val subscriptionStatus: String = SubscriptionStatus.TRIAL.name,
    val verificationStatus: String = VerificationStatus.PENDING.name,
    val rejectionReason: String? = null,
    val reviewNotes: String? = null,
    val infoRequestMessage: String? = null,
    val reviewedByUid: String? = null,
    val approvedAt: Long? = null,
    val rejectedAt: Long? = null,
    val academicYear: String = "2026-27",
    val workingDays: String = "Mon-Sat",
    val timeZone: String = "Asia/Kolkata",
    val notificationsEnabled: Boolean = true,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolMembership(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val memberUid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = UserRole.TEACHER.name,
    val status: String = MembershipStatus.PENDING.name,
    val credentialId: String? = null,
    val contactPhone: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val admissionNo: String = "",
    val generatedId: String = "",
    val activationStatus: String = "UNCLAIMED",
    val courseId: String = "",
    val courseName: String = "",
    val departmentName: String = "",
    val semesterName: String = "",
    val fullName: String = "",
    val className: String = "",
    val section: String = "A",
    val rollNumber: Long = 1L,
    val parentName: String = "",
    val parentPhone: String = "",
    val parentEmail: String? = null,
    val studentUid: String? = null,
    val parentUid: String? = null,
    val parentUids: List<String> = emptyList(),
    val academicYearId: String = "",
    val academicYear: String = "2026-27",
    val classId: String = "",
    val sectionId: String = "",
    val photoName: String? = null,
    val photoUri: String? = null,
    val dateOfBirth: String = "",
    val gender: String = "",
    val bloodGroup: String? = null,
    val nationality: String = "Indian",
    val address: String = "",
    val pinCode: String = "",
    val admissionDate: String = "",
    val previousSchool: String? = null,
    val previousClass: String? = null,
    val fatherName: String = "",
    val motherName: String = "",
    val guardianName: String? = null,
    val secondaryPhone: String? = null,
    val relationship: String = "Parent",
    val guardianAddress: String = "",
    val emergencyContact: String = "",
    val archived: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Teacher(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val employeeCode: String = "",
    val generatedId: String = "",
    val activationStatus: String = "UNCLAIMED",
    val fullName: String = "",
    val subject: String = "",
    val assignedClasses: String = "",
    val assignedSubjects: String = "",
    val phone: String = "",
    val email: String = "",
    val monthlySalaryInr: Long = 35000L,
    val photoName: String? = null,
    val photoUri: String? = null,
    val dateOfBirth: String = "",
    val gender: String = "",
    val address: String = "",
    val qualification: String = "",
    val specialization: String = "",
    val experienceYears: Long = 0L,
    val joiningDate: String = "",
    val department: String = "Academics",
    val designation: String = "Teacher",
    val teacherUid: String? = null,
    val archived: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val className: String = "",
    val sectionId: String = "",
    val section: String = "A",
    val academicYearId: String = "",
    val academicYear: String = "",
    val dateKey: String = "",
    val session: String = "DAILY",
    val status: String = AttendanceStatus.PRESENT.name,
    val remarks: String? = null,
    val markedByUid: String? = null,
    val markedByName: String = "",
    val markedByRole: String? = null,
    val studentUid: String? = null,
    val parentUid: String? = null,
    val parentUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val studentId: String = "",
    val studentName: String = "",
    val classId: String = "",
    val className: String = "",
    val section: String = "",
    val sectionId: String = "",
    val academicYearId: String = "",
    val academicYear: String = "",
    val feeStructureId: String? = null,
    val category: String = "TUITION",
    val customCategory: String? = null,
    val title: String = "",
    val amountInr: Long = 0L,
    val discountInr: Long = 0L,
    val lateFeeInr: Long = 0L,
    val paidAmountInr: Long = 0L,
    val dueDate: String = "",
    val lastPaymentDate: String? = null,
    val status: String = FeeStatus.PENDING.name,
    val receiptNumber: String? = null,
    val paymentMethod: String? = null,
    val paymentReference: String? = null,
    val studentUid: String? = null,
    val parentUid: String? = null,
    val parentUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val netPayableInr: Long
        get() = (amountInr - discountInr + lateFeeInr).coerceAtLeast(0L)

    val effectivePaidAmountInr: Long
        get() = if (status == FeeStatus.PAID.name && paidAmountInr <= 0L) netPayableInr
        else paidAmountInr.coerceIn(0L, netPayableInr)

    val pendingAmountInr: Long
        get() = (netPayableInr - effectivePaidAmountInr).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class SchoolNotification(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.ANNOUNCEMENT.name,
    val targetRole: String = "ALL",
    val senderName: String = "",
    val targetUids: List<String> = emptyList(),
    val studentId: String? = null,
    val dedupKey: String? = null,
    val readByUids: List<String> = emptyList(),
    val deepLinkSection: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val schoolName: String = "",
    val action: String = "",
    val details: String = "",
    val reason: String? = null,
    val previousStatus: String? = null,
    val newStatus: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val subject: String = "",
    val description: String = "",
    val status: String = TicketStatus.OPEN.name,
    val assignedTo: String? = null,
    val internalNotes: String? = null,
    @ServerTimestamp val resolvedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SuperAdminKpis(
    val totalSchools: Int,
    val pendingApplications: Int,
    val approvedSchools: Int,
    val rejectedSchools: Int,
    val activeSchools: Int,
    val suspendedSchools: Int,
    val totalStudents: Int,
    val totalTeachers: Int,
    val activeSubscriptions: Int,
    val expiredSubscriptions: Int,
    val trialSubscriptions: Int,
    val mrrInr: Long,
    val annualRevenueInr: Long,
    val totalPaymentsInr: Long
)

data class SchoolAdminKpis(
    val totalStudents: Int,
    val totalTeachers: Int,
    val totalStaff: Int,
    val totalClasses: Int,
    val todaysPresent: Int,
    val todaysAbsent: Int,
    val feesCollectedInr: Long,
    val pendingFeesInr: Long,
    val upcomingExaminations: Int
)

object Phase2Analytics {
    fun computeSuperAdminKpis(
        schools: List<School>,
        students: List<Student>,
        teachers: List<Teacher>,
        fees: List<FeeRecord>
    ): SuperAdminKpis {
        val pendingApps = schools.count {
            it.verificationStatus == VerificationStatus.PENDING.name ||
                it.verificationStatus == VerificationStatus.UNDER_REVIEW.name ||
                it.verificationStatus == VerificationStatus.MORE_INFO_REQUIRED.name
        }
        val approved = schools.count { it.verificationStatus == VerificationStatus.APPROVED.name }
        val rejected = schools.count { it.verificationStatus == VerificationStatus.REJECTED.name }
        val suspended = schools.count { it.verificationStatus == VerificationStatus.SUSPENDED.name }
        val activeSchools = schools.count {
            it.verificationStatus == VerificationStatus.APPROVED.name &&
                it.subscriptionStatus != SubscriptionStatus.EXPIRED.name
        }
        val activeSubs = schools.count { it.subscriptionStatus == SubscriptionStatus.ACTIVE.name }
        val expiredSubs = schools.count { it.subscriptionStatus == SubscriptionStatus.EXPIRED.name }
        val trialSubs = schools.count { it.subscriptionStatus == SubscriptionStatus.TRIAL.name }
        val mrr = schools.filter { it.subscriptionStatus == SubscriptionStatus.ACTIVE.name }
            .sumOf { it.monthlyPriceInr }
        val totalPayments = fees.sumOf { it.effectivePaidAmountInr } + mrr
        return SuperAdminKpis(
            totalSchools = schools.size,
            pendingApplications = pendingApps,
            approvedSchools = approved,
            rejectedSchools = rejected,
            activeSchools = activeSchools,
            suspendedSchools = suspended,
            totalStudents = students.size,
            totalTeachers = teachers.size,
            activeSubscriptions = activeSubs,
            expiredSubscriptions = expiredSubs,
            trialSubscriptions = trialSubs,
            mrrInr = mrr,
            annualRevenueInr = mrr * 12L,
            totalPaymentsInr = totalPayments
        )
    }

    fun computeSchoolAdminKpis(
        students: List<Student>,
        teachers: List<Teacher>,
        members: List<SchoolMembership>,
        attendance: List<AttendanceRecord>,
        fees: List<FeeRecord>,
        todayDateKey: String
    ): SchoolAdminKpis {
        val activeStaffMembers = members.count {
            it.status == MembershipStatus.ACTIVE.name &&
                it.role in listOf(
                    UserRole.SCHOOL_ADMIN.name,
                    UserRole.PRINCIPAL.name,
                    UserRole.ACCOUNTANT.name,
                    UserRole.TEACHER.name
                )
        }
        val distinctClasses = students
            .map { "${it.className.trim()}-${it.section.trim()}" }
            .filter { it.isNotBlank() && it != "-" }
            .toSet()
            .size
        val todaysAttendance = attendance.filter { it.dateKey == todayDateKey }
        val present = todaysAttendance.count {
            it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name
        }
        val absent = todaysAttendance.count { it.status == AttendanceStatus.ABSENT.name }
        val collected = fees.sumOf { it.effectivePaidAmountInr }
        val pending = fees.sumOf { it.pendingAmountInr }
        return SchoolAdminKpis(
            totalStudents = students.size,
            totalTeachers = teachers.size,
            totalStaff = (teachers.size + activeStaffMembers).coerceAtLeast(teachers.size),
            totalClasses = distinctClasses,
            todaysPresent = present,
            todaysAbsent = absent,
            feesCollectedInr = collected,
            pendingFeesInr = pending,
            upcomingExaminations = 0
        )
    }

    fun filterSchools(
        schools: List<School>,
        query: String,
        stateFilter: String = "ALL",
        districtFilter: String = "ALL",
        verificationFilter: String = "ALL",
        subscriptionFilter: String = "ALL",
        institutionTypeFilter: String = "ALL"
    ): List<School> {
        val cleanQuery = query.trim()
        return schools.filter { school ->
            val matchesQuery = cleanQuery.isBlank() ||
                school.schoolName.contains(cleanQuery, ignoreCase = true) ||
                school.registrationNumber.contains(cleanQuery, ignoreCase = true) ||
                school.institutionCode.contains(cleanQuery, ignoreCase = true) ||
                school.district.contains(cleanQuery, ignoreCase = true) ||
                school.state.contains(cleanQuery, ignoreCase = true) ||
                school.principalName.contains(cleanQuery, ignoreCase = true)
            val matchesState = stateFilter == "ALL" || school.state.equals(stateFilter, ignoreCase = true)
            val matchesDistrict = districtFilter == "ALL" || school.district.equals(districtFilter, ignoreCase = true)
            val matchesVerification = verificationFilter == "ALL" || school.verificationStatus == verificationFilter
            val matchesSubscription = subscriptionFilter == "ALL" || school.subscriptionStatus == subscriptionFilter
            val matchesType = institutionTypeFilter == "ALL" || school.institutionType.equals(institutionTypeFilter, ignoreCase = true)
            matchesQuery && matchesState && matchesDistrict && matchesVerification && matchesSubscription && matchesType
        }
    }

    fun <T> paginateList(items: List<T>, pageIndex: Int, pageSize: Int = 8): List<T> {
        if (items.isEmpty() || pageSize <= 0) return emptyList()
        val totalPages = ((items.size - 1) / pageSize) + 1
        val safePage = pageIndex.coerceIn(0, totalPages - 1)
        val from = safePage * pageSize
        val to = (from + pageSize).coerceAtMost(items.size)
        return items.subList(from, to)
    }

    fun formatResolutionDuration(createdSeconds: Long?, resolvedSeconds: Long?): String {
        if (createdSeconds == null || resolvedSeconds == null || resolvedSeconds < createdSeconds) return "—"
        val diffSeconds = resolvedSeconds - createdSeconds
        val hours = diffSeconds / 3600L
        val mins = (diffSeconds % 3600L) / 60L
        return when {
            hours >= 24L -> "${hours / 24L}d ${hours % 24L}h"
            hours > 0L -> "${hours}h ${mins}m"
            else -> "${mins.coerceAtLeast(1L)}m"
        }
    }
}

data class SavedSchoolTenant(
    val schoolId: String,
    val schoolName: String,
    val joinCode: String,
    val roleName: String,
    val credentialId: String = ""
)

sealed interface PendingAuthAction {
    data object DirectSignIn : PendingAuthAction
    data class SignInToSchool(
        val joinCode: String,
        val role: UserRole,
        val credentialId: String
    ) : PendingAuthAction
    data class RegisterWithSchool(
        val fullName: String,
        val joinCode: String,
        val role: UserRole,
        val credentialId: String,
        val contactPhone: String
    ) : PendingAuthAction
    data class StartNewSchoolRegistration(
        val schoolName: String,
        val principalName: String,
        val institutionType: InstitutionType = InstitutionType.SCHOOL
    ) : PendingAuthAction
    data class ClaimGeneratedAccount(
        val generatedId: String,
        val activationCode: String,
        val expectedRole: UserRole? = null
    ) : PendingAuthAction
}

object TenantAuthValidator {
    private val JOIN_CODE_REGEX = Regex("^[A-Z0-9_\\-]{4,24}$")

    fun normalizeJoinCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "")

    fun isValidJoinCode(raw: String): Boolean =
        JOIN_CODE_REGEX.matches(normalizeJoinCode(raw))

    fun sanitizeJoinRole(role: UserRole): UserRole = when (role) {
        UserRole.SUPER_ADMIN, UserRole.SCHOOL_OWNER -> UserRole.TEACHER
        else -> role
    }

    fun validateSignInCredentials(
        joinCode: String,
        credentialId: String,
        isHindi: Boolean
    ): String? {
        if (!isValidJoinCode(joinCode)) {
            return if (isHindi) "कृपया मान्य स्कूल कोड दर्ज करें (4-24 अक्षर/अंक)।"
            else "Please enter a valid School Join Code (4-24 alphanumeric characters)."
        }
        if (credentialId.trim().length > 60) {
            return if (isHindi) "स्कूल आईडी 60 अक्षरों से कम होनी चाहिए।"
            else "Campus Credential ID must be 60 characters or fewer."
        }
        return null
    }

    fun validateRegistrationCredentials(
        fullName: String,
        joinCode: String,
        credentialId: String,
        contactPhone: String,
        dpdpAccepted: Boolean,
        isHindi: Boolean
    ): String? {
        if (fullName.trim().length !in 2..80) {
            return if (isHindi) "कृपया अपना पूरा नाम दर्ज करें (कम से कम 2 अक्षर)।"
            else "Please enter your full name (2-80 characters)."
        }
        if (!isValidJoinCode(joinCode)) {
            return if (isHindi) "कृपया मान्य स्कूल कोड दर्ज करें (जैसे BVM101)।"
            else "Please enter a valid School Join Code (e.g. BVM101)."
        }
        if (credentialId.trim().length !in 2..60) {
            return if (isHindi) "कृपया अपनी स्कूल आईडी (कर्मचारी / प्रवेश संख्या) दर्ज करें।"
            else "Please enter your School Credential ID (Employee Code / Admission No)."
        }
        if (contactPhone.trim().isNotEmpty() && contactPhone.trim().length !in 7..20) {
            return if (isHindi) "कृपया मान्य संपर्क फ़ोन नंबर दर्ज करें (7-20 अंक)।"
            else "Please enter a valid contact phone number (7-20 digits)."
        }
        if (!dpdpAccepted) {
            return if (isHindi) "कृपया आगे बढ़ने के लिए DPDP डेटा सहमति स्वीकार करें।"
            else "Please accept the DPDP Act 2023 consent checkbox to continue."
        }
        return null
    }
}

