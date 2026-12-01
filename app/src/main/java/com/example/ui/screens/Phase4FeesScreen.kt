package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicYear
import com.example.data.model.FeeCategory
import com.example.data.model.FeeFrequency
import com.example.data.model.FeePaymentRecord
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.FeeStructure
import com.example.data.model.IdCardRecord
import com.example.data.model.PaymentMethodType
import com.example.data.model.Phase4Analytics
import com.example.data.model.Phase4Permissions
import com.example.data.model.Phase4Validator
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.UserRole
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.EduNexQrCode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.QrCodeMatrixView
import com.example.ui.components.QrPassVerifyDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import com.example.util.PdfExportHelper

private enum class FeesWorkspaceTab(val en: String, val hi: String) {
    INVOICES("Invoices", "चालान"),
    STRUCTURES("Fee Structures", "फीस संरचना"),
    RECEIPTS("Receipts", "रसीदें"),
    REPORTS("Reports", "रिपोर्ट")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase4FeesScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    actorName: String,
    school: School,
    todayDateKey: String,
    isBusy: Boolean,
    students: List<Student>,
    academicYears: List<AcademicYear>,
    classes: List<SchoolClass>,
    feeStructures: List<FeeStructure>,
    fees: List<FeeRecord>,
    feePayments: List<FeePaymentRecord>,
    onSaveFeeStructure: (
        editingStructure: FeeStructure?,
        name: String,
        category: FeeCategory,
        customCategoryName: String?,
        amountInr: Long,
        frequency: FeeFrequency,
        applicableClassId: String,
        applicableClassName: String,
        academicYearId: String,
        academicYearName: String,
        dueDate: String?,
        description: String?,
        active: Boolean
    ) -> Unit,
    onAssignFeesToStudents: (
        targetStudents: List<Student>,
        title: String,
        category: FeeCategory,
        customCategory: String?,
        amountInr: Long,
        discountInr: Long,
        lateFeeInr: Long,
        dueDate: String,
        academicYearId: String,
        academicYearName: String,
        feeStructureId: String?
    ) -> Unit,
    onRecordPaymentAndIssueReceipt: (
        fee: FeeRecord,
        student: Student?,
        amountPaidInr: Long,
        paymentDate: String,
        paymentMethod: PaymentMethodType,
        customMethodName: String?,
        referenceNumber: String?,
        remarks: String?,
        onIssued: (FeePaymentRecord) -> Unit
    ) -> Unit,
    onSubmitPaymentRef: (FeeRecord, String, String) -> Unit,
    onNotify: (String) -> Unit,
    idCards: List<IdCardRecord> = emptyList()
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val canManage = Phase4Permissions.canManageFees(activeRole)
    val isFamilySelf = activeRole == UserRole.PARENT || activeRole == UserRole.STUDENT
    val isStudentSelf = activeRole == UserRole.STUDENT

