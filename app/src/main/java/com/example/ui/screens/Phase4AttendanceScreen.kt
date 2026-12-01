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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicYear
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassSection
import com.example.data.model.FeePaymentRecord
import com.example.data.model.IdCardRecord
import com.example.data.model.Phase4Analytics
import com.example.data.model.Phase4Permissions
import com.example.data.model.Phase4Validator
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.TeacherAttendanceRecord
import com.example.data.model.TeacherClassAssignment
import com.example.data.model.UserRole
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.QrPassVerifyDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import com.example.util.PdfExportHelper

private enum class AttendanceWorkspaceTab(val en: String, val hi: String) {
    STUDENTS("Student Attendance", "छात्र उपस्थिति"),
    REPORTS("Reports & Export", "रिपोर्ट व निर्यात"),
    TEACHERS("Teacher Attendance", "शिक्षक उपस्थिति")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase4AttendanceScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    actorUid: String,
    actorName: String,
    school: School,
    todayDateKey: String,
    isBusy: Boolean,
    students: List<Student>,
    teachers: List<Teacher>,
    academicYears: List<AcademicYear>,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    teacherClassAssignments: List<TeacherClassAssignment>,
    attendance: List<AttendanceRecord>,
    teacherAttendance: List<TeacherAttendanceRecord>,
    onSaveBatchStudentAttendance: (
        entries: List<Triple<Student, AttendanceStatus, String?>>,
        dateKey: String,
        session: AttendanceSession,
        academicYearId: String,
        academicYearName: String
    ) -> Unit,
    onMarkOrCorrectTeacherAttendance: (
        teacher: Teacher,
        dateKey: String,
        status: AttendanceStatus,
        checkInTime: String?,
        remarks: String?,
        academicYearId: String,
        academicYearName: String,
        existingRecord: TeacherAttendanceRecord?
    ) -> Unit,
    onNotify: (String) -> Unit,
    idCards: List<IdCardRecord> = emptyList(),
    feePayments: List<FeePaymentRecord> = emptyList()
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showQrVerifyDialog by remember { mutableStateOf(false) }

    if (activeRole == UserRole.PARENT || activeRole == UserRole.STUDENT) {
        ParentAttendanceReadOnlyView(
            isHindi = isHindi,
            isStudentSelf = activeRole == UserRole.STUDENT,
            students = students,
            attendance = attendance
        )
        return
    }

