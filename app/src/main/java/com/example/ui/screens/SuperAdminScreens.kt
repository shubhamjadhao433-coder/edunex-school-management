package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DomainVerification
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AuditLog
import com.example.data.model.FeeRecord
import com.example.data.model.Phase2Analytics
import com.example.data.model.School
import com.example.data.model.Student
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SuperAdminKpis
import com.example.data.model.SuperAdminSection
import com.example.data.model.SupportTicket
import com.example.data.model.Teacher
import com.example.data.model.TicketStatus
import com.example.data.model.VerificationStatus
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.ChartSeriesPoint
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PaginationBar
import com.example.ui.components.SaaSBarChartCard
import com.example.ui.components.SaaSDonutChartCard
import com.example.ui.components.SaaSTrendLineChartCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatInr
import com.example.ui.components.verificationBadgeLabel
import com.example.ui.components.verificationBadgeTone
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTimestampShort(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(seconds * 1000L))
}

private fun formatMonthKey(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "Current"
    return SimpleDateFormat("MMM yy", Locale.ENGLISH).format(Date(seconds * 1000L))
}

@Composable
fun SuperAdminSaaSScreen(
    isHindi: Boolean,
    darkMode: Boolean,
    adminName: String,
    adminEmail: String,
    activeSection: SuperAdminSection,
    onSelectSection: (SuperAdminSection) -> Unit,
    schools: List<School>,
    platformStudents: List<Student>,
    platformTeachers: List<Teacher>,
    platformFees: List<FeeRecord>,
    subscriptionPlans: List<SubscriptionPlanConfig>,
    auditLogs: List<AuditLog>,
    tickets: List<SupportTicket>,
    onToggleDarkMode: () -> Unit,
    onOpenWorkspaceSheet: () -> Unit,
    onVerifySchool: (
        school: School,
        verificationStatus: VerificationStatus,
        subscriptionStatus: SubscriptionStatus,
        rejectionReason: String?,
        reviewNotes: String?,
        infoRequestMessage: String?,
        actionLabel: String?
    ) -> Unit,
    onSaveSubscriptionPlan: (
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
    ) -> Unit,
    onSeedStarterPlans: () -> Unit,
    onUpdateTicket: (ticketId: String, status: TicketStatus, assignedTo: String?, internalNotes: String?) -> Unit,
    onInspectSchoolWorkspace: (School) -> Unit
) {
    val strings = LocalAppStrings.current
    val kpis = remember(schools, platformStudents, platformTeachers, platformFees) {
        Phase2Analytics.computeSuperAdminKpis(schools, platformStudents, platformTeachers, platformFees)
    }

    var globalSearch by remember { mutableStateOf("") }
    var showNotificationsMenu by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }

    val openTicketsCount = tickets.count {
        it.status == TicketStatus.OPEN.name || it.status == TicketStatus.WAITING_FOR_RESPONSE.name
    }
    val alertCount = kpis.pendingApplications + openTicketsCount

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDesktopOrTablet = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isDesktopOrTablet) {
                Surface(
                    modifier = Modifier
                        .width(232.dp)
                        .fillMaxHeight(),
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "EduNexOne SaaS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        SuperAdminSection.entries.forEach { section ->
                            val icon = superAdminSectionIcon(section)
                            NavigationDrawerItem(
                                selected = activeSection == section,
                                onClick = { onSelectSection(section) },
                                icon = { Icon(icon, contentDescription = section.label(isHindi)) },
                                label = { Text(section.label(isHindi), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                badge = {
                                    when (section) {
                                        SuperAdminSection.VERIFICATION -> if (kpis.pendingApplications > 0) Badge { Text("${kpis.pendingApplications}") }
                                        SuperAdminSection.SUPPORT -> if (openTicketsCount > 0) Badge { Text("$openTicketsCount") }
                                        else -> Unit
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                // SaaS Top Utility Bar (Search, Notifications, Dark/Light, Profile)
                Surface(
                    tonalElevation = 1.dp,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = globalSearch,
                                onValueChange = { globalSearch = it },
                                placeholder = {
                                    Text(
                                        if (isHindi) "स्कूल, पंजीकरण या जिला खोजें..." else "Search schools, reg #, city...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("super_admin_search_input")
                            )

                            IconButton(
                                onClick = onToggleDarkMode,
                                modifier = Modifier.testTag("super_admin_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = if (darkMode) strings.lightMode else strings.darkMode
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showNotificationsMenu = true },
                                    modifier = Modifier.testTag("super_admin_notifications_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (alertCount > 0) {
                                                Badge { Text(alertCount.toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Notifications, contentDescription = strings.navNotices)
                                    }
                                }
                                DropdownMenu(
                                    expanded = showNotificationsMenu,
                                    onDismissRequest = { showNotificationsMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("${kpis.pendingApplications} ${strings.pendingApps}") },
                                        onClick = {
                                            showNotificationsMenu = false
                                            onSelectSection(SuperAdminSection.VERIFICATION)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("$openTicketsCount ${strings.supportTicketsTitle}") },
                                        onClick = {
                                            showNotificationsMenu = false
                                            onSelectSection(SuperAdminSection.SUPPORT)
                                        }
                                    )
                                }
                            }

                            Box {
                                Surface(
                                    onClick = { showProfileMenu = true },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp).testTag("super_admin_profile_menu")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = adminName.firstOrNull()?.uppercase() ?: "S",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showProfileMenu,
                                    onDismissRequest = { showProfileMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(adminName, fontWeight = FontWeight.Bold)
                                                Text(adminEmail, style = MaterialTheme.typography.labelSmall)
                                            }
                                        },
                                        onClick = { showProfileMenu = false }
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(strings.switchRole) },
                                        onClick = {
                                            showProfileMenu = false
                                            onOpenWorkspaceSheet()
                                        }
                                    )
                                }
                            }
                        }

                        if (!isDesktopOrTablet) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SuperAdminSection.entries.forEach { section ->
                                    FilterChip(
                                        selected = activeSection == section,
                                        onClick = { onSelectSection(section) },
                                        leadingIcon = {
                                            Icon(superAdminSectionIcon(section), contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(section.label(isHindi)) }
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 1040.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (activeSection) {
                            SuperAdminSection.OVERVIEW -> SuperAdminOverviewTab(
                                isHindi = isHindi,
                                kpis = kpis,
                                schools = schools,
                                auditLogs = auditLogs,
                                onSelectSection = onSelectSection
                            )

                            SuperAdminSection.SCHOOLS -> SuperAdminSchoolsTab(
                                isHindi = isHindi,
                                initialSearch = globalSearch,
                                schools = schools,
                                onVerifySchool = onVerifySchool,
                                onInspectSchool = onInspectSchoolWorkspace
                            )

                            SuperAdminSection.VERIFICATION -> SuperAdminVerificationTab(
                                isHindi = isHindi,
                                search = globalSearch,
                                schools = schools,
                                onVerifySchool = onVerifySchool
                            )

                            SuperAdminSection.SUBSCRIPTIONS -> SuperAdminSubscriptionsTab(
                                isHindi = isHindi,
                                kpis = kpis,
                                schools = schools,
                                subscriptionPlans = subscriptionPlans,
                                onSaveSubscriptionPlan = onSaveSubscriptionPlan,
                                onSeedStarterPlans = onSeedStarterPlans,
                                onVerifySchool = onVerifySchool
                            )

                            SuperAdminSection.ANALYTICS -> SuperAdminAnalyticsTab(
                                isHindi = isHindi,
                                kpis = kpis,
                                schools = schools
                            )

                            SuperAdminSection.SUPPORT -> SuperAdminSupportAndLogsTab(
                                isHindi = isHindi,
                                search = globalSearch,
                                tickets = tickets,
                                auditLogs = auditLogs,
                                onUpdateTicket = onUpdateTicket
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun superAdminSectionIcon(section: SuperAdminSection): ImageVector = when (section) {
    SuperAdminSection.OVERVIEW -> Icons.Filled.SpaceDashboard
    SuperAdminSection.SCHOOLS -> Icons.Filled.School
    SuperAdminSection.VERIFICATION -> Icons.Filled.DomainVerification
    SuperAdminSection.SUBSCRIPTIONS -> Icons.Filled.Subscriptions
    SuperAdminSection.ANALYTICS -> Icons.Filled.Analytics
    SuperAdminSection.SUPPORT -> Icons.Filled.SupportAgent
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuperAdminOverviewTab(
    isHindi: Boolean,
    kpis: SuperAdminKpis,
    schools: List<School>,
    auditLogs: List<AuditLog>,
    onSelectSection: (SuperAdminSection) -> Unit
) {
    val strings = LocalAppStrings.current
    SectionHeader(title = "${strings.openSuperAdmin} • ${SuperAdminSection.OVERVIEW.label(isHindi)}")

    // 12 Real Database-Driven KPI Cards
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = 3
    ) {
        val cardMod = Modifier.weight(1f).widthIn(min = 155.dp)
        KpiMetricCard(strings.totalSchools, kpis.totalSchools.toString(), Icons.Filled.School, MaterialTheme.colorScheme.primary, cardMod)
        KpiMetricCard(strings.pendingApps, kpis.pendingApplications.toString(), Icons.Filled.PendingActions, AmberWarning, cardMod)
        KpiMetricCard(strings.approvedSchools, kpis.approvedSchools.toString(), Icons.Filled.Verified, EmeraldSuccess, cardMod)
        KpiMetricCard(strings.rejectedApps, kpis.rejectedSchools.toString(), Icons.Filled.Cancel, RoseDanger, cardMod)
        KpiMetricCard(strings.activeSchools, kpis.activeSchools.toString(), Icons.Filled.CheckCircle, EmeraldSuccess, cardMod)
        KpiMetricCard(strings.suspendedSchools, kpis.suspendedSchools.toString(), Icons.Filled.PauseCircle, RoseDanger, cardMod)
        KpiMetricCard(strings.totalStudents, kpis.totalStudents.toString(), Icons.Filled.Groups, MaterialTheme.colorScheme.primary, cardMod)
        KpiMetricCard(strings.totalTeachers, kpis.totalTeachers.toString(), Icons.Filled.Badge, MaterialTheme.colorScheme.tertiary, cardMod)
        KpiMetricCard(strings.activeSubs, kpis.activeSubscriptions.toString(), Icons.Filled.Subscriptions, EmeraldSuccess, cardMod)
        KpiMetricCard(strings.expiredSubs, kpis.expiredSubscriptions.toString(), Icons.Filled.Warning, RoseDanger, cardMod)
        KpiMetricCard(strings.mrr, formatInr(kpis.mrrInr), Icons.Filled.CurrencyRupee, MaterialTheme.colorScheme.secondary, cardMod)
        KpiMetricCard(strings.totalPayments, formatInr(kpis.totalPaymentsInr), Icons.Filled.Payments, EmeraldSuccess, cardMod)
    }

    SectionHeader(
        title = if (isHindi) "त्वरित सत्यापन कतार" else "Priority Verification Queue",
        actionLabel = if (isHindi) "सभी देखें" else "Open Queue",
        onActionClick = { onSelectSection(SuperAdminSection.VERIFICATION) }
    )
    val queue = schools.filter {
        it.verificationStatus == VerificationStatus.PENDING.name ||
            it.verificationStatus == VerificationStatus.UNDER_REVIEW.name ||
            it.verificationStatus == VerificationStatus.MORE_INFO_REQUIRED.name
    }.take(4)

    if (queue.isEmpty()) {
        EmptyStateCard(
            title = if (isHindi) "कोई लंबित आवेदन नहीं" else "Verification queue is clear",
            subtitle = if (isHindi) "नए स्कूल आवेदन सबमिट होने पर यहाँ दिखाई देंगे।" else "Newly submitted school registrations will appear here."
        )
    } else {
        queue.forEach { school ->
            val vStatus = VerificationStatus.fromRaw(school.verificationStatus)
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(school.schoolName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${school.district}, ${school.state} • ${school.affiliationBoard} • Reg: ${school.registrationNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPillBadge(verificationBadgeLabel(vStatus, strings), verificationBadgeTone(vStatus))
                }
            }
        }
    }

    if (auditLogs.isNotEmpty()) {
        SectionHeader(
            title = strings.auditLogsTitle,
            actionLabel = if (isHindi) "सभी लॉग" else "All Logs",
            onActionClick = { onSelectSection(SuperAdminSection.SUPPORT) }
        )
        auditLogs.take(5).forEach { log ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${log.action} • ${log.schoolName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text("${log.actorName}: ${log.details}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuperAdminSchoolsTab(
    isHindi: Boolean,
    initialSearch: String,
    schools: List<School>,
    onVerifySchool: (School, VerificationStatus, SubscriptionStatus, String?, String?, String?, String?) -> Unit,
    onInspectSchool: (School) -> Unit
) {
    val strings = LocalAppStrings.current
    var localSearch by remember(initialSearch) { mutableStateOf(initialSearch) }
    var stateFilter by remember { mutableStateOf("ALL") }
    var districtFilter by remember { mutableStateOf("ALL") }
    var verificationFilter by remember { mutableStateOf("ALL") }
    var subscriptionFilter by remember { mutableStateOf("ALL") }
    var institutionTypeFilter by remember { mutableStateOf("ALL") }
    var currentPage by remember { mutableIntStateOf(0) }
    var inspectingSchool by remember { mutableStateOf<School?>(null) }

    val availableStates = remember(schools) {
        listOf("ALL") + schools.mapNotNull { it.state.takeIf(String::isNotBlank) }.distinct().sorted()
    }
    val availableDistricts = remember(schools, stateFilter) {
        listOf("ALL") + schools
            .filter { stateFilter == "ALL" || it.state.equals(stateFilter, ignoreCase = true) }
            .mapNotNull { it.district.takeIf(String::isNotBlank) }
            .distinct()
            .sorted()
    }

    val filtered = remember(schools, localSearch, stateFilter, districtFilter, verificationFilter, subscriptionFilter, institutionTypeFilter) {
        Phase2Analytics.filterSchools(
            schools = schools,
            query = localSearch,
            stateFilter = stateFilter,
            districtFilter = districtFilter,
            verificationFilter = verificationFilter,
            subscriptionFilter = subscriptionFilter,
            institutionTypeFilter = institutionTypeFilter
        )
    }
    val pageItems = remember(filtered, currentPage) {
        Phase2Analytics.paginateList(filtered, currentPage, pageSize = 6)
    }

    SectionHeader(title = SuperAdminSection.SCHOOLS.label(isHindi))

    OutlinedTextField(
        value = localSearch,
        onValueChange = {
            localSearch = it
            currentPage = 0
        },
        label = { Text(if (isHindi) "स्कूल नाम या पंजीकरण खोजें" else "Search by school name, principal, or reg #") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    // Institution Type + Verification Status Filter rows
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            "ALL" to (if (isHindi) "सभी संस्थान" else "All Institutions"),
            "SCHOOL" to (if (isHindi) "स्कूल" else "Schools"),
            "COLLEGE" to (if (isHindi) "कॉलेज" else "Colleges")
        ).forEach { (key, label) ->
            FilterChip(
                selected = institutionTypeFilter == key,
                onClick = {
                    institutionTypeFilter = key
                    currentPage = 0
                },
                label = { Text(label) },
                modifier = Modifier.testTag("super_admin_inst_filter_${key.lowercase()}")
            )
        }
        listOf("ALL", VerificationStatus.PENDING.name, VerificationStatus.UNDER_REVIEW.name, VerificationStatus.MORE_INFO_REQUIRED.name, VerificationStatus.APPROVED.name, VerificationStatus.REJECTED.name, VerificationStatus.SUSPENDED.name).forEach { st ->
            FilterChip(
                selected = verificationFilter == st,
                onClick = {
                    verificationFilter = st
                    currentPage = 0
                },
                label = { Text(if (st == "ALL") (if (isHindi) "सभी स्थिति" else "All Status") else st.replace('_', ' ')) }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("ALL", SubscriptionStatus.ACTIVE.name, SubscriptionStatus.TRIAL.name, SubscriptionStatus.EXPIRED.name).forEach { sub ->
            FilterChip(
                selected = subscriptionFilter == sub,
                onClick = {
                    subscriptionFilter = sub
                    currentPage = 0
                },
                label = { Text(if (sub == "ALL") (if (isHindi) "सभी प्लान" else "All Plans") else "Sub: $sub") }
            )
        }
        availableStates.forEach { stateName ->
            FilterChip(
                selected = stateFilter == stateName,
                onClick = {
                    stateFilter = stateName
                    districtFilter = "ALL"
                    currentPage = 0
                },
                label = { Text(if (stateName == "ALL") (if (isHindi) "सभी राज्य" else "All States") else stateName) }
            )
        }
        if (availableDistricts.size > 1) {
            availableDistricts.forEach { dist ->
                FilterChip(
                    selected = districtFilter == dist,
                    onClick = {
                        districtFilter = dist
                        currentPage = 0
                    },
                    label = { Text(if (dist == "ALL") (if (isHindi) "सभी जिले" else "All Districts") else dist) }
                )
            }
        }
    }

    if (filtered.isEmpty()) {
        EmptyStateCard(
            title = strings.noRecordsTitle,
            subtitle = if (isHindi) "फ़िल्टर या खोज बदलकर पुनः प्रयास करें।" else "No registered schools match the active filters."
        )
    } else {
        pageItems.forEach { school ->
            val vStatus = VerificationStatus.fromRaw(school.verificationStatus)
            val sStatus = SubscriptionStatus.fromRaw(school.subscriptionStatus)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${school.schoolName} (${school.institutionType})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${school.institutionCode.ifBlank { school.joinCode }} • ${school.district}, ${school.state} (${school.pinCode}) • ${school.affiliationBoard}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPillBadge(verificationBadgeLabel(vStatus, strings), verificationBadgeTone(vStatus))
                    }
                    Text(
                        text = "Owner: ${school.ownerName.ifBlank { school.principalName }} • Contact: ${school.contactPhone} (${school.contactEmail})",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Registered: ${formatTimestampShort(school.createdAt?.seconds)} • Plan: ${school.subscriptionPlan} (${sStatus.name})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { inspectingSchool = school }) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isHindi) "विवरण" else "Details")
                        }
                        if (vStatus != VerificationStatus.APPROVED) {
                            Button(
                                onClick = {
                                    onVerifySchool(
                                        school,
                                        VerificationStatus.APPROVED,
                                        SubscriptionStatus.ACTIVE,
                                        null,
                                        "Activated from School Management",
                                        null,
                                        if (vStatus == VerificationStatus.SUSPENDED) "SCHOOL_REACTIVATED" else "SCHOOL_ACTIVATED"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                            ) {
                                Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (vStatus == VerificationStatus.SUSPENDED) (if (isHindi) "पुनः सक्रिय करें" else "Reactivate") else (if (isHindi) "सक्रिय करें" else "Activate"))
                            }
                        }
                        if (vStatus != VerificationStatus.SUSPENDED) {
                            OutlinedButton(
                                onClick = {
                                    onVerifySchool(
                                        school,
                                        VerificationStatus.SUSPENDED,
                                        SubscriptionStatus.EXPIRED,
                                        "Suspended via School Management",
                                        null,
                                        null,
                                        "SCHOOL_SUSPENDED"
                                    )
                                }
                            ) {
                                Icon(Icons.Filled.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.suspendBtn)
                            }
                        }
                        TextButton(onClick = { onInspectSchool(school) }) {
                            Text(if (isHindi) "कैंपस खोलें" else "Open Campus")
                        }
                    }
                }
            }
        }
        PaginationBar(
            currentPage = currentPage,
            totalItems = filtered.size,
            pageSize = 6,
            onPageChange = { currentPage = it },
            isHindi = isHindi
        )
    }

    if (inspectingSchool != null) {
        val sc = inspectingSchool!!
        AlertDialog(
            onDismissRequest = { inspectingSchool = null },
            title = { Text(sc.schoolName) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text("Type: ${sc.institutionType} • Institution Code: ${sc.institutionCode.ifBlank { sc.joinCode }}")
                    Text("Owner: ${sc.ownerName.ifBlank { sc.principalName }} (${sc.ownerEmail.ifBlank { sc.contactEmail }})")
                    Text("Principal / Director: ${sc.principalName} • Authorized Admin: ${sc.authorizedAdminName.ifBlank { sc.principalName }}")
                    Text("Phone: ${sc.contactPhone} • Email: ${sc.contactEmail}")
                    if (sc.website.isNotBlank()) Text("Website: ${sc.website}")
                    Text("Address: ${sc.address}, ${sc.district}, ${sc.state} - ${sc.pinCode}")
                    Text("Reg #: ${sc.registrationNumber} • Board: ${sc.affiliationBoard} • Strength: ${sc.studentStrength}")
                    if (sc.recognitionDetails.isNotBlank()) Text("Recognition: ${sc.recognitionDetails}")
                    Text("Document: ${sc.verificationDocName}")
                    Text("Registered On: ${formatTimestampShort(sc.createdAt?.seconds)}")
                    Text("Subscription: ${sc.subscriptionPlan} • ${sc.billingCycle} • ${formatInr(sc.monthlyPriceInr)}/mo (${sc.subscriptionStatus})")
                    Text("Academic Year: ${sc.academicYear} • Working Days: ${sc.workingDays}")
                }
            },
            confirmButton = {
                Button(onClick = {
                    inspectingSchool = null
                    onInspectSchool(sc)
                }) { Text(if (isHindi) "कैंपस खोलें" else "Open Workspace") }
            },
            dismissButton = { TextButton(onClick = { inspectingSchool = null }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuperAdminVerificationTab(
    isHindi: Boolean,
    search: String,
    schools: List<School>,
    onVerifySchool: (School, VerificationStatus, SubscriptionStatus, String?, String?, String?, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var statusFilter by remember { mutableStateOf("QUEUE") }
    var docPreviewSchool by remember { mutableStateOf<School?>(null) }
    var confirmApproveSchool by remember { mutableStateOf<School?>(null) }
    var confirmRejectSchool by remember { mutableStateOf<School?>(null) }
    var requestInfoSchool by remember { mutableStateOf<School?>(null) }
    var reviewNotesInput by remember { mutableStateOf("") }
    var reasonInput by remember { mutableStateOf("") }

    val filtered = remember(schools, search, statusFilter) {
        schools.filter { school ->
            val matchesQuery = search.isBlank() ||
                school.schoolName.contains(search, ignoreCase = true) ||
                school.registrationNumber.contains(search, ignoreCase = true)
            val matchesTab = when (statusFilter) {
                "QUEUE" -> school.verificationStatus in listOf(
                    VerificationStatus.PENDING.name,
                    VerificationStatus.UNDER_REVIEW.name,
                    VerificationStatus.MORE_INFO_REQUIRED.name
                )
                "ALL" -> true
                else -> school.verificationStatus == statusFilter
            }
            matchesQuery && matchesTab
        }
    }

    SectionHeader(title = SuperAdminSection.VERIFICATION.label(isHindi))

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            "QUEUE" to (if (isHindi) "लंबित कतार" else "Active Queue"),
            VerificationStatus.PENDING.name to strings.verificationPendingBadge,
            VerificationStatus.UNDER_REVIEW.name to strings.verificationUnderReviewBadge,
            VerificationStatus.MORE_INFO_REQUIRED.name to strings.verificationMoreInfoBadge,
            VerificationStatus.APPROVED.name to strings.verificationApprovedBadge,
            VerificationStatus.REJECTED.name to strings.verificationRejectedBadge,
            "ALL" to (if (isHindi) "सभी" else "All")
        ).forEach { (key, label) ->
            FilterChip(
                selected = statusFilter == key,
                onClick = { statusFilter = key },
                label = { Text(label) }
            )
        }
    }

    if (filtered.isEmpty()) {
        EmptyStateCard(
            title = if (isHindi) "इस श्रेणी में कोई आवेदन नहीं" else "No applications in this filter",
            subtitle = if (isHindi) "सत्यापन के लिए नया स्कूल आवेदन सबमिट होने की प्रतीक्षा है।" else "Applications awaiting review or action will appear here."
        )
    } else {
        filtered.forEach { school ->
            val vStatus = VerificationStatus.fromRaw(school.verificationStatus)
            val sStatus = SubscriptionStatus.fromRaw(school.subscriptionStatus)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${school.schoolName} (${school.institutionType})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Reg: ${school.registrationNumber} • ${school.affiliationBoard} • ${school.district}, ${school.state}", style = MaterialTheme.typography.bodySmall)
                        }
                        StatusPillBadge(verificationBadgeLabel(vStatus, strings), verificationBadgeTone(vStatus))
                    }
                    Text("Principal: ${school.principalName} • Admin: ${school.authorizedAdminName.ifBlank { school.principalName }} • ${school.contactPhone} • ${school.contactEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!school.reviewNotes.isNullOrBlank()) {
                        Text("${strings.internalReviewNotes}: ${school.reviewNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (!school.infoRequestMessage.isNullOrBlank()) {
                        Text("Requested Info: ${school.infoRequestMessage}", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { docPreviewSchool = school }) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isHindi) "दस्तावेज़ देखें" else "Preview Document")
                        }
                        OutlinedButton(
                            onClick = {
                                onVerifySchool(
                                    school,
                                    VerificationStatus.UNDER_REVIEW,
                                    sStatus,
                                    null,
                                    "Marked under review",
                                    null,
                                    "VERIFICATION_UNDER_REVIEW"
                                )
                            }
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.markUnderReviewBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                reasonInput = school.infoRequestMessage ?: ""
                                reviewNotesInput = school.reviewNotes ?: ""
                                requestInfoSchool = school
                            }
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.requestMoreInfoBtn)
                        }
                        Button(
                            onClick = {
                                reviewNotesInput = school.reviewNotes ?: ""
                                confirmApproveSchool = school
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.approveBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                reasonInput = ""
                                reviewNotesInput = school.reviewNotes ?: ""
                                confirmRejectSchool = school
                            }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.rejectBtn)
                        }
                    }
                }
            }
        }
    }

    if (docPreviewSchool != null) {
        val sc = docPreviewSchool!!
        AlertDialog(
            onDismissRequest = { docPreviewSchool = null },
            title = { Text(if (isHindi) "अपलोड दस्तावेज़ पूर्वावलोकन" else "Uploaded Verification Document") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(sc.verificationDocName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("School: ${sc.schoolName}", style = MaterialTheme.typography.bodySmall)
                            Text("Affiliation Board: ${sc.affiliationBoard}", style = MaterialTheme.typography.bodySmall)
                            Text("Registration No.: ${sc.registrationNumber}", style = MaterialTheme.typography.bodySmall)
                            Text("DPDP Act 2023 Consent: ${if (sc.dpdpConsentAccepted) "Accepted" else "Not Accepted"}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { docPreviewSchool = null }) { Text("Close") } }
        )
    }

    if (confirmApproveSchool != null) {
        val sc = confirmApproveSchool!!
        AlertDialog(
            onDismissRequest = { confirmApproveSchool = null },
            title = { Text(strings.confirmApproveTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isHindi) "क्या आप ${sc.schoolName} को स्वीकृत और सक्रिय करना चाहते हैं?" else "Approve ${sc.schoolName} and activate its ${sc.subscriptionPlan} subscription?")
                    OutlinedTextField(
                        value = reviewNotesInput,
                        onValueChange = { reviewNotesInput = it },
                        label = { Text(strings.internalReviewNotes) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                    onClick = {
                        onVerifySchool(
                            sc,
                            VerificationStatus.APPROVED,
                            SubscriptionStatus.ACTIVE,
                            null,
                            reviewNotesInput.ifBlank { "Verified & approved" },
                            null,
                            "VERIFICATION_APPROVED"
                        )
                        confirmApproveSchool = null
                    }
                ) { Text(strings.approveBtn) }
            },
            dismissButton = { TextButton(onClick = { confirmApproveSchool = null }) { Text(strings.cancel) } }
        )
    }

    if (confirmRejectSchool != null) {
        val sc = confirmRejectSchool!!
        AlertDialog(
            onDismissRequest = { confirmRejectSchool = null },
            title = { Text(strings.confirmRejectTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(sc.schoolName, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text(if (isHindi) "अस्वीकृति कारण (अनिवार्य)" else "Rejection Reason (Required)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reviewNotesInput,
                        onValueChange = { reviewNotesInput = it },
                        label = { Text(strings.internalReviewNotes) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reasonInput.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    onClick = {
                        onVerifySchool(
                            sc,
                            VerificationStatus.REJECTED,
                            SubscriptionStatus.EXPIRED,
                            reasonInput.trim(),
                            reviewNotesInput.ifBlank { null },
                            null,
                            "VERIFICATION_REJECTED"
                        )
                        confirmRejectSchool = null
                    }
                ) { Text(strings.rejectBtn) }
            },
            dismissButton = { TextButton(onClick = { confirmRejectSchool = null }) { Text(strings.cancel) } }
        )
    }

    if (requestInfoSchool != null) {
        val sc = requestInfoSchool!!
        AlertDialog(
            onDismissRequest = { requestInfoSchool = null },
            title = { Text(strings.requestMoreInfoBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text(if (isHindi) "स्कूल से अपेक्षित जानकारी" else "Message to School Admin") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reviewNotesInput,
                        onValueChange = { reviewNotesInput = it },
                        label = { Text(strings.internalReviewNotes) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reasonInput.trim().length >= 3,
                    onClick = {
                        onVerifySchool(
                            sc,
                            VerificationStatus.MORE_INFO_REQUIRED,
                            SubscriptionStatus.fromRaw(sc.subscriptionStatus),
                            null,
                            reviewNotesInput.ifBlank { null },
                            reasonInput.trim(),
                            "VERIFICATION_MORE_INFO_REQUESTED"
                        )
                        requestInfoSchool = null
                    }
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { requestInfoSchool = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun SuperAdminSubscriptionsTab(
    isHindi: Boolean,
    kpis: SuperAdminKpis,
    schools: List<School>,
    subscriptionPlans: List<SubscriptionPlanConfig>,
    onSaveSubscriptionPlan: (String?, String, String, String, Long, Long, Long, Long, String, String, Boolean) -> Unit,
    onSeedStarterPlans: () -> Unit,
    onVerifySchool: (School, VerificationStatus, SubscriptionStatus, String?, String?, String?, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var editingPlan by remember { mutableStateOf<SubscriptionPlanConfig?>(null) }
    var showPlanDialog by remember { mutableStateOf(false) }

    SectionHeader(title = SuperAdminSection.SUBSCRIPTIONS.label(isHindi))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiMetricCard(strings.activeSubs, kpis.activeSubscriptions.toString(), Icons.Filled.CheckCircle, EmeraldSuccess, Modifier.weight(1f))
        KpiMetricCard(strings.trialSubs, kpis.trialSubscriptions.toString(), Icons.Filled.PendingActions, AmberWarning, Modifier.weight(1f))
        KpiMetricCard(strings.expiredSubs, kpis.expiredSubscriptions.toString(), Icons.Filled.Warning, RoseDanger, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiMetricCard(strings.mrr, formatInr(kpis.mrrInr), Icons.Filled.CurrencyRupee, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        KpiMetricCard(strings.annualRevenue, formatInr(kpis.annualRevenueInr), Icons.Filled.AccountBalanceWallet, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
    }

    // Configurable SaaS Plan Manager
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(strings.managePlansTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (subscriptionPlans.isEmpty()) {
                OutlinedButton(onClick = onSeedStarterPlans) { Text(strings.seedStarterPlansBtn) }
            }
            Button(onClick = { editingPlan = null; showPlanDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.createPlanBtn)
            }
        }
    }

    if (subscriptionPlans.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            subscriptionPlans.forEach { plan ->
                val count = schools.count { it.subscriptionPlanId == plan.id || it.subscriptionPlan == plan.code }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.width(230.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isHindi) plan.nameHi else plan.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { editingPlan = plan; showPlanDialog = true }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Plan", modifier = Modifier.size(16.dp))
                            }
                        }
                        Text("${formatInr(plan.monthlyPriceInr)}/mo • ${formatInr(plan.annualPriceInr)}/yr", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("$count ${if (isHindi) "स्कूल" else "schools"} • Max ${plan.maxStudents} stu", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    SectionHeader(title = if (isHindi) "आगामी नवीनीकरण और स्कूल प्लान" else "School Subscriptions & Renewals")
    val renewals = schools.sortedBy { it.subscriptionStatus == SubscriptionStatus.ACTIVE.name }
    if (renewals.isEmpty()) {
        EmptyStateCard(title = strings.noRecordsTitle, subtitle = if (isHindi) "अभी कोई सब्सक्रिप्शन नहीं।" else "No school subscriptions created yet.")
    } else {
        renewals.forEach { school ->
            val subStatus = SubscriptionStatus.fromRaw(school.subscriptionStatus)
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(school.schoolName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${school.subscriptionPlan} (${school.billingCycle}) • ${formatInr(school.monthlyPriceInr)}/mo", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPillBadge(
                            label = subStatus.name,
                            tone = when (subStatus) {
                                SubscriptionStatus.ACTIVE -> BadgeTone.SUCCESS
                                SubscriptionStatus.TRIAL -> BadgeTone.WARNING
                                SubscriptionStatus.EXPIRED -> BadgeTone.DANGER
                            }
                        )
                        if (subStatus != SubscriptionStatus.ACTIVE) {
                            TextButton(
                                onClick = {
                                    onVerifySchool(
                                        school,
                                        VerificationStatus.fromRaw(school.verificationStatus),
                                        SubscriptionStatus.ACTIVE,
                                        null,
                                        "Subscription activated",
                                        null,
                                        "SUBSCRIPTION_ACTIVATED"
                                    )
                                }
                            ) { Text(strings.activateSubBtn) }
                        }
                    }
                }
            }
        }
    }

    if (showPlanDialog) {
        PlanEditorDialog(
            isHindi = isHindi,
            existing = editingPlan,
            onDismiss = { showPlanDialog = false },
            onSave = { code, nameEn, nameHi, monthly, annual, maxStu, maxStf, featEn, featHi, active ->
                onSaveSubscriptionPlan(editingPlan?.id, code, nameEn, nameHi, monthly, annual, maxStu, maxStf, featEn, featHi, active)
                showPlanDialog = false
            }
        )
    }
}

@Composable
private fun SuperAdminAnalyticsTab(
    isHindi: Boolean,
    kpis: SuperAdminKpis,
    schools: List<School>
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val emptyMsg = if (isHindi) "चार्ट देखने के लिए स्कूल डेटा प्रतीक्षित है।" else "Waiting for registered schools in Firestore to plot live analytics."

    SectionHeader(title = SuperAdminSection.ANALYTICS.label(isHindi))

    // 1. Registrations Over Time
    val byMonth = remember(schools) {
        schools.groupBy { formatMonthKey(it.createdAt?.seconds) }
            .entries.take(6)
            .map { (month, list) -> ChartSeriesPoint(month, list.size.toFloat(), primary) }
    }
    SaaSBarChartCard(
        title = if (isHindi) "1. समय के साथ स्कूल पंजीकरण" else "1. School Registrations Over Time",
        points = byMonth,
        emptyLabel = emptyMsg
    )

    // 2. Approved vs Rejected Applications
    SaaSBarChartCard(
        title = if (isHindi) "2. स्वीकृत बनाम अस्वीकृत आवेदन" else "2. Approved vs Rejected Applications",
        points = listOf(
            ChartSeriesPoint(if (isHindi) "स्वीकृत" else "Approved", kpis.approvedSchools.toFloat(), EmeraldSuccess),
            ChartSeriesPoint(if (isHindi) "लंबित" else "Pending", kpis.pendingApplications.toFloat(), AmberWarning),
            ChartSeriesPoint(if (isHindi) "अस्वीकृत" else "Rejected", kpis.rejectedSchools.toFloat(), RoseDanger)
        ),
        emptyLabel = emptyMsg
    )

    // 3. Subscription Distribution
    SaaSDonutChartCard(
        title = if (isHindi) "3. सब्सक्रिप्शन वितरण" else "3. Subscription Distribution",
        slices = listOf(
            ChartSeriesPoint("ACTIVE", kpis.activeSubscriptions.toFloat(), EmeraldSuccess),
            ChartSeriesPoint("TRIAL", kpis.trialSubscriptions.toFloat(), AmberWarning),
            ChartSeriesPoint("EXPIRED", kpis.expiredSubscriptions.toFloat(), RoseDanger)
        ),
        centerLabel = "${schools.size} total",
        emptyLabel = emptyMsg
    )

    // 4. Revenue Trends
    val revByMonth = remember(schools) {
        schools.filter { it.subscriptionStatus == SubscriptionStatus.ACTIVE.name }
            .groupBy { formatMonthKey(it.createdAt?.seconds) }
            .entries.take(6)
            .map { (month, list) -> ChartSeriesPoint(month, list.sumOf { it.monthlyPriceInr }.toFloat(), secondary) }
    }
    SaaSTrendLineChartCard(
        title = if (isHindi) "4. राजस्व रुझान (MRR)" else "4. Monthly Recurring Revenue Trends",
        points = revByMonth,
        lineColor = secondary,
        emptyLabel = emptyMsg,
        valueFormatter = { formatInr(it.toLong()) }
    )

    // 5. School Growth (cumulative)
    val cumulative = remember(byMonth) {
        var running = 0f
        byMonth.map { pt ->
            running += pt.value
            pt.copy(value = running)
        }
    }
    SaaSTrendLineChartCard(
        title = if (isHindi) "5. संचयी स्कूल वृद्धि" else "5. Cumulative School Growth",
        points = cumulative,
        lineColor = primary,
        emptyLabel = emptyMsg
    )

    // 6. Active vs Suspended Schools
    SaaSDonutChartCard(
        title = if (isHindi) "6. सक्रिय बनाम निलंबित स्कूल" else "6. Active vs Suspended Schools",
        slices = listOf(
            ChartSeriesPoint(if (isHindi) "सक्रिय" else "Active", kpis.activeSchools.toFloat(), EmeraldSuccess),
            ChartSeriesPoint(if (isHindi) "निलंबित" else "Suspended", kpis.suspendedSchools.toFloat(), RoseDanger),
            ChartSeriesPoint(if (isHindi) "लंबित" else "Queue", kpis.pendingApplications.toFloat(), AmberWarning)
        ),
        centerLabel = "${kpis.activeSchools} active",
        emptyLabel = emptyMsg
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuperAdminSupportAndLogsTab(
    isHindi: Boolean,
    search: String,
    tickets: List<SupportTicket>,
    auditLogs: List<AuditLog>,
    onUpdateTicket: (String, TicketStatus, String?, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var ticketFilter by remember { mutableStateOf("ALL") }
    var ticketPage by remember { mutableIntStateOf(0) }
    var editingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    val filteredTickets = remember(tickets, search, ticketFilter) {
        tickets.filter { t ->
            val q = search.isBlank() || t.subject.contains(search, true) || t.schoolName.contains(search, true)
            val s = ticketFilter == "ALL" || t.status == ticketFilter
            q && s
        }
    }
    val pagedTickets = remember(filteredTickets, ticketPage) {
        Phase2Analytics.paginateList(filteredTickets, ticketPage, pageSize = 5)
    }

    SectionHeader(title = strings.supportTicketsTitle)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("ALL").plus(TicketStatus.entries.map { it.name }).forEach { st ->
            FilterChip(
                selected = ticketFilter == st,
                onClick = { ticketFilter = st; ticketPage = 0 },
                label = { Text(if (st == "ALL") (if (isHindi) "सभी" else "All") else TicketStatus.fromRaw(st).label(isHindi)) }
            )
        }
    }

    if (filteredTickets.isEmpty()) {
        EmptyStateCard(
            title = strings.noRecordsTitle,
            subtitle = if (isHindi) "अभी कोई सहायता टिकट नहीं है।" else "No support tickets match the selected status."
        )
    } else {
        pagedTickets.forEach { ticket ->
            val tStatus = TicketStatus.fromRaw(ticket.status)
            val resolutionTime = Phase2Analytics.formatResolutionDuration(ticket.createdAt?.seconds, ticket.resolvedAt?.seconds)
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ticket.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${ticket.schoolName} • ${ticket.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPillBadge(
                            label = tStatus.label(isHindi),
                            tone = when (tStatus) {
                                TicketStatus.OPEN -> BadgeTone.DANGER
                                TicketStatus.IN_PROGRESS, TicketStatus.WAITING_FOR_RESPONSE -> BadgeTone.WARNING
                                TicketStatus.RESOLVED, TicketStatus.CLOSED -> BadgeTone.SUCCESS
                            }
                        )
                    }
                    Text(
                        text = "Assigned: ${ticket.assignedTo?.takeIf { it.isNotBlank() } ?: "Unassigned"} • Resolution Time: $resolutionTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!ticket.internalNotes.isNullOrBlank()) {
                        Text("Notes: ${ticket.internalNotes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editingTicket = ticket }) {
                            Icon(Icons.Filled.AssignmentInd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isHindi) "प्रबंधित करें" else "Manage Ticket")
                        }
                        if (tStatus != TicketStatus.RESOLVED && tStatus != TicketStatus.CLOSED) {
                            TextButton(onClick = { onUpdateTicket(ticket.id, TicketStatus.RESOLVED, ticket.assignedTo, ticket.internalNotes) }) {
                                Text(strings.resolveTicket)
                            }
                        }
                    }
                }
            }
        }
        PaginationBar(ticketPage, filteredTickets.size, 5, { ticketPage = it }, isHindi)
    }

    SectionHeader(title = strings.auditLogsTitle)
    var logPage by remember { mutableIntStateOf(0) }
    val filteredLogs = remember(auditLogs, search) {
        if (search.isBlank()) auditLogs else auditLogs.filter {
            it.schoolName.contains(search, true) || it.action.contains(search, true) || it.details.contains(search, true)
        }
    }
    val pagedLogs = remember(filteredLogs, logPage) {
        Phase2Analytics.paginateList(filteredLogs, logPage, pageSize = 8)
    }
    if (filteredLogs.isEmpty()) {
        EmptyStateCard(title = strings.noRecordsTitle, subtitle = if (isHindi) "ऑडिट गतिविधियाँ यहाँ दर्ज होंगी।" else "All verification and admin audit events are recorded here.")
    } else {
        pagedLogs.forEach { log ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${log.action} • ${log.schoolName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(formatTimestampShort(log.createdAt?.seconds), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${log.actorName} (${log.actorUid.take(8)}): ${log.details}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!log.previousStatus.isNullOrBlank() || !log.newStatus.isNullOrBlank() || !log.reason.isNullOrBlank()) {
                        Text(
                            text = "Transition: ${log.previousStatus ?: "—"} -> ${log.newStatus ?: "—"}${log.reason?.let { " • Reason: $it" } ?: ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        PaginationBar(logPage, filteredLogs.size, 8, { logPage = it }, isHindi)
    }

    if (editingTicket != null) {
        val tkt = editingTicket!!
        var status by remember(tkt) { mutableStateOf(TicketStatus.fromRaw(tkt.status)) }
        var assigned by remember(tkt) { mutableStateOf(tkt.assignedTo ?: "") }
        var notes by remember(tkt) { mutableStateOf(tkt.internalNotes ?: "") }
        AlertDialog(
            onDismissRequest = { editingTicket = null },
            title = { Text(tkt.subject) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TicketStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label(isHindi)) }
                            )
                        }
                    }
                    OutlinedTextField(assigned, { assigned = it }, label = { Text(if (isHindi) "स्टाफ को सौंपें" else "Assign Staff") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text(strings.internalReviewNotes) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateTicket(tkt.id, status, assigned.ifBlank { null }, notes.ifBlank { null })
                    editingTicket = null
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { editingTicket = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun PlanEditorDialog(
    isHindi: Boolean,
    existing: SubscriptionPlanConfig?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, Long, Long, Long, String, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var code by remember(existing) { mutableStateOf(existing?.code ?: "") }
    var nameEn by remember(existing) { mutableStateOf(existing?.nameEn ?: "") }
    var nameHi by remember(existing) { mutableStateOf(existing?.nameHi ?: "") }
    var monthly by remember(existing) { mutableStateOf(existing?.monthlyPriceInr?.toString() ?: "1999") }
    var annual by remember(existing) { mutableStateOf(existing?.annualPriceInr?.toString() ?: "19990") }
    var maxStu by remember(existing) { mutableStateOf(existing?.maxStudents?.toString() ?: "1000") }
    var maxStf by remember(existing) { mutableStateOf(existing?.maxStaff?.toString() ?: "100") }
    var featEn by remember(existing) { mutableStateOf(existing?.featuresSummaryEn ?: "Attendance, fees & parent app") }
    var featHi by remember(existing) { mutableStateOf(existing?.featuresSummaryHi ?: "उपस्थिति, फीस और अभिभावक ऐप") }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) strings.createPlanBtn else if (isHindi) "प्लान संपादित करें" else "Edit Subscription Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(code, { code = it.uppercase() }, label = { Text("Plan Code (e.g. STANDARD)") }, singleLine = true)
                OutlinedTextField(nameEn, { nameEn = it }, label = { Text("Plan Name (English)") }, singleLine = true)
                OutlinedTextField(nameHi, { nameHi = it }, label = { Text("Plan Name (Hindi)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(monthly, { monthly = it.filter(Char::isDigit) }, label = { Text("Monthly ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(annual, { annual = it.filter(Char::isDigit) }, label = { Text("Annual ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(maxStu, { maxStu = it.filter(Char::isDigit) }, label = { Text("Max Students") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(maxStf, { maxStf = it.filter(Char::isDigit) }, label = { Text("Max Staff") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(featEn, { featEn = it }, label = { Text("Features Summary (EN)") })
                OutlinedTextField(featHi, { featHi = it }, label = { Text("Features Summary (HI)") })
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isHindi) "सक्रिय प्लान" else "Plan Active", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.trim().length >= 2 && nameEn.trim().length >= 2 && nameHi.trim().length >= 2) {
                        onSave(
                            code, nameEn, nameHi,
                            monthly.toLongOrNull() ?: 0L,
                            annual.toLongOrNull() ?: 0L,
                            maxStu.toLongOrNull() ?: 100L,
                            maxStf.toLongOrNull() ?: 20L,
                            featEn, featHi, active
                        )
                    }
                }
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
