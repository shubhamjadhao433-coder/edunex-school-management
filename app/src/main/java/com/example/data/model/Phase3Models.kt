package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class StaffCategory(val titleEn: String, val titleHi: String) {
    ACCOUNTANT("Accountant", "लेखाकार"),
    RECEPTIONIST("Receptionist", "रिसेप्शनिस्ट"),
    LIBRARIAN("Librarian", "पुस्तकालयाध्यक्ष"),
    TRANSPORT_STAFF("Transport Staff", "परिवहन कर्मचारी"),
    OFFICE_STAFF("Office Staff", "कार्यालय कर्मचारी"),
    SECURITY_STAFF("Security Staff", "सुरक्षा कर्मचारी"),
    OTHER("Other Staff", "अन्य कर्मचारी");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): StaffCategory =
            entries.firstOrNull { it.name == raw } ?: OFFICE_STAFF
    }
}

enum class ParentLinkStatus(val titleEn: String, val titleHi: String) {
    PENDING("Pending", "लंबित"),
    VERIFIED("Verified", "सत्यापित"),
    REVOKED("Revoked", "निरस्त");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): ParentLinkStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AcademicsSubTab(val titleEn: String, val titleHi: String) {
    CLASSES("Classes", "कक्षाएँ"),
    SECTIONS("Sections", "वर्ग"),
    ACADEMIC_YEARS("Academic Years", "शैक्षणिक वर्ष"),
    SUBJECTS("Subjects", "विषय"),
    PROMOTIONS("Promote & Transfer", "पदोन्नति व स्थानांतरण");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
}