    if (!canManage && !isFamilySelf) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 900.dp)) {
                EmptyStateCard(
                    title = if (isHindi) "वित्तीय डेटा प्रतिबंधित" else "Finance Access Restricted",
                    subtitle = "Fee structures, invoices, and payment receipts are accessible only to School Leadership, Accountant, Parents, and Students."
                )
            }
        }
        return
    }

    var previewReceipt by remember { mutableStateOf<FeePaymentRecord?>(null) }
    var showQrVerifyDialog by remember { mutableStateOf(false) }

    val saveReceiptPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val receipt = previewReceipt
        if (uri != null && receipt != null) {
            PdfExportHelper.writeFeeReceiptPdfToUri(context, uri, school, receipt)
                .onSuccess { onNotify("Downloaded Receipt ${receipt.receiptNumber} PDF") }
                .onFailure { onNotify(it.localizedMessage ?: "PDF download failed") }
        }
    }

    val classReportRows = remember(fees, todayDateKey) {
        Phase4Analytics.buildClassFeeSummary(fees, todayDateKey)
    }
    val studentReportRows = remember(fees, todayDateKey) {
        Phase4Analytics.buildStudentFeeSummary(fees, todayDateKey)
    }

    val exportFeeCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val csv = Phase4Analytics.buildFeeReportCsv(classReportRows)
            PdfExportHelper.writeCsvToUri(context, uri, csv)
                .onSuccess { onNotify("Exported class-wise fee report CSV") }
                .onFailure { onNotify(it.localizedMessage ?: "CSV export failed") }
        }
    }

    if (isFamilySelf) {
        ParentFeesPortalView(
            isHindi = isHindi,
            isStudentSelf = isStudentSelf,
            school = school,
            todayDateKey = todayDateKey,
            fees = fees,
            feePayments = feePayments,
            onSubmitPaymentRef = onSubmitPaymentRef,
            onOpenReceipt = { previewReceipt = it }
        )
        previewReceipt?.let { receipt ->
            FeeReceiptDialog(
                receipt = receipt,
                school = school,
                onDismiss = { previewReceipt = null },
                onDownloadPdf = { saveReceiptPdfLauncher.launch("${receipt.receiptNumber}.pdf") },
                onPrintPdf = {
                    PdfExportHelper.printFeeReceiptPdf(context, receipt.receiptNumber, school, receipt)
                }
            )
        }
        return
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = FeesWorkspaceTab.entries
    val currentTab = tabs[selectedTabIndex]

    var invoiceFilter by remember { mutableStateOf("ALL") } // ALL, PENDING, PARTIAL, AWAITING_VERIFICATION, PAID, OVERDUE
    var searchText by remember { mutableStateOf("") }
    var showAssignFeeDialog by remember { mutableStateOf(false) }
    var preselectedStructureForAssign by remember { mutableStateOf<FeeStructure?>(null) }
    var editingStructureTarget by remember { mutableStateOf<FeeStructure?>(null) }
    var showStructureDialog by remember { mutableStateOf(false) }
    var payingFeeTarget by remember { mutableStateOf<FeeRecord?>(null) }
    var feeReportMode by remember { mutableIntStateOf(0) } // 0 = Class-wise, 1 = Student-wise

    val totalBilled = remember(fees) { fees.sumOf { it.netPayableInr } }
    val totalCollected = remember(fees) { fees.sumOf { it.effectivePaidAmountInr } }
    val totalPending = remember(fees) { fees.sumOf { it.pendingAmountInr } }
    val overdueCount = remember(fees, todayDateKey) {
        fees.count { Phase4Validator.isInvoiceOverdue(it, todayDateKey) }
    }

    val currentYear = remember(academicYears, school.academicYear) {
        academicYears.firstOrNull { it.isCurrent && !it.archived }
            ?: academicYears.firstOrNull { !it.archived }
    }
    val activeStudents = remember(students) {
        students.filter { !it.archived && it.status == "ACTIVE" }.sortedBy { it.fullName }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 980.dp)) {
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                edgePadding = 0.dp
            ) {
                tabs.forEachIndexed { idx, tab ->
                    Tab(
                        selected = selectedTabIndex == idx,
                        onClick = { selectedTabIndex = idx },
                        modifier = Modifier.testTag("fees_tab_${tab.name.lowercase()}"),
                        text = { Text(if (isHindi) tab.hi else tab.en) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (currentTab) {
                FeesWorkspaceTab.INVOICES -> {
                    val filteredFees = remember(fees, invoiceFilter, searchText, todayDateKey) {
                        fees.filter { fee ->
                            val isOverdue = Phase4Validator.isInvoiceOverdue(fee, todayDateKey)
                            val filterOk = when (invoiceFilter) {
                                "ALL" -> true
                                "OVERDUE" -> isOverdue
                                else -> fee.status == invoiceFilter
                            }
                            val q = searchText.trim()
                            val searchOk = q.isEmpty() ||
                                fee.studentName.contains(q, ignoreCase = true) ||
                                fee.title.contains(q, ignoreCase = true) ||
                                fee.className.contains(q, ignoreCase = true)
                            filterOk && searchOk
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KpiMetricCard(
                                    title = strings.feesCollected,
                                    value = formatInr(totalCollected),
                                    icon = Icons.Filled.CurrencyRupee,
                                    accentColor = EmeraldSuccess,
                                    subtitle = "of ${formatInr(totalBilled)}",
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    title = strings.pendingFees,
                                    value = formatInr(totalPending),
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    accentColor = AmberWarning,
                                    subtitle = "$overdueCount overdue",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        preselectedStructureForAssign = null
                                        showAssignFeeDialog = true
                                    },
                                    enabled = !isBusy && activeStudents.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("assign_fees_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.assignFeesBtn)
                                }
                                OutlinedButton(
                                    onClick = {
                                        editingStructureTarget = null
                                        showStructureDialog = true
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("quick_new_structure_button")
                                ) {
                                    Text(strings.createStructureBtn)
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = searchText,
                                onValueChange = { searchText = it },
                                label = { Text(if (isHindi) "छात्र या फीस खोजें" else "Search student, class, or fee title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("ALL", "PENDING", "PARTIAL", "AWAITING_VERIFICATION", "OVERDUE", "PAID").forEach { key ->
                                    FilterChip(
                                        selected = invoiceFilter == key,
                                        onClick = { invoiceFilter = key },
                                        modifier = Modifier.testTag("fee_filter_${key.lowercase()}"),
                                        label = { Text(key.replace("_", " ")) }
                                    )
                                }
                            }
                        }

                        if (filteredFees.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = strings.noRecordsTitle,
                                    subtitle = "No fee invoices match the selected filter. Click Assign Fees to generate individual or class-wide invoices."
                                )
                            }
                        } else {
                            items(filteredFees, key = { it.id }) { fee ->
                                val isOverdue = Phase4Validator.isInvoiceOverdue(fee, todayDateKey)
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(fee.studentName, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "${fee.title} • ${fee.className}${if (fee.section.isNotBlank()) "-${fee.section}" else ""}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                StatusPillBadge(
                                                    label = if (isOverdue && fee.status == FeeStatus.PENDING.name) "OVERDUE" else fee.status,
                                                    tone = feeTone(fee.status, isOverdue)
                                                )
                                                Text(
                                                    "Net ${formatInr(fee.netPayableInr)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Paid: ${formatInr(fee.effectivePaidAmountInr)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = EmeraldSuccess,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                "Balance: ${formatInr(fee.pendingAmountInr)} • Due ${fee.dueDate}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isOverdue) RoseDanger else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (!fee.paymentReference.isNullOrBlank() && fee.status == FeeStatus.AWAITING_VERIFICATION.name) {
                                            Text(
                                                "Parent Submitted Ref: ${fee.paymentReference} (${fee.paymentMethod.orEmpty()})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberWarning
                                            )
                                        }
                                        if (fee.pendingAmountInr > 0L && fee.status != FeeStatus.PAID.name) {
                                            Button(
                                                onClick = { payingFeeTarget = fee },
                                                enabled = !isBusy,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("record_payment_${fee.id}")
                                            ) {
                                                Icon(Icons.Filled.Payments, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    if (fee.status == FeeStatus.AWAITING_VERIFICATION.name) strings.verifyAndMarkPaidBtn
                                                    else "${strings.recordPaymentBtn} (${formatInr(fee.pendingAmountInr)} due)"
                                                )
                                            }
                                        } else {
                                            val matchingReceipt = feePayments.firstOrNull { it.feeId == fee.id }
                                            if (matchingReceipt != null) {
                                                OutlinedButton(
                                                    onClick = { previewReceipt = matchingReceipt },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("view_receipt_${fee.id}")
                                                ) {
                                                    Icon(Icons.Filled.ReceiptLong, contentDescription = null)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("View Receipt ${matchingReceipt.receiptNumber}")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }

                FeesWorkspaceTab.STRUCTURES -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Button(
                                onClick = {
                                    editingStructureTarget = null
                                    showStructureDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("create_fee_structure_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.createStructureBtn)
                            }
                        }
                        if (feeStructures.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Fee Structures Defined",
                                    subtitle = "Create reusable fee templates (Tuition, Transport, Exam, Lab) for your academic year and assign them class-wide."
                                )
                            }
                        } else {
                            items(feeStructures, key = { it.id }) { st ->
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(st.name, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "${st.customCategoryName ?: st.category} • ${st.frequency} • ${st.applicableClassName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    "${st.academicYear}${st.dueDate?.let { " • Due $it" } ?: ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(formatInr(st.amountInr), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                                StatusPillBadge(
                                                    if (st.active) "ACTIVE" else "INACTIVE",
                                                    if (st.active) BadgeTone.SUCCESS else BadgeTone.WARNING
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    editingStructureTarget = st
                                                    showStructureDialog = true
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit Structure")
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit")
                                            }
                                            Button(
                                                onClick = {
                                                    preselectedStructureForAssign = st
                                                    showAssignFeeDialog = true
                                                },
                                                enabled = st.active && activeStudents.isNotEmpty(),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("Assign to Class / Student")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }

                FeesWorkspaceTab.RECEIPTS -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            OutlinedButton(
                                onClick = { showQrVerifyDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("fees_verify_qr_button")
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = strings.verifyQrPassBtn)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.verifyQrPassBtn)
                            }
                        }
                        if (feePayments.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Receipts Issued Yet",
                                    subtitle = "Receipts are automatically generated when payments are recorded against fee invoices."
                                )
                            }
                        } else {
                            items(feePayments, key = { it.id }) { pay ->
                                ReceiptCardRow(pay = pay, onOpen = { previewReceipt = pay })
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }

                FeesWorkspaceTab.REPORTS -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SectionHeader(
                                        title = if (isHindi) "फीस संग्रह रिपोर्ट" else "Fee Collection Reports",
                                        actionLabel = strings.exportCsvBtn,
                                        onActionClick = {
                                            exportFeeCsvLauncher.launch("fee_report_${school.joinCode}_$todayDateKey.csv")
                                        }
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = feeReportMode == 0, onClick = { feeReportMode = 0 }, label = { Text("Class-Wise Summary") })
                                        FilterChip(selected = feeReportMode == 1, onClick = { feeReportMode = 1 }, label = { Text("Student-Wise Summary") })
                                    }
                                }
                            }
                        }

                        if (feeReportMode == 0) {
                            if (classReportRows.isEmpty()) {
                                item { EmptyStateCard(strings.noRecordsTitle, "No fee data available yet.") }
                            } else {
                                items(classReportRows, key = { it.className }) { row ->
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(row.className, fontWeight = FontWeight.Bold)
                                                Text("${row.invoiceCount} invoices • ${row.overdueCount} overdue", style = MaterialTheme.typography.labelSmall)
                                            }
                                            Text(
                                                "Billed: ${formatInr(row.totalBilledInr)}  •  Collected: ${formatInr(row.totalPaidInr)}  •  Pending: ${formatInr(row.totalPendingInr)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            if (studentReportRows.isEmpty()) {
                                item { EmptyStateCard(strings.noRecordsTitle, "No student fee summaries available.") }
                            } else {
                                items(studentReportRows, key = { it.studentId }) { row ->
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${row.studentName} (${row.className})", fontWeight = FontWeight.Bold)
                                                Text(
                                                    "Paid ${formatInr(row.totalPaidInr)} / ${formatInr(row.totalBilledInr)} • ${row.overdueCount} overdue",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            StatusPillBadge(
                                                label = if (row.totalPendingInr > 0L) "${formatInr(row.totalPendingInr)} due" else "CLEAR",
                                                tone = if (row.totalPendingInr > 0L) BadgeTone.WARNING else BadgeTone.SUCCESS
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }

    if (showStructureDialog) {
        BackHandler { showStructureDialog = false }
        FeeStructureDialog(
            editing = editingStructureTarget,
            academicYearId = currentYear?.id ?: "default",
            academicYearName = currentYear?.name ?: school.academicYear,
            classes = classes.filter { !it.archived },
            defaultDueDate = todayDateKey,
            onDismiss = { showStructureDialog = false },
            onSave = { name, cat, customCat, amt, freq, clsId, clsName, due, desc, active ->
                onSaveFeeStructure(
                    editingStructureTarget,
                    name, cat, customCat, amt, freq, clsId, clsName,
                    currentYear?.id ?: "default",
                    currentYear?.name ?: school.academicYear,
                    due, desc, active
                )
                showStructureDialog = false
            }
        )
    }

    if (showAssignFeeDialog) {
        BackHandler { showAssignFeeDialog = false }
        AssignFeeDialog(
            students = activeStudents,
            classes = classes.filter { !it.archived },
            feeStructures = feeStructures.filter { it.active },
            initialStructure = preselectedStructureForAssign,
            academicYearId = currentYear?.id ?: "default",
            academicYearName = currentYear?.name ?: school.academicYear,
            defaultDueDate = todayDateKey,
            onDismiss = { showAssignFeeDialog = false },
            onAssign = { targetList, title, cat, customCat, amt, disc, late, due, structureId ->
                onAssignFeesToStudents(
                    targetList, title, cat, customCat, amt, disc, late, due,
                    currentYear?.id ?: "default",
                    currentYear?.name ?: school.academicYear,
                    structureId
                )
                showAssignFeeDialog = false
            }
        )
    }

    payingFeeTarget?.let { fee ->
        BackHandler { payingFeeTarget = null }
        val student = students.firstOrNull { it.id == fee.studentId }
        RecordPaymentDialog(
            fee = fee,
            todayDateKey = todayDateKey,
            onDismiss = { payingFeeTarget = null },
            onSubmit = { amountInr, date, method, customMethod, refNo, remarks ->
                onRecordPaymentAndIssueReceipt(
                    fee, student, amountInr, date, method, customMethod, refNo, remarks
                ) { issuedPayment ->
                    previewReceipt = issuedPayment
                }
                payingFeeTarget = null
            }
        )
    }

    previewReceipt?.let { receipt ->
        BackHandler { previewReceipt = null }
        FeeReceiptDialog(
            receipt = receipt,
            school = school,
            onDismiss = { previewReceipt = null },
            onDownloadPdf = { saveReceiptPdfLauncher.launch("${receipt.receiptNumber}.pdf") },
            onPrintPdf = {
                PdfExportHelper.printFeeReceiptPdf(context, receipt.receiptNumber, school, receipt)
            }
        )
    }

    if (showQrVerifyDialog) {
        QrPassVerifyDialog(
            isHindi = isHindi,
            school = school,
            students = students,
            receipts = feePayments,
            idCards = idCards,
            onDismiss = { showQrVerifyDialog = false }
        )
    }
}

@Composable
private fun ParentFeesPortalView(
    isHindi: Boolean,
    isStudentSelf: Boolean,
    school: School,
    todayDateKey: String,
    fees: List<FeeRecord>,
    feePayments: List<FeePaymentRecord>,
    onSubmitPaymentRef: (FeeRecord, String, String) -> Unit,
    onOpenReceipt: (FeePaymentRecord) -> Unit
) {
    var parentSubTab by remember { mutableIntStateOf(0) }
    var refDialogFee by remember { mutableStateOf<FeeRecord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 920.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = parentSubTab == 0,
                    onClick = { parentSubTab = 0 },
                    label = {
                        Text(
                            if (isStudentSelf) {
                                if (isHindi) "मेरी फीस (${fees.size})" else "My Fee Invoices (${fees.size})"
                            } else {
                                if (isHindi) "मेरे बच्चे की फीस" else "My Child's Fees (${fees.size})"
                            }
                        )
                    }
                )
                FilterChip(selected = parentSubTab == 1, onClick = { parentSubTab = 1 }, label = { Text(if (isHindi) "रसीदें" else "Receipts (${feePayments.size})") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (parentSubTab == 0) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (fees.isEmpty()) {
                        item {
                            EmptyStateCard(
                                "No Fee Invoices",
                                if (isStudentSelf) "No fee invoices are linked to your student account yet."
                                else "No invoices are linked to your child account yet."
                            )
                        }
                    } else {
                        items(fees, key = { it.id }) { fee ->
                            val isOverdue = Phase4Validator.isInvoiceOverdue(fee, todayDateKey)
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${fee.studentName} • ${fee.title}", fontWeight = FontWeight.Bold)
                                            Text("Paid ${formatInr(fee.effectivePaidAmountInr)} • Pending ${formatInr(fee.pendingAmountInr)} • Due ${fee.dueDate}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPillBadge(
                                            if (isOverdue && fee.status == FeeStatus.PENDING.name) "OVERDUE" else fee.status,
                                            feeTone(fee.status, isOverdue)
                                        )
                                    }
                                    if (!isStudentSelf && (fee.status == FeeStatus.PENDING.name || fee.status == FeeStatus.PARTIAL.name)) {
                                        OutlinedButton(
                                            onClick = { refDialogFee = fee },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Submit UTR / Bank Ref for Verification")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (feePayments.isEmpty()) {
                        item { EmptyStateCard("No Receipts Yet", "Official receipts appear once the school accountant verifies/records a payment.") }
                    } else {
                        items(feePayments, key = { it.id }) { pay ->
                            ReceiptCardRow(pay = pay, onOpen = { onOpenReceipt(pay) })
                        }
                    }
                }
            }
        }
    }

    refDialogFee?.let { fee ->
        BackHandler { refDialogFee = null }
        var method by remember { mutableStateOf("UPI") }
        var refNo by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { refDialogFee = null },
            title = { Text("Submit Payment Reference") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Live payment gateway is not enabled. Submit your bank/UPI UTR reference so ${school.schoolName}'s accountant can verify and issue an official receipt.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(method, { method = it }, label = { Text("Payment Method (UPI / NEFT / Cash)") }, singleLine = true)
                    OutlinedTextField(refNo, { refNo = it }, label = { Text("UTR / Reference Number") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (refNo.trim().length >= 3) {
                            onSubmitPaymentRef(fee, method.trim().ifBlank { "UPI" }, refNo.trim())
                            refDialogFee = null
                        }
                    }
                ) { Text("Submit Reference") }
            },
            dismissButton = {
                TextButton(onClick = { refDialogFee = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReceiptCardRow(pay: FeePaymentRecord, onOpen: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${pay.receiptNumber} • ${pay.studentName}", fontWeight = FontWeight.Bold)
                Text(
                    "${pay.feeTitle} • ${pay.paymentDate} • ${pay.customMethodName ?: pay.paymentMethod}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Collected by ${pay.recordedByName} • Balance ${formatInr(pay.remainingBalanceInr)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(formatInr(pay.amountPaidInr), fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_receipt_${pay.id}")
                ) {
                    Icon(Icons.Filled.ReceiptLong, contentDescription = "Open Receipt")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Receipt")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeeStructureDialog(
    editing: FeeStructure?,
    academicYearId: String,
    academicYearName: String,
    classes: List<SchoolClass>,
    defaultDueDate: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: FeeCategory,
        customCategoryName: String?,
        amountInr: Long,
        frequency: FeeFrequency,
        applicableClassId: String,
        applicableClassName: String,
        dueDate: String?,
        description: String?,
        active: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var category by remember { mutableStateOf(FeeCategory.fromRaw(editing?.category)) }
    var customCat by remember { mutableStateOf(editing?.customCategoryName.orEmpty()) }
    var amountText by remember { mutableStateOf(editing?.amountInr?.takeIf { it > 0 }?.toString().orEmpty()) }
    var frequency by remember { mutableStateOf(FeeFrequency.fromRaw(editing?.frequency)) }
    var selectedClassName by remember { mutableStateOf(editing?.applicableClassName ?: "All Classes") }
    var selectedClassId by remember { mutableStateOf(editing?.applicableClassId ?: "ALL") }
    var dueDate by remember { mutableStateOf(editing?.dueDate ?: defaultDueDate) }
    var description by remember { mutableStateOf(editing?.description.orEmpty()) }
    var active by remember { mutableStateOf(editing?.active ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Create Fee Structure" else "Edit Fee Structure") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("Academic Year: $academicYearName", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(name, { name = it }, label = { Text("Fee Name (e.g. Term 1 Tuition)") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeeCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.name) })
                    }
                }
                if (category == FeeCategory.OTHER) {
                    OutlinedTextField(customCat, { customCat = it }, label = { Text("Custom Category Name") }, singleLine = true)
                }
                OutlinedTextField(
                    amountText,
                    { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Amount (INR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeeFrequency.entries.forEach { fr ->
                        FilterChip(selected = frequency == fr, onClick = { frequency = fr }, label = { Text(fr.name) })
                    }
                }
                Text("Applicable Class", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedClassId == "ALL",
                        onClick = { selectedClassId = "ALL"; selectedClassName = "All Classes" },
                        label = { Text("All Classes") }
                    )
                    classes.forEach { cls ->
                        FilterChip(
                            selected = selectedClassId == cls.id || selectedClassName == cls.name,
                            onClick = { selectedClassId = cls.id; selectedClassName = cls.name },
                            label = { Text(cls.name) }
                        )
                    }
                }
                OutlinedTextField(dueDate, { dueDate = it.take(10) }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Active Fee Structure")
                }
                if (validationError != null) {
                    Text(validationError!!, color = RoseDanger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    when {
                        name.trim().length < 2 -> validationError = "Enter fee structure name"
                        amt <= 0L -> validationError = "Amount must be greater than ₹0"
                        else -> onSave(
                            name.trim(),
                            category,
                            customCat.trim().ifBlank { null },
                            amt,
                            frequency,
                            selectedClassId,
                            selectedClassName,
                            dueDate.trim().ifBlank { null },
                            description.trim().ifBlank { null },
                            active
                        )
                    }
                },
                modifier = Modifier.testTag("save_fee_structure_confirm")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssignFeeDialog(
    students: List<Student>,
    classes: List<SchoolClass>,
    feeStructures: List<FeeStructure>,
    initialStructure: FeeStructure?,
    academicYearId: String,
    academicYearName: String,
    defaultDueDate: String,
    onDismiss: () -> Unit,
    onAssign: (
        targetStudents: List<Student>,
        title: String,
        category: FeeCategory,
        customCategory: String?,
        amountInr: Long,
        discountInr: Long,
        lateFeeInr: Long,
        dueDate: String,
        feeStructureId: String?
    ) -> Unit
) {
    var selectedStructure by remember { mutableStateOf(initialStructure) }
    var assignToWholeClass by remember { mutableStateOf(initialStructure != null) }
    var targetClassName by remember {
        mutableStateOf(
            initialStructure?.applicableClassName?.takeIf { it != "All Classes" }
                ?: classes.firstOrNull()?.name
                ?: students.firstOrNull()?.className
                ?: "All Classes"
        )
    }
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var title by remember { mutableStateOf(initialStructure?.name ?: "Term Tuition Fee") }
    var category by remember { mutableStateOf(FeeCategory.fromRaw(initialStructure?.category)) }
    var customCat by remember { mutableStateOf(initialStructure?.customCategoryName.orEmpty()) }
    var amountText by remember { mutableStateOf(initialStructure?.amountInr?.toString() ?: "4500") }
    var discountText by remember { mutableStateOf("0") }
    var lateFeeText by remember { mutableStateOf("0") }
    var dueDate by remember { mutableStateOf(initialStructure?.dueDate ?: defaultDueDate) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val availableClasses = remember(classes, students) {
        (listOf("All Classes") + classes.map { it.name } + students.map { it.className })
            .filter { it.isNotBlank() }
            .distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Fee Invoice(s)") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (feeStructures.isNotEmpty()) {
                    Text("Template (Optional)", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedStructure == null,
                            onClick = { selectedStructure = null },
                            label = { Text("Custom Invoice") }
                        )
                        feeStructures.forEach { st ->
                            FilterChip(
                                selected = selectedStructure?.id == st.id,
                                onClick = {
                                    selectedStructure = st
                                    title = st.name
                                    category = FeeCategory.fromRaw(st.category)
                                    customCat = st.customCategoryName.orEmpty()
                                    amountText = st.amountInr.toString()
                                    dueDate = st.dueDate ?: defaultDueDate
                                    if (st.applicableClassName != "All Classes") {
                                        assignToWholeClass = true
                                        targetClassName = st.applicableClassName
                                    }
                                },
                                label = { Text("${st.name} (${formatInr(st.amountInr)})") }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !assignToWholeClass, onClick = { assignToWholeClass = false }, label = { Text("Single Student") })
                    FilterChip(selected = assignToWholeClass, onClick = { assignToWholeClass = true }, label = { Text("Whole Class") })
                }
                if (assignToWholeClass) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableClasses.forEach { cls ->
                            FilterChip(selected = targetClassName == cls, onClick = { targetClassName = cls }, label = { Text(cls) })
                        }
                    }
                    val count = if (targetClassName == "All Classes") students.size else students.count { it.className.equals(targetClassName, ignoreCase = true) }
                    Text("Will issue to $count active student(s) (duplicates skipped automatically).", style = MaterialTheme.typography.labelSmall)
                } else {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { stu ->
                            FilterChip(
                                selected = selectedStudent?.id == stu.id,
                                onClick = { selectedStudent = stu },
                                label = { Text("${stu.fullName} (${stu.className})") }
                            )
                        }
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Fee Title") }, singleLine = true)
                OutlinedTextField(amountText, { amountText = it.filter { c -> c.isDigit() } }, label = { Text("Base Amount (INR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(discountText, { discountText = it.filter { c -> c.isDigit() } }, label = { Text("Discount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(lateFeeText, { lateFeeText = it.filter { c -> c.isDigit() } }, label = { Text("Late Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(dueDate, { dueDate = it.take(10) }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true)
                if (errorText != null) {
                    Text(errorText!!, color = RoseDanger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    val disc = discountText.toLongOrNull() ?: 0L
                    val late = lateFeeText.toLongOrNull() ?: 0L
                    val targets = if (assignToWholeClass) {
                        if (targetClassName == "All Classes") students else students.filter { it.className.equals(targetClassName, ignoreCase = true) }
                    } else {
                        listOfNotNull(selectedStudent)
                    }
                    when {
                        targets.isEmpty() -> errorText = "Select at least one active student"
                        title.trim().length < 2 -> errorText = "Enter fee title"
                        amt <= 0L -> errorText = "Amount must be greater than ₹0"
                        disc > amt -> errorText = "Discount cannot exceed amount"
                        dueDate.trim().length < 10 -> errorText = "Enter due date YYYY-MM-DD"
                        else -> onAssign(
                            targets,
                            title.trim(),
                            category,
                            customCat.trim().ifBlank { null },
                            amt,
                            disc,
                            late,
                            dueDate.trim(),
                            selectedStructure?.id
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_assign_fees_button")
            ) { Text("Assign ($academicYearName)") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordPaymentDialog(
    fee: FeeRecord,
    todayDateKey: String,
    onDismiss: () -> Unit,
    onSubmit: (
        amountPaidInr: Long,
        paymentDate: String,
        paymentMethod: PaymentMethodType,
        customMethodName: String?,
        referenceNumber: String?,
        remarks: String?
    ) -> Unit
) {
    val remaining = fee.pendingAmountInr
    var amountText by remember(fee.id) { mutableStateOf(remaining.toString()) }
    var paymentDate by remember(fee.id) { mutableStateOf(todayDateKey) }
    var method by remember(fee.id) {
        mutableStateOf(
            when (fee.paymentMethod?.uppercase()) {
                "UPI" -> PaymentMethodType.UPI
                "BANK_TRANSFER", "NEFT", "RTGS" -> PaymentMethodType.BANK_TRANSFER
                "CHEQUE" -> PaymentMethodType.CHEQUE
                else -> PaymentMethodType.CASH
            }
        )
    }
    var customMethod by remember { mutableStateOf("") }
    var refNo by remember(fee.id) { mutableStateOf(fee.paymentReference.orEmpty()) }
    var remarks by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Fee Payment") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("${fee.studentName} • ${fee.title}", fontWeight = FontWeight.Bold)
                Text(
                    "Net Payable: ${formatInr(fee.netPayableInr)}  |  Paid So Far: ${formatInr(fee.effectivePaidAmountInr)}  |  Balance: ${formatInr(remaining)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { c -> c.isDigit() }
                        validationError = null
                    },
                    label = { Text("Payment Amount (INR) — Partial or Full") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.testTag("payment_amount_input")
                )
                OutlinedTextField(
                    value = paymentDate,
                    onValueChange = { paymentDate = it.take(10) },
                    label = { Text("Payment Date (YYYY-MM-DD)") },
                    singleLine = true
                )
                Text("Payment Method", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethodType.entries.forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.name.replace("_", " ")) })
                    }
                }
                if (method == PaymentMethodType.OTHER) {
                    OutlinedTextField(customMethod, { customMethod = it }, label = { Text("Custom Payment Method") }, singleLine = true)
                }
                OutlinedTextField(refNo, { refNo = it }, label = { Text("Reference / UTR / Cheque No. (optional)") }, singleLine = true)
                OutlinedTextField(remarks, { remarks = it }, label = { Text("Remarks (optional)") })
                if (validationError != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = RoseDanger)
                        Text(validationError!!, color = RoseDanger, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    val err = Phase4Validator.validatePaymentAmount(amt, remaining)
                    if (err != null) {
                        validationError = err
                    } else if (paymentDate.trim().length < 10) {
                        validationError = "Enter valid payment date YYYY-MM-DD"
                    } else {
                        onSubmit(
                            amt,
                            paymentDate.trim(),
                            method,
                            customMethod.trim().ifBlank { null },
                            refNo.trim().ifBlank { null },
                            remarks.trim().ifBlank { null }
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_record_payment_button")
            ) { Text("Save & Issue Receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun FeeReceiptDialog(
    receipt: FeePaymentRecord,
    school: School,
    onDismiss: () -> Unit,
    onDownloadPdf: () -> Unit,
    onPrintPdf: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Official Fee Receipt") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(school.schoolName.ifBlank { receipt.schoolName }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${school.district.ifBlank { school.city }}, ${school.state} • Code: ${school.joinCode}", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text("Receipt No: ${receipt.receiptNumber}", fontWeight = FontWeight.Bold)
                Text("Payment Date: ${receipt.paymentDate}", style = MaterialTheme.typography.bodySmall)
                Text("Student: ${receipt.studentName} (${receipt.admissionNo})", style = MaterialTheme.typography.bodySmall)
                Text("Class: ${receipt.className}${if (receipt.section.isNotBlank()) "-${receipt.section}" else ""} • ${receipt.academicYear}", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text("Fee: ${receipt.feeTitle} (${receipt.category})", fontWeight = FontWeight.SemiBold)
                Text("Method: ${receipt.customMethodName ?: receipt.paymentMethod}${receipt.referenceNumber?.let { " • Ref: $it" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                Text("Net Invoice: ${formatInr(receipt.totalInvoiceAmountInr)}", style = MaterialTheme.typography.bodySmall)
                Text("Amount Paid: ${formatInr(receipt.amountPaidInr)}", fontWeight = FontWeight.Bold, color = EmeraldSuccess, style = MaterialTheme.typography.titleMedium)
                Text("Remaining Balance: ${formatInr(receipt.remainingBalanceInr)}", fontWeight = FontWeight.SemiBold)
                Text("Collected By: ${receipt.recordedByName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                val receiptQrPayload = remember(school.id, school.joinCode, receipt.receiptNumber, receipt.studentId, receipt.amountPaidInr, receipt.paymentDate) {
                    EduNexQrCode.buildReceiptQrPayload(
                        schoolId = school.id,
                        schoolCode = school.joinCode,
                        receiptNumber = receipt.receiptNumber,
                        studentId = receipt.studentId,
                        amountPaidInr = receipt.amountPaidInr,
                        paymentDate = receipt.paymentDate
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    QrCodeMatrixView(
                        payload = receiptQrPayload,
                        label = receipt.receiptNumber,
                        size = 132.dp,
                        modifier = Modifier.testTag("fee_receipt_qr_view")
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier.testTag("download_receipt_pdf_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = "Download PDF")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF")
                }
                Button(
                    onClick = onPrintPdf,
                    modifier = Modifier.testTag("print_receipt_pdf_button")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = "Print Receipt")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Print")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun feeTone(status: String, isOverdue: Boolean): BadgeTone = when {
    status == FeeStatus.PAID.name -> BadgeTone.SUCCESS
    status == FeeStatus.PARTIAL.name || status == FeeStatus.AWAITING_VERIFICATION.name -> BadgeTone.WARNING
    isOverdue -> BadgeTone.DANGER
    else -> BadgeTone.DANGER
}
