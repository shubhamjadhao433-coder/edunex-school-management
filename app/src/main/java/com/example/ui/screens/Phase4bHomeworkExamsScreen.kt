package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssignmentSubmission
import com.example.data.model.ExamResult
import com.example.data.model.ExamSchedule
import com.example.data.model.HomeworkAssignment
import com.example.data.model.ParentStudentLink
import com.example.data.model.Phase4bValidator
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase4bHomeworkScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    actorUid: String,
    school: School,
    todayDateKey: String,
    students: List<Student>,
    classes: List<SchoolClass>,
    parentLinks: List<ParentStudentLink>,
    homework: List<HomeworkAssignment>,
    submissions: List<AssignmentSubmission>,
    isBusy: Boolean,
    onSaveHomework: (
        title: String,
        description: String,
        className: String,
        section: String,
        subject: String,
        dueDate: String,
        maxMarks: Long,
        targetStudents: List<Student>
    ) -> Unit,
    onSubmitHomework: (
        assignment: HomeworkAssignment,
        student: Student,
        note: String,
        attachmentName: String?
    ) -> Unit,
    onGradeSubmission: (
        submission: AssignmentSubmission,
        marks: Long,
        feedback: String
    ) -> Unit
) {
    val canManage = activeRole in listOf(
        UserRole.SCHOOL_OWNER,
        UserRole.SCHOOL_ADMIN,
        UserRole.COLLEGE_ADMIN,
        UserRole.PRINCIPAL,
        UserRole.TEACHER,
        UserRole.SUPER_ADMIN
    )

    val linkedChildIds = remember(parentLinks, actorUid) {
        parentLinks.filter { it.parentUid == actorUid }.map { it.studentId }.toSet()
    }
    val myStudentProfiles = remember(students, actorUid, activeRole, linkedChildIds) {
        when (activeRole) {
            UserRole.STUDENT -> students.filter { it.studentUid == actorUid }
            UserRole.PARENT -> students.filter { it.id in linkedChildIds || actorUid in it.parentUids }
            else -> emptyList()
        }
    }

    var selectedChildId by remember(myStudentProfiles) {
        mutableStateOf(myStudentProfiles.firstOrNull()?.id.orEmpty())
    }
    val activeChild = myStudentProfiles.firstOrNull { it.id == selectedChildId } ?: myStudentProfiles.firstOrNull()

    var classFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var submittingFor by remember { mutableStateOf<HomeworkAssignment?>(null) }
    var gradingTarget by remember { mutableStateOf<AssignmentSubmission?>(null) }
    var viewingSubmissionsFor by remember { mutableStateOf<HomeworkAssignment?>(null) }

    val availableClasses = remember(classes, homework) {
        (classes.map { it.name } + homework.map { it.className })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    val visibleHomework = remember(homework, activeRole, activeChild, classFilter, searchQuery) {
        homework.filter { hw ->
            val roleMatches = when (activeRole) {
                UserRole.STUDENT, UserRole.PARENT -> {
                    if (activeChild == null) true
                    else hw.className.equals(activeChild.className, ignoreCase = true) ||
                        actorUid in hw.accessibleUids
                }
                else -> true
            }
            val classMatches = classFilter == "ALL" || hw.className.equals(classFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val queryMatches = q.isBlank() ||
                hw.title.contains(q, ignoreCase = true) ||
                hw.subject.contains(q, ignoreCase = true) ||
                hw.className.contains(q, ignoreCase = true)
            roleMatches && classMatches && queryMatches
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("assign_homework_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = if (isHindi) "गृहकार्य जोड़ें" else "Assign Homework"
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = if (isHindi) "गृहकार्य व सबमिशन" else "Homework & Assignments"
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = if (isHindi) "कुल कार्य" else "Assignments",
                        value = visibleHomework.size.toString(),
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = if (isHindi) "सबमिशन" else "Submissions",
                        value = submissions.size.toString(),
                        icon = Icons.Filled.CheckCircle,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activeRole == UserRole.PARENT && myStudentProfiles.size > 1) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        myStudentProfiles.forEach { child ->
                            FilterChip(
                                selected = activeChild?.id == child.id,
                                onClick = { selectedChildId = child.id },
                                label = { Text("${child.fullName} (${child.className})") }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(if (isHindi) "विषय या शीर्षक खोजें" else "Search homework or subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (canManage && availableClasses.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = classFilter == "ALL",
                            onClick = { classFilter = "ALL" },
                            label = { Text(if (isHindi) "सभी कक्षाएँ" else "All Classes") }
                        )
                        availableClasses.forEach { cls ->
                            FilterChip(
                                selected = classFilter == cls,
                                onClick = { classFilter = cls },
                                label = { Text(cls) }
                            )
                        }
                    }
                }
            }

            if (visibleHomework.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (isHindi) "कोई गृहकार्य नहीं मिला" else "No Homework Posted",
                        subtitle = if (canManage) {
                            if (isHindi) "+ बटन से कक्षा के लिए नया गृहकार्य जोड़ें।" else "Tap + to post homework for a class or course."
                        } else {
                            if (isHindi) "आपके शिक्षक द्वारा पोस्ट किया गया कार्य यहाँ दिखेगा।" else "Homework assigned by your teachers will appear here."
                        },
                        actionLabel = if (canManage) (if (isHindi) "गृहकार्य दें" else "Assign Homework") else null,
                        onActionClick = if (canManage) ({ showCreateDialog = true }) else null
                    )
                }
            } else {
                items(visibleHomework, key = { it.id }) { hw ->
                    val hwSubmissions = submissions.filter { it.assignmentId == hw.id }
                    val mySubmission = when {
                        activeChild != null -> hwSubmissions.firstOrNull { it.studentId == activeChild.id || it.studentUid == actorUid }
                        else -> hwSubmissions.firstOrNull { it.studentUid == actorUid }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hw.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${hw.subject} • ${hw.className}-${hw.section}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                StatusPillBadge(
                                    label = "${if (isHindi) "अंतिम तिथि" else "Due"} ${hw.dueDate}",
                                    tone = BadgeTone.INFO
                                )
                            }
                            if (hw.description.isNotBlank()) {
                                Text(
                                    text = hw.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPillBadge(
                                    label = "${if (isHindi) "अधिकतम अंक" else "Max"}: ${hw.maxMarks}",
                                    tone = BadgeTone.INFO
                                )
                                if (hw.teacherName.isNotBlank()) {
                                    StatusPillBadge(label = hw.teacherName, tone = BadgeTone.INFO)
                                }
                                if (mySubmission != null) {
                                    val tone = when (mySubmission.status) {
                                        "GRADED" -> BadgeTone.SUCCESS
                                        "RESUBMITTED", "SUBMITTED" -> BadgeTone.WARNING
                                        else -> BadgeTone.INFO
                                    }
                                    StatusPillBadge(label = mySubmission.status, tone = tone)
                                } else if (activeRole == UserRole.STUDENT || activeRole == UserRole.PARENT) {
                                    StatusPillBadge(
                                        label = if (isHindi) "लंबित" else "NOT SUBMITTED",
                                        tone = BadgeTone.DANGER
                                    )
                                }
                            }

                            if (mySubmission != null && mySubmission.marksObtained != null) {
                                Text(
                                    text = "${if (isHindi) "अंक" else "Score"}: ${mySubmission.marksObtained}/${hw.maxMarks}" +
                                        (mySubmission.teacherFeedback?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (activeRole == UserRole.STUDENT && activeChild != null) {
                                    Button(
                                        onClick = { submittingFor = hw },
                                        modifier = Modifier.testTag("submit_homework_btn_${hw.id}")
                                    ) {
                                        Text(
                                            if (mySubmission == null) {
                                                if (isHindi) "कार्य जमा करें" else "Submit Work"
                                            } else {
                                                if (isHindi) "पुनः जमा करें" else "Resubmit"
                                            }
                                        )
                                    }
                                } else if (canManage) {
                                    OutlinedButton(
                                        onClick = { viewingSubmissionsFor = hw },
                                        modifier = Modifier.testTag("view_submissions_btn_${hw.id}")
                                    ) {
                                        Text(
                                            if (isHindi) "सबमिशन (${hwSubmissions.size})" else "Review (${hwSubmissions.size})"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var className by remember { mutableStateOf(availableClasses.firstOrNull() ?: "Grade 10") }
        var section by remember { mutableStateOf("A") }
        var subject by remember { mutableStateOf("") }
        var dueDate by remember { mutableStateOf(todayDateKey) }
        var maxMarksText by remember { mutableStateOf("20") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(if (isHindi) "नया गृहकार्य असाइन करें" else "Assign New Homework") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(title, { title = it }, label = { Text(if (isHindi) "शीर्षक" else "Title") }, singleLine = true)
                    OutlinedTextField(subject, { subject = it }, label = { Text(if (isHindi) "विषय" else "Subject") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(className, { className = it }, label = { Text(if (isHindi) "कक्षा / सेमेस्टर" else "Class / Sem") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(section, { section = it }, label = { Text(if (isHindi) "सेक्शन" else "Section") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(dueDate, { dueDate = it }, label = { Text(if (isHindi) "अंतिम तिथि (YYYY-MM-DD)" else "Due Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = maxMarksText,
                            onValueChange = { maxMarksText = it.filter(Char::isDigit) },
                            label = { Text(if (isHindi) "पूर्णांक" else "Max Marks") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    OutlinedTextField(description, { description = it }, label = { Text(if (isHindi) "निर्देश" else "Instructions") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && title.trim().length >= 2 && subject.trim().length >= 2 && className.trim().isNotEmpty(),
                    onClick = {
                        val targets = students.filter {
                            it.className.equals(className.trim(), ignoreCase = true)
                        }.ifEmpty { students }
                        onSaveHomework(
                            title.trim(),
                            description.trim(),
                            className.trim(),
                            section.trim().ifEmpty { "A" },
                            subject.trim(),
                            dueDate.trim().ifEmpty { todayDateKey },
                            maxMarksText.toLongOrNull()?.coerceIn(1L, 500L) ?: 20L,
                            targets
                        )
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("save_homework_confirm_btn")
                ) {
                    Text(if (isHindi) "प्रकाशित करें" else "Publish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(if (isHindi) "रद्द करें" else "Cancel")
                }
            }
        )
    }

    val submitTarget = submittingFor
    val submitStudent = activeChild
    if (submitTarget != null && submitStudent != null) {
        val existingSub = submissions.firstOrNull { it.assignmentId == submitTarget.id && it.studentId == submitStudent.id }
        var note by remember(submitTarget.id) { mutableStateOf(existingSub?.submissionNote.orEmpty()) }
        var attachment by remember(submitTarget.id) { mutableStateOf(existingSub?.attachmentName.orEmpty()) }

        AlertDialog(
            onDismissRequest = { submittingFor = null },
            title = { Text("${submitTarget.title} (${submitTarget.subject})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(if (isHindi) "उत्तर / सबमिशन नोट" else "Answer / Submission Note") },
                        minLines = 3
                    )
                    OutlinedTextField(
                        value = attachment,
                        onValueChange = { attachment = it },
                        label = { Text(if (isHindi) "फ़ाइल नाम / लिंक (वैकल्पिक)" else "Attachment Name / Reference (Optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && note.trim().length >= 2,
                    onClick = {
                        onSubmitHomework(
                            submitTarget,
                            submitStudent,
                            note.trim(),
                            attachment.trim().takeIf { it.isNotEmpty() }
                        )
                        submittingFor = null
                    },
                    modifier = Modifier.testTag("confirm_submit_homework_btn")
                ) {
                    Text(if (isHindi) "जमा करें" else "Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { submittingFor = null }) {
                    Text(if (isHindi) "रद्द करें" else "Cancel")
                }
            }
        )
    }

    val reviewHw = viewingSubmissionsFor
    if (reviewHw != null) {
        val list = submissions.filter { it.assignmentId == reviewHw.id }
        AlertDialog(
            onDismissRequest = { viewingSubmissionsFor = null },
            title = { Text("${reviewHw.title} • ${list.size} ${if (isHindi) "सबमिशन" else "Submissions"}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (list.isEmpty()) {
                        Text(if (isHindi) "अभी कोई छात्र सबमिशन नहीं है।" else "No student submissions yet.")
                    } else {
                        list.forEach { sub ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(sub.studentName, fontWeight = FontWeight.Bold)
                                        StatusPillBadge(label = sub.status, tone = if (sub.status == "GRADED") BadgeTone.SUCCESS else BadgeTone.WARNING)
                                    }
                                    Text(sub.submissionNote, style = MaterialTheme.typography.bodySmall)
                                    if (!sub.attachmentName.isNullOrBlank()) {
                                        Text("Attachment: ${sub.attachmentName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (sub.marksObtained != null) {
                                        Text("Marks: ${sub.marksObtained}/${reviewHw.maxMarks} ${sub.teacherFeedback.orEmpty()}", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { gradingTarget = sub }) {
                                            Icon(Icons.Filled.Grade, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isHindi) "अंक दें" else "Grade")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingSubmissionsFor = null }) {
                    Text(if (isHindi) "बंद करें" else "Close")
                }
            }
        )
    }

    val subToGrade = gradingTarget
    if (subToGrade != null) {
        var marksText by remember(subToGrade.id) { mutableStateOf(subToGrade.marksObtained?.toString() ?: "") }
        var feedback by remember(subToGrade.id) { mutableStateOf(subToGrade.teacherFeedback.orEmpty()) }
        AlertDialog(
            onDismissRequest = { gradingTarget = null },
            title = { Text("${if (isHindi) "मूल्यांकन" else "Grade"}: ${subToGrade.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marksText,
                        onValueChange = { marksText = it.filter(Char::isDigit) },
                        label = { Text(if (isHindi) "प्राप्तांक" else "Marks Obtained") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = feedback,
                        onValueChange = { feedback = it },
                        label = { Text(if (isHindi) "शिक्षक टिप्पणी" else "Teacher Feedback") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && marksText.toLongOrNull() != null,
                    onClick = {
                        onGradeSubmission(subToGrade, marksText.toLongOrNull() ?: 0L, feedback.trim())
                        gradingTarget = null
                    },
                    modifier = Modifier.testTag("save_grade_btn")
                ) {
                    Text(if (isHindi) "सहेजें" else "Save Grade")
                }
            },
            dismissButton = {
                TextButton(onClick = { gradingTarget = null }) {
                    Text(if (isHindi) "रद्द करें" else "Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase4bExamsResultsScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    actorUid: String,
    school: School,
    todayDateKey: String,
    students: List<Student>,
    parentLinks: List<ParentStudentLink>,
    exams: List<ExamSchedule>,
    results: List<ExamResult>,
    isBusy: Boolean,
    onSaveExamSchedule: (
        examName: String,
        className: String,
        section: String,
        subject: String,
        examDate: String,
        startTime: String,
        endTime: String,
        room: String,
        maxMarks: Long,
        passingMarks: Long,
        targetStudents: List<Student>
    ) -> Unit,
    onSaveExamResult: (
        exam: ExamSchedule,
        student: Student,
        marksObtained: Double,
        remarks: String
    ) -> Unit
) {
    val canManage = activeRole in listOf(
        UserRole.SCHOOL_OWNER,
        UserRole.SCHOOL_ADMIN,
        UserRole.COLLEGE_ADMIN,
        UserRole.PRINCIPAL,
        UserRole.TEACHER,
        UserRole.SUPER_ADMIN
    )

    var subTab by remember { mutableIntStateOf(0) }
    var showCreateExamDialog by remember { mutableStateOf(false) }
    var marksEntryExam by remember { mutableStateOf<ExamSchedule?>(null) }

    val linkedIds = remember(parentLinks, actorUid) {
        parentLinks.filter { it.parentUid == actorUid }.map { it.studentId }.toSet()
    }
    val visibleResults = remember(results, activeRole, actorUid, linkedIds) {
        when (activeRole) {
            UserRole.STUDENT -> results.filter { it.studentUid == actorUid || actorUid in it.accessibleUids }
            UserRole.PARENT -> results.filter { it.studentId in linkedIds || actorUid in it.parentUids }
            else -> results
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showCreateExamDialog = true },
                    modifier = Modifier.testTag("schedule_exam_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = if (isHindi) "परीक्षा जोड़ें" else "Schedule Exam")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = if (isHindi) "परीक्षा समय-सारिणी व परिणाम" else "Examinations & Report Cards"
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("exams_schedule_tab")
                    ) {
                        Text(if (isHindi) "परीक्षा तालिका (${exams.size})" else "Schedule (${exams.size})")
                    }
                    SegmentedButton(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("exams_results_tab")
                    ) {
                        Text(if (isHindi) "परिणाम व कार्ड (${visibleResults.size})" else "Results (${visibleResults.size})")
                    }
                }
            }

            if (subTab == 0) {
                if (exams.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (isHindi) "कोई परीक्षा निर्धारित नहीं" else "No Exams Scheduled",
                            subtitle = if (canManage) {
                                if (isHindi) "नई परीक्षा जोड़ने के लिए + पर टैप करें।" else "Tap + to schedule a school or semester exam."
                            } else {
                                if (isHindi) "आगामी परीक्षा तालिका यहाँ दिखाई देगी।" else "Upcoming exam dates will appear here."
                            },
                            actionLabel = if (canManage) (if (isHindi) "परीक्षा जोड़ें" else "Schedule Exam") else null,
                            onActionClick = if (canManage) ({ showCreateExamDialog = true }) else null
                        )
                    }
                } else {
                    items(exams, key = { it.id }) { exam ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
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
                                        Text(exam.examName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${exam.subject} • ${exam.className}-${exam.section}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                    }
                                    StatusPillBadge(label = exam.examDate, tone = BadgeTone.INFO)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPillBadge(label = "${exam.startTime}–${exam.endTime}", tone = BadgeTone.INFO)
                                    if (exam.room.isNotBlank()) {
                                        StatusPillBadge(label = "${if (isHindi) "कक्ष" else "Room"} ${exam.room}", tone = BadgeTone.INFO)
                                    }
                                    StatusPillBadge(label = "Max ${exam.maxMarks} / Pass ${exam.passingMarks}", tone = BadgeTone.WARNING)
                                }
                                if (canManage) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        OutlinedButton(
                                            onClick = { marksEntryExam = exam },
                                            modifier = Modifier.testTag("enter_marks_btn_${exam.id}")
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isHindi) "अंक दर्ज करें" else "Enter Marks")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (visibleResults.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (isHindi) "अभी कोई परिणाम उपलब्ध नहीं" else "No Published Results",
                            subtitle = if (isHindi) "शिक्षकों द्वारा अंक सहेजे जाने पर रिपोर्ट कार्ड दिखेगा।" else "Published subject marks and consolidated report cards appear here."
                        )
                    }
                } else {
                    val groupedByStudentExam = visibleResults.groupBy { "${it.studentId}|${it.examName}" }
                    groupedByStudentExam.values.forEach { group ->
                        val first = group.first()
                        val totalObtained = group.sumOf { it.marksObtained }
                        val totalMax = group.sumOf { it.maxMarks }
                        val (overallPct, overallGrade) = Phase4bValidator.computeResultGrade(totalObtained, totalMax)
                        item(key = "rc_${first.studentId}_${first.examName}") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(first.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("${first.examName} • ${first.className}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusPillBadge(
                                            label = "$overallPct% • Grade $overallGrade",
                                            tone = if (overallPct >= 35.0) BadgeTone.SUCCESS else BadgeTone.DANGER
                                        )
                                    }
                                    HorizontalDivider()
                                    group.forEach { r ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = r.subject,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${r.marksObtained.toInt()}/${r.maxMarks.toInt()} (${r.grade})",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isHindi) "कुल योग" else "Consolidated Total",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${totalObtained.toInt()} / ${totalMax.toInt()} ($overallPct%)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateExamDialog) {
        var examName by remember { mutableStateOf("Mid-Term Assessment") }
        var className by remember { mutableStateOf("Grade 10") }
        var section by remember { mutableStateOf("A") }
        var subject by remember { mutableStateOf("") }
        var examDate by remember { mutableStateOf(todayDateKey) }
        var startTime by remember { mutableStateOf("09:00") }
        var endTime by remember { mutableStateOf("12:00") }
        var room by remember { mutableStateOf("Hall-1") }
        var maxMarks by remember { mutableStateOf("100") }
        var passMarks by remember { mutableStateOf("35") }

        AlertDialog(
            onDismissRequest = { showCreateExamDialog = false },
            title = { Text(if (isHindi) "नई परीक्षा निर्धारित करें" else "Schedule Exam") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(examName, { examName = it }, label = { Text(if (isHindi) "परीक्षा नाम" else "Exam Name") }, singleLine = true)
                    OutlinedTextField(subject, { subject = it }, label = { Text(if (isHindi) "विषय" else "Subject") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(className, { className = it }, label = { Text(if (isHindi) "कक्षा / सेम" else "Class / Sem") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(section, { section = it }, label = { Text(if (isHindi) "सेक्शन" else "Section") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(examDate, { examDate = it }, label = { Text(if (isHindi) "तिथि" else "Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(room, { room = it }, label = { Text(if (isHindi) "कक्ष" else "Room") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(startTime, { startTime = it }, label = { Text(if (isHindi) "प्रारंभ" else "Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(endTime, { endTime = it }, label = { Text(if (isHindi) "समाप्ति" else "End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(maxMarks, { maxMarks = it.filter(Char::isDigit) }, label = { Text("Max") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(passMarks, { passMarks = it.filter(Char::isDigit) }, label = { Text("Pass") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && examName.trim().length >= 2 && subject.trim().length >= 2 && className.trim().isNotEmpty(),
                    onClick = {
                        val targets = students.filter { it.className.equals(className.trim(), ignoreCase = true) }.ifEmpty { students }
                        onSaveExamSchedule(
                            examName.trim(),
                            className.trim(),
                            section.trim().ifEmpty { "A" },
                            subject.trim(),
                            examDate.trim().ifEmpty { todayDateKey },
                            startTime.trim().ifEmpty { "09:00" },
                            endTime.trim().ifEmpty { "12:00" },
                            room.trim(),
                            maxMarks.toLongOrNull()?.coerceIn(1L, 500L) ?: 100L,
                            passMarks.toLongOrNull()?.coerceIn(1L, 500L) ?: 35L,
                            targets
                        )
                        showCreateExamDialog = false
                    },
                    modifier = Modifier.testTag("save_exam_confirm_btn")
                ) {
                    Text(if (isHindi) "सहेजें" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateExamDialog = false }) { Text(if (isHindi) "रद्द करें" else "Cancel") }
            }
        )
    }

    val entryExam = marksEntryExam
    if (entryExam != null) {
        val eligibleStudents = remember(entryExam, students) {
            students.filter { it.className.equals(entryExam.className, ignoreCase = true) }
                .ifEmpty { students }
                .filter { it.status == "ACTIVE" || it.status.isBlank() }
        }
        var selectedStudentId by remember(entryExam.id) { mutableStateOf(eligibleStudents.firstOrNull()?.id.orEmpty()) }
        var marksInput by remember(entryExam.id) { mutableStateOf("") }
        var remarksInput by remember(entryExam.id) { mutableStateOf("") }
        val selectedStudent = eligibleStudents.firstOrNull { it.id == selectedStudentId }
        val numericMarks = marksInput.toDoubleOrNull()
        val preview = numericMarks?.let { Phase4bValidator.computeResultGrade(it, entryExam.maxMarks.toDouble()) }

        AlertDialog(
            onDismissRequest = { marksEntryExam = null },
            title = { Text("${if (isHindi) "अंक प्रविष्टि" else "Enter Marks"}: ${entryExam.subject}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (eligibleStudents.isEmpty()) {
                        Text(if (isHindi) "इस कक्षा में कोई सक्रिय छात्र नहीं है।" else "No active students found.")
                    } else {
                        Text(if (isHindi) "छात्र चुनें:" else "Select Student:", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            eligibleStudents.forEach { st ->
                                FilterChip(
                                    selected = st.id == selectedStudentId,
                                    onClick = { selectedStudentId = st.id },
                                    label = { Text("${st.fullName} (${st.generatedId.ifEmpty { st.admissionNo }})") }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = marksInput,
                            onValueChange = { marksInput = it },
                            label = { Text("${if (isHindi) "प्राप्तांक" else "Marks Obtained"} (Max ${entryExam.maxMarks})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                        if (preview != null) {
                            StatusPillBadge(
                                label = "${preview.first}% • Grade ${preview.second}",
                                tone = if (preview.first >= 35.0) BadgeTone.SUCCESS else BadgeTone.DANGER
                            )
                        }
                        OutlinedTextField(
                            value = remarksInput,
                            onValueChange = { remarksInput = it },
                            label = { Text(if (isHindi) "टिप्पणी (वैकल्पिक)" else "Remarks (Optional)") },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && selectedStudent != null && numericMarks != null && numericMarks in 0.0..entryExam.maxMarks.toDouble(),
                    onClick = {
                        val st = selectedStudent ?: return@Button
                        val m = numericMarks ?: return@Button
                        onSaveExamResult(entryExam, st, m, remarksInput.trim())
                        marksEntryExam = null
                    },
                    modifier = Modifier.testTag("save_exam_marks_btn")
                ) {
                    Text(if (isHindi) "परिणाम सहेजें" else "Save Marks")
                }
            },
            dismissButton = {
                TextButton(onClick = { marksEntryExam = null }) {
                    Text(if (isHindi) "बंद करें" else "Close")
                }
            }
        )
    }
}