enum class StudentProfileTab(val titleEn: String, val titleHi: String) {
    OVERVIEW("Overview", "सारांश"),
    PERSONAL("Personal Info", "व्यक्तिगत"),
    PARENTS("Parent Info", "अभिभावक"),
    ACADEMIC("Academic", "शैक्षणिक"),
    ATTENDANCE("Attendance", "उपस्थिति"),
    FEES("Fee History", "फीस इतिहास"),
    EXAMS("Examinations", "परीक्षा"),
    DOCUMENTS("Documents", "दस्तावेज़"),
    ACTIVITY("Activity", "गतिविधियाँ");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
}

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val employeeCode: String = "",
    val fullName: String = "",
    val category: String = StaffCategory.OFFICE_STAFF.name,
    val department: String = "Administration",
    val designation: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val joiningDate: String = "",
    val photoName: String? = null,
    val photoUri: String? = null,
    val monthlySalaryInr: Long = 0L,
    val staffUid: String? = null,
    val status: String = "ACTIVE",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AcademicYear(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val name: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val isCurrent: Boolean = false,
    val status: String = "ACTIVE",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectItem(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val name: String = "",
    val code: String = "",
    val department: String = "Academics",
    val description: String = "",
    val status: String = "ACTIVE",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val academicYearId: String = "",
    val academicYearName: String = "",
    val name: String = "",
    val code: String = "",
    val classTeacherId: String? = null,
    val classTeacherName: String = "",
    val capacity: Long = 40L,
    val subjectIds: List<String> = emptyList(),
    val subjectNames: List<String> = emptyList(),
    val status: String = "ACTIVE",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClassSection(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val classId: String = "",
    val className: String = "",
    val academicYearId: String = "",
    val academicYearName: String = "",
    val name: String = "",
    val normalizedName: String = "",
    val classTeacherId: String? = null,
    val classTeacherName: String = "",
    val capacity: Long = 40L,
    val status: String = "ACTIVE",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentEnrollment(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val studentId: String = "",
    val studentName: String = "",
    val admissionNo: String = "",
    val academicYearId: String = "",
    val academicYearName: String = "",
    val classId: String = "",
    val className: String = "",
    val sectionId: String = "",
    val sectionName: String = "",
    val rollNumber: Long = 1L,
    val status: String = "ENROLLED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeacherSubjectAssignment(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val teacherId: String = "",
    val teacherName: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val classId: String = "",
    val className: String = "",
    val sectionName: String = "",
    val academicYearId: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeacherClassAssignment(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val teacherId: String = "",
    val teacherName: String = "",
    val classId: String = "",
    val className: String = "",
    val sectionId: String = "",
    val sectionName: String = "",
    val academicYearId: String = "",
    val isClassTeacher: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ParentProfile(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val parentUid: String? = null,
    val fullName: String = "",
    val phone: String = "",
    val secondaryPhone: String? = null,
    val email: String = "",
    val secondaryGuardianName: String? = null,
    val secondaryGuardianPhone: String? = null,
    val address: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ParentStudentLink(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val parentId: String = "",
    val parentUid: String? = null,
    val parentName: String = "",
    val parentPhone: String = "",
    val parentEmail: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val admissionNo: String = "",
    val className: String = "",
    val section: String = "",
    val relationship: String = "Parent",
    val isPrimaryGuardian: Boolean = true,
    val inviteCode: String = "",
    val status: String = ParentLinkStatus.PENDING.name,
    val verifiedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentMedicalNote(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val allergies: String = "",
    val conditions: String = "",
    val emergencyInstructions: String = "",
    val doctorContact: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonDocument(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val personType: String = "STUDENT",
    val ownerEntityId: String = "",
    val ownerName: String = "",
    val category: String = "Identity",
    val fileName: String = "",
    val fileUri: String? = null,
    val restrictedAccess: Boolean = false,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentTransferRecord(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val studentId: String = "",
    val studentName: String = "",
    val admissionNo: String = "",
    val academicYearId: String = "",
    val previousClass: String = "",
    val previousSection: String = "",
    val newClass: String = "",
    val newSection: String = "",
    val transferType: String = "SECTION_TRANSFER",
    val transferDate: String = "",
    val reason: String = "",
    val authorizedByUid: String = "",
    val authorizedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentPromotionRecord(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val studentId: String = "",
    val studentName: String = "",
    val admissionNo: String = "",
    val fromAcademicYearId: String = "",
    val fromAcademicYearName: String = "",
    val toAcademicYearId: String = "",
    val toAcademicYearName: String = "",
    val fromClass: String = "",
    val fromSection: String = "",
    val toClass: String = "",
    val toSection: String = "",
    val promotionDate: String = "",
    val promotedByUid: String = "",
    val promotedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IdCardRecord(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val personType: String = "STUDENT",
    val personId: String = "",
    val personName: String = "",
    val identifierCode: String = "",
    val subtitle: String = "",
    val academicYear: String = "",
    val cardSerial: String = "",
    val contactPhone: String = "",
    val issuedByName: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PromotionPreviewItem(
    val student: Student,
    val alreadyEnrolledInTargetYear: Boolean,
    val fromLabel: String,
    val toLabel: String
)

data class StudentDashboardMetrics(
    val totalStudents: Int,
    val activeStudents: Int,
    val newAdmissions: Int,
    val inactiveOrArchivedStudents: Int,
    val byClass: List<Pair<String, Int>>,
    val recentAdmissions: List<Student>
)

data class TeacherDashboardMetrics(
    val totalTeachers: Int,
    val activeTeachers: Int,
    val onLeaveOrInactive: Int,
    val byDepartment: List<Pair<String, Int>>,
    val recentlyAdded: List<Teacher>
)

object Phase3Permissions {
    private val ADMIN_ROLES = setOf(
        UserRole.SUPER_ADMIN,
        UserRole.SCHOOL_OWNER,
        UserRole.SCHOOL_ADMIN,
        UserRole.COLLEGE_ADMIN,
        UserRole.PRINCIPAL
    )

    fun canManageStudents(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canAdmitOrEditStudents(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canArchiveOrTransferStudents(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canPromoteStudents(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canViewMedicalNotes(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canEditMedicalNotes(role: UserRole): Boolean = role in ADMIN_ROLES

    fun canManageTeachers(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canViewSensitiveSalaryData(role: UserRole): Boolean =
        role in ADMIN_ROLES || role == UserRole.ACCOUNTANT

    fun canManageStaff(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canViewStaffDirectory(role: UserRole): Boolean =
        role in ADMIN_ROLES || role == UserRole.ACCOUNTANT

    fun canManageAcademicStructure(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canManageParentLinks(role: UserRole): Boolean = role in ADMIN_ROLES
    fun canExportAuthorizedRecords(role: UserRole): Boolean =
        role in ADMIN_ROLES || role == UserRole.ACCOUNTANT

    fun canAccessRestrictedDocuments(role: UserRole): Boolean = role in ADMIN_ROLES
}

object Phase3Validator {
    fun normalizeKey(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')

    fun isAdmissionNoUnique(
        admissionNo: String,
        students: List<Student>,
        excludeStudentId: String? = null
    ): Boolean {
        val clean = admissionNo.trim()
        if (clean.isEmpty()) return false
        return students.none {
            it.id != excludeStudentId && it.admissionNo.trim().equals(clean, ignoreCase = true)
        }
    }

    fun isEmployeeCodeUnique(
        employeeCode: String,
        teachers: List<Teacher>,
        staff: List<StaffMember>,
        excludeId: String? = null
    ): Boolean {
        val clean = employeeCode.trim()
        if (clean.isEmpty()) return false
        val dupTeacher = teachers.any {
            it.id != excludeId && it.employeeCode.trim().equals(clean, ignoreCase = true)
        }
        val dupStaff = staff.any {
            it.id != excludeId && it.employeeCode.trim().equals(clean, ignoreCase = true)
        }
        return !dupTeacher && !dupStaff
    }

    fun isSectionNameUnique(
        classId: String,
        academicYearId: String,
        sectionName: String,
        sections: List<ClassSection>,
        excludeSectionId: String? = null
    ): Boolean {
        val normalized = normalizeKey(sectionName)
        if (normalized.isEmpty()) return false
        return sections.none {
            it.id != excludeSectionId &&
                !it.archived &&
                it.classId == classId &&
                it.academicYearId == academicYearId &&
                normalizeKey(it.name) == normalized
        }
    }

    fun hasOverlappingAcademicYear(
        startDate: String,
        endDate: String,
        existingYears: List<AcademicYear>,
        excludeYearId: String? = null
    ): Boolean {
        val s = startDate.trim()
        val e = endDate.trim()
        if (s.length < 10 || e.length < 10 || s > e) return true
        return existingYears
            .filter { it.id != excludeYearId && !it.archived && it.status != "ARCHIVED" }
            .any { other ->
                val os = other.startDate.trim()
                val oe = other.endDate.trim()
                os.length >= 10 && oe.length >= 10 && s <= oe && os <= e
            }
    }

    fun deterministicSectionId(classId: String, sectionName: String): String =
        "${classId}_${normalizeKey(sectionName)}"

    fun deterministicEnrollmentId(studentId: String, academicYearId: String): String =
        "${studentId}_${academicYearId}"

    fun deterministicParentLinkId(parentId: String, studentId: String): String =
        "${parentId}_${studentId}"

    fun buildPromotionPreview(
        selectedStudents: List<Student>,
        enrollments: List<StudentEnrollment>,
        targetAcademicYearId: String,
        targetClassName: String,
        targetSection: String
    ): List<PromotionPreviewItem> {
        val existingSet = enrollments
            .filter { it.academicYearId == targetAcademicYearId && it.status == "ENROLLED" }
            .map { it.studentId }
            .toSet()
        return selectedStudents.map { student ->
            PromotionPreviewItem(
                student = student,
                alreadyEnrolledInTargetYear = student.id in existingSet,
                fromLabel = "${student.className}-${student.section}",
                toLabel = "$targetClassName-$targetSection"
            )
        }
    }

    fun countVerifiedParentsForStudent(
        studentId: String,
        links: List<ParentStudentLink>
    ): Int = links.count {
        it.studentId == studentId && it.status != ParentLinkStatus.REVOKED.name
    }

    fun validateStudentInput(
        admissionNo: String,
        fullName: String,
        className: String,
        section: String,
        rollNumber: Long,
        parentName: String,
        parentPhone: String,
        pinCode: String
    ): String? {
        if (admissionNo.trim().isEmpty() || admissionNo.trim().length > 40) {
            return "Admission number must be 1 to 40 characters."
        }
        if (fullName.trim().length !in 2..80) {
            return "Student full name must be 2 to 80 characters."
        }
        if (className.trim().isEmpty() || className.trim().length > 30) {
            return "Class name is required (max 30 chars)."
        }
        if (section.trim().isEmpty() || section.trim().length > 10) {
            return "Section is required (max 10 chars)."
        }
        if (rollNumber !in 1L..1000L) {
            return "Roll number must be between 1 and 1000."
        }
        if (parentName.trim().length !in 2..80) {
            return "Parent / guardian name must be 2 to 80 characters."
        }
        if (parentPhone.trim().length !in 7..20) {
            return "Primary parent phone must be 7 to 20 digits."
        }
        if (pinCode.trim().isNotEmpty() && pinCode.trim().length !in 4..10) {
            return "PIN code must be 4 to 10 characters."
        }
        return null
    }
}

object Phase3Analytics {
    fun computeStudentDashboard(
        students: List<Student>,
        recentCutoffPrefix: String = ""
    ): StudentDashboardMetrics {
        val active = students.filter { !it.archived && it.status == "ACTIVE" }
        val inactiveOrArchived = students.filter { it.archived || it.status != "ACTIVE" }
        val newAdm = if (recentCutoffPrefix.isNotBlank()) {
            active.count { it.admissionDate.startsWith(recentCutoffPrefix) }
        } else {
            active.take(5).size
        }
        val byClass = active
            .groupBy { it.className.ifBlank { "Unassigned" } }
            .map { (cls, list) -> cls to list.size }
            .sortedBy { it.first }
        val recent = students
            .filter { !it.archived }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
            .take(5)
        return StudentDashboardMetrics(
            totalStudents = students.count { !it.archived },
            activeStudents = active.size,
            newAdmissions = newAdm,
            inactiveOrArchivedStudents = inactiveOrArchived.size,
            byClass = byClass,
            recentAdmissions = recent
        )
    }

    fun computeTeacherDashboard(teachers: List<Teacher>): TeacherDashboardMetrics {
        val nonArchived = teachers.filter { !it.archived && it.status != "ARCHIVED" }
        val active = nonArchived.count { it.status == "ACTIVE" }
        val inactive = nonArchived.size - active
        val byDept = nonArchived
            .groupBy { it.department.ifBlank { "Academics" } }
            .map { (dept, list) -> dept to list.size }
            .sortedByDescending { it.second }
        val recent = nonArchived
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
            .take(5)
        return TeacherDashboardMetrics(
            totalTeachers = nonArchived.size,
            activeTeachers = active,
            onLeaveOrInactive = inactive,
            byDepartment = byDept,
            recentlyAdded = recent
        )
    }

    fun filterStudents(
        students: List<Student>,
        query: String,
        classFilter: String = "ALL",
        sectionFilter: String = "ALL",
        academicYearFilter: String = "ALL",
        statusFilter: String = "ACTIVE_ONLY"
    ): List<Student> {
        val q = query.trim()
        return students.filter { s ->
            val matchesQ = q.isBlank() ||
                s.fullName.contains(q, ignoreCase = true) ||
                s.admissionNo.contains(q, ignoreCase = true) ||
                s.parentName.contains(q, ignoreCase = true) ||
                s.parentPhone.contains(q, ignoreCase = true) ||
                s.className.contains(q, ignoreCase = true)
            val matchesClass = classFilter == "ALL" || s.className.equals(classFilter, ignoreCase = true)
            val matchesSec = sectionFilter == "ALL" || s.section.equals(sectionFilter, ignoreCase = true)
            val matchesYear = academicYearFilter == "ALL" || s.academicYear == academicYearFilter
            val matchesStatus = when (statusFilter) {
                "ALL" -> true
                "ACTIVE_ONLY" -> !s.archived && s.status == "ACTIVE"
                "ARCHIVED" -> s.archived || s.status == "ARCHIVED"
                else -> s.status == statusFilter
            }
            matchesQ && matchesClass && matchesSec && matchesYear && matchesStatus
        }
    }

    fun filterVerifiedChildrenForParent(
        parentUid: String,
        students: List<Student>,
        links: List<ParentStudentLink>
    ): List<Student> {
        val verifiedStudentIds = links
            .filter { it.parentUid == parentUid && it.status == ParentLinkStatus.VERIFIED.name }
            .map { it.studentId }
            .toSet()
        return students.filter { stu ->
            stu.id in verifiedStudentIds ||
                stu.parentUid == parentUid ||
                parentUid in stu.parentUids
        }
    }

    fun buildStudentsCsv(students: List<Student>): String {
        val header = "AdmissionNo,FullName,Class,Section,RollNo,AcademicYear,ParentName,ParentPhone,Status"
        val rows = students.map { s ->
            listOf(
                s.admissionNo,
                s.fullName,
                s.className,
                s.section,
                s.rollNumber.toString(),
                s.academicYear,
                s.parentName,
                s.parentPhone,
                if (s.archived) "ARCHIVED" else s.status
            ).joinToString(",") { cell ->
                "\"${cell.replace("\"", "\"\"")}\""
            }
        }
        return (listOf(header) + rows).joinToString("\n")
    }
}
