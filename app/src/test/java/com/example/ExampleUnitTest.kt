package com.example

import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.BillingCycle
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.MembershipStatus
import com.example.data.model.PendingAuthAction
import com.example.data.model.Phase2Analytics
import com.example.data.model.SavedSchoolTenant
import com.example.data.model.School
import com.example.data.model.SchoolMembership
import com.example.data.model.SchoolNavSection
import com.example.data.model.Student
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.SubscriptionStatus
import com.example.data.model.Teacher
import com.example.data.model.TenantAuthValidator
import com.example.data.model.TicketStatus
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun feeRecord_calculatesNetPayableSafely() {
        val fee = FeeRecord(
            amountInr = 12000L,
            discountInr = 1500L,
            lateFeeInr = 250L,
            status = FeeStatus.AWAITING_VERIFICATION.name
        )
        assertEquals(10750L, fee.netPayableInr)

        val zeroFloorFee = FeeRecord(amountInr = 500L, discountInr = 900L, lateFeeInr = 0L)
        assertEquals(0L, zeroFloorFee.netPayableInr)
    }

    @Test
    fun subscriptionPlanConfig_resolvesMonthlyAndAnnualPricing() {
        val plan = SubscriptionPlanConfig(
            id = "plan_standard",
            code = "STANDARD",
            nameEn = "Standard Growth",
            monthlyPriceInr = 1999L,
            annualPriceInr = 19990L,
            maxStudents = 1200L,
            maxStaff = 120L,
            active = true
        )
        assertEquals(1999L, plan.priceForCycle(BillingCycle.MONTHLY))
        assertEquals(19990L, plan.priceForCycle(BillingCycle.ANNUAL))
    }

    @Test
    fun schoolAndRoles_parseEnumsSafelyWithDefaults() {
        assertEquals(UserRole.SCHOOL_OWNER, UserRole.fromRaw("UNKNOWN_ROLE"))
        assertEquals(8, UserRole.entries.size)
        assertEquals(VerificationStatus.UNDER_REVIEW, VerificationStatus.fromRaw("UNDER_REVIEW"))
        assertEquals(VerificationStatus.MORE_INFO_REQUIRED, VerificationStatus.fromRaw("MORE_INFO_REQUIRED"))
        assertEquals(VerificationStatus.SUSPENDED, VerificationStatus.fromRaw("SUSPENDED"))
        assertEquals(MembershipStatus.PENDING, MembershipStatus.fromRaw(null))
        assertEquals(5, TicketStatus.entries.size)
        assertEquals(TicketStatus.WAITING_FOR_RESPONSE, TicketStatus.fromRaw("WAITING_FOR_RESPONSE"))
        assertEquals(19, SchoolNavSection.entries.size)

        val school = School(
            schoolName = "Bharat Vidya Mandir",
            dpdpConsentAccepted = true,
            billingCycle = BillingCycle.ANNUAL.name
        )
        assertTrue(school.dpdpConsentAccepted)
        assertFalse(School().dpdpConsentAccepted)
    }

    @Test
    fun phase2Analytics_computesSuperAdminKpisFromRealRecords() {
        val schools = listOf(
            School(
                id = "s1",
                schoolName = "Alpha Public School",
                state = "Maharashtra",
                district = "Pune",
                verificationStatus = VerificationStatus.APPROVED.name,
                subscriptionStatus = SubscriptionStatus.ACTIVE.name,
                monthlyPriceInr = 2500L
            ),
            School(
                id = "s2",
                schoolName = "Beta Academy",
                state = "Delhi",
                district = "South Delhi",
                verificationStatus = VerificationStatus.PENDING.name,
                subscriptionStatus = SubscriptionStatus.TRIAL.name,
                monthlyPriceInr = 1500L
            ),
            School(
                id = "s3",
                schoolName = "Gamma High",
                state = "Maharashtra",
                district = "Nagpur",
                verificationStatus = VerificationStatus.MORE_INFO_REQUIRED.name,
                subscriptionStatus = SubscriptionStatus.TRIAL.name
            ),
            School(
                id = "s4",
                schoolName = "Delta Convent",
                state = "Karnataka",
                district = "Bengaluru",
                verificationStatus = VerificationStatus.REJECTED.name,
                subscriptionStatus = SubscriptionStatus.EXPIRED.name
            ),
            School(
                id = "s5",
                schoolName = "Epsilon Vidyalaya",
                state = "Gujarat",
                district = "Surat",
                verificationStatus = VerificationStatus.SUSPENDED.name,
                subscriptionStatus = SubscriptionStatus.EXPIRED.name
            )
        )
        val students = listOf(Student(id = "st1"), Student(id = "st2"), Student(id = "st3"))
        val teachers = listOf(Teacher(id = "t1"), Teacher(id = "t2"))
        val fees = listOf(
            FeeRecord(amountInr = 5000L, status = FeeStatus.PAID.name),
            FeeRecord(amountInr = 3000L, status = FeeStatus.PENDING.name)
        )

        val kpis = Phase2Analytics.computeSuperAdminKpis(schools, students, teachers, fees)
        assertEquals(5, kpis.totalSchools)
        assertEquals(2, kpis.pendingApplications)
        assertEquals(1, kpis.approvedSchools)
        assertEquals(1, kpis.rejectedSchools)
        assertEquals(1, kpis.activeSchools)
        assertEquals(1, kpis.suspendedSchools)
        assertEquals(3, kpis.totalStudents)
        assertEquals(2, kpis.totalTeachers)
        assertEquals(1, kpis.activeSubscriptions)
        assertEquals(2, kpis.expiredSubscriptions)
        assertEquals(2, kpis.trialSubscriptions)
        assertEquals(2500L, kpis.mrrInr)
        assertEquals(30000L, kpis.annualRevenueInr)
        assertEquals(7500L, kpis.totalPaymentsInr)
    }

    @Test
    fun phase2Analytics_computesSchoolAdminKpisAndFiltersSafely() {
        val today = "2026-11-22"
        val students = listOf(
            Student(id = "st1", className = "10", section = "A"),
            Student(id = "st2", className = "10", section = "A"),
            Student(id = "st3", className = "9", section = "B")
        )
        val teachers = listOf(Teacher(id = "t1"), Teacher(id = "t2"))
        val members = listOf(
            SchoolMembership(role = UserRole.SCHOOL_ADMIN.name, status = MembershipStatus.ACTIVE.name),
            SchoolMembership(role = UserRole.PARENT.name, status = MembershipStatus.ACTIVE.name),
            SchoolMembership(role = UserRole.TEACHER.name, status = MembershipStatus.PENDING.name)
        )
        val attendance = listOf(
            AttendanceRecord(studentId = "st1", dateKey = today, status = AttendanceStatus.PRESENT.name),
            AttendanceRecord(studentId = "st2", dateKey = today, status = AttendanceStatus.LATE.name),
            AttendanceRecord(studentId = "st3", dateKey = today, status = AttendanceStatus.ABSENT.name),
            AttendanceRecord(studentId = "st1", dateKey = "2026-11-21", status = AttendanceStatus.ABSENT.name)
        )
        val fees = listOf(
            FeeRecord(amountInr = 4000L, discountInr = 500L, status = FeeStatus.PAID.name),
            FeeRecord(amountInr = 2000L, lateFeeInr = 100L, status = FeeStatus.PENDING.name)
        )

        val schoolKpis = Phase2Analytics.computeSchoolAdminKpis(students, teachers, members, attendance, fees, today)
        assertEquals(3, schoolKpis.totalStudents)
        assertEquals(2, schoolKpis.totalTeachers)
        assertEquals(3, schoolKpis.totalStaff)
        assertEquals(2, schoolKpis.totalClasses)
        assertEquals(2, schoolKpis.todaysPresent)
        assertEquals(1, schoolKpis.todaysAbsent)
        assertEquals(3500L, schoolKpis.feesCollectedInr)
        assertEquals(2100L, schoolKpis.pendingFeesInr)
        assertEquals(0, schoolKpis.upcomingExaminations)

        val schools = (1..10).map { idx ->
            School(
                id = "id$idx",
                schoolName = "School $idx",
                state = if (idx % 2 == 0) "Maharashtra" else "Karnataka",
                district = if (idx % 2 == 0) "Pune" else "Mysuru",
                verificationStatus = VerificationStatus.APPROVED.name,
                subscriptionStatus = SubscriptionStatus.ACTIVE.name
            )
        }
        val filtered = Phase2Analytics.filterSchools(schools, query = "", stateFilter = "Maharashtra", districtFilter = "Pune")
        assertEquals(5, filtered.size)
        val page1 = Phase2Analytics.paginateList(filtered, pageIndex = 1, pageSize = 3)
        assertEquals(2, page1.size)
        assertEquals("id8", page1.first().id)

        assertEquals("2h 30m", Phase2Analytics.formatResolutionDuration(1000L, 10000L))
        assertEquals("2d 0h", Phase2Analytics.formatResolutionDuration(0L, 172800L))
        assertEquals("—", Phase2Analytics.formatResolutionDuration(1000L, null))
    }

    @Test
    fun tenantAuthValidator_validatesSchoolCredentialsAndSanitizesRoles() {
        assertEquals("BVM101", TenantAuthValidator.normalizeJoinCode("  bvm 101 "))
        assertTrue(TenantAuthValidator.isValidJoinCode("BVM-2026_A"))
        assertFalse(TenantAuthValidator.isValidJoinCode("AB"))
        assertFalse(TenantAuthValidator.isValidJoinCode("BVM@101"))

        assertEquals(UserRole.TEACHER, TenantAuthValidator.sanitizeJoinRole(UserRole.SUPER_ADMIN))
        assertEquals(UserRole.TEACHER, TenantAuthValidator.sanitizeJoinRole(UserRole.SCHOOL_OWNER))
        assertEquals(UserRole.ACCOUNTANT, TenantAuthValidator.sanitizeJoinRole(UserRole.ACCOUNTANT))

        assertNull(TenantAuthValidator.validateSignInCredentials("BVM101", "EMP-104", isHindi = false))
        assertNotNull(TenantAuthValidator.validateSignInCredentials("12", "", isHindi = false))

        assertNull(
            TenantAuthValidator.validateRegistrationCredentials(
                fullName = "Ananya Sharma",
                joinCode = "BVM101",
                credentialId = "EMP-104",
                contactPhone = "+919876543210",
                dpdpAccepted = true,
                isHindi = false
            )
        )
        assertNotNull(
            TenantAuthValidator.validateRegistrationCredentials(
                fullName = "A",
                joinCode = "BVM101",
                credentialId = "EMP-104",
                contactPhone = "",
                dpdpAccepted = true,
                isHindi = false
            )
        )
        assertNotNull(
            TenantAuthValidator.validateRegistrationCredentials(
                fullName = "Ananya Sharma",
                joinCode = "BVM101",
                credentialId = "",
                contactPhone = "9876543210",
                dpdpAccepted = true,
                isHindi = false
            )
        )
        assertNotNull(
            TenantAuthValidator.validateRegistrationCredentials(
                fullName = "Ananya Sharma",
                joinCode = "BVM101",
                credentialId = "EMP-104",
                contactPhone = "9876543210",
                dpdpAccepted = false,
                isHindi = true
            )
        )

        val savedTenant = SavedSchoolTenant(
            schoolId = "school_alpha",
            schoolName = "Bharat Vidya Mandir",
            joinCode = "BVM101",
            roleName = UserRole.TEACHER.name,
            credentialId = "EMP-104"
        )
        assertEquals("EMP-104", savedTenant.credentialId)

        val membership = SchoolMembership(
            memberUid = "u1",
            displayName = "Ananya Sharma",
            credentialId = "EMP-104",
            contactPhone = "+919876543210"
        )
        assertEquals("EMP-104", membership.credentialId)
        assertEquals("+919876543210", membership.contactPhone)

        val action = PendingAuthAction.SignInToSchool("BVM101", UserRole.TEACHER, "EMP-104")
        assertEquals("BVM101", action.joinCode)
    }
}
