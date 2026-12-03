package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Upgrade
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicYear
import com.example.data.model.AcademicsSubTab
import com.example.data.model.ClassSection
import com.example.data.model.CourseProgram
import com.example.data.model.DepartmentItem
import com.example.data.model.InstitutionType
import com.example.data.model.Phase3Permissions
import com.example.data.model.Phase3Validator
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.SemesterTerm
import com.example.data.model.Student
import com.example.data.model.StudentEnrollment
import com.example.data.model.StudentPromotionRecord
import com.example.data.model.StudentTransferRecord
import com.example.data.model.SubjectItem
import com.example.data.model.Teacher
import com.example.data.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase3AcademicsScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    school: School,
    academicYears: List<AcademicYear>,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    subjects: List<SubjectItem>,
    teachers: List<Teacher>,
    students: List<Student>,
    enrollments: List<StudentEnrollment>,
    promotions: List<StudentPromotionRecord>,
    transfers: List<StudentTransferRecord>,
    onOpenStudentProfile: (String) -> Unit,
    onSaveAcademicYear: (AcademicYear?, String, String, String, Boolean) -> Unit,
    onArchiveAcademicYear: (AcademicYear) -> Unit,
    onSaveSubject: (SubjectItem?, String, String, String, String) -> Unit,
    onSaveSchoolClass: (SchoolClass?, String, String, String, String, Teacher?, Long, List<SubjectItem>) -> Unit,
    onArchiveSchoolClass: (SchoolClass) -> Unit,
    onSaveClassSection: (ClassSection?, SchoolClass, String, Teacher?, Long) -> Unit,
    onArchiveClassSection: (ClassSection) -> Unit,
    onPromoteStudentsBatch: (List<Student>, AcademicYear, String, String, String, String, () -> Unit) -> Unit,
    onTransferStudent: (Student, String, String, String, String, Long, String, String, Boolean) -> Unit,
    departments: List<DepartmentItem> = emptyList(),
    courses: List<CourseProgram> = emptyList(),
    semesters: List<SemesterTerm> = emptyList(),
    onSaveDepartment: (String, String, String) -> Unit = { _, _, _ -> },
    onSaveCourse: (DepartmentItem, String, String, Long) -> Unit = { _, _, _, _ -> },
    onSaveSemester: (CourseProgram, String, Long, String) -> Unit = { _, _, _, _ -> }
) {
    val canManage = Phase3Permissions.canManageAcademicStructure(activeRole)
    val canPromote = Phase3Permissions.canPromoteStudents(activeRole)

    var selectedTabIdx by remember { mutableIntStateOf(0) }
    var showCollegeStructure by remember(school.id) {
        mutableStateOf(school.institutionType == InstitutionType.COLLEGE.name)
    }
    val tabs = AcademicsSubTab.entries
    val currentYear = academicYears.firstOrNull { it.isCurrent && !it.archived } ?: academicYears.firstOrNull { !it.archived }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 920.dp).fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showCollegeStructure,
                    onClick = { showCollegeStructure = false },
                    label = { Text(if (isHindi) "कक्षा व विषय" else "Classes & Subjects") }
                )
                FilterChip(
                    selected = showCollegeStructure,
                    onClick = { showCollegeStructure = true },
                    label = { Text(if (isHindi) "विभाग व पाठ्यक्रम (कॉलेज)" else "Departments & Courses") },
                    modifier = Modifier.testTag("academics_college_mode_chip")
                )
            }

            if (showCollegeStructure) {
                CollegeAcademicStructureContent(
                    isHindi = isHindi,
                    canManage = canManage,
                    departments = departments,
                    courses = courses,
                    semesters = semesters,
                    onSaveDepartment = onSaveDepartment,
                    onSaveCourse = onSaveCourse,
                    onSaveSemester = onSaveSemester
                )
            } else {
                ScrollableTabRow(selectedTabIndex = selectedTabIdx, edgePadding = 12.dp) {
                    tabs.forEachIndexed { idx, tab ->
                        Tab(
                            selected = selectedTabIdx == idx,
                            onClick = { selectedTabIdx = idx },
                            text = { Text(tab.label(isHindi)) },
                            modifier = Modifier.testTag("academics_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                when (tabs[selectedTabIdx]) {
                AcademicsSubTab.CLASSES -> ClassesTabContent(
                    isHindi = isHindi,
                    canManage = canManage,
                    school = school,
                    currentYear = currentYear,
                    academicYears = academicYears,
                    classes = classes,
                    sections = sections,
                    subjects = subjects,
                    teachers = teachers,
                    students = students,
                    onOpenStudentProfile = onOpenStudentProfile,
                    onSaveClass = onSaveSchoolClass,
                    onArchiveClass = onArchiveSchoolClass
                )

                AcademicsSubTab.SECTIONS -> SectionsTabContent(
                    isHindi = isHindi,
                    canManage = canManage,
                    classes = classes.filter { !it.archived },
                    sections = sections,
                    teachers = teachers.filter { !it.archived },
                    students = students.filter { !it.archived },
                    onSaveSection = onSaveClassSection,
                    onArchiveSection = onArchiveClassSection,
                    onTransferStudent = onTransferStudent
                )

                AcademicsSubTab.ACADEMIC_YEARS -> AcademicYearsTabContent(
                    isHindi = isHindi,
                    canManage = canManage,
                    academicYears = academicYears,
                    enrollments = enrollments,
                    onSaveAcademicYear = onSaveAcademicYear,
                    onArchiveAcademicYear = onArchiveAcademicYear
                )

                AcademicsSubTab.SUBJECTS -> SubjectsTabContent(
                    isHindi = isHindi,
                    canManage = canManage,
                    subjects = subjects,
                    onSaveSubject = onSaveSubject
                )

                AcademicsSubTab.PROMOTIONS -> PromotionAndTransferTabContent(
                    isHindi = isHindi,
                    canPromote = canPromote,
                    academicYears = academicYears.filter { !it.archived },
                    classes = classes.filter { !it.archived },
                    sections = sections.filter { !it.archived },
                    students = students.filter { !it.archived },
                    enrollments = enrollments,
                    promotions = promotions,
                    transfers = transfers,
                    onPromoteStudentsBatch = onPromoteStudentsBatch
                )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassesTabContent(
    isHindi: Boolean,
    canManage: Boolean,
    school: School,
    currentYear: AcademicYear?,
    academicYears: List<AcademicYear>,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    subjects: List<SubjectItem>,
    teachers: List<Teacher>,
    students: List<Student>,
    onOpenStudentProfile: (String) -> Unit,
    onSaveClass: (SchoolClass?, String, String, String, String, Teacher?, Long, List<SubjectItem>) -> Unit,
    onArchiveClass: (SchoolClass) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingClass by remember { mutableStateOf<SchoolClass?>(null) }
    var inspectingClass by remember { mutableStateOf<SchoolClass?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    val displayedClasses = remember(classes, showArchived) {
        classes.filter { if (showArchived) true else !it.archived }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = if (isHindi) "सक्रिय कक्षाएँ" else "Active Classes",
                    value = classes.count { !it.archived }.toString(),
                    icon = Icons.Filled.Class,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = if (isHindi) "सक्रिय वर्ग" else "Active Sections",
                    value = sections.count { !it.archived }.toString(),
                    icon = Icons.Filled.School,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    label = { Text(if (isHindi) "संग्रहीत दिखाएँ" else "Show Archived") }
                )
                if (canManage) {
                    Button(
                        onClick = {
                            editingClass = null
                            showDialog = true
                        },
                        modifier = Modifier.testTag("add_class_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isHindi) "कक्षा बनाएँ" else "Create Class")
                    }
                }
            }
        }

        if (displayedClasses.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (isHindi) "कोई कस्टम कक्षा नहीं" else "No Classes Configured",
                    subtitle = if (isHindi) "अपने स्कूल के लिए कस्टम कक्षाएँ बनाएँ (जैसे Nursery, Class 1, Class 10 Science)।" else "Create school-specific classes per Academic Year and assign Class Teachers & Subjects.",
                    actionLabel = if (canManage) "Create Class" else null,
                    onActionClick = if (canManage) {
                        {
                            editingClass = null
                            showDialog = true
                        }
                    } else null
                )
            }
        } else {
            items(displayedClasses, key = { it.id }) { cls ->
                val classStudents = students.filter { !it.archived && (it.classId == cls.id || it.className.equals(cls.name, ignoreCase = true)) }
                val classSections = sections.filter { !it.archived && it.classId == cls.id }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inspectingClass = cls }
                        .testTag("class_card_${cls.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${cls.name} (${cls.code})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Session: ${cls.academicYearName} • Capacity: ${classStudents.size}/${cls.capacity} • Sections: ${classSections.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Class Teacher: ${cls.classTeacherName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.labelSmall)
                                if (cls.subjectNames.isNotEmpty()) {
                                    Text("Subjects: ${cls.subjectNames.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            StatusPillBadge(if (cls.archived) "ARCHIVED" else cls.status, if (cls.archived) BadgeTone.WARNING else BadgeTone.SUCCESS)
                        }

                        if (canManage && !cls.archived) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    editingClass = cls
                                    showDialog = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit")
                                }
                                OutlinedButton(onClick = { onArchiveClass(cls) }) {
                                    Icon(Icons.Filled.Archive, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Archive")
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(60.dp)) }
    }

    if (showDialog && canManage) {
        val activeYears = academicYears.filter { !it.archived }
        var yearId by remember { mutableStateOf(editingClass?.academicYearId?.ifBlank { currentYear?.id ?: "ay_${Phase3Validator.normalizeKey(school.academicYear)}" } ?: (currentYear?.id ?: "ay_${Phase3Validator.normalizeKey(school.academicYear)}")) }
        var yearName by remember { mutableStateOf(editingClass?.academicYearName?.ifBlank { currentYear?.name ?: school.academicYear } ?: (currentYear?.name ?: school.academicYear)) }
        var name by remember { mutableStateOf(editingClass?.name ?: "") }
        var code by remember { mutableStateOf(editingClass?.code ?: "") }
        var capacityText by remember { mutableStateOf((editingClass?.capacity ?: 40L).toString()) }
        var chosenTeacher by remember { mutableStateOf(teachers.firstOrNull { it.id == editingClass?.classTeacherId }) }
        val chosenSubjects = remember {
            mutableStateListOf<SubjectItem>().apply {
                val ids = editingClass?.subjectIds.orEmpty()
                addAll(subjects.filter { it.id in ids })
            }
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingClass == null) "Create School Class" else "Edit Class") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeYears.isNotEmpty()) {
                        Text("Academic Year", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeYears.forEach { ay ->
                                FilterChip(
                                    selected = yearId == ay.id,
                                    onClick = {
                                        yearId = ay.id
                                        yearName = ay.name
                                    },
                                    label = { Text(ay.name) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("Class Name* (e.g. Class 10 / Nursery)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(code, { code = it }, label = { Text("Code (e.g. C10)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            capacityText,
                            { capacityText = it.filter { c -> c.isDigit() } },
                            label = { Text("Capacity") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    Text("Class Teacher (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        teachers.filter { !it.archived }.forEach { tch ->
                            FilterChip(
                                selected = chosenTeacher?.id == tch.id,
                                onClick = { chosenTeacher = if (chosenTeacher?.id == tch.id) null else tch },
                                label = { Text(tch.fullName) }
                            )
                        }
                    }
                    if (subjects.isNotEmpty()) {
                        Text("Assign Subjects", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjects.filter { !it.archived }.forEach { sub ->
                                val picked = chosenSubjects.any { it.id == sub.id }
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        if (picked) chosenSubjects.removeAll { it.id == sub.id } else chosenSubjects.add(sub)
                                    },
                                    label = { Text(sub.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        onSaveClass(
                            editingClass, yearId, yearName, name, code, chosenTeacher,
                            capacityText.toLongOrNull() ?: 40L, chosenSubjects.toList()
                        )
                        showDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }

    inspectingClass?.let { cls ->
        val enrolled = students.filter { !it.archived && (it.classId == cls.id || it.className.equals(cls.name, ignoreCase = true)) }
        AlertDialog(
            onDismissRequest = { inspectingClass = null },
            title = { Text("${cls.name} — Enrolled Students (${enrolled.size}/${cls.capacity})") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Academic Year: ${cls.academicYearName}", fontWeight = FontWeight.SemiBold)
                    Text("Class Teacher: ${cls.classTeacherName.ifBlank { "Unassigned" }}")
                    HorizontalDivider()
                    if (enrolled.isEmpty()) {
                        Text("No students currently assigned to ${cls.name}.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        enrolled.forEach { stu ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        inspectingClass = null
                                        onOpenStudentProfile(stu.id)
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${stu.fullName} (Sec ${stu.section})", fontWeight = FontWeight.Medium)
                                Text(stu.admissionNo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectingClass = null }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionsTabContent(
    isHindi: Boolean,
    canManage: Boolean,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    teachers: List<Teacher>,
    students: List<Student>,
    onSaveSection: (ClassSection?, SchoolClass, String, Teacher?, Long) -> Unit,
    onArchiveSection: (ClassSection) -> Unit,
    onTransferStudent: (Student, String, String, String, String, Long, String, String, Boolean) -> Unit
) {
    var selectedClassFilter by remember { mutableStateOf<SchoolClass?>(classes.firstOrNull()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSection by remember { mutableStateOf<ClassSection?>(null) }
    var transferTargetStudent by remember { mutableStateOf<Student?>(null) }

    val displayed = remember(sections, selectedClassFilter) {
        sections.filter { !it.archived && (selectedClassFilter == null || it.classId == selectedClassFilter?.id) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(title = if (isHindi) "कक्षा के वर्ग (Sections)" else "Class Sections", modifier = Modifier.weight(1f))
                if (canManage && classes.isNotEmpty()) {
                    Button(
                        onClick = {
                            editingSection = null
                            showAddDialog = true
                        },
                        modifier = Modifier.testTag("add_section_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Section")
                    }
                }
            }
        }

        if (classes.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedClassFilter == null,
                        onClick = { selectedClassFilter = null },
                        label = { Text("All Classes") }
                    )
                    classes.forEach { cls ->
                        FilterChip(
                            selected = selectedClassFilter?.id == cls.id,
                            onClick = { selectedClassFilter = cls },
                            label = { Text(cls.name) }
                        )
                    }
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Sections Found",
                    subtitle = if (classes.isEmpty()) "Create a class in the Classes tab first." else "Add sections (e.g., A, B, Rose) to organize capacity and section teachers."
                )
            }
        } else {
            items(displayed, key = { it.id }) { sec ->
                val secStudents = students.filter {
                    it.sectionId == sec.id || (it.className.equals(sec.className, ignoreCase = true) && it.section.equals(sec.name, ignoreCase = true))
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${sec.className} - Section ${sec.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Session: ${sec.academicYearName} • Enrolled: ${secStudents.size}/${sec.capacity}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Section Teacher: ${sec.classTeacherName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.labelSmall)
                            }
                            StatusPillBadge("${secStudents.size}/${sec.capacity}", BadgeTone.INFO)
                        }

                        if (canManage) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    editingSection = sec
                                    showAddDialog = true
                                }) { Text("Edit") }
                                OutlinedButton(onClick = { onArchiveSection(sec) }) { Text("Archive") }
                                if (secStudents.isNotEmpty()) {
                                    OutlinedButton(onClick = { transferTargetStudent = secStudents.first() }) {
                                        Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Move Student")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(60.dp)) }
    }

    if (showAddDialog && canManage) {
        var targetClass by remember { mutableStateOf(classes.firstOrNull { it.id == editingSection?.classId } ?: selectedClassFilter ?: classes.firstOrNull()) }
        var secName by remember { mutableStateOf(editingSection?.name ?: "") }
        var capText by remember { mutableStateOf((editingSection?.capacity ?: 40L).toString()) }
        var teacher by remember { mutableStateOf(teachers.firstOrNull { it.id == editingSection?.classTeacherId }) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editingSection == null) "Create Section" else "Edit Section") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (editingSection == null) {
                        Text("Select Class", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            classes.forEach { cls ->
                                FilterChip(
                                    selected = targetClass?.id == cls.id,
                                    onClick = { targetClass = cls },
                                    label = { Text("${cls.name} (${cls.academicYearName})") }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        secName,
                        { secName = it },
                        enabled = editingSection == null,
                        label = { Text("Section Name* (e.g. A, B, Lotus)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        capText,
                        { capText = it.filter { c -> c.isDigit() } },
                        label = { Text("Capacity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Text("Class Teacher", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        teachers.forEach { tch ->
                            FilterChip(
                                selected = teacher?.id == tch.id,
                                onClick = { teacher = if (teacher?.id == tch.id) null else tch },
                                label = { Text(tch.fullName) }
                            )
                        }
                    }
                    err?.let { Text(it, color = RoseDanger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cls = targetClass
                    if (cls == null || secName.trim().isEmpty()) {
                        err = "Class and section name required."
                    } else if (!Phase3Validator.isSectionNameUnique(cls.id, cls.academicYearId, secName, sections, editingSection?.id)) {
                        err = "Duplicate section '${secName.trim().uppercase()}' in ${cls.name} (${cls.academicYearName})."
                    } else {
                        onSaveSection(editingSection, cls, secName, teacher, capText.toLongOrNull() ?: 40L)
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    transferTargetStudent?.let { stu ->
        TransferStudentDialog(
            isHindi = isHindi,
            student = stu,
            classes = classes,
            sections = sections.filter { !it.archived },
            onDismiss = { transferTargetStudent = null },
            onConfirm = { newCId, newCName, newSId, newSName, newRoll, type, reason, out ->
                onTransferStudent(stu, newCId, newCName, newSId, newSName, newRoll, type, reason, out)
                transferTargetStudent = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademicYearsTabContent(
    isHindi: Boolean,
    canManage: Boolean,
    academicYears: List<AcademicYear>,
    enrollments: List<StudentEnrollment>,
    onSaveAcademicYear: (AcademicYear?, String, String, String, Boolean) -> Unit,
    onArchiveAcademicYear: (AcademicYear) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingYear by remember { mutableStateOf<AcademicYear?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(title = if (isHindi) "शैक्षणिक वर्ष" else "Academic Years", modifier = Modifier.weight(1f))
                if (canManage) {
                    Button(
                        onClick = {
                            editingYear = null
                            showDialog = true
                        },
                        modifier = Modifier.testTag("add_academic_year_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Year")
                    }
                }
            }
        }

        if (academicYears.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Academic Years Configured",
                    subtitle = "Define your current Academic Year (e.g. 2026-27) with non-overlapping start and end dates."
                )
            }
        } else {
            items(academicYears, key = { it.id }) { ay ->
                val enrCount = enrollments.count { it.academicYearId == ay.id }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(ay.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${ay.startDate} to ${ay.endDate} • Historical Enrollments: $enrCount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPillBadge(
                                label = when {
                                    ay.archived -> "ARCHIVED"
                                    ay.isCurrent -> "CURRENT"
                                    else -> ay.status
                                },
                                tone = when {
                                    ay.archived -> BadgeTone.WARNING
                                    ay.isCurrent -> BadgeTone.SUCCESS
                                    else -> BadgeTone.INFO
                                }
                            )
                        }
                        if (canManage && !ay.archived) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    editingYear = ay
                                    showDialog = true
                                }) { Text("Edit") }
                                if (!ay.isCurrent) {
                                    Button(onClick = {
                                        onSaveAcademicYear(ay, ay.name, ay.startDate, ay.endDate, true)
                                    }) { Text("Mark Current") }
                                }
                                OutlinedButton(onClick = { onArchiveAcademicYear(ay) }) { Text("Archive") }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(60.dp)) }
    }

    if (showDialog && canManage) {
        var name by remember { mutableStateOf(editingYear?.name ?: "2027-28") }
        var start by remember { mutableStateOf(editingYear?.startDate ?: "2027-04-01") }
        var end by remember { mutableStateOf(editingYear?.endDate ?: "2028-03-31") }
        var markCurrent by remember { mutableStateOf(editingYear?.isCurrent ?: academicYears.none { it.isCurrent && !it.archived }) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingYear == null) "Create Academic Year" else "Edit Academic Year") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Year Label* (e.g. 2027-28)") }, singleLine = true)
                    OutlinedTextField(start, { start = it }, label = { Text("Start Date* (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(end, { end = it }, label = { Text("End Date* (YYYY-MM-DD)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = markCurrent, onCheckedChange = { markCurrent = it })
                        Text("Mark as Current Academic Year")
                    }
                    err?.let { Text(it, color = RoseDanger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.trim().isEmpty()) {
                        err = "Academic year name required."
                    } else if (Phase3Validator.hasOverlappingAcademicYear(start, end, academicYears, editingYear?.id)) {
                        err = "Invalid or overlapping date range with an existing active academic year."
                    } else {
                        onSaveAcademicYear(editingYear, name, start, end, markCurrent)
                        showDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SubjectsTabContent(
    isHindi: Boolean,
    canManage: Boolean,
    subjects: List<SubjectItem>,
    onSaveSubject: (SubjectItem?, String, String, String, String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectItem?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(title = if (isHindi) "स्कूल विषय सूची" else "School Subjects", modifier = Modifier.weight(1f))
                if (canManage) {
                    Button(onClick = {
                        editingSubject = null
                        showDialog = true
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Subject")
                    }
                }
            }
        }
        items(subjects, key = { it.id }) { sub ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sub.name} (${sub.code})", fontWeight = FontWeight.Bold)
                        Text("${sub.department}${if (sub.description.isNotBlank()) " • ${sub.description}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (canManage) {
                        TextButton(onClick = {
                            editingSubject = sub
                            showDialog = true
                        }) { Text("Edit") }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(60.dp)) }
    }

    if (showDialog && canManage) {
        var name by remember { mutableStateOf(editingSubject?.name ?: "") }
        var code by remember { mutableStateOf(editingSubject?.code ?: "") }
        var dept by remember { mutableStateOf(editingSubject?.department ?: "Academics") }
        var desc by remember { mutableStateOf(editingSubject?.description ?: "") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingSubject == null) "Add Subject" else "Edit Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Subject Name*") }, singleLine = true)
                    OutlinedTextField(code, { code = it }, label = { Text("Subject Code*") }, singleLine = true)
                    OutlinedTextField(dept, { dept = it }, label = { Text("Department") }, singleLine = true)
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank() && code.isNotBlank(), onClick = {
                    onSaveSubject(editingSubject, name, code, dept, desc)
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PromotionAndTransferTabContent(
    isHindi: Boolean,
    canPromote: Boolean,
    academicYears: List<AcademicYear>,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    students: List<Student>,
    enrollments: List<StudentEnrollment>,
    promotions: List<StudentPromotionRecord>,
    transfers: List<StudentTransferRecord>,
    onPromoteStudentsBatch: (List<Student>, AcademicYear, String, String, String, String, () -> Unit) -> Unit
) {
    var targetYear by remember { mutableStateOf(academicYears.firstOrNull { !it.isCurrent } ?: academicYears.firstOrNull()) }
    var targetClass by remember { mutableStateOf(classes.firstOrNull()) }
    var targetClassName by remember { mutableStateOf(classes.firstOrNull()?.name ?: "Class 9") }
    var targetSectionId by remember { mutableStateOf("") }
    var targetSectionName by remember { mutableStateOf("A") }
    var sourceClassFilter by remember { mutableStateOf("ALL") }
    val selectedIds = remember { mutableStateListOf<String>() }
    var showPreview by remember { mutableStateOf(false) }

    val eligibleStudents = remember(students, sourceClassFilter) {
        students.filter { sourceClassFilter == "ALL" || it.className == sourceClassFilter }
    }
    val chosenStudents = remember(eligibleStudents, selectedIds.toList()) {
        eligibleStudents.filter { it.id in selectedIds }
    }
    val previewItems = remember(chosenStudents, enrollments, targetYear, targetClassName, targetSectionName) {
        val yrId = targetYear?.id ?: ""
        Phase3Validator.buildPromotionPreview(chosenStudents, enrollments, yrId, targetClassName, targetSectionName)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = if (isHindi) "नियंत्रित छात्र पदोन्नति विज़ार्ड" else "Controlled Student Promotion Wizard")
                    if (!canPromote) {
                        Text("Only School Admin, Principal, or School Owner can execute promotions.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (academicYears.isEmpty()) {
                        Text("Create a target Academic Year in the Academic Years tab first.", color = AmberWarning)
                    } else {
                        Text("1. Target Academic Year", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            academicYears.forEach { ay ->
                                FilterChip(
                                    selected = targetYear?.id == ay.id,
                                    onClick = { targetYear = ay },
                                    label = { Text("${ay.name}${if (ay.isCurrent) " (Current)" else ""}") }
                                )
                            }
                        }

                        Text("2. Next Class & Section", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        if (classes.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                classes.forEach { cls ->
                                    FilterChip(
                                        selected = targetClass?.id == cls.id,
                                        onClick = {
                                            targetClass = cls
                                            targetClassName = cls.name
                                            val firstSec = sections.firstOrNull { it.classId == cls.id }
                                            if (firstSec != null) {
                                                targetSectionId = firstSec.id
                                                targetSectionName = firstSec.name
                                            }
                                        },
                                        label = { Text(cls.name) }
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(targetClassName, { targetClassName = it }, label = { Text("Target Class") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(targetSectionName, { targetSectionName = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.weight(0.6f))
                        }

                        Text("3. Select Eligible Students (${chosenStudents.size} selected)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val srcClasses = listOf("ALL") + students.map { it.className }.distinct().sorted()
                            srcClasses.forEach { cls ->
                                FilterChip(
                                    selected = sourceClassFilter == cls,
                                    onClick = { sourceClassFilter = cls },
                                    label = { Text(if (cls == "ALL") "All" else cls) }
                                )
                            }
                        }
                        eligibleStudents.take(25).forEach { stu ->
                            val checked = stu.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedIds.remove(stu.id) else selectedIds.add(stu.id)
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { if (it) selectedIds.add(stu.id) else selectedIds.remove(stu.id) })
                                Text("${stu.fullName} (${stu.className}-${stu.section} • ${stu.admissionNo})", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Button(
                            enabled = chosenStudents.isNotEmpty() && targetYear != null && targetClassName.isNotBlank() && targetSectionName.isNotBlank(),
                            onClick = { showPreview = true },
                            modifier = Modifier.testTag("preview_promotion_button")
                        ) {
                            Icon(Icons.Filled.Upgrade, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Preview Promotion (${chosenStudents.size})")
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "Promotion Audit History (${promotions.size})") }
        if (promotions.isEmpty()) {
            item { Text("No promotion batches executed yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(promotions, key = { it.id }) { pr ->
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pr.studentName} (${pr.admissionNo})", fontWeight = FontWeight.Bold)
                            Text("${pr.fromClass}-${pr.fromSection} -> ${pr.toClass}-${pr.toSection} (${pr.toAcademicYearName})", style = MaterialTheme.typography.bodySmall)
                            Text("${pr.promotionDate} • By ${pr.promotedByName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPillBadge("PROMOTED", BadgeTone.SUCCESS)
                    }
                }
            }
        }

        item { SectionHeader(title = "Transfer Audit History (${transfers.size})") }
        if (transfers.isEmpty()) {
            item { Text("No transfer records logged yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(transfers, key = { it.id }) { tr ->
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${tr.studentName} (${tr.admissionNo})", fontWeight = FontWeight.Bold)
                            Text("${tr.previousClass}-${tr.previousSection} -> ${tr.newClass}-${tr.newSection} • ${tr.reason}", style = MaterialTheme.typography.bodySmall)
                            Text("${tr.transferDate} • Authorized by ${tr.authorizedByName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPillBadge(tr.transferType, BadgeTone.INFO)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(60.dp)) }
    }

    if (showPreview && targetYear != null) {
        val eligibleCount = previewItems.count { !it.alreadyEnrolledInTargetYear }
        AlertDialog(
            onDismissRequest = { showPreview = false },
            title = { Text("Confirm Promotion to ${targetYear!!.name}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Target: $targetClassName-$targetSectionName (${targetYear!!.name})", fontWeight = FontWeight.Bold)
                    Text("Previous academic year enrollment history is strictly preserved.", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    previewItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.student.fullName}: ${item.fromLabel} -> ${item.toLabel}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(
                                if (item.alreadyEnrolledInTargetYear) "ALREADY ENROLLED" else "READY",
                                color = if (item.alreadyEnrolledInTargetYear) RoseDanger else EmeraldSuccess,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = eligibleCount > 0,
                    onClick = {
                        onPromoteStudentsBatch(
                            chosenStudents,
                            targetYear!!,
                            targetClass?.id ?: Phase3Validator.normalizeKey(targetClassName),
                            targetClassName,
                            targetSectionId,
                            targetSectionName
                        ) {
                            selectedIds.clear()
                            showPreview = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_promotion_batch_button")
                ) { Text("Confirm Promote ($eligibleCount)") }
            },
            dismissButton = { TextButton(onClick = { showPreview = false }) { Text("Cancel") } }
        )
    }
}
