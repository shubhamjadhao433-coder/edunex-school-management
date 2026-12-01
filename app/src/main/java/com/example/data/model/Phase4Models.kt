package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AttendanceSession(val titleEn: String, val titleHi: String) {
    DAILY("Full Day", "पूर्ण दिवस"),
    MORNING("Morning", "प्रातः सत्र"),
    AFTERNOON("Afternoon", "अपराह्न सत्र");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): AttendanceSession =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class FeeCategory(val titleEn: String, val titleHi: String) {
    TUITION("Tuition Fee", "शिक्षण शुल्क"),
    ADMISSION("Admission Fee", "प्रवेश शुल्क"),
    EXAMINATION("Examination Fee", "परीक्षा शुल्क"),
    TRANSPORT("Transport Fee", "परिवहन शुल्क"),
    LIBRARY("Library Fee", "पुस्तकालय शुल्क"),
    LAB("Laboratory Fee", "प्रयोगशाला शुल्क"),
    OTHER("Other Fee", "अन्य शुल्क");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): FeeCategory =
            entries.firstOrNull { it.name == raw } ?: TUITION
    }
}

enum class FeeFrequency(val titleEn: String, val titleHi: String) {
    ONE_TIME("One-Time", "एकमुश्त"),
    MONTHLY("Monthly", "मासिक"),
    QUARTERLY("Quarterly", "त्रैमासिक"),
    TERM("Term-Wise", "सत्र अनुसार"),
    ANNUAL("Annual", "वार्षिक");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): FeeFrequency =
            entries.firstOrNull { it.name == raw } ?: TERM
    }
}

enum class PaymentMethodType(val titleEn: String, val titleHi: String) {
    CASH("Cash", "नकद"),
    BANK_TRANSFER("Bank Transfer", "बैंक ट्रांसफर"),
    UPI("UPI", "यूपीआई"),
    CHEQUE("Cheque", "चेक"),
    OTHER("Other", "अन्य");

    fun label(isHindi: Boolean): String = if (isHindi) titleHi else titleEn

