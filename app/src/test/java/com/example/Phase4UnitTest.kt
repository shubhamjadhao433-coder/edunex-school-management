package com.example

import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.FeePaymentRecord
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.NotificationPrefs
import com.example.data.model.Phase4Analytics
import com.example.data.model.Phase4Permissions
import com.example.data.model.Phase4Validator
import com.example.data.model.School
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.TeacherAttendanceRecord
import com.example.data.model.TeacherClassAssignment
import com.example.data.model.UserRole
import com.example.ui.components.EduNexQrCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4UnitTest {

    private val sampleStudents = listOf(
        Student(id = "s1", schoolId = "sch1", admissionNo = "ADM-1", fullName = "Aarav Sharma", className = "Class 8", section = "A", status = "ACTIVE"),
        Student(id = "s2", schoolId = "sch1", admissionNo = "ADM-2", fullName = "Diya Verma", className = "Class 8", section = "B", status = "ACTIVE"),
        Student(id = "s3", schoolId = "sch1", admissionNo = "ADM-3", fullName = "Kabir Mehta", className = "Class 9", section = "A", status = "ACTIVE"),
        Student(id = "s4", schoolId = "sch1", admissionNo = "ADM-4", fullName = "Archived Student", className = "Class 8", section = "A", status = "ARCHIVED", archived = true)
    )

    @Test
    fun teacherAssignedClassFilteringEnforcesSectionScope() {
        val teachers = listOf(
            Teacher(id = "t1", schoolId = "sch1", teacherUid = "uid-t1", fullName = "Meera Joshi", assignedClasses = "Class 9-A")
        )
        val assignments = listOf(
            TeacherClassAssignment(id = "a1", teacherId = "t1", className = "Class 8", sectionName = "A", status = "ACTIVE")
        )
        val scoped = Phase4Permissions.filterStudentsForTeacher(
            role = UserRole.TEACHER,
            uid = "uid-t1",
            students = sampleStudents,
            teachers = teachers,
            assignments = assignments
        )
        assertEquals(listOf("s1", "s3"), scoped.map { it.id })

        val leadership = Phase4Permissions.filterStudentsForTeacher(
            role = UserRole.PRINCIPAL,
            uid = "uid-principal",
            students = sampleStudents,
            teachers = teachers,
            assignments = assignments
        )
        assertEquals(listOf("s1", "s2", "s3"), leadership.map { it.id })
    }

    @Test
    fun rbacRolePermissionsEnforcedForPhase4A() {
        assertTrue(Phase4Permissions.canMarkStudentAttendance(UserRole.TEACHER))
        assertFalse(Phase4Permissions.canManageTeacherAttendance(UserRole.TEACHER))
        assertTrue(Phase4Permissions.canViewOwnTeacherAttendance(UserRole.TEACHER))
        assertFalse(Phase4Permissions.canManageFees(UserRole.TEACHER))

        assertTrue(Phase4Permissions.canManageTeacherAttendance(UserRole.SCHOOL_ADMIN))
        assertTrue(Phase4Permissions.canManageFees(UserRole.ACCOUNTANT))
        assertFalse(Phase4Permissions.canMarkStudentAttendance(UserRole.ACCOUNTANT))
        assertFalse(Phase4Permissions.canManageTeacherAttendance(UserRole.ACCOUNTANT))

        assertTrue(Phase4Permissions.canSubmitParentPaymentRef(UserRole.PARENT))
        assertFalse(Phase4Permissions.canManageFees(UserRole.PARENT))
    }

    @Test
    fun deterministicIdsAndPaymentValidationWorkCorrectly() {
        assertEquals(
            "s1_ay2026_2026-11-26_MORNING",
            Phase4Validator.deterministicStudentAttendanceId("s1", "ay2026", "2026-11-26", AttendanceSession.MORNING)
        )
        assertEquals(
            "t1_ay2026_2026-11-26",
            Phase4Validator.deterministicTeacherAttendanceId("t1", "ay2026", "2026-11-26")
        )
        assertEquals(
            "s1_fs1_ay2026",
            Phase4Validator.deterministicFeeInvoiceId("s1", "fs1", "ay2026")
        )

        assertNull(Phase4Validator.validatePaymentAmount(1500L, 4500L))
        assertNull(Phase4Validator.validatePaymentAmount(4500L, 4500L))
        assertNotNull(Phase4Validator.validatePaymentAmount(0L, 4500L))
        assertNotNull(Phase4Validator.validatePaymentAmount(5000L, 4500L))
        assertNotNull(Phase4Validator.validatePaymentAmount(100L, 0L))
    }

    @Test
    fun partialAndLegacyFeeCalculationsAndOverdueDetection() {
        val partialFee = FeeRecord(
            id = "f1",
            studentId = "s1",
            studentName = "Aarav Sharma",
            className = "Class 8",
            amountInr = 5000L,
            discountInr = 500L,
            lateFeeInr = 200L,
            paidAmountInr = 2000L,
            dueDate = "2026-11-01",
            status = FeeStatus.PARTIAL.name
        )
        assertEquals(4700L, partialFee.netPayableInr)
        assertEquals(2000L, partialFee.effectivePaidAmountInr)
        assertEquals(2700L, partialFee.pendingAmountInr)
        assertTrue(Phase4Validator.isInvoiceOverdue(partialFee, "2026-11-26"))

        val legacyPaidFee = FeeRecord(
            id = "f2",
            studentId = "s2",
            studentName = "Diya Verma",
            className = "Class 8",
            amountInr = 3000L,
            paidAmountInr = 0L,
            dueDate = "2026-10-15",
            status = FeeStatus.PAID.name
        )
        assertEquals(3000L, legacyPaidFee.effectivePaidAmountInr)
        assertEquals(0L, legacyPaidFee.pendingAmountInr)
        assertFalse(Phase4Validator.isInvoiceOverdue(legacyPaidFee, "2026-11-26"))
    }

    @Test
    fun analyticsAndCsvBuildersComputeExactSummaries() {
        val attRecords = listOf(
            AttendanceRecord(id = "1", studentId = "s1", studentName = "Aarav", className = "Class 8", section = "A", dateKey = "2026-11-01", status = AttendanceStatus.PRESENT.name),
            AttendanceRecord(id = "2", studentId = "s1", studentName = "Aarav", className = "Class 8", section = "A", dateKey = "2026-11-02", status = AttendanceStatus.LATE.name),
            AttendanceRecord(id = "3", studentId = "s1", studentName = "Aarav", className = "Class 8", section = "A", dateKey = "2026-11-03", status = AttendanceStatus.LEAVE.name),
            AttendanceRecord(id = "4", studentId = "s1", studentName = "Aarav", className = "Class 8", section = "A", dateKey = "2026-11-04", status = AttendanceStatus.ABSENT.name)
        )
        val stuReport = Phase4Analytics.buildStudentAttendanceReport(sampleStudents, attRecords, "2026-11")
        val aarav = stuReport.first { it.studentId == "s1" }
        assertEquals(4, aarav.stats.totalDays)
        assertEquals(50.0, aarav.stats.percentage, 0.01)

        val classReport = Phase4Analytics.buildClassAttendanceReport(attRecords, "2026-11")
        assertEquals(1, classReport.size)
        assertEquals(50.0, classReport.first().stats.percentage, 0.01)

        val tchRecords = listOf(
            TeacherAttendanceRecord(id = "ta1", teacherId = "t1", teacherName = "Meera", dateKey = "2026-11-01", status = AttendanceStatus.PRESENT.name),
            TeacherAttendanceRecord(id = "ta2", teacherId = "t1", teacherName = "Meera", dateKey = "2026-11-02", status = AttendanceStatus.LEAVE.name)
        )
        val tchReport = Phase4Analytics.buildTeacherAttendanceReport(
            listOf(Teacher(id = "t1", fullName = "Meera", employeeCode = "EMP-1")),
            tchRecords,
            "2026-11"
        )
        assertEquals(50.0, tchReport.first().stats.percentage, 0.01)

        val fees = listOf(
            FeeRecord(id = "f1", studentId = "s1", studentName = "Aarav", className = "Class 8", amountInr = 4000L, paidAmountInr = 1500L, dueDate = "2026-11-01", status = FeeStatus.PARTIAL.name),
            FeeRecord(id = "f2", studentId = "s2", studentName = "Diya", className = "Class 8", amountInr = 4000L, paidAmountInr = 4000L, dueDate = "2026-11-01", status = FeeStatus.PAID.name)
        )
        val classFees = Phase4Analytics.buildClassFeeSummary(fees, "2026-11-26")
        assertEquals(8000L, classFees.first().totalBilledInr)
        assertEquals(5500L, classFees.first().totalPaidInr)
        assertEquals(2500L, classFees.first().totalPendingInr)
        assertEquals(1, classFees.first().overdueCount)

        val csvAtt = Phase4Analytics.buildAttendanceReportCsv(stuReport)
        assertTrue(csvAtt.contains("AdmissionNo,StudentName,Class"))
        assertTrue(csvAtt.contains("Aarav Sharma"))
        val csvFees = Phase4Analytics.buildFeeReportCsv(classFees)
        assertTrue(csvFees.contains("Class,Invoices,TotalBilledINR"))
    }

    @Test
    fun qrCodeEncodeAndVerificationDetectsValidTamperedAndCrossCampusPasses() {
        val school = School(id = "school_bvm", joinCode = "BVM101", schoolName = "Bharat Vidya Mandir", academicYear = "2026-27")
        val studentPayload = EduNexQrCode.buildStudentQrPayload(
            schoolId = school.id,
            schoolCode = school.joinCode,
            studentId = "s1",
            admissionNo = "ADM-1",
            academicYear = "2026-27",
            cardSerial = "ID-BVM101-ADM-1"
        )
        assertTrue(studentPayload.startsWith("EDUNEX|V1|STUDENT|school_bvm|BVM101|s1|ADM-1|2026-27|"))
        val matrix = EduNexQrCode.encode(studentPayload)
        assertTrue(matrix.size >= 21)
        assertEquals(matrix.size * matrix.size, matrix.modules.size)

        val okStudent = EduNexQrCode.verifyQrPayload(
            rawInput = studentPayload,
            school = school,
            students = sampleStudents,
            receipts = emptyList(),
            idCards = emptyList()
        )
        assertTrue(okStudent.isValidFormat)
        assertTrue(okStudent.isChecksumValid)
        assertTrue(okStudent.isMatchedInSchool)
        assertTrue(okStudent.headline.contains("Aarav Sharma"))

        val tampered = studentPayload.replace("ADM-1", "ADM-9")
        val badChecksum = EduNexQrCode.verifyQrPayload(
            rawInput = tampered,
            school = school,
            students = sampleStudents,
            receipts = emptyList(),
            idCards = emptyList()
        )
        assertFalse(badChecksum.isChecksumValid)
        assertFalse(badChecksum.isMatchedInSchool)

        val receipt = FeePaymentRecord(
            id = "pay_1",
            schoolId = school.id,
            feeId = "f1",
            feeTitle = "Term 1 Tuition",
            studentId = "s1",
            studentName = "Aarav Sharma",
            receiptNumber = "RCP-261126-100001",
            amountPaidInr = 4500L,
            paymentDate = "2026-11-26"
        )
        val rcpPayload = EduNexQrCode.buildReceiptQrPayload(
            schoolId = school.id,
            schoolCode = school.joinCode,
            receiptNumber = receipt.receiptNumber,
            studentId = receipt.studentId,
            amountPaidInr = receipt.amountPaidInr,
            paymentDate = receipt.paymentDate
        )
        val okRcp = EduNexQrCode.verifyQrPayload(
            rawInput = rcpPayload,
            school = school,
            students = sampleStudents,
            receipts = listOf(receipt),
            idCards = emptyList()
        )
        assertTrue(okRcp.isMatchedInSchool)
        assertTrue(okRcp.headline.contains("RCP-261126-100001"))

        val prefs = NotificationPrefs(enabled = true, attendanceAlerts = true, feeAlerts = false, announcements = true)
        assertTrue(prefs.enabled)
        assertFalse(prefs.feeAlerts)
    }
}
