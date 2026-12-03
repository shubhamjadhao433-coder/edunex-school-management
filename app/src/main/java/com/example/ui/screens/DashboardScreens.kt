package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AuditLog
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.MembershipStatus
import com.example.data.model.Phase2Analytics
import com.example.data.model.School
import com.example.data.model.SchoolMembership
import com.example.data.model.SchoolNavSection
import com.example.data.model.SchoolNotification
import com.example.data.model.Student
import com.example.data.model.SubscriptionStatus
import com.example.data.model.Teacher
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.EduNexQrCode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.QrCodeMatrixView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatInr
import com.example.ui.components.verificationBadgeLabel
import com.example.ui.components.verificationBadgeTone
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import com.example.ui.viewmodel.MainTab

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleDashboardScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    school: School,
    todayDateKey: String,
    students: List<Student>,
    teachers: List<Teacher>,
    attendance: List<AttendanceRecord>,
    fees: List<FeeRecord>,
    notifications: List<SchoolNotification>,
    schoolMembers: List<SchoolMembership>,
    auditLogs: List<AuditLog>,
    onNavigateTab: (MainTab) -> Unit,
    onNavigateSection: (SchoolNavSection) -> Unit,
    onLoadSampleData: () -> Unit,
    onSubmitPaymentRef: (FeeRecord, String, String) -> Unit,
    onUpdateMemberStatus: (SchoolMembership, MembershipStatus) -> Unit,
    onOpenSupportDialog: () -> Unit
) {
    val strings = LocalAppStrings.current
    val vStatus = VerificationStatus.fromRaw(school.verificationStatus)
    val sStatus = SubscriptionStatus.fromRaw(school.subscriptionStatus)
    val todaysRecords = attendance.filter { it.dateKey == todayDateKey }
    val presentCount = todaysRecords.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
    val attendancePct = if (todaysRecords.isEmpty()) 0 else (presentCount * 100) / todaysRecords.size
    val collectedInr = fees.filter { it.status == FeeStatus.PAID.name }.sumOf { it.netPayableInr }
    val pendingInr = fees.filter { it.status != FeeStatus.PAID.name }.sumOf { it.netPayableInr }
    val totalPayroll = teachers.sumOf { it.monthlySalaryInr }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 920.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Verification Status & Application Status Tracking Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = when (vStatus) {
                        VerificationStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        VerificationStatus.PENDING,
                        VerificationStatus.UNDER_REVIEW,
                        VerificationStatus.MORE_INFO_REQUIRED -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        VerificationStatus.REJECTED, VerificationStatus.SUSPENDED -> MaterialTheme.colorScheme.errorContainer
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = school.schoolName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${school.schoolType} • ${school.affiliationBoard} • ${school.district.ifBlank { school.city }}, ${school.state} ${school.pinCode}".trim(),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        StatusPillBadge(
                            label = verificationBadgeLabel(vStatus, strings),
                            tone = verificationBadgeTone(vStatus)
                        )
                    }

                    // Application Status Tracking Timeline
                    VerificationTimelineStrip(
                        verificationStatus = vStatus,
                        subscriptionStatus = sStatus,
                        modifier = Modifier.fillMaxWidth()
                    )

                    when (vStatus) {
                        VerificationStatus.PENDING -> Text(strings.verificationPendingDesc, style = MaterialTheme.typography.bodySmall)
                        VerificationStatus.UNDER_REVIEW -> Text(strings.verificationUnderReviewDesc, style = MaterialTheme.typography.bodySmall)
                        VerificationStatus.MORE_INFO_REQUIRED -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = school.infoRequestMessage?.takeIf { it.isNotBlank() }
                                        ?: (if (isHindi) "सुपर एडमिन ने अतिरिक्त सत्यापन दस्तावेज़ मांगे हैं।" else "Super Admin requested updated verification documents."),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.PROFILE) }) {
                                    Text(strings.resubmitInfoBtn)
                                }
                            }
                        }
                        VerificationStatus.SUSPENDED -> Text(strings.verificationSuspendedDesc, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        VerificationStatus.REJECTED -> {
                            if (!school.rejectionReason.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(school.rejectionReason, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        VerificationStatus.APPROVED -> Unit
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "${school.institutionType} • ${school.institutionCode.ifBlank { school.joinCode }} • ${strings.joinCodeShareLabel}: ${school.joinCode}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "${activeRole.label(isHindi)} • ${strings.tenantIsolationNote}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Role-Specific Dashboard Content
            when (activeRole) {
                UserRole.PARENT -> {
                    ParentDashboardSection(
                        isHindi = isHindi,
                        school = school,
                        students = students,
                        attendance = attendance,
                        fees = fees,
                        notifications = notifications,
                        onSubmitPaymentRef = onSubmitPaymentRef,
                        onNavigateTab = onNavigateTab,
                        onNavigateSection = onNavigateSection
                    )
                }

                UserRole.STUDENT -> {
                    StudentDashboardSection(
                        isHindi = isHindi,
                        school = school,
                        students = students,
                        attendance = attendance,
                        fees = fees,
                        notifications = notifications,
                        onNavigateTab = onNavigateTab,
                        onNavigateSection = onNavigateSection
                    )
                }

                UserRole.TEACHER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = strings.totalStudents,
                            value = students.size.toString(),
                            icon = Icons.Filled.Groups,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = strings.todaysAttendance,
                            value = "$attendancePct%",
                            subtitle = "$presentCount/${todaysRecords.size}",
                            icon = Icons.Filled.FactCheck,
                            accentColor = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onNavigateTab(MainTab.ATTENDANCE) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.markAttendance)
                        }
                        OutlinedButton(
                            onClick = { onNavigateTab(MainTab.NOTICES) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.sendNotice)
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.HOMEWORK) }) { Text(strings.homeworkTabLabel) }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.EXAMINATIONS) }) { Text(strings.examsResultsTabLabel) }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.TIMETABLE) }) { Text(strings.timetableTabLabel) }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.CALENDAR) }) { Text(strings.calendarTabLabel) }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.MESSAGES) }) { Text(strings.messagesTabLabel) }
                    }
                }

                UserRole.ACCOUNTANT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = strings.feesCollected,
                            value = formatInr(collectedInr),
                            icon = Icons.Filled.Payments,
                            accentColor = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = strings.pendingFees,
                            value = formatInr(pendingInr),
                            icon = Icons.Filled.AccountBalanceWallet,
                            accentColor = AmberWarning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    KpiMetricCard(
                        title = strings.monthlyPayroll,
                        value = formatInr(totalPayroll),
                        subtitle = "${teachers.size} ${strings.navTeachers}",
                        icon = Icons.Filled.CurrencyRupee,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onNavigateTab(MainTab.FEES) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.navFees)
                    }
                }

                else -> {
                    // SCHOOL_OWNER, SCHOOL_ADMIN, PRINCIPAL, SUPER_ADMIN inspecting school — 10 Live DB KPIs
                    val kpis = remember(students, teachers, schoolMembers, attendance, fees, todayDateKey) {
                        Phase2Analytics.computeSchoolAdminKpis(students, teachers, schoolMembers, attendance, fees, todayDateKey)
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        maxItemsInEachRow = 2
                    ) {
                        val cardMod = Modifier.weight(1f).widthIn(min = 155.dp)
                        KpiMetricCard(strings.totalStudents, kpis.totalStudents.toString(), Icons.Filled.Groups, MaterialTheme.colorScheme.primary, cardMod)
                        KpiMetricCard(strings.totalTeachers, kpis.totalTeachers.toString(), Icons.Filled.School, MaterialTheme.colorScheme.tertiary, cardMod)
                        KpiMetricCard(strings.totalStaff, kpis.totalStaff.toString(), Icons.Filled.Badge, MaterialTheme.colorScheme.primary, cardMod)
                        KpiMetricCard(strings.totalClasses, kpis.totalClasses.toString(), Icons.Filled.Class, MaterialTheme.colorScheme.secondary, cardMod)
                        KpiMetricCard(strings.todaysPresent, kpis.todaysPresent.toString(), Icons.Filled.FactCheck, EmeraldSuccess, cardMod)
                        KpiMetricCard(strings.todaysAbsent, kpis.todaysAbsent.toString(), Icons.Filled.PersonOff, RoseDanger, cardMod)
                        KpiMetricCard(strings.feesCollected, formatInr(kpis.feesCollectedInr), Icons.Filled.Payments, EmeraldSuccess, cardMod)
                        KpiMetricCard(strings.pendingFees, formatInr(kpis.pendingFeesInr), Icons.Filled.CurrencyRupee, AmberWarning, cardMod)
                        KpiMetricCard(
                            title = strings.upcomingExams,
                            value = kpis.upcomingExaminations.toString(),
                            subtitle = if (isHindi) "आगामी चरण" else "Academic Phase",
                            icon = Icons.Filled.EventNote,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = cardMod
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { onNavigateTab(MainTab.STUDENTS) }) {
                            Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addStudent)
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.STAFF) }) {
                            Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(SchoolNavSection.STAFF.label(isHindi))
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.CLASSES) }) {
                            Icon(Icons.Filled.Class, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(SchoolNavSection.CLASSES.label(isHindi))
                        }
                        OutlinedButton(onClick = { onNavigateTab(MainTab.ATTENDANCE) }) {
                            Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.markAttendance)
                        }
                        OutlinedButton(onClick = { onNavigateTab(MainTab.FEES) }) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.navFees)
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.PROFILE) }) {
                            Icon(Icons.Filled.PersonOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.schoolProfileTitle)
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.SETTINGS) }) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.schoolSettingsTitle)
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.HOMEWORK) }) {
                            Text(strings.homeworkTabLabel)
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.EXAMINATIONS) }) {
                            Text(strings.examsResultsTabLabel)
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.TIMETABLE) }) {
                            Text(strings.timetableTabLabel)
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.CALENDAR) }) {
                            Text(strings.calendarTabLabel)
                        }
                        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.MESSAGES) }) {
                            Text(strings.messagesTabLabel)
                        }
                        OutlinedButton(onClick = onOpenSupportDialog) {
                            Icon(Icons.Filled.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.raiseSupportTicket)
                        }
                    }

                    val schoolLogs = remember(auditLogs, school.id) {
                        auditLogs.filter { it.schoolId == school.id }.take(5)
                    }
                    SectionHeader(title = strings.recentActivities)
                    if (schoolLogs.isEmpty() && notifications.isEmpty() && fees.isEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isHindi) "स्कूल गतिविधियाँ यहाँ रीयल-टाइम में दिखाई देंगी।" else "Recent admissions, fee collections, and settings updates will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        schoolLogs.forEach { log ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${log.action} • ${log.actorName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    // Campus Members & Access Approval Queue for School/College Owner / Admin
                    if (schoolMembers.isNotEmpty() && activeRole in listOf(UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.SUPER_ADMIN)) {
                        SectionHeader(title = strings.membersDirectoryTitle)
                        schoolMembers.forEach { member ->
                            val mStatus = MembershipStatus.fromRaw(member.status)
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        val credPart = member.credentialId?.takeIf { it.isNotBlank() }?.let { " • ${strings.memberCredentialBadge}: $it" } ?: ""
                                        val phonePart = member.contactPhone?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                                        Text(
                                            "${UserRole.fromRaw(member.role).label(isHindi)} • ${member.email}$credPart$phonePart",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusPillBadge(
                                            label = mStatus.name,
                                            tone = when (mStatus) {
                                                MembershipStatus.ACTIVE -> BadgeTone.SUCCESS
                                                MembershipStatus.PENDING -> BadgeTone.WARNING
                                                MembershipStatus.SUSPENDED -> BadgeTone.DANGER
                                            }
                                        )
                                        if (member.role != UserRole.SCHOOL_OWNER.name) {
                                            if (mStatus != MembershipStatus.ACTIVE) {
                                                TextButton(onClick = { onUpdateMemberStatus(member, MembershipStatus.ACTIVE) }) {
                                                    Text(strings.approveMemberBtn)
                                                }
                                            } else {
                                                TextButton(onClick = { onUpdateMemberStatus(member, MembershipStatus.SUSPENDED) }) {
                                                    Text(strings.suspendMemberBtn)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (students.isEmpty() && teachers.isEmpty()) {
                        EmptyStateCard(
                            title = strings.noRecordsTitle,
                            subtitle = strings.noRecordsSubtitle,
                            actionLabel = strings.loadDemoData,
                            onActionClick = onLoadSampleData,
                            modifier = Modifier.testTag("load_demo_data_card")
                        )
                    }
                }
            }

            // Recent School Notices on all dashboards
            if (notifications.isNotEmpty() && activeRole != UserRole.PARENT && activeRole != UserRole.STUDENT) {
                SectionHeader(
                    title = strings.navNotices,
                    actionLabel = if (isHindi) "सभी देखें" else "View All",
                    onActionClick = { onNavigateTab(MainTab.NOTICES) }
                )
                notifications.take(3).forEach { notice ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = notice.title,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(notice.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(notice.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationTimelineStrip(
    verificationStatus: VerificationStatus,
    subscriptionStatus: SubscriptionStatus,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val stepReached = when (verificationStatus) {
        VerificationStatus.PENDING -> 1
        VerificationStatus.UNDER_REVIEW, VerificationStatus.MORE_INFO_REQUIRED -> 2
        VerificationStatus.APPROVED -> if (subscriptionStatus == SubscriptionStatus.ACTIVE) 4 else 3
        VerificationStatus.REJECTED, VerificationStatus.SUSPENDED -> 2
    }
    val steps = listOf(
        strings.stepSubmitted,
        strings.stepUnderReview,
        strings.stepApproved,
        strings.stepActive
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = strings.verificationTimelineTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.forEachIndexed { index, label ->
                    val stepNum = index + 1
                    val done = stepNum <= stepReached &&
                        verificationStatus != VerificationStatus.REJECTED &&
                        verificationStatus != VerificationStatus.SUSPENDED
                    val dotColor = when {
                        stepNum == 1 -> EmeraldSuccess
                        done -> if (verificationStatus == VerificationStatus.MORE_INFO_REQUIRED && stepNum == 2) AmberWarning else EmeraldSuccess
                        (verificationStatus == VerificationStatus.REJECTED || verificationStatus == VerificationStatus.SUSPENDED) && stepNum == 2 -> RoseDanger
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stepNum.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.surface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                    if (index < steps.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.width(12.dp),
                            color = dotColor
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParentDashboardSection(
    isHindi: Boolean,
    school: School,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    fees: List<FeeRecord>,
    notifications: List<SchoolNotification>,
    onSubmitPaymentRef: (FeeRecord, String, String) -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onNavigateSection: (SchoolNavSection) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedStudentId by remember(students) { mutableStateOf(students.firstOrNull()?.id ?: "") }
    val selectedChild = students.firstOrNull { it.id == selectedStudentId } ?: students.firstOrNull()
    var submittingFee by remember { mutableStateOf<FeeRecord?>(null) }
    var paymentMethod by remember { mutableStateOf("UPI_REFERENCE") }
    var paymentReference by remember { mutableStateOf("") }

    if (selectedChild == null) {
        EmptyStateCard(
            title = strings.noRecordsTitle,
            subtitle = if (isHindi) "अभिभावक डैशबोर्ड देखने के लिए छात्र जोड़ें।" else "No enrolled students linked to this school yet."
        )
        return
    }

    Text(text = strings.selectChild, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        students.forEach { child ->
            FilterChip(
                selected = child.id == selectedChild.id,
                onClick = { selectedStudentId = child.id },
                label = { Text("${child.fullName} (${child.className}-${child.section})") }
            )
        }
    }

    val childAttendance = attendance.filter { it.studentId == selectedChild.id }
    val childPresent = childAttendance.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
    val childPct = if (childAttendance.isEmpty()) 100 else (childPresent * 100) / childAttendance.size
    val childFees = fees.filter { it.studentId == selectedChild.id }
    val childPending = childFees.sumOf { it.pendingAmountInr }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KpiMetricCard(
            title = strings.todaysAttendance,
            value = "$childPct%",
            subtitle = "${childAttendance.size} ${if (isHindi) "दिन" else "days"}",
            icon = Icons.Filled.FactCheck,
            accentColor = EmeraldSuccess,
            modifier = Modifier.weight(1f)
        )
        KpiMetricCard(
            title = strings.pendingFees,
            value = formatInr(childPending),
            icon = Icons.Filled.CurrencyRupee,
            accentColor = AmberWarning,
            modifier = Modifier.weight(1f)
        )
    }

    val childQrPayload = remember(school.id, school.joinCode, selectedChild.id, selectedChild.admissionNo, selectedChild.academicYear) {
        EduNexQrCode.buildStudentQrPayload(
            schoolId = school.id,
            schoolCode = school.joinCode,
            studentId = selectedChild.id,
            admissionNo = selectedChild.admissionNo,
            academicYear = selectedChild.academicYear.ifBlank { school.academicYear },
            cardSerial = "ID-${school.joinCode}-${selectedChild.admissionNo}"
        )
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrCodeMatrixView(
                payload = childQrPayload,
                label = selectedChild.admissionNo,
                size = 96.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(strings.digitalIdCardTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${selectedChild.fullName} • ${selectedChild.className}-${selectedChild.section}", style = MaterialTheme.typography.bodySmall)
                if (selectedChild.generatedId.isNotBlank()) {
                    Text("${strings.generatedIdLabel}: ${selectedChild.generatedId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onNavigateTab(MainTab.ATTENDANCE) }) { Text(strings.navAttendance) }
                    OutlinedButton(onClick = { onNavigateTab(MainTab.FEES) }) { Text(strings.navFees) }
                }
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.HOMEWORK) }) { Text(strings.homeworkTabLabel) }
        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.EXAMINATIONS) }) { Text(strings.examsResultsTabLabel) }
        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.TIMETABLE) }) { Text(strings.timetableTabLabel) }
        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.CALENDAR) }) { Text(strings.calendarTabLabel) }
        OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.MESSAGES) }) { Text(strings.messagesTabLabel) }
    }

    SectionHeader(title = strings.navFees)
    childFees.forEach { fee ->
        val feeStatus = FeeStatus.fromRaw(fee.status)
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(fee.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${formatInr(fee.netPayableInr)} • Bal ${formatInr(fee.pendingAmountInr)} • Due: ${fee.dueDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (feeStatus == FeeStatus.PAID && !fee.receiptNumber.isNullOrBlank()) {
                        Text(
                            "${strings.receiptLabel}: ${fee.receiptNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess
                        )
                    } else if (feeStatus == FeeStatus.AWAITING_VERIFICATION && !fee.paymentReference.isNullOrBlank()) {
                        Text(
                            "Ref: ${fee.paymentReference}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                when (feeStatus) {
                    FeeStatus.PAID -> StatusPillBadge(strings.paid, BadgeTone.SUCCESS)
                    FeeStatus.AWAITING_VERIFICATION -> StatusPillBadge(strings.awaitingVerificationLabel, BadgeTone.INFO)
                    FeeStatus.PARTIAL,
                    FeeStatus.PENDING -> Button(onClick = {
                        paymentReference = ""
                        submittingFee = fee
                    }) {
                        Text(strings.payNow)
                    }
                }
            }
        }
    }

    if (notifications.isNotEmpty()) {
        SectionHeader(title = strings.navNotices)
        notifications.take(3).forEach { notice ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(notice.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(notice.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (submittingFee != null) {
        val target = submittingFee!!
        AlertDialog(
            onDismissRequest = { submittingFee = null },
            title = { Text(strings.submitPaymentRefBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${target.studentName} • ${target.title}")
                    Text(formatInr(target.netPayableInr), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = strings.paymentGatewayNotice,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("UPI_REFERENCE", "NEFT_IMPS", "CARD_REF").forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = paymentReference,
                        onValueChange = { paymentReference = it },
                        label = { Text(strings.paymentRefPlaceholder) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = paymentReference.trim().length >= 4,
                    onClick = {
                        onSubmitPaymentRef(target, paymentMethod, paymentReference.trim())
                        submittingFee = null
                    }
                ) { Text(strings.submitPaymentRefBtn) }
            },
            dismissButton = { TextButton(onClick = { submittingFee = null }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentDashboardSection(
    isHindi: Boolean,
    school: School,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    fees: List<FeeRecord>,
    notifications: List<SchoolNotification>,
    onNavigateTab: (MainTab) -> Unit,
    onNavigateSection: (SchoolNavSection) -> Unit
) {
    val strings = LocalAppStrings.current
    val student = students.firstOrNull()
    if (student == null) {
        EmptyStateCard(
            title = if (isHindi) "छात्र प्रोफ़ाइल लिंकिंग लंबित" else "Student Account Awaiting Admission Link",
            subtitle = if (isHindi) {
                "प्रवेश संख्या (Admission No) से आपका छात्र रिकॉर्ड सक्रिय होने पर यहाँ उपस्थिति, फीस और QR ID दिखेगा।"
            } else {
                "Ask your School Admin to approve your STUDENT membership using your exact Admission Number so your attendance, fees, and Digital QR ID appear here."
            }
        )
        return
    }
    val studentAtt = attendance.filter { it.studentId == student.id }
    val present = studentAtt.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
    val pct = if (studentAtt.isEmpty()) 100 else (present * 100) / studentAtt.size
    val pendingInr = fees.filter { it.studentId == student.id }.sumOf { it.pendingAmountInr }
    val pendingCount = fees.count { it.studentId == student.id && it.status != FeeStatus.PAID.name }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(student.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${student.className}-${student.section} • Roll #${student.rollNumber} • Adm: ${student.admissionNo}", style = MaterialTheme.typography.bodyMedium)
            if (student.generatedId.isNotBlank()) {
                Text("${strings.generatedIdLabel}: ${student.generatedId}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = strings.todaysAttendance,
                    value = "$pct%",
                    subtitle = "$present/${studentAtt.size}",
                    icon = Icons.Filled.FactCheck,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = strings.pendingFees,
                    value = formatInr(pendingInr),
                    subtitle = "$pendingCount pending",
                    icon = Icons.Filled.CurrencyRupee,
                    accentColor = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onNavigateTab(MainTab.ATTENDANCE) }, modifier = Modifier.weight(1f)) {
                    Text(strings.navAttendance)
                }
                OutlinedButton(onClick = { onNavigateTab(MainTab.FEES) }, modifier = Modifier.weight(1f)) {
                    Text(strings.navFees)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.HOMEWORK) }) { Text(strings.homeworkTabLabel) }
                OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.EXAMINATIONS) }) { Text(strings.examsResultsTabLabel) }
                OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.TIMETABLE) }) { Text(strings.timetableTabLabel) }
                OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.CALENDAR) }) { Text(strings.calendarTabLabel) }
                OutlinedButton(onClick = { onNavigateSection(SchoolNavSection.MESSAGES) }) { Text(strings.messagesTabLabel) }
            }
        }
    }

    val qrPayload = remember(school.id, school.joinCode, student.id, student.admissionNo, student.academicYear) {
        EduNexQrCode.buildStudentQrPayload(
            schoolId = school.id,
            schoolCode = school.joinCode,
            studentId = student.id,
            admissionNo = student.admissionNo,
            academicYear = student.academicYear.ifBlank { school.academicYear },
            cardSerial = "ID-${school.joinCode}-${student.admissionNo}"
        )
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrCodeMatrixView(
                payload = qrPayload,
                label = student.admissionNo,
                size = 112.dp,
                modifier = Modifier.testTag("student_dashboard_qr_pass")
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(strings.digitalIdCardTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${school.schoolName} (${school.joinCode})", style = MaterialTheme.typography.bodySmall)
                Text(
                    if (isHindi) "स्कूल सत्यापन और गेट पास के लिए मान्य QR।" else "Official QR pass for campus verification and receipts.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (notifications.isNotEmpty()) {
        SectionHeader(title = strings.navNotices)
        notifications.take(4).forEach { notice ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(notice.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(notice.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
