package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AttendanceRecord
import com.example.data.model.ClassSection
import com.example.data.model.PersonDocument
import com.example.data.model.Phase3Analytics
import com.example.data.model.AccountInviteRecord
import com.example.data.model.Phase3Permissions
import com.example.data.model.Phase3Validator
import com.example.data.model.Phase4bValidator
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.StaffMember
import com.example.data.model.Student
import com.example.data.model.SubjectItem
import com.example.data.model.Teacher
import com.example.data.model.TeacherClassAssignment
import com.example.data.model.TeacherSubjectAssignment
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import com.example.util.PdfExportHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase3TeachersScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    school: School,
    todayDateKey: String,
    teachers: List<Teacher>,
    staffMembers: List<StaffMember>,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    subjects: List<SubjectItem>,
    teacherClassAssignments: List<TeacherClassAssignment>,
    teacherSubjectAssignments: List<TeacherSubjectAssignment>,
    employeeDocuments: List<PersonDocument>,
    onSaveTeacherFull: (
        editingTeacher: Teacher?,
        employeeCode: String,
        fullName: String,
        photoName: String?,
        photoUri: String?,
        dateOfBirth: String,
        gender: String,
        phone: String,
        email: String,
        address: String,
        qualification: String,
        specialization: String,
        experienceYears: Long,
        joiningDate: String,
        department: String,
        designation: String,
        assignedSubjects: String,
        assignedClasses: String,
        monthlySalaryInr: Long,
        status: String
    ) -> Unit,
    onArchiveOrRestoreTeacher: (Teacher, Boolean) -> Unit,
    onAssignClassAndSubjects: (Teacher, SchoolClass, String, List<SubjectItem>, Boolean) -> Unit,
    onUploadEmployeeDoc: (String, String, String, String, String?, Boolean) -> Unit,
    onRecordIdCard: (
        personType: String,
        personId: String,
        personName: String,
        identifierCode: String,
        subtitle: String,
        academicYear: String,
        contactPhone: String,
        onIssued: (String) -> Unit
    ) -> Unit,
    accountInvites: List<AccountInviteRecord> = emptyList(),
    onIssueInvite: (Teacher) -> Unit = {},
    onToggleActivation: (Teacher, Boolean) -> Unit = { _, _ -> },
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isInstitutionApproved = school.verificationStatus == VerificationStatus.APPROVED.name
    val canManage = Phase3Permissions.canManageTeachers(activeRole) && isInstitutionApproved
    val canSeeSalary = Phase3Permissions.canViewSensitiveSalaryData(activeRole)
    val canRestrictedDocs = Phase3Permissions.canAccessRestrictedDocuments(activeRole)

    var search by remember { mutableStateOf("") }
    var deptFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ACTIVE_ONLY") }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<Teacher?>(null) }
    var inspectingTeacher by remember { mutableStateOf<Teacher?>(null) }
    var assigningTeacher by remember { mutableStateOf<Teacher?>(null) }
    var docTargetTeacher by remember { mutableStateOf<Teacher?>(null) }
    var pendingPdfTeacher by remember { mutableStateOf<Pair<Teacher, String>?>(null) }
    var inviteDialogTeacher by remember { mutableStateOf<Teacher?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val pair = pendingPdfTeacher
        if (uri != null && pair != null) {
            val (tch, serial) = pair
            PdfExportHelper.writeIdCardPdfToUri(
                context = context,
                uri = uri,
                school = school,
                personTypeLabel = "TEACHER",
                personName = tch.fullName,
                identifierLabel = "Employee ID",
                identifierCode = tch.employeeCode,
                primarySubtitle = tch.designation.ifBlank { tch.subject },
                secondarySubtitle = tch.department.ifBlank { "Academics" },
                contactPhone = tch.phone,
                cardSerial = serial
            ).onSuccess { onNotify("Saved Teacher ID Card PDF") }
                .onFailure { onNotify(it.localizedMessage ?: "PDF export failed") }
        }
    }

    val exportTeacherIdsCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val csv = Phase4bValidator.buildGeneratedIdsCsv(emptyList(), teachers, accountInvites)
            PdfExportHelper.writeCsvToUri(context, uri, csv)
                .onSuccess { onNotify("Exported Teacher Generated IDs CSV") }
                .onFailure { onNotify(it.localizedMessage ?: "CSV export failed") }
        }
    }

    val metrics = remember(teachers) { Phase3Analytics.computeTeacherDashboard(teachers) }
    val departments = remember(teachers) {
        listOf("ALL") + teachers.map { it.department.ifBlank { "Academics" } }.distinct().sorted()
    }

    val filtered = remember(teachers, search, deptFilter, statusFilter) {
        val q = search.trim()
        teachers.filter { t ->
            val matchesQ = q.isBlank() ||
                t.fullName.contains(q, ignoreCase = true) ||
                t.employeeCode.contains(q, ignoreCase = true) ||
                t.subject.contains(q, ignoreCase = true) ||
                t.department.contains(q, ignoreCase = true)
            val matchesDept = deptFilter == "ALL" || t.department.ifBlank { "Academics" } == deptFilter
            val matchesStatus = when (statusFilter) {
                "ALL" -> true
                "ACTIVE_ONLY" -> !t.archived && t.status == "ACTIVE"
                "ARCHIVED" -> t.archived || t.status == "ARCHIVED"
                else -> t.status == statusFilter
            }
            matchesQ && matchesDept && matchesStatus
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = {
                        editingTeacher = null
                        showFormDialog = true
                    },
                    modifier = Modifier.testTag("add_teacher_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addTeacher)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            if (!isInstitutionApproved && Phase3Permissions.canManageTeachers(activeRole)) {
                item {
                    Card(
                        modifier = Modifier.widthIn(max = 920.dp),
                        colors = CardDefaults.cardColors(containerColor = AmberWarning.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, AmberWarning)
                    ) {
                        Text(
                            text = strings.approvalGateBanner,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.widthIn(max = 920.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = strings.totalTeachers,
                            value = metrics.totalTeachers.toString(),
                            icon = Icons.Filled.School,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = if (isHindi) "सक्रिय शिक्षक" else "Active Teachers",
                            value = metrics.activeTeachers.toString(),
                            icon = Icons.Filled.VerifiedUser,
                            accentColor = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = if (isHindi) "अवकाश / निष्क्रिय" else "On Leave / Inactive",
                            value = metrics.onLeaveOrInactive.toString(),
                            icon = Icons.Filled.PersonOff,
                            accentColor = AmberWarning,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (metrics.byDepartment.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            metrics.byDepartment.forEach { (dept, count) ->
                                FilterChip(
                                    selected = deptFilter == dept,
                                    onClick = { deptFilter = if (deptFilter == dept) "ALL" else dept },
                                    label = { Text("$dept: $count") }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text(if (isHindi) "शिक्षक का नाम, कोड या विषय..." else "Search teacher name, code, or subject...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teacher_search_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ACTIVE_ONLY" to "Active",
                            "ALL" to "All",
                            "ON_LEAVE" to "On Leave",
                            "ARCHIVED" to "Archived"
                        ).forEach { (key, lbl) ->
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = { Text(lbl) }
                            )
                        }
                        departments.drop(1).forEach { dept ->
                            FilterChip(
                                selected = deptFilter == dept,
                                onClick = { deptFilter = if (deptFilter == dept) "ALL" else dept },
                                label = { Text(dept) }
                            )
                        }
                        if (canManage && teachers.any { it.generatedId.isNotBlank() }) {
                            OutlinedButton(onClick = { exportTeacherIdsCsvLauncher.launch("teacher_ids_${school.joinCode}.csv") }) {
                                Text("Export IDs CSV")
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            title = strings.noRecordsTitle,
                            subtitle = if (canManage) strings.noRecordsSubtitle else "No teacher profile matched your account permissions.",
                            actionLabel = if (canManage) strings.addTeacher else null,
                            onActionClick = if (canManage) {
                                {
                                    editingTeacher = null
                                    showFormDialog = true
                                }
                            } else null
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { teacher ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxWidth()
                            .clickable { inspectingTeacher = teacher }
                            .testTag("teacher_card_${teacher.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (!teacher.photoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = teacher.photoUri,
                                            contentDescription = teacher.fullName,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.School, contentDescription = teacher.fullName)
                                            }
                                        }
                                    }
                                    Column {
                                        Text(teacher.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${teacher.employeeCode} • ${teacher.department.ifBlank { "Academics" }} • ${teacher.subject}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Classes: ${teacher.assignedClasses.ifBlank { "Unassigned" }} • ${teacher.phone}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (canSeeSalary && teacher.monthlySalaryInr > 0L) {
                                            Text(
                                                "Salary: ${formatInr(teacher.monthlySalaryInr)}/mo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                            if (teacher.generatedId.isNotBlank()) {
                                                StatusPillBadge(label = teacher.generatedId, tone = BadgeTone.INFO)
                                            }
                                            val actTone = when (teacher.activationStatus) {
                                                "ACTIVE" -> BadgeTone.SUCCESS
                                                "INVITED" -> BadgeTone.WARNING
                                                "DEACTIVATED" -> BadgeTone.DANGER
                                                else -> BadgeTone.INFO
                                            }
                                            StatusPillBadge(label = teacher.activationStatus, tone = actTone)
                                        }
                                    }
                                }
                                StatusPillBadge(
                                    label = if (teacher.archived) "ARCHIVED" else teacher.status,
                                    tone = when {
                                        teacher.archived -> BadgeTone.DANGER
                                        teacher.status == "ACTIVE" -> BadgeTone.SUCCESS
                                        else -> BadgeTone.WARNING
                                    }
                                )
                            }

                            if (canManage) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = {
                                        editingTeacher = teacher
                                        showFormDialog = true
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    OutlinedButton(onClick = { assigningTeacher = teacher }) {
                                        Icon(Icons.Filled.Class, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Assign Class")
                                    }
                                    OutlinedButton(onClick = { docTargetTeacher = teacher }) {
                                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Docs")
                                    }
                                    OutlinedButton(onClick = {
                                        onRecordIdCard(
                                            "TEACHER",
                                            teacher.id,
                                            teacher.fullName,
                                            teacher.employeeCode,
                                            teacher.designation.ifBlank { teacher.subject },
                                            teacher.department.ifBlank { "Academics" },
                                            teacher.phone
                                        ) { serial ->
                                            pendingPdfTeacher = teacher to serial
                                            savePdfLauncher.launch("${teacher.employeeCode}_id_card.pdf")
                                        }
                                    }) {
                                        Icon(Icons.Filled.Badge, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ID PDF")
                                    }
                                    OutlinedButton(onClick = { onArchiveOrRestoreTeacher(teacher, !teacher.archived) }) {
                                        Icon(if (teacher.archived) Icons.Filled.Restore else Icons.Filled.Archive, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (teacher.archived) "Restore" else "Archive")
                                    }
                                    OutlinedButton(onClick = { inviteDialogTeacher = teacher }) {
                                        Text(if (teacher.generatedId.isBlank()) "Gen ID" else "ID Code")
                                    }
                                    if (teacher.generatedId.isNotBlank()) {
                                        val isDeactivated = teacher.activationStatus == "DEACTIVATED"
                                        OutlinedButton(onClick = { onToggleActivation(teacher, isDeactivated) }) {
                                            Text(if (isDeactivated) "Activate" else "Deactivate")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }

    if (showFormDialog && canManage) {
        TeacherRegistrationDialog(
            isHindi = isHindi,
            todayDateKey = todayDateKey,
            existingTeachers = teachers,
            existingStaff = staffMembers,
            editingTeacher = editingTeacher,
            canEditSalary = canSeeSalary,
            onDismiss = { showFormDialog = false },
            onSubmit = { code, name, pName, pUri, dob, gender, phone, email, addr, qual, spec, exp, joinDate, dept, desig, subj, cls, sal, st ->
                onSaveTeacherFull(
                    editingTeacher, code, name, pName, pUri, dob, gender, phone, email, addr,
                    qual, spec, exp, joinDate, dept, desig, subj, cls, sal, st
                )
                showFormDialog = false
            }
        )
    }

    val inviteTeacher = inviteDialogTeacher
    if (inviteTeacher != null) {
        val currentTch = teachers.firstOrNull { it.id == inviteTeacher.id } ?: inviteTeacher
        val inv = accountInvites.firstOrNull { it.entityId == currentTch.id || (currentTch.generatedId.isNotBlank() && it.generatedId == currentTch.generatedId) }
        AlertDialog(
            onDismissRequest = { inviteDialogTeacher = null },
            title = { Text("${strings.generatedIdLabel}: ${currentTch.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings.generatedIdLabel}: ${currentTch.generatedId.ifBlank { "Not generated yet" }}", fontWeight = FontWeight.Bold)
                    Text("Status: ${currentTch.activationStatus}")
                    if (inv != null && inv.activationCode.isNotBlank()) {
                        Text("${strings.activationCodeLabel}: ${inv.activationCode}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("Share this Generated ID and one-time Activation Code with the teacher to activate via Google Sign-In.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("Issue or reissue a one-time activation code for this teacher.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                if (canManage) {
                    Button(onClick = { onIssueInvite(currentTch) }) {
                        Text(if (currentTch.generatedId.isBlank()) "Generate ID & Code" else "Reissue Code")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { inviteDialogTeacher = null }) { Text(strings.cancel) }
            }
        )
    }

    inspectingTeacher?.let { tch ->
        val classAssns = teacherClassAssignments.filter { it.teacherId == tch.id }
        val subjAssns = teacherSubjectAssignments.filter { it.teacherId == tch.id }
        val docs = employeeDocuments.filter { it.ownerEntityId == tch.id && (!it.restrictedAccess || canRestrictedDocs) }
        val assignedStudents = students.filter { stu ->
            classAssns.any { it.className.equals(stu.className, ignoreCase = true) } ||
                tch.assignedClasses.contains(stu.className, ignoreCase = true)
        }
        val assignedAttendance = attendance.filter { att ->
            assignedStudents.any { it.id == att.studentId }
        }
        AlertDialog(
            onDismissRequest = { inspectingTeacher = null },
            title = { Text("${tch.fullName} (${tch.employeeCode})") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${tch.designation.ifBlank { "Teacher" }} • ${tch.department.ifBlank { "Academics" }}", fontWeight = FontWeight.SemiBold)
                    Text("Qualification: ${tch.qualification.ifBlank { "-" }} • Exp: ${tch.experienceYears} yr(s)")
                    Text("Joining Date: ${tch.joiningDate.ifBlank { "-" }} • Phone: ${tch.phone}")
                    Text("Email: ${tch.email}")
                    if (canSeeSalary) {
                        Text("Monthly Salary: ${formatInr(tch.monthlySalaryInr)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider()
                    Text("Assigned Classes & Subjects (${classAssns.size})", fontWeight = FontWeight.Bold)
                    if (classAssns.isEmpty()) {
                        Text(tch.assignedClasses.ifBlank { "No formal class assignments yet." }, style = MaterialTheme.typography.bodySmall)
                    } else {
                        classAssns.forEach { ca ->
                            Text("• ${ca.className}-${ca.sectionName}${if (ca.isClassTeacher) " (Class Teacher)" else ""}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (subjAssns.isNotEmpty()) {
                        Text("Subjects: ${subjAssns.joinToString { "${it.subjectName} (${it.className})" }}", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    Text("Assigned Students: ${assignedStudents.size} • Attendance Logs: ${assignedAttendance.size}", style = MaterialTheme.typography.bodySmall)
                    Text("Documents Uploaded: ${docs.size}", style = MaterialTheme.typography.bodySmall)
                    docs.take(5).forEach { doc ->
                        Text("  - ${doc.fileName} (${doc.category})", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    PdfExportHelper.printIdCardPdf(
                        context = context,
                        jobName = "${tch.fullName} ID Card",
                        school = school,
                        personTypeLabel = "TEACHER",
                        personName = tch.fullName,
                        identifierLabel = "Employee ID",
                        identifierCode = tch.employeeCode,
                        primarySubtitle = tch.designation.ifBlank { tch.subject },
                        secondarySubtitle = tch.department.ifBlank { "Academics" },
                        contactPhone = tch.phone,
                        cardSerial = "ID-${school.joinCode}-${tch.employeeCode}"
                    )
                }) {
                    Icon(Icons.Filled.Print, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Print ID")
                }
            },
            dismissButton = { TextButton(onClick = { inspectingTeacher = null }) { Text("Close") } }
        )
    }

    assigningTeacher?.let { tch ->
        TeacherClassSubjectAssignDialog(
            teacher = tch,
            classes = classes.filter { !it.archived },
            sections = sections.filter { !it.archived },
            subjects = subjects.filter { !it.archived },
            onDismiss = { assigningTeacher = null },
            onConfirm = { cls, sec, subjs, isCt ->
                onAssignClassAndSubjects(tch, cls, sec, subjs, isCt)
                assigningTeacher = null
            }
        )
    }

    docTargetTeacher?.let { tch ->
        UploadPersonDocumentDialog(
            isHindi = isHindi,
            ownerName = tch.fullName,
            allowRestricted = canRestrictedDocs,
            categories = listOf("Degree / B.Ed. Certificate", "ID Proof / PAN", "Appointment Letter", "Experience Certificate"),
            onDismiss = { docTargetTeacher = null },
            onUpload = { cat, fileName, uri, restricted ->
                onUploadEmployeeDoc(tch.id, tch.fullName, cat, fileName, uri, restricted)
                docTargetTeacher = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherRegistrationDialog(
    isHindi: Boolean,
    todayDateKey: String,
    existingTeachers: List<Teacher>,
    existingStaff: List<StaffMember>,
    editingTeacher: Teacher?,
    canEditSalary: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        employeeCode: String,
        fullName: String,
        photoName: String?,
        photoUri: String?,
        dateOfBirth: String,
        gender: String,
        phone: String,
        email: String,
        address: String,
        qualification: String,
        specialization: String,
        experienceYears: Long,
        joiningDate: String,
        department: String,
        designation: String,
        assignedSubjects: String,
        assignedClasses: String,
        monthlySalaryInr: Long,
        status: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var code by remember { mutableStateOf(editingTeacher?.employeeCode ?: "TCH-${(110..999).random()}") }
    var name by remember { mutableStateOf(editingTeacher?.fullName ?: "") }
    var photoName by remember { mutableStateOf(editingTeacher?.photoName) }
    var photoUri by remember { mutableStateOf(editingTeacher?.photoUri) }
    var dob by remember { mutableStateOf(editingTeacher?.dateOfBirth ?: "1990-04-12") }
    var gender by remember { mutableStateOf(editingTeacher?.gender?.ifBlank { "Female" } ?: "Female") }
    var phone by remember { mutableStateOf(editingTeacher?.phone ?: "") }
    var email by remember { mutableStateOf(editingTeacher?.email ?: "") }
    var address by remember { mutableStateOf(editingTeacher?.address ?: "") }
    var qualification by remember { mutableStateOf(editingTeacher?.qualification ?: "M.Sc., B.Ed.") }
    var specialization by remember { mutableStateOf(editingTeacher?.specialization ?: "") }
    var expText by remember { mutableStateOf((editingTeacher?.experienceYears ?: 3L).toString()) }
    var joiningDate by remember { mutableStateOf(editingTeacher?.joiningDate?.ifBlank { todayDateKey } ?: todayDateKey) }
    var department by remember { mutableStateOf(editingTeacher?.department?.ifBlank { "Academics" } ?: "Academics") }
    var designation by remember { mutableStateOf(editingTeacher?.designation?.ifBlank { "Teacher" } ?: "Teacher") }
    var subjects by remember { mutableStateOf(editingTeacher?.assignedSubjects?.ifBlank { editingTeacher.subject } ?: "Mathematics") }
    var classesText by remember { mutableStateOf(editingTeacher?.assignedClasses ?: "Class 8-A") }
    var salaryText by remember { mutableStateOf((editingTeacher?.monthlySalaryInr ?: 35000L).toString()) }
    var status by remember { mutableStateOf(editingTeacher?.status ?: "ACTIVE") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUri = uri.toString()
            photoName = uri.lastPathSegment?.substringAfterLast('/') ?: "teacher_photo.jpg"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editingTeacher == null) strings.addTeacher else "Edit Teacher") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(photoName ?: "Pick Teacher Photo")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Employee ID*") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(joiningDate, { joiningDate = it }, label = { Text("Joining Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(name, { name = it }, label = { Text("Full Name*") }, singleLine = true, modifier = Modifier.testTag("teacher_name_input"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dob, { dob = it }, label = { Text("DOB") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        expText,
                        { expText = it.filter { c -> c.isDigit() } },
                        label = { Text("Exp (Yrs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Male", "Female", "Other").forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(email, { email = it }, label = { Text("Email*") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(address, { address = it }, label = { Text("Address") }, maxLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qualification, { qualification = it }, label = { Text("Qualification") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(specialization, { specialization = it }, label = { Text("Specialization") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(department, { department = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(designation, { designation = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(subjects, { subjects = it }, label = { Text("Assigned Subjects") }, singleLine = true)
                OutlinedTextField(classesText, { classesText = it }, label = { Text("Assigned Classes") }, singleLine = true)
                if (canEditSalary) {
                    OutlinedTextField(
                        salaryText,
                        { salaryText = it.filter { c -> c.isDigit() } },
                        label = { Text("Monthly Salary (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE", "ON_LEAVE", "INACTIVE").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                errorMsg?.let { Text(it, color = RoseDanger, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.trim().length < 2 || phone.trim().length < 7 || email.trim().length < 3) {
                    errorMsg = "Enter valid name, phone, and email."
                } else if (!Phase3Validator.isEmployeeCodeUnique(code, existingTeachers, existingStaff, editingTeacher?.id)) {
                    errorMsg = "Employee ID ${code.trim()} already exists in this school."
                } else {
                    onSubmit(
                        code, name, photoName, photoUri, dob, gender, phone, email, address,
                        qualification, specialization, expText.toLongOrNull() ?: 0L, joiningDate,
                        department, designation, subjects, classesText,
                        salaryText.toLongOrNull() ?: 0L, status
                    )
                }
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherClassSubjectAssignDialog(
    teacher: Teacher,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    subjects: List<SubjectItem>,
    onDismiss: () -> Unit,
    onConfirm: (SchoolClass, String, List<SubjectItem>, Boolean) -> Unit
) {
    var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
    val matchingSections = sections.filter { it.classId == selectedClass?.id }
    var sectionName by remember(selectedClass) { mutableStateOf(matchingSections.firstOrNull()?.name ?: "A") }
    val chosenSubjects = remember { mutableStateListOf<SubjectItem>() }
    var isClassTeacher by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign ${teacher.fullName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (classes.isEmpty()) {
                    Text("Create at least one School Class in Academics -> Classes first.")
                } else {
                    Text("Select Class", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { cls ->
                            FilterChip(
                                selected = selectedClass?.id == cls.id,
                                onClick = { selectedClass = cls },
                                label = { Text(cls.name) }
                            )
                        }
                    }
                    OutlinedTextField(sectionName, { sectionName = it }, label = { Text("Section") }, singleLine = true)
                    Text("Select Subjects", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subjects.forEach { subj ->
                            val picked = chosenSubjects.any { it.id == subj.id }
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    if (picked) chosenSubjects.removeAll { it.id == subj.id }
                                    else chosenSubjects.add(subj)
                                },
                                label = { Text(subj.name) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isClassTeacher, onCheckedChange = { isClassTeacher = it })
                        Text("Set as Class Teacher")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedClass != null && sectionName.isNotBlank(),
                onClick = {
                    selectedClass?.let { cls ->
                        onConfirm(cls, sectionName.trim().uppercase(), chosenSubjects.toList(), isClassTeacher)
                    }
                }
            ) { Text("Assign") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