    companion object {
        fun fromRaw(raw: String?): PaymentMethodType =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

@Keep
@IgnoreExtraProperties
data class TeacherAttendanceRecord(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val teacherId: String = "",
    val teacherUid: String? = null,
    val teacherName: String = "",
    val employeeCode: String = "",
    val department: String = "",
    val academicYearId: String = "",
    val academicYear: String = "",
    val dateKey: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val checkInTime: String? = null,
    val remarks: String? = null,
    val markedByUid: String = "",
    val markedByName: String = "",
    val correctedByUid: String? = null,
    val correctedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeeStructure(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val academicYearId: String = "",
    val academicYear: String = "",
    val name: String = "",
    val category: String = FeeCategory.TUITION.name,
    val customCategoryName: String? = null,
    val amountInr: Long = 0L,
    val frequency: String = FeeFrequency.TERM.name,
    val applicableClassId: String = "ALL",
    val applicableClassName: String = "All Classes",
    val dueDate: String? = null,
    val description: String? = null,
    val active: Boolean = true,
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeePaymentRecord(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val feeId: String = "",
    val feeTitle: String = "",
    val category: String = FeeCategory.TUITION.name,
    val studentId: String = "",
    val studentName: String = "",
    val admissionNo: String = "",
    val className: String = "",
    val section: String = "",
    val academicYearId: String = "",
    val academicYear: String = "",
    val receiptNumber: String = "",
    val totalInvoiceAmountInr: Long = 0L,
    val amountPaidInr: Long = 0L,
    val remainingBalanceInr: Long = 0L,
    val paymentDate: String = "",
    val paymentMethod: String = PaymentMethodType.CASH.name,
    val customMethodName: String? = null,
    val referenceNumber: String? = null,
    val remarks: String? = null,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val schoolName: String = "",
    val studentUid: String? = null,
    val parentUid: String? = null,
    val parentUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AttendanceSummaryStats(
    val totalDays: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val lateCount: Int = 0,
    val leaveCount: Int = 0,
    val percentage: Double = 0.0
)

data class StudentAttendanceReportRow(
    val studentId: String,
    val studentName: String,
    val admissionNo: String,
    val className: String,
    val section: String,
    val stats: AttendanceSummaryStats
)

data class ClassAttendanceReportRow(
    val className: String,
    val section: String,
    val studentCount: Int,
    val stats: AttendanceSummaryStats
)

data class TeacherAttendanceReportRow(
    val teacherId: String,
    val teacherName: String,
    val employeeCode: String,
    val department: String,
    val stats: AttendanceSummaryStats
)

data class StudentFeeSummaryRow(
    val studentId: String,
    val studentName: String,
    val className: String,
    val invoiceCount: Int,
    val totalBilledInr: Long,
    val totalPaidInr: Long,
    val totalPendingInr: Long,
    val overdueCount: Int
)

data class ClassFeeSummaryRow(
    val className: String,
    val invoiceCount: Int,
    val totalBilledInr: Long,
    val totalDiscountInr: Long,
    val totalLateFeeInr: Long,
    val totalPaidInr: Long,
    val totalPendingInr: Long,
    val overdueCount: Int
)

object Phase4Permissions {
    private val LEADERSHIP_ROLES = setOf(
        UserRole.SUPER_ADMIN,
        UserRole.SCHOOL_OWNER,
        UserRole.SCHOOL_ADMIN,
        UserRole.COLLEGE_ADMIN,
        UserRole.PRINCIPAL
    )

    private val FINANCE_ROLES = setOf(
        UserRole.SUPER_ADMIN,
        UserRole.SCHOOL_OWNER,
        UserRole.SCHOOL_ADMIN,
        UserRole.COLLEGE_ADMIN,
        UserRole.PRINCIPAL,
        UserRole.ACCOUNTANT
    )

    fun canManageAllStudentAttendance(role: UserRole): Boolean = role in LEADERSHIP_ROLES

    fun canMarkStudentAttendance(role: UserRole): Boolean =
        role in LEADERSHIP_ROLES || role == UserRole.TEACHER

    fun canViewStudentAttendanceReports(role: UserRole): Boolean =
        role in LEADERSHIP_ROLES || role == UserRole.TEACHER

    fun canManageTeacherAttendance(role: UserRole): Boolean = role in LEADERSHIP_ROLES

    fun canViewOwnTeacherAttendance(role: UserRole): Boolean =
        role in LEADERSHIP_ROLES || role == UserRole.TEACHER

    fun canManageFees(role: UserRole): Boolean = role in FINANCE_ROLES

    fun canSubmitParentPaymentRef(role: UserRole): Boolean = role == UserRole.PARENT

    fun filterStudentsForTeacher(
        role: UserRole,
        uid: String,
        students: List<Student>,
        teachers: List<Teacher>,
        assignments: List<TeacherClassAssignment>
    ): List<Student> {
        if (role in LEADERSHIP_ROLES) return students.filter { !it.archived && it.status == "ACTIVE" }
        if (role != UserRole.TEACHER) return emptyList()

        val activeStudents = students.filter { !it.archived && it.status == "ACTIVE" }
        val myTeacher = teachers.firstOrNull { it.teacherUid == uid }
        if (myTeacher == null) return emptyList()

        val myAssignments = assignments.filter { it.teacherId == myTeacher.id && it.status == "ACTIVE" }
        val assignedPairs = myAssignments.map {
            it.className.trim().lowercase(Locale.ROOT) to it.sectionName.trim().lowercase(Locale.ROOT)
        }.toSet()
        val rawTokens = myTeacher.assignedClasses
            .split(",", ";", "|")
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }

        return activeStudents.filter { student ->
            val clsLower = student.className.trim().lowercase(Locale.ROOT)
            val secLower = student.section.trim().lowercase(Locale.ROOT)
            val pairMatch = assignedPairs.any { (aCls, aSec) ->
                aCls == clsLower && (aSec.isEmpty() || aSec == secLower)
            }
            val tokenMatch = rawTokens.any { token ->
                token == "$clsLower-$secLower" ||
                    token == "$clsLower $secLower" ||
                    token == clsLower ||
                    (clsLower.startsWith("class ") && token == "${clsLower.removePrefix("class ").trim()}-$secLower")
            }
            pairMatch || tokenMatch
        }
    }
}

object Phase4Validator {
    fun deterministicStudentAttendanceId(
        studentId: String,
        academicYearId: String,
        dateKey: String,
        session: AttendanceSession
    ): String {
        val cleanYear = academicYearId.ifBlank { "default" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val cleanDate = dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return "${studentId}_${cleanYear}_${cleanDate}_${session.name}"
    }

    fun deterministicTeacherAttendanceId(
        teacherId: String,
        academicYearId: String,
        dateKey: String
    ): String {
        val cleanYear = academicYearId.ifBlank { "default" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val cleanDate = dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return "${teacherId}_${cleanYear}_${cleanDate}"
    }

    fun deterministicFeeInvoiceId(
        studentId: String,
        feeStructureId: String,
        academicYearId: String
    ): String {
        val cleanYear = academicYearId.ifBlank { "default" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return "${studentId}_${feeStructureId}_${cleanYear}"
    }

    fun generateReceiptNumber(dateKey: String = SimpleDateFormat("yyMMdd", Locale.ROOT).format(Date())): String {
        val compactDate = dateKey.replace("-", "").takeLast(6).padStart(6, '0')
        val suffix = (100000..999999).random()
        return "RCP-$compactDate-$suffix"
    }

    fun validatePaymentAmount(amountPaidInr: Long, remainingBalanceInr: Long): String? {
        if (remainingBalanceInr <= 0L) return "This invoice is already fully paid."
        if (amountPaidInr <= 0L) return "Payment amount must be greater than ₹0."
        if (amountPaidInr > remainingBalanceInr) {
            return "Payment amount (₹$amountPaidInr) cannot exceed remaining balance (₹$remainingBalanceInr)."
        }
        return null
    }

    fun isInvoiceOverdue(fee: FeeRecord, todayKey: String): Boolean {
        if (fee.status == FeeStatus.PAID.name || fee.pendingAmountInr <= 0L) return false
        val due = fee.dueDate.trim()
        return due.length >= 10 && due < todayKey
    }
}

object Phase4Analytics {
    fun computeStatsFromStatuses(statuses: List<String>): AttendanceSummaryStats {
        if (statuses.isEmpty()) return AttendanceSummaryStats()
        val present = statuses.count { it == AttendanceStatus.PRESENT.name }
        val absent = statuses.count { it == AttendanceStatus.ABSENT.name }
        val late = statuses.count { it == AttendanceStatus.LATE.name }
        val leave = statuses.count { it == AttendanceStatus.LEAVE.name }
        val attended = present + late
        val pct = (attended.toDouble() * 100.0) / statuses.size.toDouble()
        return AttendanceSummaryStats(
            totalDays = statuses.size,
            presentCount = present,
            absentCount = absent,
            lateCount = late,
            leaveCount = leave,
            percentage = kotlin.math.round(pct * 10.0) / 10.0
        )
    }

    fun buildStudentAttendanceReport(
        students: List<Student>,
        records: List<AttendanceRecord>,
        monthPrefix: String? = null
    ): List<StudentAttendanceReportRow> {
        val filtered = if (monthPrefix.isNullOrBlank()) records else records.filter { it.dateKey.startsWith(monthPrefix) }
        val byStudent = filtered.groupBy { it.studentId }
        return students.filter { !it.archived }.map { stu ->
            val recs = byStudent[stu.id].orEmpty()
            StudentAttendanceReportRow(
                studentId = stu.id,
                studentName = stu.fullName,
                admissionNo = stu.admissionNo,
                className = stu.className,
                section = stu.section,
                stats = computeStatsFromStatuses(recs.map { it.status })
            )
        }.sortedWith(compareBy({ it.className }, { it.section }, { it.studentName }))
    }

    fun buildClassAttendanceReport(
        records: List<AttendanceRecord>,
        monthPrefix: String? = null
    ): List<ClassAttendanceReportRow> {
        val filtered = if (monthPrefix.isNullOrBlank()) records else records.filter { it.dateKey.startsWith(monthPrefix) }
        return filtered
            .groupBy { it.className.ifBlank { "Unassigned" } to it.section.ifBlank { "A" } }
            .map { (key, list) ->
                ClassAttendanceReportRow(
                    className = key.first,
                    section = key.second,
                    studentCount = list.map { it.studentId }.distinct().size,
                    stats = computeStatsFromStatuses(list.map { it.status })
                )
            }
            .sortedWith(compareBy({ it.className }, { it.section }))
    }

    fun buildTeacherAttendanceReport(
        teachers: List<Teacher>,
        records: List<TeacherAttendanceRecord>,
        monthPrefix: String? = null
    ): List<TeacherAttendanceReportRow> {
        val filtered = if (monthPrefix.isNullOrBlank()) records else records.filter { it.dateKey.startsWith(monthPrefix) }
        val byTeacher = filtered.groupBy { it.teacherId }
        return teachers.filter { !it.archived }.map { tch ->
            val recs = byTeacher[tch.id].orEmpty()
            TeacherAttendanceReportRow(
                teacherId = tch.id,
                teacherName = tch.fullName,
                employeeCode = tch.employeeCode,
                department = tch.department,
                stats = computeStatsFromStatuses(recs.map { it.status })
            )
        }.sortedBy { it.teacherName }
    }

    fun buildStudentFeeSummary(
        fees: List<FeeRecord>,
        todayKey: String
    ): List<StudentFeeSummaryRow> {
        return fees
            .groupBy { it.studentId }
            .map { (stuId, list) ->
                val first = list.first()
                StudentFeeSummaryRow(
                    studentId = stuId,
                    studentName = first.studentName,
                    className = first.className,
                    invoiceCount = list.size,
                    totalBilledInr = list.sumOf { it.netPayableInr },
                    totalPaidInr = list.sumOf { it.effectivePaidAmountInr },
                    totalPendingInr = list.sumOf { it.pendingAmountInr },
                    overdueCount = list.count { Phase4Validator.isInvoiceOverdue(it, todayKey) }
                )
            }
            .sortedByDescending { it.totalPendingInr }
    }

    fun buildClassFeeSummary(
        fees: List<FeeRecord>,
        todayKey: String
    ): List<ClassFeeSummaryRow> {
        return fees
            .groupBy { it.className.ifBlank { "Unassigned" } }
            .map { (cls, list) ->
                ClassFeeSummaryRow(
                    className = cls,
                    invoiceCount = list.size,
                    totalBilledInr = list.sumOf { it.netPayableInr },
                    totalDiscountInr = list.sumOf { it.discountInr },
                    totalLateFeeInr = list.sumOf { it.lateFeeInr },
                    totalPaidInr = list.sumOf { it.effectivePaidAmountInr },
                    totalPendingInr = list.sumOf { it.pendingAmountInr },
                    overdueCount = list.count { Phase4Validator.isInvoiceOverdue(it, todayKey) }
                )
            }
            .sortedBy { it.className }
    }

    fun buildAttendanceReportCsv(rows: List<StudentAttendanceReportRow>): String {
        val header = "AdmissionNo,StudentName,Class,Section,TotalDays,Present,Absent,Late,Leave,Percentage"
        val body = rows.map { r ->
            listOf(
                r.admissionNo,
                r.studentName,
                r.className,
                r.section,
                r.stats.totalDays.toString(),
                r.stats.presentCount.toString(),
                r.stats.absentCount.toString(),
                r.stats.lateCount.toString(),
                r.stats.leaveCount.toString(),
                "${r.stats.percentage}%"
            ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
        }
        return (listOf(header) + body).joinToString("\n")
    }

    fun buildFeeReportCsv(rows: List<ClassFeeSummaryRow>): String {
        val header = "Class,Invoices,TotalBilledINR,DiscountsINR,LateFeesINR,CollectedINR,PendingINR,OverdueInvoices"
        val body = rows.map { r ->
            listOf(
                r.className,
                r.invoiceCount.toString(),
                r.totalBilledInr.toString(),
                r.totalDiscountInr.toString(),
                r.totalLateFeeInr.toString(),
                r.totalPaidInr.toString(),
                r.totalPendingInr.toString(),
                r.overdueCount.toString()
            ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
        }
        return (listOf(header) + body).joinToString("\n")
    }
}
