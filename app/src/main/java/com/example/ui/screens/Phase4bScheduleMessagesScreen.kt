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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicCalendarEvent
import com.example.data.model.MembershipStatus
import com.example.data.model.ParentStudentLink
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolMembership
import com.example.data.model.Student
import com.example.data.model.TeacherMessage
import com.example.data.model.TimetableEntry
import com.example.data.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge

private val WEEK_DAYS = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase4bTimetableScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    actorUid: String,
    school: School,
    students: List<Student>,
    classes: List<SchoolClass>,
    parentLinks: List<ParentStudentLink>,
    timetable: List<TimetableEntry>,
    isBusy: Boolean,
    onSaveTimetableEntry: (
        dayOfWeek: String,
        periodLabel: String,
        startTime: String,
        endTime: String,
        className: String,
        section: String,
        subject: String,
        teacherName: String,
        room: String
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

    val linkedClassNames = remember(activeRole, actorUid, students, parentLinks) {
        when (activeRole) {
            UserRole.STUDENT -> students.filter { it.studentUid == actorUid }.map { it.className }.toSet()
            UserRole.PARENT -> {
                val ids = parentLinks.filter { it.parentUid == actorUid }.map { it.studentId }.toSet()
                students.filter { it.id in ids || actorUid in it.parentUids }.map { it.className }.toSet()
            }
            else -> emptySet()
        }
    }

    var selectedDay by remember { mutableStateOf("MONDAY") }
    var selectedClass by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val availableClasses = remember(classes, timetable) {
        (classes.map { it.name } + timetable.map { it.className })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    val filtered = remember(timetable, selectedDay, selectedClass, linkedClassNames, activeRole) {
        timetable.filter { entry ->
            val dayMatch = entry.dayOfWeek.equals(selectedDay, ignoreCase = true)
            val classMatch = when {
                selectedClass != "ALL" -> entry.className.equals(selectedClass, ignoreCase = true)
                activeRole in listOf(UserRole.STUDENT, UserRole.PARENT) && linkedClassNames.isNotEmpty() ->
                    entry.className in linkedClassNames
                else -> true
            }
            dayMatch && classMatch
        }.sortedBy { it.startTime }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_timetable_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = if (isHindi) "पीरियड जोड़ें" else "Add Period")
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
                SectionHeader(title = if (isHindi) "साप्ताहिक समय-सारिणी" else "Weekly Timetable")
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WEEK_DAYS.forEach { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            label = { Text(day.take(3)) }
                        )
                    }
                }
            }

            if (canManage && availableClasses.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedClass == "ALL",
                            onClick = { selectedClass = "ALL" },
                            label = { Text(if (isHindi) "सभी कक्षाएँ" else "All Classes") }
                        )
                        availableClasses.forEach { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(cls) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (isHindi) "$selectedDay के लिए कोई स्लॉट नहीं" else "No Classes on $selectedDay",
                        subtitle = if (canManage) {
                            if (isHindi) "+ पर टैप करके पीरियड जोड़ें।" else "Tap + to add a class period for $selectedDay."
                        } else {
                            if (isHindi) "नियमित कक्षा तालिका यहाँ दिखेगी।" else "Scheduled periods for $selectedDay will appear here."
                        },
                        actionLabel = if (canManage) (if (isHindi) "पीरियड जोड़ें" else "Add Slot") else null,
                        onActionClick = if (canManage) ({ showAddDialog = true }) else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { slot ->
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
                                Text("${slot.periodLabel} • ${slot.subject}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPillBadge(label = "${slot.startTime}–${slot.endTime}", tone = BadgeTone.INFO)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPillBadge(label = "${slot.className}-${slot.section}", tone = BadgeTone.SUCCESS)
                                if (slot.teacherName.isNotBlank()) {
                                    StatusPillBadge(label = slot.teacherName, tone = BadgeTone.INFO)
                                }
                                if (slot.room.isNotBlank()) {
                                    StatusPillBadge(label = "${if (isHindi) "कक्ष" else "Room"} ${slot.room}", tone = BadgeTone.WARNING)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var periodLabel by remember { mutableStateOf("Period 1") }
        var startTime by remember { mutableStateOf("09:00") }
        var endTime by remember { mutableStateOf("09:45") }
        var className by remember { mutableStateOf(availableClasses.firstOrNull() ?: "Grade 10") }
        var section by remember { mutableStateOf("A") }
        var subject by remember { mutableStateOf("") }
        var teacherName by remember { mutableStateOf("") }
        var room by remember { mutableStateOf("101") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("${if (isHindi) "समय-सारिणी जोड़ें" else "Add Timetable Slot"} ($selectedDay)") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(periodLabel, { periodLabel = it }, label = { Text(if (isHindi) "पीरियड" else "Period Label") }, singleLine = true)
                    OutlinedTextField(subject, { subject = it }, label = { Text(if (isHindi) "विषय" else "Subject") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(className, { className = it }, label = { Text(if (isHindi) "कक्षा" else "Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(section, { section = it }, label = { Text(if (isHindi) "सेक्शन" else "Section") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(startTime, { startTime = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(endTime, { endTime = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(teacherName, { teacherName = it }, label = { Text(if (isHindi) "शिक्षक" else "Teacher") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(room, { room = it }, label = { Text(if (isHindi) "कक्ष" else "Room") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && subject.trim().length >= 2 && className.trim().isNotEmpty(),
                    onClick = {
                        onSaveTimetableEntry(
                            selectedDay,
                            periodLabel.trim().ifEmpty { "Period 1" },
                            startTime.trim().ifEmpty { "09:00" },
                            endTime.trim().ifEmpty { "09:45" },
                            className.trim(),
                            section.trim().ifEmpty { "A" },
                            subject.trim(),
                            teacherName.trim(),
                            room.trim()
                        )
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("save_timetable_confirm_btn")
                ) {
                    Text(if (isHindi) "सहेजें" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(if (isHindi) "रद्द करें" else "Cancel") }
            }
        )
    }
}

@Composable
fun Phase4bCalendarScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    todayDateKey: String,
    events: List<AcademicCalendarEvent>,
    isBusy: Boolean,
    onSaveCalendarEvent: (
        title: String,
        eventDate: String,
        category: String,
        description: String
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

    var categoryFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val categories = listOf("ALL", "EVENT", "HOLIDAY", "EXAM", "DEADLINE")
    val visibleEvents = remember(events, categoryFilter) {
        events.filter { categoryFilter == "ALL" || it.category.equals(categoryFilter, ignoreCase = true) }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_calendar_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = if (isHindi) "इवेंट जोड़ें" else "Add Event")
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
                SectionHeader(title = if (isHindi) "शैक्षणिक कैलेंडर" else "Academic Calendar")
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (visibleEvents.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (isHindi) "कोई कैलेंडर इवेंट नहीं" else "No Calendar Events",
                        subtitle = if (canManage) {
                            if (isHindi) "अवकाश, परीक्षा या कैंपस इवेंट जोड़ने के लिए + दबाएँ।" else "Tap + to publish campus events, holidays, or deadlines."
                        } else {
                            if (isHindi) "संस्थान द्वारा घोषित अवकाश और कार्यक्रम यहाँ दिखेंगे।" else "Academic events and holidays will appear here."
                        },
                        actionLabel = if (canManage) (if (isHindi) "इवेंट जोड़ें" else "Add Event") else null,
                        onActionClick = if (canManage) ({ showAddDialog = true }) else null
                    )
                }
            } else {
                items(visibleEvents, key = { it.id }) { ev ->
                    val tone = when (ev.category) {
                        "HOLIDAY" -> BadgeTone.SUCCESS
                        "EXAM" -> BadgeTone.WARNING
                        "DEADLINE" -> BadgeTone.DANGER
                        else -> BadgeTone.INFO
                    }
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
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                StatusPillBadge(label = ev.category, tone = tone)
                            }
                            Text(
                                text = "${if (isHindi) "तिथि" else "Date"}: ${ev.eventDate}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (ev.description.isNotBlank()) {
                                Text(ev.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(todayDateKey) }
        var category by remember { mutableStateOf("EVENT") }
        var desc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (isHindi) "नया कैलेंडर इवेंट" else "Add Calendar Event") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(title, { title = it }, label = { Text(if (isHindi) "शीर्षक" else "Event Title") }, singleLine = true)
                    OutlinedTextField(date, { date = it }, label = { Text(if (isHindi) "तिथि (YYYY-MM-DD)" else "Event Date") }, singleLine = true)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("EVENT", "HOLIDAY", "EXAM", "DEADLINE").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(desc, { desc = it }, label = { Text(if (isHindi) "विवरण" else "Description") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && title.trim().length >= 2 && date.trim().length >= 4,
                    onClick = {
                        onSaveCalendarEvent(title.trim(), date.trim(), category, desc.trim())
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("save_calendar_confirm_btn")
                ) {
                    Text(if (isHindi) "सहेजें" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(if (isHindi) "रद्द करें" else "Cancel") }
            }
        )
    }
}

@Composable
fun Phase4bMessagesScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    actorUid: String,
    schoolMembers: List<SchoolMembership>,
    students: List<Student>,
    messages: List<TeacherMessage>,
    isBusy: Boolean,
    onSendMessage: (
        recipientUid: String,
        recipientName: String,
        student: Student?,
        body: String
    ) -> Unit
) {
    var showComposeDialog by remember { mutableStateOf(false) }

    val verifiedRecipients = remember(schoolMembers, actorUid, activeRole) {
        schoolMembers.filter { m ->
            val isActive = m.status == MembershipStatus.ACTIVE.name
            val notSelf = m.memberUid != actorUid
            val role = UserRole.fromRaw(m.role)
            val allowedTarget = when (activeRole) {
                UserRole.PARENT -> role in listOf(
                    UserRole.TEACHER, UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL
                )
                UserRole.STUDENT -> role in listOf(
                    UserRole.TEACHER, UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL
                )
                else -> role in listOf(
                    UserRole.PARENT, UserRole.TEACHER, UserRole.STUDENT, UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL
                )
            }
            isActive && notSelf && allowedTarget
        }.sortedBy { it.displayName }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposeDialog = true },
                modifier = Modifier.testTag("compose_message_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = if (isHindi) "नया संदेश" else "New Message")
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
                SectionHeader(title = if (isHindi) "शिक्षक व अभिभावक संवाद" else "Teacher & Parent Messages")
            }

            if (messages.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (isHindi) "कोई संदेश नहीं" else "No Messages Yet",
                        subtitle = if (verifiedRecipients.isEmpty()) {
                            if (isHindi) "सत्यापित कैंपस सदस्य जुड़ने के बाद आप संदेश भेज सकते हैं।" else "Verified campus members (teachers/parents/admins) must join this institution before messaging."
                        } else {
                            if (isHindi) "सत्यापित सदस्य को संदेश भेजने के लिए बटन दबाएँ।" else "Tap the compose button to message a verified teacher, parent, or admin."
                        },
                        actionLabel = if (verifiedRecipients.isNotEmpty()) (if (isHindi) "संदेश लिखें" else "Compose Message") else null,
                        onActionClick = if (verifiedRecipients.isNotEmpty()) ({ showComposeDialog = true }) else null
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderUid == actorUid
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMine) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surface
                        ),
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
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Message, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isMine) {
                                            "${if (isHindi) "प्राप्तकर्ता" else "To"}: ${msg.recipientName}"
                                        } else {
                                            "${msg.senderName} -> ${msg.recipientName}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                StatusPillBadge(
                                    label = if (isMine) (if (isHindi) "भेजा गया" else "SENT") else msg.senderRole,
                                    tone = if (isMine) BadgeTone.INFO else BadgeTone.SUCCESS
                                )
                            }
                            if (!msg.studentName.isNullOrBlank()) {
                                Text(
                                    text = "${if (isHindi) "छात्र संदर्भ" else "Student"}: ${msg.studentName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showComposeDialog) {
        var selectedUid by remember { mutableStateOf(verifiedRecipients.firstOrNull()?.memberUid.orEmpty()) }
        var selectedStudentId by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }

        val recipient = verifiedRecipients.firstOrNull { it.memberUid == selectedUid }
        val studentContext = students.firstOrNull { it.id == selectedStudentId }

        AlertDialog(
            onDismissRequest = { showComposeDialog = false },
            title = { Text(if (isHindi) "सत्यापित संवाद भेजें" else "Send Verified Message") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (verifiedRecipients.isEmpty()) {
                        Text(if (isHindi) "कोई सत्यापित प्राप्तकर्ता उपलब्ध नहीं है।" else "No verified active campus members available to message yet.")
                    } else {
                        Text(if (isHindi) "प्राप्तकर्ता चुनें:" else "Select Recipient:", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            verifiedRecipients.forEach { m ->
                                FilterChip(
                                    selected = m.memberUid == selectedUid,
                                    onClick = { selectedUid = m.memberUid },
                                    label = { Text("${m.displayName} (${m.role})") }
                                )
                            }
                        }
                        if (students.isNotEmpty()) {
                            Text(if (isHindi) "संबंधित छात्र (वैकल्पिक):" else "Student Context (Optional):", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedStudentId.isEmpty(),
                                    onClick = { selectedStudentId = "" },
                                    label = { Text(if (isHindi) "सामान्य" else "General") }
                                )
                                students.take(12).forEach { st ->
                                    FilterChip(
                                        selected = selectedStudentId == st.id,
                                        onClick = { selectedStudentId = st.id },
                                        label = { Text(st.fullName) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text(if (isHindi) "संदेश लिखें" else "Message") },
                            minLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && recipient != null && body.trim().length >= 2,
                    onClick = {
                        val rec = recipient ?: return@Button
                        onSendMessage(rec.memberUid, rec.displayName, studentContext, body.trim())
                        showComposeDialog = false
                    },
                    modifier = Modifier.testTag("send_message_confirm_btn")
                ) {
                    Text(if (isHindi) "भेजें" else "Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showComposeDialog = false }) { Text(if (isHindi) "रद्द करें" else "Cancel") }
            }
        )
    }
}
