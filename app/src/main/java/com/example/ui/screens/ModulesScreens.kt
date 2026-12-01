package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.NotificationCategory
import com.example.data.model.School
import com.example.data.model.SchoolNavSection
import com.example.data.model.SchoolNotification
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.UserRole
import com.example.data.preferences.AppSettings
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger

@Composable
fun StudentsScreen(
    isHindi: Boolean,
    students: List<Student>,
    onAdmitStudent: (
        admissionNo: String,
        fullName: String,
        className: String,
        section: String,
        rollNumber: Long,
        parentName: String,
        parentPhone: String,
        parentEmail: String?
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(students, search) {
        if (search.isBlank()) students
        else students.filter {
            it.fullName.contains(search, ignoreCase = true) ||
                it.admissionNo.contains(search, ignoreCase = true) ||
                it.className.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_student_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addStudent)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 920.dp)) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(strings.searchPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noRecordsTitle,
                        subtitle = strings.noRecordsSubtitle,
                        actionLabel = strings.addStudent,
                        onActionClick = { showAddDialog = true }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { student ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Icon(
                                                Icons.Filled.Person,
                                                contentDescription = student.fullName,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = student.fullName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${student.className}-${student.section} • Roll #${student.rollNumber} • ${student.admissionNo}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${student.parentName} • ${student.parentPhone}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    StatusPillBadge(student.status, BadgeTone.SUCCESS)
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var admNo by remember { mutableStateOf("ADM-${(2410..2999).random()}") }
        var fullName by remember { mutableStateOf("") }
        var className by remember { mutableStateOf("Class 8") }
        var section by remember { mutableStateOf("A") }
        var rollText by remember { mutableStateOf("1") }
        var parentName by remember { mutableStateOf("") }
        var parentPhone by remember { mutableStateOf("") }
        var parentEmail by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addStudent) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(admNo, { admNo = it }, label = { Text("Admission No.") }, singleLine = true)
                    OutlinedTextField(fullName, { fullName = it }, label = { Text(if (isHindi) "छात्र का नाम" else "Student Full Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(className, { className = it }, label = { Text(if (isHindi) "कक्षा" else "Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(section, { section = it }, label = { Text(if (isHindi) "वर्ग" else "Sec") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    OutlinedTextField(
                        rollText,
                        { rollText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isHindi) "रोल नंबर" else "Roll Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(parentName, { parentName = it }, label = { Text(if (isHindi) "अभिभावक का नाम" else "Parent Name") }, singleLine = true)
                    OutlinedTextField(
                        parentPhone,
                        { parentPhone = it },
                        label = { Text(if (isHindi) "अभिभावक फ़ोन" else "Parent Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    OutlinedTextField(parentEmail, { parentEmail = it }, label = { Text("Parent Email (Optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fullName.trim().length >= 2 && parentName.trim().length >= 2 && parentPhone.trim().length >= 7) {
                            onAdmitStudent(
                                admNo, fullName, className, section,
                                rollText.toLongOrNull() ?: 1L,
                                parentName, parentPhone, parentEmail.ifBlank { null }
                            )
                            showAddDialog = false
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun TeachersScreen(
    isHindi: Boolean,
    teachers: List<Teacher>,
    onAddTeacher: (
        employeeCode: String,
        fullName: String,
        subject: String,
        assignedClasses: String,
        phone: String,
        email: String,
        monthlySalaryInr: Long
    ) -> Unit,
    onToggleStatus: (Teacher) -> Unit
) {
    val strings = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(teachers, search) {
        if (search.isBlank()) teachers
        else teachers.filter {
            it.fullName.contains(search, ignoreCase = true) ||
                it.subject.contains(search, ignoreCase = true) ||
                it.employeeCode.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_teacher_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addTeacher)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 920.dp)) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(strings.searchPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noRecordsTitle,
                        subtitle = strings.noRecordsSubtitle,
                        actionLabel = strings.addTeacher,
                        onActionClick = { showAddDialog = true }
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { teacher ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(teacher.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${teacher.subject} • ${teacher.assignedClasses} • ${teacher.employeeCode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                            Text(
                                                "${teacher.phone} • ${formatInr(teacher.monthlySalaryInr)}/mo",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    FilterChip(
                                        selected = teacher.status == "ACTIVE",
                                        onClick = { onToggleStatus(teacher) },
                                        label = { Text(if (teacher.status == "ACTIVE") "ACTIVE" else "ON LEAVE") }
                                    )
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var empCode by remember { mutableStateOf("TCH-${(105..999).random()}") }
        var fullName by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Mathematics") }
        var classes by remember { mutableStateOf("Class 8-A, 9-B") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var salary by remember { mutableStateOf("38000") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addTeacher) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(empCode, { empCode = it }, label = { Text("Employee Code") }, singleLine = true)
                    OutlinedTextField(fullName, { fullName = it }, label = { Text(if (isHindi) "शिक्षक का नाम" else "Teacher Full Name") }, singleLine = true)
                    OutlinedTextField(subject, { subject = it }, label = { Text(if (isHindi) "विषय" else "Subject") }, singleLine = true)
                    OutlinedTextField(classes, { classes = it }, label = { Text(if (isHindi) "कक्षाएँ" else "Assigned Classes") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text(if (isHindi) "फ़ोन" else "Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(email, { email = it }, label = { Text("Email") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true)
                    OutlinedTextField(salary, { salary = it.filter { c -> c.isDigit() } }, label = { Text(if (isHindi) "मासिक वेतन (₹)" else "Monthly Salary (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fullName.trim().length >= 2 && phone.trim().length >= 7 && email.trim().length >= 3) {
                            onAddTeacher(empCode, fullName, subject, classes, phone, email, salary.toLongOrNull() ?: 35000L)
                            showAddDialog = false
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun AttendanceScreen(
    isHindi: Boolean,
    todayDateKey: String,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    markedByName: String,
    onMarkAttendance: (Student, String, AttendanceStatus, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val todayMap = remember(attendance, todayDateKey) {
        attendance.filter { it.dateKey == todayDateKey }.associateBy { it.studentId }
    }
    val presentCount = todayMap.values.count { it.status == AttendanceStatus.PRESENT.name }
    val absentCount = todayMap.values.count { it.status == AttendanceStatus.ABSENT.name }
    val lateCount = todayMap.values.count { it.status == AttendanceStatus.LATE.name }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 920.dp)) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${strings.todaysAttendance} • $todayDateKey",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.present}: $presentCount  •  ${strings.absent}: $absentCount  •  ${strings.late}: $lateCount",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (students.isEmpty()) {
                EmptyStateCard(title = strings.noRecordsTitle, subtitle = strings.noRecordsSubtitle)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(students, key = { it.id }) { student ->
                        val currentStatus = todayMap[student.id]?.let { AttendanceStatus.fromRaw(it.status) }
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(student.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${student.className}-${student.section} • Roll #${student.rollNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (currentStatus != null) {
                                        StatusPillBadge(
                                            label = currentStatus.name,
                                            tone = when (currentStatus) {
                                                AttendanceStatus.PRESENT -> BadgeTone.SUCCESS
                                                AttendanceStatus.LATE -> BadgeTone.WARNING
                                                AttendanceStatus.LEAVE -> BadgeTone.INFO
                                                AttendanceStatus.ABSENT -> BadgeTone.DANGER
                                            }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = currentStatus == AttendanceStatus.PRESENT,
                                        onClick = { onMarkAttendance(student, todayDateKey, AttendanceStatus.PRESENT, markedByName) },
                                        label = { Text(strings.present) },
                                        leadingIcon = if (currentStatus == AttendanceStatus.PRESENT) {
                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = currentStatus == AttendanceStatus.LATE,
                                        onClick = { onMarkAttendance(student, todayDateKey, AttendanceStatus.LATE, markedByName) },
                                        label = { Text(strings.late) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = currentStatus == AttendanceStatus.ABSENT,
                                        onClick = { onMarkAttendance(student, todayDateKey, AttendanceStatus.ABSENT, markedByName) },
                                        label = { Text(strings.absent) },
                                        modifier = Modifier.weight(1f)
                                    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeesScreen(
    isHindi: Boolean,
    activeRole: com.example.data.model.UserRole,
    students: List<Student>,
    fees: List<FeeRecord>,
    onCreateFeeInvoice: (Student, String, Long, Long, Long, String) -> Unit,
    onSubmitPaymentRef: (FeeRecord, String, String) -> Unit,
    onVerifyAndMarkPaid: (FeeRecord, String, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var filterStatus by remember { mutableStateOf<FeeStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var payingFee by remember { mutableStateOf<FeeRecord?>(null) }
    var paymentMethod by remember { mutableStateOf("UPI_REFERENCE") }
    var paymentReference by remember { mutableStateOf("") }

    val canVerifyFees = activeRole in listOf(
        com.example.data.model.UserRole.ACCOUNTANT,
        com.example.data.model.UserRole.SCHOOL_ADMIN,
        com.example.data.model.UserRole.SCHOOL_OWNER,
        com.example.data.model.UserRole.SUPER_ADMIN
    )

    val filtered = remember(fees, filterStatus) {
        if (filterStatus == null) fees
        else fees.filter { it.status == filterStatus?.name }
    }

    Scaffold(
        floatingActionButton = {
            if (students.isNotEmpty() && canVerifyFees) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("add_fee_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.createFeeInvoice)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 920.dp)) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text(if (isHindi) "सभी" else "All") })
                    FilterChip(selected = filterStatus == FeeStatus.PENDING, onClick = { filterStatus = FeeStatus.PENDING }, label = { Text(strings.pending) })
                    FilterChip(selected = filterStatus == FeeStatus.AWAITING_VERIFICATION, onClick = { filterStatus = FeeStatus.AWAITING_VERIFICATION }, label = { Text(strings.awaitingVerificationLabel) })
                    FilterChip(selected = filterStatus == FeeStatus.PAID, onClick = { filterStatus = FeeStatus.PAID }, label = { Text(strings.paid) })
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (filtered.isEmpty()) {
                    EmptyStateCard(title = strings.noRecordsTitle, subtitle = strings.noRecordsSubtitle)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.id }) { fee ->
                            val feeStatus = FeeStatus.fromRaw(fee.status)
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(fee.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${fee.studentName} • ${fee.className}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPillBadge(
                                            label = when (feeStatus) {
                                                FeeStatus.PAID -> strings.paid
                                                FeeStatus.PARTIAL -> if (isHindi) "आंशिक" else "Partial"
                                                FeeStatus.AWAITING_VERIFICATION -> strings.awaitingVerificationLabel
                                                FeeStatus.PENDING -> strings.pending
                                            },
                                            tone = when (feeStatus) {
                                                FeeStatus.PAID -> BadgeTone.SUCCESS
                                                FeeStatus.PARTIAL -> BadgeTone.INFO
                                                FeeStatus.AWAITING_VERIFICATION -> BadgeTone.INFO
                                                FeeStatus.PENDING -> BadgeTone.WARNING
                                            }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = formatInr(fee.netPayableInr),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Base ${formatInr(fee.amountInr)} - Disc ${formatInr(fee.discountInr)} + Late ${formatInr(fee.lateFeeInr)} • Due ${fee.dueDate}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!fee.paymentReference.isNullOrBlank()) {
                                                Text(
                                                    text = "Ref: ${fee.paymentReference} (${fee.paymentMethod ?: "UPI"})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (feeStatus == FeeStatus.PAID && !fee.receiptNumber.isNullOrBlank()) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(14.dp), tint = EmeraldSuccess)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        "${strings.receiptLabel}: ${fee.receiptNumber} (${fee.paymentMethod ?: "Cash"})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldSuccess
                                                    )
                                                }
                                            }
                                        }
                                        if (feeStatus != FeeStatus.PAID && (canVerifyFees || feeStatus == FeeStatus.PENDING)) {
                                            Button(onClick = {
                                                paymentMethod = fee.paymentMethod ?: if (canVerifyFees) "Cash" else "UPI_REFERENCE"
                                                paymentReference = fee.paymentReference ?: ""
                                                payingFee = fee
                                            }) {
                                                Text(if (canVerifyFees) strings.collectPayment else strings.submitPaymentRefBtn)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    if (showCreateDialog && students.isNotEmpty()) {
        var selectedStudent by remember { mutableStateOf(students.first()) }
        var title by remember { mutableStateOf("Term 2 Tuition Fee") }
        var amount by remember { mutableStateOf("12000") }
        var discount by remember { mutableStateOf("0") }
        var lateFee by remember { mutableStateOf("0") }
        var dueDate by remember { mutableStateOf("2026-12-15") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.createFeeInvoice) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(if (isHindi) "छात्र चुनें" else "Select Student", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { stu ->
                            FilterChip(
                                selected = stu.id == selectedStudent.id,
                                onClick = { selectedStudent = stu },
                                label = { Text(stu.fullName) }
                            )
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Fee Title") }, singleLine = true)
                    OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() } }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(discount, { discount = it.filter { c -> c.isDigit() } }, label = { Text("Discount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(lateFee, { lateFee = it.filter { c -> c.isDigit() } }, label = { Text("Late Fee (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(dueDate, { dueDate = it }, label = { Text("Due Date") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (title.trim().length >= 2 && amt > 0L) {
                        onCreateFeeInvoice(
                            selectedStudent, title, amt,
                            discount.toLongOrNull() ?: 0L,
                            lateFee.toLongOrNull() ?: 0L,
                            dueDate
                        )
                        showCreateDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (payingFee != null) {
        val target = payingFee!!
        AlertDialog(
            onDismissRequest = { payingFee = null },
            title = { Text(if (canVerifyFees) strings.verifyAndMarkPaidBtn else strings.submitPaymentRefBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${target.studentName} • ${target.title}")
                    Text(formatInr(target.netPayableInr), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (!canVerifyFees) {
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
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("UPI_REFERENCE", "NEFT_IMPS", "Cash", "Cheque").forEach { method ->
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
                    enabled = canVerifyFees || paymentReference.trim().length >= 4,
                    onClick = {
                        if (canVerifyFees) {
                            onVerifyAndMarkPaid(target, paymentMethod, paymentReference.ifBlank { null })
                        } else {
                            onSubmitPaymentRef(target, paymentMethod, paymentReference.trim())
                        }
                        payingFee = null
                    }
                ) { Text(if (canVerifyFees) strings.verifyAndMarkPaidBtn else strings.submitPaymentRefBtn) }
            },
            dismissButton = { TextButton(onClick = { payingFee = null }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoticesScreen(
    isHindi: Boolean,
    notifications: List<SchoolNotification>,
    senderName: String,
    onPublishNotice: (title: String, message: String, category: NotificationCategory, targetRole: String, senderName: String) -> Unit,
    actorUid: String = "",
    activeRole: UserRole = UserRole.SCHOOL_OWNER,
    appSettings: AppSettings = AppSettings(),
    hasDeviceNotificationPermission: Boolean = true,
    onRequestDeviceNotificationPermission: () -> Unit = {},
    onMarkRead: (SchoolNotification) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onOpenDeepLink: (SchoolNavSection) -> Unit = {},
    onUpdatePrefs: (enabled: Boolean, attendance: Boolean, fees: Boolean, announcements: Boolean) -> Unit = { _, _, _, _ -> }
) {
    val strings = LocalAppStrings.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showPrefsDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }
    var unreadOnly by remember { mutableStateOf(false) }

    val canPublishNotice = activeRole in listOf(
        UserRole.SCHOOL_OWNER,
        UserRole.SCHOOL_ADMIN,
        UserRole.PRINCIPAL,
        UserRole.TEACHER,
        UserRole.ACCOUNTANT,
        UserRole.SUPER_ADMIN
    )

    val unreadCount = remember(notifications, actorUid) {
        if (actorUid.isBlank()) 0 else notifications.count { actorUid !in it.readByUids }
    }

    val filteredNotices = remember(notifications, selectedCategoryFilter, unreadOnly, actorUid) {
        notifications.filter { n ->
            val catOk = selectedCategoryFilter == "ALL" || n.category == selectedCategoryFilter
            val unreadOk = !unreadOnly || (actorUid.isNotBlank() && actorUid !in n.readByUids)
            catOk && unreadOk
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canPublishNotice) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("add_notice_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.sendNotice)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 920.dp)) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.navNotices} (${filteredNotices.size}) • ${strings.unreadAlertsLabel}: $unreadCount",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (unreadCount > 0) {
                            OutlinedButton(
                                onClick = onMarkAllRead,
                                modifier = Modifier.testTag("notices_mark_all_read_button")
                            ) {
                                Icon(Icons.Filled.DoneAll, contentDescription = strings.markAllReadBtn, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.markAllReadBtn)
                            }
                        }
                        OutlinedButton(
                            onClick = { showPrefsDialog = true },
                            modifier = Modifier.testTag("notices_prefs_button")
                        ) {
                            Text(if (isHindi) "सेटिंग्स" else "Alert Prefs")
                        }
                    }
                }
                if (!hasDeviceNotificationPermission) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isHindi) "डिवाइस नोटिफ़िकेशन अनुमति बंद है।" else "Device notifications are off.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onRequestDeviceNotificationPermission) {
                                Text(if (isHindi) "अनुमति दें" else "Enable")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ALL", "ANNOUNCEMENT", "FEE_ALERT", "ATTENDANCE").forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = { selectedCategoryFilter = cat },
                            label = { Text(cat.replace("_", " ")) }
                        )
                    }
                    FilterChip(
                        selected = unreadOnly,
                        onClick = { unreadOnly = !unreadOnly },
                        label = { Text("${strings.unreadAlertsLabel} ($unreadCount)") }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (filteredNotices.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noRecordsTitle,
                        subtitle = if (canPublishNotice) strings.noRecordsSubtitle else "No alerts in this filter yet.",
                        actionLabel = if (canPublishNotice) strings.sendNotice else null,
                        onActionClick = if (canPublishNotice) ({ showCreateDialog = true }) else null
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredNotices, key = { it.id }) { notice ->
                            val isRead = actorUid.isNotBlank() && actorUid in notice.readByUids
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isRead) MaterialTheme.colorScheme.surface
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isRead) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                            Text(notice.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        StatusPillBadge(notice.targetRole, if (isRead) BadgeTone.INFO else BadgeTone.WARNING)
                                    }
                                    Text(notice.message, style = MaterialTheme.typography.bodyMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${notice.category} • ${notice.senderName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val deepSection = notice.deepLinkSection?.let { raw ->
                                                SchoolNavSection.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                                            }
                                            if (deepSection != null) {
                                                TextButton(onClick = {
                                                    if (!isRead) onMarkRead(notice)
                                                    onOpenDeepLink(deepSection)
                                                }) {
                                                    Text(if (isHindi) "खोलें" else "Open")
                                                }
                                            }
                                            if (!isRead && actorUid.isNotBlank()) {
                                                TextButton(onClick = { onMarkRead(notice) }) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(if (isHindi) "पढ़ा" else "Mark Read")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    if (showPrefsDialog) {
        var enabled by remember(appSettings) { mutableStateOf(appSettings.notificationsEnabled) }
        var attAlerts by remember(appSettings) { mutableStateOf(appSettings.attendanceAlerts) }
        var feeAlerts by remember(appSettings) { mutableStateOf(appSettings.feeAlerts) }
        var announceAlerts by remember(appSettings) { mutableStateOf(appSettings.announcements) }

        AlertDialog(
            onDismissRequest = { showPrefsDialog = false },
            title = { Text(strings.notificationsPrefsTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isHindi) "सभी सूचनाएँ सक्षम" else "Master Notifications")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isHindi) "उपस्थिति अलर्ट (अनुपस्थित/विलंब)" else "Attendance Alerts (Absent/Late)")
                        Switch(checked = attAlerts, enabled = enabled, onCheckedChange = { attAlerts = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isHindi) "फीस व रसीद अलर्ट" else "Fee & Receipt Alerts")
                        Switch(checked = feeAlerts, enabled = enabled, onCheckedChange = { feeAlerts = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isHindi) "स्कूल घोषणाएँ" else "Campus Announcements")
                        Switch(checked = announceAlerts, enabled = enabled, onCheckedChange = { announceAlerts = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdatePrefs(enabled, attAlerts, feeAlerts, announceAlerts)
                    showPrefsDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPrefsDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showCreateDialog && canPublishNotice) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(NotificationCategory.ANNOUNCEMENT) }
        var targetRole by remember { mutableStateOf("ALL") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.sendNotice) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(title, { title = it }, label = { Text(if (isHindi) "शीर्षक" else "Notice Title") }, singleLine = true)
                    OutlinedTextField(message, { message = it }, label = { Text(if (isHindi) "संदेश" else "Message") }, minLines = 3)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NotificationCategory.entries.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.name) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", "TEACHER", "PARENT", "STUDENT", "ACCOUNTANT").forEach { role ->
                            FilterChip(selected = targetRole == role, onClick = { targetRole = role }, label = { Text(role) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.trim().length >= 2 && message.trim().length >= 2) {
                        onPublishNotice(title, message, category, targetRole, senderName)
                        showCreateDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) } }
        )
    }
}
