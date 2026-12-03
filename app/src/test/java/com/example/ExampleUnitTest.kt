package com.example

import com.example.data.model.AcademicYear
import com.example.data.model.AcademicsSubTab
import com.example.data.model.AccountInviteRecord
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.BillingCycle
import com.example.data.model.ClassSection
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.InstitutionType
import com.example.data.model.MembershipStatus
import com.example.data.model.ParentLinkStatus
import com.example.data.model.ParentStudentLink
import com.example.data.model.PendingAuthAction
import com.example.data.model.Phase2Analytics
import com.example.data.model.Phase3Analytics
import com.example.data.model.Phase3Permissions
import com.example.data.model.Phase3Validator
import com.example.data.model.Phase4bValidator
import com.example.data.model.SavedSchoolTenant
import com.example.data.model.School
import com.example.data.model.SchoolMembership
import com.example.data.model.SchoolNavSection
import com.example.data.model.StaffCategory
import com.example.data.model.StaffMember
import com.example.data.model.Student
import com.example.data.model.StudentEnrollment
import com.example.data.model.StudentProfileTab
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
        assertEquals(9, UserRole.entries.size)
        assertEquals(UserRole.COLLEGE_ADMIN, UserRole.fromRaw("COLLEGE_ADMIN"))
        assertEquals(VerificationStatus.UNDER_REVIEW, VerificationStatus.fromRaw("UNDER_REVIEW"))
        assertEquals(VerificationStatus.MORE_INFO_REQUIRED, VerificationStatus.fromRaw("MORE_INFO_REQUIRED"))
        assertEquals(VerificationStatus.SUSPENDED, VerificationStatus.fromRaw("SUSPENDED"))
        assertEquals(MembershipStatus.PENDING, MembershipStatus.fromRaw(null))
        assertEquals(5, TicketStatus.entries.size)
        assertEquals(TicketStatus.WAITING_FOR_RESPONSE, TicketStatus.fromRaw("WAITING_FOR_RESPONSE"))
        assertEquals(21, SchoolNavSection.entries.size)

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

    @Test
    fun phase3Validators_enforceUniquenessNoOverlapAndDuplicatePromotionProtection() {
        assertEquals(7, StaffCategory.entries.size)
        assertEquals(5, AcademicsSubTab.entries.size)
        assertEquals(9, StudentProfileTab.entries.size)

        val students = listOf(
            Student(id = "s1", admissionNo = "ADM-101", fullName = "Aarav", className = "Class 8", section = "A"),
            Student(id = "s2", admissionNo = "ADM-102", fullName = "Diya", className = "Class 8", section = "B")
        )
        assertFalse(Phase3Validator.isAdmissionNoUnique("adm-101", students))
        assertTrue(Phase3Validator.isAdmissionNoUnique("ADM-101", students, excludeStudentId = "s1"))
        assertTrue(Phase3Validator.isAdmissionNoUnique("ADM-103", students))

        val teachers = listOf(Teacher(id = "t1", employeeCode = "TCH-01"))
        val staff = listOf(StaffMember(id = "st1", employeeCode = "STF-01"))
        assertFalse(Phase3Validator.isEmployeeCodeUnique("tch-01", teachers, staff))
        assertFalse(Phase3Validator.isEmployeeCodeUnique("STF-01", teachers, staff))
        assertTrue(Phase3Validator.isEmployeeCodeUnique("STF-01", teachers, staff, excludeId = "st1"))
        assertTrue(Phase3Validator.isEmployeeCodeUnique("EMP-09", teachers, staff))

        val sections = listOf(
            ClassSection(id = "c8_a", classId = "cls8", academicYearId = "ay26", name = "A"),
            ClassSection(id = "c8_arch", classId = "cls8", academicYearId = "ay26", name = "C", archived = true)
        )
        assertFalse(Phase3Validator.isSectionNameUnique("cls8", "ay26", " a ", sections))
        assertTrue(Phase3Validator.isSectionNameUnique("cls8", "ay26", "B", sections))
        assertTrue(Phase3Validator.isSectionNameUnique("cls8", "ay26", "C", sections))
        assertTrue(Phase3Validator.isSectionNameUnique("cls9", "ay26", "A", sections))

        val years = listOf(
            AcademicYear(id = "ay26", name = "2026-27", startDate = "2026-04-01", endDate = "2027-03-31"),
            AcademicYear(id = "ay24", name = "2024-25", startDate = "2024-04-01", endDate = "2025-03-31", archived = true)
        )
        assertTrue(Phase3Validator.hasOverlappingAcademicYear("2026-06-01", "2027-02-01", years))
        assertFalse(Phase3Validator.hasOverlappingAcademicYear("2027-04-01", "2028-03-31", years))
        assertFalse(Phase3Validator.hasOverlappingAcademicYear("2024-05-01", "2025-02-01", years))

        val enrollments = listOf(
            StudentEnrollment(id = "s1_ay27", studentId = "s1", academicYearId = "ay27", status = "ENROLLED")
        )
        val preview = Phase3Validator.buildPromotionPreview(students, enrollments, "ay27", "Class 9", "A")
        assertEquals(2, preview.size)
        assertTrue(preview.first { it.student.id == "s1" }.alreadyEnrolledInTargetYear)
        assertFalse(preview.first { it.student.id == "s2" }.alreadyEnrolledInTargetYear)
        assertEquals("s2_ay27", Phase3Validator.deterministicEnrollmentId("s2", "ay27"))
    }

    @Test
    fun phase3RbacAndAnalytics_enforceMedicalSalaryParentIsolationAndCsv() {
        assertTrue(Phase3Permissions.canViewMedicalNotes(UserRole.PRINCIPAL))
        assertTrue(Phase3Permissions.canViewMedicalNotes(UserRole.SCHOOL_ADMIN))
        assertFalse(Phase3Permissions.canViewMedicalNotes(UserRole.TEACHER))
        assertFalse(Phase3Permissions.canViewMedicalNotes(UserRole.PARENT))
        assertFalse(Phase3Permissions.canViewMedicalNotes(UserRole.ACCOUNTANT))

        assertTrue(Phase3Permissions.canViewSensitiveSalaryData(UserRole.SCHOOL_OWNER))
        assertTrue(Phase3Permissions.canViewSensitiveSalaryData(UserRole.ACCOUNTANT))
        assertFalse(Phase3Permissions.canViewSensitiveSalaryData(UserRole.TEACHER))
        assertFalse(Phase3Permissions.canViewSensitiveSalaryData(UserRole.PARENT))
        assertFalse(Phase3Permissions.canViewSensitiveSalaryData(UserRole.STUDENT))

        assertTrue(Phase3Permissions.canManageParentLinks(UserRole.SCHOOL_ADMIN))
        assertFalse(Phase3Permissions.canManageParentLinks(UserRole.PARENT))
        assertFalse(Phase3Permissions.canManageStaff(UserRole.TEACHER))
        assertTrue(Phase3Permissions.canViewStaffDirectory(UserRole.ACCOUNTANT))

        val students = listOf(
            Student(id = "s1", admissionNo = "A1", fullName = "Aarav", className = "Class 8", section = "A", academicYear = "2026-27", admissionDate = "2026-11-10", parentUids = listOf("p1")),
            Student(id = "s2", admissionNo = "A2", fullName = "Ananya", className = "Class 8", section = "A", academicYear = "2026-27", admissionDate = "2026-10-01", archived = true, status = "ARCHIVED"),
            Student(id = "s3", admissionNo = "A3", fullName = "Kabir", className = "Class 9", section = "B", academicYear = "2026-27", admissionDate = "2026-11-20")
        )
        val links = listOf(
            ParentStudentLink(id = "l1", studentId = "s3", parentUid = "p1", status = ParentLinkStatus.VERIFIED.name),
            ParentStudentLink(id = "l2", studentId = "s2", parentUid = "p1", status = ParentLinkStatus.REVOKED.name)
        )
        val visibleForP1 = Phase3Analytics.filterVerifiedChildrenForParent("p1", students, links)
        assertEquals(setOf("s1", "s3"), visibleForP1.map { it.id }.toSet())
        assertEquals(1, Phase3Validator.countVerifiedParentsForStudent("s3", links))

        val metrics = Phase3Analytics.computeStudentDashboard(students, recentCutoffPrefix = "2026-11")
        assertEquals(2, metrics.totalStudents)
        assertEquals(2, metrics.activeStudents)
        assertEquals(2, metrics.newAdmissions)
        assertEquals(1, metrics.inactiveOrArchivedStudents)

        val csv = Phase3Analytics.buildStudentsCsv(students.take(1))
        assertTrue(csv.contains("AdmissionNo,FullName,Class"))
        assertTrue(csv.contains("\"A1\",\"Aarav\",\"Class 8\""))
    }

    @Test
    fun phase4bValidators_enforceInstitutionCodesGeneratedIdsClaimHashesGradesAndCsv() {
        assertEquals(InstitutionType.COLLEGE, InstitutionType.fromRaw("college"))
        assertEquals(InstitutionType.SCHOOL, InstitutionType.fromRaw("unknown"))

        val schCode = Phase4bValidator.generateInstitutionCode(InstitutionType.SCHOOL, "Bharat Vidya Mandir")
        val colCode = Phase4bValidator.generateInstitutionCode(InstitutionType.COLLEGE, "Pune Engineering")
        assertTrue(schCode.startsWith("SCHBHA") && schCode.length == 9)
        assertTrue(colCode.startsWith("COLPUN") && colCode.length == 9)

        val stuId = Phase4bValidator.formatMemberGeneratedId("SCHBHA101", "STU", 7L)
        val tchId = Phase4bValidator.formatMemberGeneratedId("COLPUN202", "TEACHER", 12L)
        assertEquals("EDU-SCHBHA101-STU-0007", stuId)
        assertEquals("EDU-COLPUN202-TCH-0012", tchId)

        val claimCode = Phase4bValidator.generateOneTimeClaimCode(8)
        assertEquals(8, claimCode.length)
        val hashA = Phase4bValidator.buildClaimHash(" edu-schbha101-stu-0007 ", " $claimCode ")
        val hashB = Phase4bValidator.buildClaimHash(stuId, claimCode.lowercase())
        assertEquals(64, hashA.length)
        assertEquals(hashA, hashB)

        assertEquals("reg_udise_2725_001", Phase4bValidator.normalizeRegLockKey("reg", " UDISE-2725/001 "))
        assertEquals("email_admin_college_edu_in", Phase4bValidator.normalizeRegLockKey("email", "Admin@College.EDU.IN"))

        val (pctHigh, gradeHigh) = Phase4bValidator.computeResultGrade(92.5, 100.0)
        assertEquals(92.5, pctHigh, 0.01)
        assertEquals("A+", gradeHigh)
        val (pctPass, gradePass) = Phase4bValidator.computeResultGrade(40.0, 50.0)
        assertEquals(80.0, pctPass, 0.01)
        assertEquals("A", gradePass)
        val (pctFail, gradeFail) = Phase4bValidator.computeResultGrade(20.0, 100.0)
        assertEquals(20.0, pctFail, 0.01)
        assertEquals("F", gradeFail)

        val studentsWithIds = listOf(
            Student(
                id = "s1",
                fullName = "Aarav",
                className = "Class 8",
                section = "A",
                generatedId = stuId,
                activationStatus = "INVITED"
            )
        )
        val teachersWithIds = listOf(
            Teacher(
                id = "t1",
                fullName = "Kavita",
                department = "CS",
                generatedId = tchId,
                activationStatus = "ACTIVE"
            )
        )
        val invites = listOf(
            AccountInviteRecord(generatedId = stuId, activationCode = claimCode, activationStatus = "INVITED")
        )
        val idCsv = Phase4bValidator.buildGeneratedIdsCsv(studentsWithIds, teachersWithIds, invites)
        assertTrue(idCsv.contains("Type,Name,GeneratedId,ClassOrDepartment,ActivationStatus,InviteCode"))
        assertTrue(idCsv.contains(stuId))
        assertTrue(idCsv.contains(claimCode))
        assertTrue(idCsv.contains("\"CLAIMED\""))

        val schools = listOf(
            School(id = "s1", schoolName = "BVM High", institutionType = "SCHOOL", institutionCode = "SCHBVM101"),
            School(id = "c1", schoolName = "Pune Tech", institutionType = "COLLEGE", institutionCode = "COLPUN202")
        )
        val collegesOnly = Phase2Analytics.filterSchools(schools, query = "", institutionTypeFilter = "COLLEGE")
        assertEquals(1, collegesOnly.size)
        assertEquals("c1", collegesOnly.first().id)

        val byCode = Phase2Analytics.filterSchools(schools, query = "COLPUN202")
        assertEquals(1, byCode.size)
        assertEquals("Pune Tech", byCode.first().schoolName)

        val claimAction = PendingAuthAction.ClaimGeneratedAccount(stuId, claimCode, UserRole.STUDENT)
        assertEquals(stuId, claimAction.generatedId)
    }
}
