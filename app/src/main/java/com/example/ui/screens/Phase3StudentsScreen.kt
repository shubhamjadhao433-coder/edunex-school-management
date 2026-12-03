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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AcademicYear
import com.example.data.model.AccountInviteRecord
import com.example.data.model.ClassSection
import com.example.data.model.ParentLinkStatus
import com.example.data.model.ParentProfile
import com.example.data.model.ParentStudentLink
import com.example.data.model.Phase2Analytics
import com.example.data.model.Phase3Analytics
import com.example.data.model.Phase3Permissions
import com.example.data.model.Phase3Validator
import com.example.data.model.Phase4bValidator
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PaginationBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import com.example.util.PdfExportHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase3StudentsScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    school: School,
    todayDateKey: String,
    students: List<Student>,
    academicYears: List<AcademicYear>,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    parents: List<ParentProfile>,
    parentLinks: List<ParentStudentLink>,
    onOpenStudentProfile: (String) -> Unit,
    onSaveStudentFull: (
        editingStudent: Student?,
        admissionNo: String,
        fullName: String,
        photoName: String?,
        photoUri: String?,
        dateOfBirth: String,
        gender: String,
        bloodGroup: String?,
        nationality: String,
        address: String,
        pinCode: String,
        admissionDate: String,
        academicYearId: String,
        academicYear: String,
        classId: String,
        className: String,
        sectionId: String,
        section: String,
        rollNumber: Long,
        previousSchool: String?,
        previousClass: String?,
        fatherName: String,
        motherName: String,
        guardianName: String?,
        parentPhone: String,
        secondaryPhone: String?,
        parentEmail: String?,
        relationship: String,
        guardianAddress: String,
        emergencyContact: String,
        medicalAllergies: String,
        medicalConditions: String,
        medicalInstructions: String
    ) -> Unit,
    onLinkParentToStudent: (
        student: Student,
        parentFullName: String,
        parentPhone: String,
        parentEmail: String,
        secondaryGuardianName: String?,
        secondaryGuardianPhone: String?,
        parentUid: String?,
        relationship: String,
        isPrimaryGuardian: Boolean,
        verifiedImmediately: Boolean
    ) -> Unit,
    onUpdateParentLinkStatus: (ParentStudentLink, Student?, ParentLinkStatus) -> Unit,
    accountInvites: List<AccountInviteRecord> = emptyList(),
    onIssueInvite: (Student) -> Unit = {},
    onToggleActivation: (Student, Boolean) -> Unit = { _, _ -> },
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isInstitutionApproved = school.verificationStatus == VerificationStatus.APPROVED.name
    val canAdmit = Phase3Permissions.canAdmitOrEditStudents(activeRole) && isInstitutionApproved
    val canManageParents = Phase3Permissions.canManageParentLinks(activeRole)
    val canExport = Phase3Permissions.canExportAuthorizedRecords(activeRole)
    val canEditMedical = Phase3Permissions.canEditMedicalNotes(activeRole)

    var subMode by remember { mutableIntStateOf(0) } // 0 = Students, 1 = Parent Linking
    var search by remember { mutableStateOf("") }
    var classFilter by remember { mutableStateOf("ALL") }
    var sectionFilter by remember { mutableStateOf("ALL") }
    var yearFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ACTIVE_ONLY") }
    var currentPage by remember { mutableIntStateOf(0) }
    var showStudentForm by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var inviteDialogStudent by remember { mutableStateOf<Student?>(null) }

    val metrics = remember(students, todayDateKey) {
        Phase3Analytics.computeStudentDashboard(students, recentCutoffPrefix = todayDateKey.take(7))
    }

    val classOptions = remember(students, classes) {
        (listOf("ALL") + (classes.map { it.name } + students.map { it.className }).filter { it.isNotBlank() }.distinct().sorted())
    }
    val sectionOptions = remember(students, sections, classFilter) {
        val raw = if (classFilter == "ALL") {
            sections.map { it.name } + students.map { it.section }
        } else {
            sections.filter { it.className == classFilter }.map { it.name } +
                students.filter { it.className == classFilter }.map { it.section }
        }
        listOf("ALL") + raw.filter { it.isNotBlank() }.distinct().sorted()
    }
    val yearOptions = remember(students, academicYears) {
        listOf("ALL") + (academicYears.map { it.name } + students.map { it.academicYear }).filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(students, search, classFilter, sectionFilter, yearFilter, statusFilter) {
        Phase3Analytics.filterStudents(
            students = students,
            query = search,
            classFilter = classFilter,
            sectionFilter = sectionFilter,
            academicYearFilter = yearFilter,
            statusFilter = statusFilter
        )
    }

    val pageSize = 15
    val pagedStudents = remember(filtered, currentPage) {
        Phase2Analytics.paginateList(filtered, currentPage, pageSize)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val csv = Phase3Analytics.buildStudentsCsv(filtered)
            PdfExportHelper.writeCsvToUri(context, uri, csv)
                .onSuccess { onNotify("Exported ${filtered.size} student record(s) to CSV") }
                .onFailure { onNotify(it.localizedMessage ?: "CSV export failed") }
        }
    }

    val exportIdsCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val csv = Phase4bValidator.buildGeneratedIdsCsv(filtered, emptyList(), accountInvites)
            PdfExportHelper.writeCsvToUri(context, uri, csv)
                .onSuccess { onNotify("Exported Student Generated IDs CSV") }
                .onFailure { onNotify(it.localizedMessage ?: "CSV export failed") }
        }
    }

    Scaffold(
        floatingActionButton = {
            if (subMode == 0 && canAdmit) {
                FloatingActionButton(
                    onClick = {
                        editingStudent = null
                        showStudentForm = true
                    },
                    modifier = Modifier.testTag("add_student_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addStudent)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (canManageParents) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    SegmentedButton(
                        selected = subMode == 0,
                        onClick = { subMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("students_tab_directory")
                    ) {
                        Text(if (isHindi) "छात्र निर्देशिका" else "Students Directory")
                    }
                    SegmentedButton(
                        selected = subMode == 1,
                        onClick = { subMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("students_tab_parent_linking")
                    ) {
                        Text(if (isHindi) "अभिभावक लिंकिंग" else "Parent Linking")
                    }
                }
            }

            if (subMode == 1 && canManageParents) {
                Phase3ParentLinkingConsole(
                    isHindi = isHindi,
                    activeRole = activeRole,
                    students = students,
                    parents = parents,
                    links = parentLinks,
                    onLinkParentToStudent = onLinkParentToStudent,
                    onUpdateParentLinkStatus = onUpdateParentLinkStatus
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(4.dp)) }

                    if (!isInstitutionApproved && Phase3Permissions.canAdmitOrEditStudents(activeRole)) {
                        item {
                            Card(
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

                    // Student Dashboard KPIs
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiMetricCard(
                                title = strings.totalStudents,
                                value = metrics.totalStudents.toString(),
                                icon = Icons.Filled.Groups,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = if (isHindi) "सक्रिय छात्र" else "Active",
                                value = metrics.activeStudents.toString(),
                                icon = Icons.Filled.VerifiedUser,
                                accentColor = EmeraldSuccess,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = if (isHindi) "नए प्रवेश" else "New Admissions",
                                value = metrics.newAdmissions.toString(),
                                icon = Icons.Filled.GroupAdd,
                                accentColor = AmberWarning,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = if (isHindi) "निष्क्रिय/संग्रहीत" else "Inactive/Arch",
                                value = metrics.inactiveOrArchivedStudents.toString(),
                                icon = Icons.Filled.PersonOff,
                                accentColor = RoseDanger,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Students by Class breakdown
                    if (metrics.byClass.isNotEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isHindi) "कक्षा अनुसार छात्र" else "Students by Class",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        metrics.byClass.forEach { (clsName, count) ->
                                            FilterChip(
                                                selected = classFilter == clsName,
                                                onClick = {
                                                    classFilter = if (classFilter == clsName) "ALL" else clsName
                                                    currentPage = 0
                                                },
                                                label = { Text("$clsName: $count") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Recent Admissions strip
                    if (metrics.recentAdmissions.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionHeader(title = if (isHindi) "हाल के प्रवेश" else "Recent Admissions")
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    metrics.recentAdmissions.forEach { stu ->
                                        Card(
                                            shape = MaterialTheme.shapes.medium,
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .width(184.dp)
                                                .clickable { onOpenStudentProfile(stu.id) }
                                                .testTag("recent_student_${stu.id}")
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(stu.fullName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${stu.className}-${stu.section} • ${stu.admissionNo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                if (stu.admissionDate.isNotBlank()) {
                                                    Text(stu.admissionDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Search + CSV export + Filters
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = {
                                        search = it
                                        currentPage = 0
                                    },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    placeholder = { Text(strings.searchPlaceholder) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("student_search_input")
                                )
                                if (canExport && filtered.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { exportCsvLauncher.launch("students_${school.joinCode}.csv") },
                                        modifier = Modifier.testTag("export_students_csv_button")
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("CSV")
                                    }
                                    OutlinedButton(
                                        onClick = { exportIdsCsvLauncher.launch("student_ids_${school.joinCode}.csv") },
                                        modifier = Modifier.testTag("export_student_ids_csv_button")
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("IDs")
                                    }
                                }
                            }

                            // Status filter
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "ACTIVE_ONLY" to (if (isHindi) "सक्रिय" else "Active"),
                                    "ALL" to (if (isHindi) "सभी" else "All"),
                                    "ARCHIVED" to (if (isHindi) "संग्रहीत" else "Archived"),
                                    "TRANSFERRED" to (if (isHindi) "स्थानांतरित" else "Transferred")
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = statusFilter == key,
                                        onClick = {
                                            statusFilter = key
                                            currentPage = 0
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            // Class, Section & Year filters
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                classOptions.forEach { cls ->
                                    FilterChip(
                                        selected = classFilter == cls,
                                        onClick = {
                                            classFilter = cls
                                            sectionFilter = "ALL"
                                            currentPage = 0
                                        },
                                        label = { Text(if (cls == "ALL") (if (isHindi) "सभी कक्षा" else "All Classes") else cls) }
                                    )
                                }
                                if (sectionOptions.size > 1) {
                                    sectionOptions.drop(1).forEach { sec ->
                                        FilterChip(
                                            selected = sectionFilter == sec,
                                            onClick = {
                                                sectionFilter = if (sectionFilter == sec) "ALL" else sec
                                                currentPage = 0
                                            },
                                            label = { Text("Sec $sec") }
                                        )
                                    }
                                }
                                if (yearOptions.size > 1) {
                                    yearOptions.drop(1).forEach { yr ->
                                        FilterChip(
                                            selected = yearFilter == yr,
                                            onClick = {
                                                yearFilter = if (yearFilter == yr) "ALL" else yr
                                                currentPage = 0
                                            },
                                            label = { Text(yr) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = strings.noRecordsTitle,
                                subtitle = strings.noRecordsSubtitle,
                                actionLabel = if (canAdmit) strings.addStudent else null,
                                onActionClick = if (canAdmit) {
                                    {
                                        editingStudent = null
                                        showStudentForm = true
                                    }
                                } else null
                            )
                        }
                    } else {
                        items(pagedStudents, key = { it.id }) { student ->
                            val badgeTone = when {
                                student.archived || student.status == "ARCHIVED" -> BadgeTone.WARNING
                                student.status == "TRANSFERRED" -> BadgeTone.DANGER
                                else -> BadgeTone.SUCCESS
                            }
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenStudentProfile(student.id) }
                                    .testTag("student_card_${student.id}")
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
                                        if (!student.photoUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = student.photoUri,
                                                contentDescription = student.fullName,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                            )
                                        } else {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Filled.Person,
                                                        contentDescription = student.fullName,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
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
                                                text = "${student.parentName} • ${student.parentPhone}${if (student.academicYear.isNotBlank()) " • ${student.academicYear}" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(top = 4.dp)
                                            ) {
                                                if (student.generatedId.isNotBlank()) {
                                                    StatusPillBadge(label = student.generatedId, tone = BadgeTone.INFO)
                                                }
                                                val actTone = when (student.activationStatus) {
                                                    "ACTIVE" -> BadgeTone.SUCCESS
                                                    "INVITED" -> BadgeTone.WARNING
                                                    "DEACTIVATED" -> BadgeTone.DANGER
                                                    else -> BadgeTone.INFO
                                                }
                                                StatusPillBadge(label = student.activationStatus, tone = actTone)
                                            }
                                        }
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StatusPillBadge(
                                            label = if (student.archived && student.status != "TRANSFERRED") "ARCHIVED" else student.status,
                                            tone = badgeTone
                                        )
                                        if (canAdmit) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                TextButton(onClick = { inviteDialogStudent = student }) {
                                                    Text(if (student.generatedId.isBlank()) (if (isHindi) "ID बनाएँ" else "Gen ID") else (if (isHindi) "कोड" else "Code"))
                                                }
                                                if (student.generatedId.isNotBlank()) {
                                                    val isDeactivated = student.activationStatus == "DEACTIVATED"
                                                    TextButton(onClick = { onToggleActivation(student, isDeactivated) }) {
                                                        Text(if (isDeactivated) (if (isHindi) "सक्रिय" else "Activate") else (if (isHindi) "निष्क्रिय" else "Deactivate"))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            PaginationBar(
                                currentPage = currentPage,
                                totalItems = filtered.size,
                                pageSize = pageSize,
                                onPageChange = { currentPage = it },
                                isHindi = isHindi
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }
        }
    }

    if (showStudentForm) {
        StudentRegistrationDialog(
            isHindi = isHindi,
            school = school,
            todayDateKey = todayDateKey,
            existingStudents = students,
            academicYears = academicYears.filter { !it.archived },
            classes = classes.filter { !it.archived },
            sections = sections.filter { !it.archived },
            editingStudent = editingStudent,
            canEditMedical = canEditMedical,
            onDismiss = { showStudentForm = false },
            onSubmit = { admNo, name, pName, pUri, dob, gender, bg, nat, addr, pin, admDate, ayId, ayName, cId, cName, sId, sName, roll, prevSch, prevCls, father, mother, guardian, pPhone, secPhone, pEmail, rel, gAddr, emerg, medAllergies, medCond, medInstr ->
                onSaveStudentFull(
                    editingStudent, admNo, name, pName, pUri, dob, gender, bg, nat, addr, pin, admDate,
                    ayId, ayName, cId, cName, sId, sName, roll, prevSch, prevCls, father, mother, guardian,
                    pPhone, secPhone, pEmail, rel, gAddr, emerg, medAllergies, medCond, medInstr
                )
                showStudentForm = false
            }
        )
    }

    val inviteStudent = inviteDialogStudent
    if (inviteStudent != null) {
        val currentStu = students.firstOrNull { it.id == inviteStudent.id } ?: inviteStudent
        val inv = accountInvites.firstOrNull { it.entityId == currentStu.id || (currentStu.generatedId.isNotBlank() && it.generatedId == currentStu.generatedId) }
        AlertDialog(
            onDismissRequest = { inviteDialogStudent = null },
            title = { Text("${strings.generatedIdLabel}: ${currentStu.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings.generatedIdLabel}: ${currentStu.generatedId.ifBlank { "Not generated yet" }}", fontWeight = FontWeight.Bold)
                    Text("Status: ${currentStu.activationStatus}")
                    if (inv != null && inv.activationCode.isNotBlank()) {
                        Text("${strings.activationCodeLabel}: ${inv.activationCode}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isHindi) "छात्र Google से साइन इन करके इस ID और वन-टाइम कोड से खाता सक्रिय कर सकता है।"
                            else "Share this Generated ID and one-time Activation Code with the student to activate via Google Sign-In.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            if (isHindi) "नया वन-टाइम एक्टिवेशन कोड जनरेट करने के लिए नीचे क्लिक करें।"
                            else "Issue or reissue a one-time activation code for this student.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                if (canAdmit) {
                    Button(onClick = { onIssueInvite(currentStu) }) {
                        Text(if (currentStu.generatedId.isBlank()) (if (isHindi) "ID व कोड बनाएँ" else "Generate ID & Code") else (if (isHindi) "नया कोड जारी करें" else "Reissue Code"))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { inviteDialogStudent = null }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentRegistrationDialog(
    isHindi: Boolean,
    school: School,
    todayDateKey: String,
    existingStudents: List<Student>,
    academicYears: List<AcademicYear>,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    editingStudent: Student?,
    canEditMedical: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        admissionNo: String,
        fullName: String,
        photoName: String?,
        photoUri: String?,
        dateOfBirth: String,
        gender: String,
        bloodGroup: String?,
        nationality: String,
        address: String,
        pinCode: String,
        admissionDate: String,
        academicYearId: String,
        academicYear: String,
        classId: String,
        className: String,
        sectionId: String,
        section: String,
        rollNumber: Long,
        previousSchool: String?,
        previousClass: String?,
        fatherName: String,
        motherName: String,
        guardianName: String?,
        parentPhone: String,
        secondaryPhone: String?,
        parentEmail: String?,
        relationship: String,
        guardianAddress: String,
        emergencyContact: String,
        medicalAllergies: String,
        medicalConditions: String,
        medicalInstructions: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentAy = academicYears.firstOrNull { it.isCurrent } ?: academicYears.firstOrNull()

    var admNo by remember { mutableStateOf(editingStudent?.admissionNo ?: "ADM-${(2450..9999).random()}") }
    var fullName by remember { mutableStateOf(editingStudent?.fullName ?: "") }
    var photoName by remember { mutableStateOf(editingStudent?.photoName) }
    var photoUri by remember { mutableStateOf(editingStudent?.photoUri) }
    var dob by remember { mutableStateOf(editingStudent?.dateOfBirth ?: "2014-05-15") }
    var gender by remember { mutableStateOf(editingStudent?.gender?.ifBlank { "Male" } ?: "Male") }
    var bloodGroup by remember { mutableStateOf(editingStudent?.bloodGroup ?: "") }
    var nationality by remember { mutableStateOf(editingStudent?.nationality?.ifBlank { "Indian" } ?: "Indian") }
    var address by remember { mutableStateOf(editingStudent?.address ?: "") }
    var pinCode by remember { mutableStateOf(editingStudent?.pinCode ?: "") }

    var admissionDate by remember { mutableStateOf(editingStudent?.admissionDate?.ifBlank { todayDateKey } ?: todayDateKey) }
    var selectedYearId by remember { mutableStateOf(editingStudent?.academicYearId?.ifBlank { currentAy?.id ?: "" } ?: (currentAy?.id ?: "")) }
    var selectedYearName by remember { mutableStateOf(editingStudent?.academicYear?.ifBlank { currentAy?.name ?: school.academicYear } ?: (currentAy?.name ?: school.academicYear)) }
    var classId by remember { mutableStateOf(editingStudent?.classId ?: classes.firstOrNull()?.id.orEmpty()) }
    var className by remember { mutableStateOf(editingStudent?.className?.ifBlank { classes.firstOrNull()?.name ?: "Class 8" } ?: (classes.firstOrNull()?.name ?: "Class 8")) }
    var sectionId by remember { mutableStateOf(editingStudent?.sectionId ?: "") }
    var section by remember { mutableStateOf(editingStudent?.section?.ifBlank { "A" } ?: "A") }
    var rollText by remember { mutableStateOf((editingStudent?.rollNumber ?: (existingStudents.size + 1L)).toString()) }
    var previousSchool by remember { mutableStateOf(editingStudent?.previousSchool ?: "") }
    var previousClass by remember { mutableStateOf(editingStudent?.previousClass ?: "") }

    var fatherName by remember { mutableStateOf(editingStudent?.fatherName?.ifBlank { editingStudent.parentName } ?: "") }
    var motherName by remember { mutableStateOf(editingStudent?.motherName ?: "") }
    var guardianName by remember { mutableStateOf(editingStudent?.guardianName ?: "") }
    var parentPhone by remember { mutableStateOf(editingStudent?.parentPhone ?: "") }
    var secondaryPhone by remember { mutableStateOf(editingStudent?.secondaryPhone ?: "") }
    var parentEmail by remember { mutableStateOf(editingStudent?.parentEmail ?: "") }
    var relationship by remember { mutableStateOf(editingStudent?.relationship?.ifBlank { "Father" } ?: "Father") }
    var guardianAddress by remember { mutableStateOf(editingStudent?.guardianAddress ?: "") }
    var emergencyContact by remember { mutableStateOf(editingStudent?.emergencyContact ?: "") }

    var medAllergies by remember { mutableStateOf("") }
    var medConditions by remember { mutableStateOf("") }
    var medInstructions by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUri = uri.toString()
            photoName = uri.lastPathSegment?.substringAfterLast('/') ?: "student_photo.jpg"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editingStudent == null) {
                    if (isHindi) "नया छात्र प्रवेश" else "Student Admission Form"
                } else {
                    if (isHindi) "छात्र विवरण संपादित करें" else "Edit Student Record"
                }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(if (isHindi) "1. व्यक्तिगत विवरण" else "1. Personal Information", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(photoName ?: (if (isHindi) "फ़ोटो चुनें" else "Pick Student Photo"))
                    }
                }
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Student Full Name*") }, singleLine = true, modifier = Modifier.testTag("student_name_input"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dob, { dob = it }, label = { Text("DOB (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(bloodGroup, { bloodGroup = it }, label = { Text("Blood Group") }, singleLine = true, modifier = Modifier.weight(0.75f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Male", "Female", "Other").forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nationality, { nationality = it }, label = { Text("Nationality") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        pinCode,
                        { pinCode = it.filter { ch -> ch.isDigit() }.take(8) },
                        label = { Text("PIN Code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(address, { address = it }, label = { Text("Residential Address") }, maxLines = 2)

                HorizontalDivider()
                Text(if (isHindi) "2. शैक्षणिक विवरण" else "2. Academic Information", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(admNo, { admNo = it }, label = { Text("Admission No*") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(admissionDate, { admissionDate = it }, label = { Text("Adm Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                if (academicYears.isNotEmpty()) {
                    Text("Academic Year", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        academicYears.forEach { ay ->
                            FilterChip(
                                selected = selectedYearName == ay.name,
                                onClick = {
                                    selectedYearId = ay.id
                                    selectedYearName = ay.name
                                },
                                label = { Text(ay.name) }
                            )
                        }
                    }
                }
                if (classes.isNotEmpty()) {
                    Text("Select School Class", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { cls ->
                            FilterChip(
                                selected = className == cls.name,
                                onClick = {
                                    classId = cls.id
                                    className = cls.name
                                    val matchingSec = sections.firstOrNull { it.classId == cls.id }
                                    if (matchingSec != null) {
                                        sectionId = matchingSec.id
                                        section = matchingSec.name
                                    }
                                },
                                label = { Text(cls.name) }
                            )
                        }
                    }
                }
                val matchingSections = sections.filter { it.classId == classId || it.className == className }
                if (matchingSections.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingSections.forEach { sec ->
                            FilterChip(
                                selected = section.equals(sec.name, ignoreCase = true),
                                onClick = {
                                    sectionId = sec.id
                                    section = sec.name
                                },
                                label = { Text("Sec ${sec.name}") }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(className, { className = it }, label = { Text("Class*") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(section, { section = it }, label = { Text("Sec*") }, singleLine = true, modifier = Modifier.weight(0.55f))
                    OutlinedTextField(
                        rollText,
                        { rollText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Roll*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(previousSchool, { previousSchool = it }, label = { Text("Prev School") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(previousClass, { previousClass = it }, label = { Text("Prev Class") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }

                HorizontalDivider()
                Text(if (isHindi) "3. अभिभावक विवरण" else "3. Parent / Guardian Information", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(fatherName, { fatherName = it }, label = { Text("Father Name*") }, singleLine = true, modifier = Modifier.testTag("student_father_input"))
                OutlinedTextField(motherName, { motherName = it }, label = { Text("Mother Name") }, singleLine = true)
                OutlinedTextField(guardianName, { guardianName = it }, label = { Text("Guardian Name (Optional)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        parentPhone,
                        { parentPhone = it },
                        label = { Text("Primary Phone*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_phone_input")
                    )
                    OutlinedTextField(
                        secondaryPhone,
                        { secondaryPhone = it },
                        label = { Text("Secondary Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(parentEmail, { parentEmail = it }, label = { Text("Parent Email") }, singleLine = true)
                OutlinedTextField(guardianAddress, { guardianAddress = it }, label = { Text("Guardian Address (if different)") }, maxLines = 2)
                OutlinedTextField(emergencyContact, { emergencyContact = it }, label = { Text("Emergency Contact") }, singleLine = true)

                if (canEditMedical) {
                    HorizontalDivider()
                    Text(if (isHindi) "4. चिकित्सा नोट्स (केवल अधिकृत)" else "4. Medical Notes (Restricted Access)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(medAllergies, { medAllergies = it }, label = { Text("Allergies (Optional)") }, singleLine = true)
                    OutlinedTextField(medConditions, { medConditions = it }, label = { Text("Conditions / Medications (Optional)") }, singleLine = true)
                    OutlinedTextField(medInstructions, { medInstructions = it }, label = { Text("Emergency Medical Instructions") }, maxLines = 2)
                }

                errorMsg?.let { Text(it, color = RoseDanger, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val primaryGuardianDisplay = fatherName.trim().ifEmpty { guardianName.trim() }.ifEmpty { motherName.trim() }
                    val roll = rollText.toLongOrNull() ?: 1L
                    val err = Phase3Validator.validateStudentInput(
                        admNo, fullName, className, section, roll,
                        primaryGuardianDisplay, parentPhone, pinCode
                    )
                    if (err != null) {
                        errorMsg = err
                    } else if (!Phase3Validator.isAdmissionNoUnique(admNo, existingStudents, editingStudent?.id)) {
                        errorMsg = "Admission number ${admNo.trim()} already exists in this school."
                    } else {
                        onSubmit(
                            admNo, fullName, photoName, photoUri, dob, gender, bloodGroup.ifBlank { null },
                            nationality, address, pinCode, admissionDate, selectedYearId, selectedYearName,
                            classId, className, sectionId, section, roll, previousSchool.ifBlank { null },
                            previousClass.ifBlank { null }, fatherName.ifBlank { primaryGuardianDisplay }, motherName,
                            guardianName.ifBlank { null }, parentPhone, secondaryPhone.ifBlank { null },
                            parentEmail.ifBlank { null }, relationship, guardianAddress, emergencyContact.ifBlank { parentPhone },
                            medAllergies, medConditions, medInstructions
                        )
                    }
                },
                modifier = Modifier.testTag("submit_student_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