    if (!Phase4Permissions.canMarkStudentAttendance(activeRole)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 900.dp)) {
                EmptyStateCard(
                    title = if (isHindi) "अनुमति सीमित" else "Attendance Access Restricted",
                    subtitle = if (isHindi) {
                        "केवल प्रधानाचार्य, स्कूल एडमिन और अधिकृत शिक्षक ही उपस्थिति दर्ज या देख सकते हैं।"
                    } else {
                        "Only School Leadership and assigned Teachers can access daily attendance registers."
                    }
                )
            }
        }
        return
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = AttendanceWorkspaceTab.entries
    val currentTab = tabs[selectedTabIndex]

    val currentYear = remember(academicYears, school.academicYear) {
        academicYears.firstOrNull { it.isCurrent && !it.archived }
            ?: academicYears.firstOrNull { !it.archived }
    }
    var selectedYearId by remember(currentYear) { mutableStateOf(currentYear?.id ?: "default") }
    val selectedYearName = remember(academicYears, selectedYearId, school.academicYear) {
        academicYears.firstOrNull { it.id == selectedYearId }?.name ?: school.academicYear
    }

    val scopedStudents = remember(activeRole, actorUid, students, teachers, teacherClassAssignments) {
        Phase4Permissions.filterStudentsForTeacher(
            role = activeRole,
            uid = actorUid,
            students = students,
            teachers = teachers,
            assignments = teacherClassAssignments
        )
    }

    val classNames = remember(classes, scopedStudents, activeRole) {
        val fromStudents = scopedStudents.map { it.className.ifBlank { "Unassigned" } }.distinct().sorted()
        if (activeRole == UserRole.TEACHER) {
            fromStudents
        } else {
            val fromCatalog = classes.filter { !it.archived }.map { it.name }.distinct().sorted()
            (fromCatalog + fromStudents).distinct().sorted()
        }
    }

    var selectedClass by remember(classNames) {
        mutableStateOf(classNames.firstOrNull().orEmpty())
    }
    LaunchedEffect(classNames) {
        if (selectedClass.isBlank() || (selectedClass != "ALL" && selectedClass !in classNames)) {
            selectedClass = classNames.firstOrNull().orEmpty()
        }
    }

    val sectionNames = remember(sections, scopedStudents, selectedClass) {
        val fromCatalog = sections
            .filter { !it.archived && (selectedClass.isBlank() || it.className.equals(selectedClass, ignoreCase = true)) }
            .map { it.name }
        val fromStudents = scopedStudents
            .filter { selectedClass.isBlank() || it.className.equals(selectedClass, ignoreCase = true) }
            .map { it.section.ifBlank { "A" } }
        listOf("ALL") + (fromCatalog + fromStudents).distinct().sorted()
    }
    var selectedSection by remember { mutableStateOf("ALL") }
    var dateKey by remember { mutableStateOf(todayDateKey) }
    var session by remember { mutableStateOf(AttendanceSession.DAILY) }

    val filteredStudents = remember(scopedStudents, selectedClass, selectedSection) {
        scopedStudents.filter { stu ->
            val clsOk = selectedClass.isBlank() || stu.className.equals(selectedClass, ignoreCase = true)
            val secOk = selectedSection == "ALL" || stu.section.equals(selectedSection, ignoreCase = true)
            clsOk && secOk
        }.sortedWith(compareBy({ it.rollNumber }, { it.fullName }))
    }

    val existingStudentMap = remember(attendance, dateKey, session) {
        attendance.filter { rec ->
            rec.dateKey == dateKey &&
                (rec.session == session.name || (session == AttendanceSession.DAILY && rec.session.isBlank()))
        }.associateBy { it.studentId }
    }

    val draftStatuses = remember(dateKey, session, selectedClass, selectedSection) {
        mutableStateMapOf<String, AttendanceStatus>()
    }
    val draftRemarks = remember(dateKey, session, selectedClass, selectedSection) {
        mutableStateMapOf<String, String>()
    }

    LaunchedEffect(filteredStudents, existingStudentMap, dateKey, session) {
        filteredStudents.forEach { stu ->
            val saved = existingStudentMap[stu.id]
            if (saved != null) {
                draftStatuses[stu.id] = AttendanceStatus.fromRaw(saved.status)
                if (!draftRemarks.containsKey(stu.id)) {
                    draftRemarks[stu.id] = saved.remarks.orEmpty()
                }
            } else if (!draftStatuses.containsKey(stu.id)) {
                draftStatuses[stu.id] = AttendanceStatus.PRESENT
            }
        }
    }

    var reportMonthPrefix by remember { mutableStateOf(todayDateKey.take(7)) }
    var reportMode by remember { mutableIntStateOf(0) } // 0 = Student %, 1 = Class/Sec %, 2 = Date-wise Log
    var editingTeacherTarget by remember { mutableStateOf<Teacher?>(null) }

    val csvRowsForExport = remember(scopedStudents, attendance, reportMonthPrefix) {
        Phase4Analytics.buildStudentAttendanceReport(
            students = scopedStudents,
            records = attendance,
            monthPrefix = reportMonthPrefix.trim().takeIf { it.isNotBlank() }
        )
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val csv = Phase4Analytics.buildAttendanceReportCsv(csvRowsForExport)
            PdfExportHelper.writeCsvToUri(context, uri, csv)
                .onSuccess { onNotify("Exported attendance report CSV") }
                .onFailure { onNotify(it.localizedMessage ?: "CSV export failed") }
        }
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
                        modifier = Modifier.testTag("attendance_tab_${tab.name.lowercase()}"),
                        text = { Text(if (isHindi) tab.hi else tab.en) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (currentTab) {
                AttendanceWorkspaceTab.STUDENTS -> {
                    val savedCount = filteredStudents.count { existingStudentMap.containsKey(it.id) }
                    val presentDraftCount = filteredStudents.count {
                        draftStatuses[it.id] == AttendanceStatus.PRESENT || draftStatuses[it.id] == AttendanceStatus.LATE
                    }
                    val absentDraftCount = filteredStudents.count { draftStatuses[it.id] == AttendanceStatus.ABSENT }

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
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionHeader(
                                        title = if (isHindi) "बैच छात्र उपस्थिति" else "Batch Student Attendance",
                                        actionLabel = if (isHindi) "सभी उपस्थित" else strings.markAllPresentBtn,
                                        onActionClick = {
                                            filteredStudents.forEach { stu ->
                                                draftStatuses[stu.id] = AttendanceStatus.PRESENT
                                            }
                                        }
                                    )
                                    OutlinedButton(
                                        onClick = { showQrVerifyDialog = true },
                                        modifier = Modifier.testTag("attendance_verify_qr_button")
                                    ) {
                                        Icon(Icons.Filled.QrCode2, contentDescription = strings.verifyQrPassBtn)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.verifyQrPassBtn)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = dateKey,
                                            onValueChange = { dateKey = it.take(10) },
                                            label = { Text(if (isHindi) "दिनांक (YYYY-MM-DD)" else "Date (YYYY-MM-DD)") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("attendance_date_input")
                                        )
                                        if (academicYears.isNotEmpty()) {
                                            OutlinedTextField(
                                                value = selectedYearName,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text(strings.academicYearLabel) },
                                                singleLine = true,
                                                modifier = Modifier.weight(0.9f)
                                            )
                                        }
                                    }

                                    if (academicYears.size > 1) {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            academicYears.filter { !it.archived }.forEach { ay ->
                                                FilterChip(
                                                    selected = selectedYearId == ay.id,
                                                    onClick = { selectedYearId = ay.id },
                                                    label = { Text(ay.name) }
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AttendanceSession.entries.forEach { s ->
                                            FilterChip(
                                                selected = session == s,
                                                onClick = { session = s },
                                                modifier = Modifier.testTag("attendance_session_${s.name.lowercase()}"),
                                                label = { Text(s.label(isHindi)) }
                                            )
                                        }
                                    }

                                    if (classNames.isNotEmpty()) {
                                        Text(
                                            text = if (isHindi) "कक्षा चुनें" else "Select Class & Section",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            classNames.forEach { cls ->
                                                FilterChip(
                                                    selected = selectedClass == cls,
                                                    onClick = {
                                                        selectedClass = cls
                                                        selectedSection = "ALL"
                                                    },
                                                    modifier = Modifier.testTag("attendance_class_chip_${cls.replace(" ", "_")}"),
                                                    label = { Text(cls) }
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            sectionNames.forEach { sec ->
                                                FilterChip(
                                                    selected = selectedSection == sec,
                                                    onClick = { selectedSection = sec },
                                                    label = { Text(if (sec == "ALL") (if (isHindi) "सभी वर्ग" else "All Sections") else "Sec $sec") }
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        KpiMetricCard(
                                            title = if (isHindi) "कुल छात्र" else "Class Strength",
                                            value = filteredStudents.size.toString(),
                                            icon = Icons.Filled.Group,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            subtitle = "$savedCount saved",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KpiMetricCard(
                                            title = strings.present,
                                            value = presentDraftCount.toString(),
                                            icon = Icons.Filled.CheckCircle,
                                            accentColor = EmeraldSuccess,
                                            modifier = Modifier.weight(1f)
                                        )
                                        KpiMetricCard(
                                            title = strings.absent,
                                            value = absentDraftCount.toString(),
                                            icon = Icons.Filled.EventBusy,
                                            accentColor = RoseDanger,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            if (dateKey.length < 10) {
                                                onNotify("Enter valid date YYYY-MM-DD")
                                            } else if (filteredStudents.isEmpty()) {
                                                onNotify("No students in selected class/section")
                                            } else {
                                                val entries = filteredStudents.map { stu ->
                                                    Triple(
                                                        stu,
                                                        draftStatuses[stu.id] ?: AttendanceStatus.PRESENT,
                                                        draftRemarks[stu.id]?.trim()?.ifBlank { null }
                                                    )
                                                }
                                                onSaveBatchStudentAttendance(
                                                    entries,
                                                    dateKey.trim(),
                                                    session,
                                                    selectedYearId,
                                                    selectedYearName
                                                )
                                            }
                                        },
                                        enabled = !isBusy && filteredStudents.isNotEmpty(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("save_batch_attendance_button")
                                    ) {
                                        Icon(Icons.Filled.FactCheck, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("${strings.saveAttendanceBatchBtn} (${filteredStudents.size})")
                                    }
                                }
                            }
                        }

                        if (filteredStudents.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = if (activeRole == UserRole.TEACHER) {
                                        if (isHindi) "कोई आवंटित कक्षा नहीं" else "No Assigned Class Students Found"
                                    } else {
                                        strings.noRecordsTitle
                                    },
                                    subtitle = if (activeRole == UserRole.TEACHER) {
                                        "Teachers can mark attendance only for assigned classes. Ask your School Admin to link your teacher account & class assignment."
                                    } else {
                                        "No active students match the selected class/section."
                                    }
                                )
                            }
                        } else {
                            items(filteredStudents, key = { it.id }) { stu ->
                                val status = draftStatuses[stu.id] ?: AttendanceStatus.PRESENT
                                val existing = existingStudentMap[stu.id]
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(stu.fullName, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "${stu.className}-${stu.section} • Roll #${stu.rollNumber} • ${stu.admissionNo}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            StatusPillBadge(
                                                label = if (existing != null) "SAVED: ${existing.status}" else "UNSAVED",
                                                tone = if (existing != null) attendanceTone(existing.status) else BadgeTone.INFO
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            AttendanceStatus.entries.forEach { st ->
                                                FilterChip(
                                                    selected = status == st,
                                                    onClick = { draftStatuses[stu.id] = st },
                                                    modifier = Modifier.testTag("stu_att_${stu.id}_${st.name.lowercase()}"),
                                                    label = {
                                                        Text(
                                                            when (st) {
                                                                AttendanceStatus.PRESENT -> strings.present
                                                                AttendanceStatus.ABSENT -> strings.absent
                                                                AttendanceStatus.LATE -> strings.late
                                                                AttendanceStatus.LEAVE -> strings.leave
                                                            }
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = draftRemarks[stu.id].orEmpty(),
                                            onValueChange = { draftRemarks[stu.id] = it },
                                            label = { Text(if (isHindi) "टिप्पणी (वैकल्पिक)" else "Remarks (optional)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }

                AttendanceWorkspaceTab.REPORTS -> {
                    val monthArg = reportMonthPrefix.trim().takeIf { it.isNotBlank() }
                    val studentRows = remember(scopedStudents, attendance, monthArg, selectedClass) {
                        Phase4Analytics.buildStudentAttendanceReport(scopedStudents, attendance, monthArg)
                            .filter { selectedClass.isBlank() || it.className.equals(selectedClass, ignoreCase = true) }
                    }
                    val classRows = remember(attendance, monthArg, activeRole, classNames) {
                        Phase4Analytics.buildClassAttendanceReport(attendance, monthArg)
                            .filter { activeRole != UserRole.TEACHER || classNames.any { c -> c.equals(it.className, ignoreCase = true) } }
                    }
                    val dateLogs = remember(attendance, monthArg, scopedStudents, activeRole) {
                        val allowedIds = scopedStudents.map { it.id }.toSet()
                        attendance.filter { rec ->
                            (monthArg == null || rec.dateKey.startsWith(monthArg)) &&
                                (activeRole != UserRole.TEACHER || rec.studentId in allowedIds)
                        }.sortedByDescending { it.dateKey }.take(60)
                    }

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
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionHeader(
                                        title = if (isHindi) "उपस्थिति विश्लेषण व रिपोर्ट" else "Attendance Analytics & Reports",
                                        actionLabel = strings.exportCsvBtn,
                                        onActionClick = {
                                            val filePrefix = reportMonthPrefix.ifBlank { "all" }
                                            exportCsvLauncher.launch("attendance_${school.joinCode}_$filePrefix.csv")
                                        }
                                    )
                                    OutlinedTextField(
                                        value = reportMonthPrefix,
                                        onValueChange = { reportMonthPrefix = it.take(7) },
                                        label = { Text(if (isHindi) "माह फ़िल्टर (YYYY-MM या खाली)" else "Month Filter (YYYY-MM, blank = all)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(selected = reportMode == 0, onClick = { reportMode = 0 }, label = { Text("Student-Wise %") })
                                        FilterChip(selected = reportMode == 1, onClick = { reportMode = 1 }, label = { Text("Class / Section %") })
                                        FilterChip(selected = reportMode == 2, onClick = { reportMode = 2 }, label = { Text("Date-Wise Log") })
                                    }
                                }
                            }
                        }

                        when (reportMode) {
                            0 -> {
                                if (studentRows.isEmpty()) {
                                    item { EmptyStateCard(strings.noRecordsTitle, "No student attendance records found for filter.") }
                                } else {
                                    items(studentRows, key = { it.studentId }) { row ->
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
                                                    Text(row.studentName, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        "${row.className}-${row.section} • ${row.admissionNo}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        "P:${row.stats.presentCount}  A:${row.stats.absentCount}  L:${row.stats.lateCount}  LV:${row.stats.leaveCount}  (${row.stats.totalDays}d)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                StatusPillBadge(
                                                    label = "${row.stats.percentage}%",
                                                    tone = when {
                                                        row.stats.totalDays == 0 -> BadgeTone.INFO
                                                        row.stats.percentage >= 75.0 -> BadgeTone.SUCCESS
                                                        row.stats.percentage >= 50.0 -> BadgeTone.WARNING
                                                        else -> BadgeTone.DANGER
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                if (classRows.isEmpty()) {
                                    item { EmptyStateCard(strings.noRecordsTitle, "No class attendance summaries available.") }
                                } else {
                                    items(classRows, key = { "${it.className}_${it.section}" }) { row ->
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
                                                    Text("${row.className} - Sec ${row.section}", fontWeight = FontWeight.Bold)
                                                    Text(
                                                        "${row.studentCount} students • P:${row.stats.presentCount} A:${row.stats.absentCount} L:${row.stats.lateCount} LV:${row.stats.leaveCount}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                StatusPillBadge("${row.stats.percentage}%", BadgeTone.INFO)
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                if (dateLogs.isEmpty()) {
                                    item { EmptyStateCard(strings.noRecordsTitle, "No attendance log entries found.") }
                                } else {
                                    items(dateLogs, key = { it.id }) { rec ->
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
                                                    Text("${rec.studentName} (${rec.className}-${rec.section})", fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        "${rec.dateKey} • ${rec.session.ifBlank { "DAILY" }} • By ${rec.markedByName}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (!rec.remarks.isNullOrBlank()) {
                                                        Text("Note: ${rec.remarks}", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                                StatusPillBadge(rec.status, attendanceTone(rec.status))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }

                AttendanceWorkspaceTab.TEACHERS -> {
                    val canManageTeachers = Phase4Permissions.canManageTeacherAttendance(activeRole)
                    if (!canManageTeachers) {
                        val ownStats = remember(teacherAttendance) {
                            Phase4Analytics.computeStatsFromStatuses(teacherAttendance.map { it.status })
                        }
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
                                        Text(
                                            if (isHindi) "मेरी शिक्षक उपस्थिति (केवल पठनीय)" else "My Teacher Attendance (Read-Only)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Teacher attendance is marked and corrected strictly by School Admin / Principal.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            KpiMetricCard(
                                                title = "Attendance %",
                                                value = "${ownStats.percentage}%",
                                                icon = Icons.Filled.Schedule,
                                                accentColor = EmeraldSuccess,
                                                subtitle = "${ownStats.totalDays} days",
                                                modifier = Modifier.weight(1f)
                                            )
                                            KpiMetricCard(
                                                title = "Leave / Absent",
                                                value = "${ownStats.leaveCount} / ${ownStats.absentCount}",
                                                icon = Icons.Filled.EventBusy,
                                                accentColor = AmberWarning,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                            if (teacherAttendance.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        strings.noRecordsTitle,
                                        "No teacher attendance records found for your UID yet."
                                    )
                                }
                            } else {
                                items(teacherAttendance, key = { it.id }) { rec ->
                                    TeacherAttendanceRowCard(rec = rec, canEdit = false, onEditClick = {})
                                }
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    } else {
                        var teacherDateKey by remember { mutableStateOf(todayDateKey) }
                        val activeTeachers = remember(teachers) {
                            teachers.filter { !it.archived && it.status == "ACTIVE" }.sortedBy { it.fullName }
                        }
                        val teacherByDate = remember(teacherAttendance, teacherDateKey) {
                            teacherAttendance.filter { it.dateKey == teacherDateKey }.associateBy { it.teacherId }
                        }
                        val teacherReportRows = remember(activeTeachers, teacherAttendance, reportMonthPrefix) {
                            Phase4Analytics.buildTeacherAttendanceReport(
                                teachers = activeTeachers,
                                records = teacherAttendance,
                                monthPrefix = reportMonthPrefix.trim().takeIf { it.isNotBlank() }
                            )
                        }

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
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SectionHeader(if (isHindi) "शिक्षक दैनिक उपस्थिति" else "Daily Teacher Attendance")
                                        OutlinedTextField(
                                            value = teacherDateKey,
                                            onValueChange = { teacherDateKey = it.take(10) },
                                            label = { Text("Date (YYYY-MM-DD)") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("teacher_attendance_date_input")
                                        )
                                    }
                                }
                            }

                            if (activeTeachers.isEmpty()) {
                                item { EmptyStateCard(strings.noRecordsTitle, "Add active teachers first to track teacher attendance.") }
                            } else {
                                items(activeTeachers, key = { it.id }) { tch ->
                                    val existing = teacherByDate[tch.id]
                                    val statsRow = teacherReportRows.firstOrNull { it.teacherId == tch.id }
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tch.fullName, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        "${tch.employeeCode} • ${tch.department.ifBlank { tch.subject }} • Monthly ${statsRow?.stats?.percentage ?: 0.0}%",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (existing != null) {
                                                        Text(
                                                            buildString {
                                                                append("Recorded by ${existing.markedByName}")
                                                                if (!existing.checkInTime.isNullOrBlank()) append(" • In ${existing.checkInTime}")
                                                                if (!existing.correctedByName.isNullOrBlank()) append(" • Corrected by ${existing.correctedByName}")
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                if (existing != null) {
                                                    StatusPillBadge(existing.status, attendanceTone(existing.status))
                                                } else {
                                                    StatusPillBadge("NOT MARKED", BadgeTone.INFO)
                                                }
                                            }
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                AttendanceStatus.entries.forEach { st ->
                                                    OutlinedButton(
                                                        onClick = {
                                                            onMarkOrCorrectTeacherAttendance(
                                                                tch,
                                                                teacherDateKey.trim(),
                                                                st,
                                                                existing?.checkInTime,
                                                                existing?.remarks,
                                                                selectedYearId,
                                                                selectedYearName,
                                                                existing
                                                            )
                                                        },
                                                        enabled = !isBusy,
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("teacher_mark_${tch.id}_${st.name.lowercase()}")
                                                    ) {
                                                        Text(
                                                            when (st) {
                                                                AttendanceStatus.PRESENT -> strings.present
                                                                AttendanceStatus.ABSENT -> strings.absent
                                                                AttendanceStatus.LATE -> strings.late
                                                                AttendanceStatus.LEAVE -> strings.leave
                                                            }
                                                        )
                                                    }
                                                }
                                                TextButton(
                                                    onClick = { editingTeacherTarget = tch },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("teacher_edit_att_${tch.id}")
                                                ) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Correct Details")
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(if (isHindi) "विवरण/सुधार" else "Details / Correct")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }

                        editingTeacherTarget?.let { tch ->
                            BackHandler { editingTeacherTarget = null }
                            val existing = teacherByDate[tch.id]
                            var dialogStatus by remember(tch.id, existing) {
                                mutableStateOf(AttendanceStatus.fromRaw(existing?.status))
                            }
                            var checkInTime by remember(tch.id, existing) {
                                mutableStateOf(existing?.checkInTime.orEmpty())
                            }
                            var remarks by remember(tch.id, existing) {
                                mutableStateOf(existing?.remarks.orEmpty())
                            }
                            AlertDialog(
                                onDismissRequest = { editingTeacherTarget = null },
                                title = { Text("${tch.fullName} ($teacherDateKey)") },
                                text = {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.verticalScroll(rememberScrollState())
                                    ) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AttendanceStatus.entries.forEach { st ->
                                                FilterChip(
                                                    selected = dialogStatus == st,
                                                    onClick = { dialogStatus = st },
                                                    label = { Text(st.name) }
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = checkInTime,
                                            onValueChange = { checkInTime = it },
                                            label = { Text("Check-in Time (e.g. 08:25 AM)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = remarks,
                                            onValueChange = { remarks = it },
                                            label = { Text("Remarks / Correction Reason") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            onMarkOrCorrectTeacherAttendance(
                                                tch,
                                                teacherDateKey.trim(),
                                                dialogStatus,
                                                checkInTime.trim().ifBlank { null },
                                                remarks.trim().ifBlank { null },
                                                selectedYearId,
                                                selectedYearName,
                                                existing
                                            )
                                            editingTeacherTarget = null
                                        }
                                    ) { Text(strings.save) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { editingTeacherTarget = null }) { Text(strings.cancel) }
                                }
                            )
                        }
                    }
                }
            }
        }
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
private fun TeacherAttendanceRowCard(
    rec: TeacherAttendanceRecord,
    canEdit: Boolean,
    onEditClick: () -> Unit
) {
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
                Text(rec.dateKey, fontWeight = FontWeight.Bold)
                Text(
                    buildString {
                        append("Marked by ${rec.markedByName}")
                        if (!rec.checkInTime.isNullOrBlank()) append(" • In: ${rec.checkInTime}")
                        if (!rec.remarks.isNullOrBlank()) append(" • ${rec.remarks}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPillBadge(rec.status, attendanceTone(rec.status))
                if (canEdit) {
                    TextButton(onClick = onEditClick) { Text("Edit") }
                }
            }
        }
    }
}

@Composable
private fun ParentAttendanceReadOnlyView(
    isHindi: Boolean,
    isStudentSelf: Boolean,
    students: List<Student>,
    attendance: List<AttendanceRecord>
) {
    val sorted = remember(attendance) { attendance.sortedByDescending { it.dateKey } }
    val stats = remember(sorted) { Phase4Analytics.computeStatsFromStatuses(sorted.map { it.status }) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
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
                        if (isStudentSelf) {
                            if (isHindi) "मेरी उपस्थिति" else "My Attendance Record"
                        } else {
                            if (isHindi) "बच्चे की उपस्थिति" else "Linked Child Attendance"
                        }
                    )
                    Text(
                        students.joinToString(", ") { "${it.fullName} (${it.className}-${it.section})" }
                            .ifBlank {
                                if (isStudentSelf) "Your student account is awaiting admission ID linking by school admin."
                                else "No linked student profile yet."
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMetricCard(
                            title = "Attendance %",
                            value = "${stats.percentage}%",
                            icon = Icons.Filled.CheckCircle,
                            accentColor = EmeraldSuccess,
                            subtitle = "${stats.totalDays} days",
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "Absent / Leave",
                            value = "${stats.absentCount} / ${stats.leaveCount}",
                            icon = Icons.Filled.EventBusy,
                            accentColor = RoseDanger,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        if (sorted.isEmpty()) {
            item { EmptyStateCard("No attendance logged", "Your child's attendance records will appear here once marked.") }
        } else {
            items(sorted, key = { it.id }) { rec ->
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
                            Text("${rec.studentName} • ${rec.dateKey}", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${rec.className}-${rec.section} • ${rec.session.ifBlank { "DAILY" }}${rec.remarks?.let { " • $it" } ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPillBadge(rec.status, attendanceTone(rec.status))
                    }
                }
            }
        }
    }
}

private fun attendanceTone(status: String): BadgeTone = when (status) {
    AttendanceStatus.PRESENT.name -> BadgeTone.SUCCESS
    AttendanceStatus.LATE.name, AttendanceStatus.LEAVE.name -> BadgeTone.WARNING
    else -> BadgeTone.DANGER
}
