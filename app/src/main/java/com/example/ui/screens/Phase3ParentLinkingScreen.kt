package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.ParentLinkStatus
import com.example.data.model.ParentProfile
import com.example.data.model.ParentStudentLink
import com.example.data.model.Phase3Permissions
import com.example.data.model.Phase3Validator
import com.example.data.model.Student
import com.example.data.model.UserRole
import com.example.localization.LocalAppStrings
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
fun Phase3ParentLinkingConsole(
    isHindi: Boolean,
    activeRole: UserRole,
    students: List<Student>,
    parents: List<ParentProfile>,
    links: List<ParentStudentLink>,
    initialStudentForLink: Student? = null,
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
    onUpdateParentLinkStatus: (ParentStudentLink, Student?, ParentLinkStatus) -> Unit
) {
    val strings = LocalAppStrings.current
    val canManage = Phase3Permissions.canManageParentLinks(activeRole)
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var showLinkDialog by remember(initialStudentForLink) { mutableStateOf(initialStudentForLink != null && canManage) }
    var preselectedStudent by remember(initialStudentForLink) { mutableStateOf(initialStudentForLink) }

    val filteredLinks = remember(links, search, statusFilter) {
        links.filter { link ->
            val q = search.trim()
            val matchesQ = q.isBlank() ||
                link.parentName.contains(q, ignoreCase = true) ||
                link.parentPhone.contains(q, ignoreCase = true) ||
                link.studentName.contains(q, ignoreCase = true) ||
                link.admissionNo.contains(q, ignoreCase = true)
            val matchesStatus = statusFilter == "ALL" || link.status == statusFilter
            matchesQ && matchesStatus
        }
    }

    val verifiedCount = remember(links) { links.count { it.status == ParentLinkStatus.VERIFIED.name } }
    val pendingCount = remember(links) { links.count { it.status == ParentLinkStatus.PENDING.name } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 920.dp)) {
            if (!canManage) {
                Spacer(modifier = Modifier.height(12.dp))
                EmptyStateCard(
                    title = if (isHindi) "केवल स्कूल प्रशासन द्वारा अधिकृत" else "School-Authorized Parent Linking Only",
                    subtitle = if (isHindi) {
                        "अभिभावक स्वयं किसी छात्र से लिंक नहीं कर सकते। केवल स्कूल एडमिन या प्रिंसिपल ही अभिभावक-छात्र लिंक बना, सत्यापित या निरस्त कर सकते हैं।"
                    } else {
                        "Self-linking is strictly disabled for security. Only School Admin, Principal, or School Owner can link, verify, or revoke parent-student accounts."
                    }
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = if (isHindi) "सत्यापित लिंक" else "Verified Links",
                        value = verifiedCount.toString(),
                        icon = Icons.Filled.CheckCircle,
                        accentColor = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = if (isHindi) "लंबित आमंत्रण" else "Pending Invites",
                        value = pendingCount.toString(),
                        icon = Icons.Filled.FamilyRestroom,
                        accentColor = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = if (isHindi) "अभिभावक प्रोफ़ाइल" else "Parent Profiles",
                        value = parents.size.toString(),
                        icon = Icons.Filled.AddLink,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text(if (isHindi) "अभिभावक, फ़ोन या छात्र खोजें..." else "Search parent, phone, or student...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            preselectedStudent = students.firstOrNull { !it.archived }
                            showLinkDialog = true
                        },
                        enabled = students.any { !it.archived },
                        modifier = Modifier.testTag("link_parent_button")
                    ) {
                        Icon(Icons.Filled.AddLink, contentDescription = null)
                        Text(if (isHindi) " लिंक जोड़ें" else " Link Parent")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "VERIFIED", "PENDING", "REVOKED").forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SectionHeader(
                    title = if (isHindi) "अभिभावक-छात्र संबंध (${filteredLinks.size})" else "Parent-Student Links (${filteredLinks.size})"
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (filteredLinks.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noRecordsTitle,
                        subtitle = if (isHindi) "एक अभिभावक को एक या अधिक बच्चों से जोड़ने के लिए 'लिंक जोड़ें' दबाएँ।" else "Tap 'Link Parent' to authorize primary/secondary guardians and support multi-child portals."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredLinks, key = { it.id }) { link ->
                            val stEnum = ParentLinkStatus.fromRaw(link.status)
                            val linkedStudent = students.firstOrNull { it.id == link.studentId }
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
                                            Text(
                                                text = "${link.parentName} (${link.relationship})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${link.parentPhone}${if (link.parentEmail.isNotBlank()) " • ${link.parentEmail}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Child: ${link.studentName} (${link.className}-${link.section} • ${link.admissionNo})",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Invite Code: ${link.inviteCode} • ${if (link.isPrimaryGuardian) "Primary Guardian" else "Secondary Guardian"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPillBadge(
                                            label = stEnum.label(isHindi),
                                            tone = when (stEnum) {
                                                ParentLinkStatus.VERIFIED -> BadgeTone.SUCCESS
                                                ParentLinkStatus.PENDING -> BadgeTone.WARNING
                                                ParentLinkStatus.REVOKED -> BadgeTone.DANGER
                                            }
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (stEnum != ParentLinkStatus.VERIFIED) {
                                            Button(
                                                onClick = { onUpdateParentLinkStatus(link, linkedStudent, ParentLinkStatus.VERIFIED) },
                                                modifier = Modifier.testTag("verify_parent_link_${link.id}")
                                            ) {
                                                Text(if (isHindi) "सत्यापित करें" else "Verify Link")
                                            }
                                        }
                                        if (stEnum != ParentLinkStatus.REVOKED) {
                                            OutlinedButton(
                                                onClick = { onUpdateParentLinkStatus(link, linkedStudent, ParentLinkStatus.REVOKED) },
                                                modifier = Modifier.testTag("revoke_parent_link_${link.id}")
                                            ) {
                                                Icon(Icons.Filled.LinkOff, contentDescription = null)
                                                Text(if (isHindi) " निरस्त करें" else " Revoke")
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

    if (showLinkDialog && canManage) {
        LinkParentStudentDialog(
            isHindi = isHindi,
            students = students.filter { !it.archived },
            existingLinks = links,
            initialStudent = preselectedStudent ?: students.firstOrNull { !it.archived },
            onDismiss = { showLinkDialog = false },
            onConfirm = { stu, name, phone, email, secName, secPhone, pUid, rel, isPrim, verNow ->
                onLinkParentToStudent(stu, name, phone, email, secName, secPhone, pUid, rel, isPrim, verNow)
                showLinkDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinkParentStudentDialog(
    isHindi: Boolean,
    students: List<Student>,
    existingLinks: List<ParentStudentLink>,
    initialStudent: Student?,
    onDismiss: () -> Unit,
    onConfirm: (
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
    ) -> Unit
) {
    var selectedStudent by remember { mutableStateOf(initialStudent ?: students.firstOrNull()) }
    var parentName by remember(selectedStudent) { mutableStateOf(selectedStudent?.parentName.orEmpty()) }
    var parentPhone by remember(selectedStudent) { mutableStateOf(selectedStudent?.parentPhone.orEmpty()) }
    var parentEmail by remember(selectedStudent) { mutableStateOf(selectedStudent?.parentEmail.orEmpty()) }
    var secGuardianName by remember { mutableStateOf("") }
    var secGuardianPhone by remember { mutableStateOf("") }
    var parentUidInput by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("Father") }
    var isPrimary by remember { mutableStateOf(true) }
    var verifyNow by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activeGuardianCount = selectedStudent?.let { stu ->
        Phase3Validator.countVerifiedParentsForStudent(stu.id, existingLinks)
    } ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHindi) "अभिभावक को छात्र से लिंक करें" else "Link Authorized Parent / Guardian") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isHindi) "छात्र चुनें ($activeGuardianCount/2 सक्रिय अभिभावक)" else "Select Student ($activeGuardianCount/2 active guardians)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.take(12).forEach { stu ->
                        FilterChip(
                            selected = selectedStudent?.id == stu.id,
                            onClick = { selectedStudent = stu },
                            label = { Text("${stu.fullName} (${stu.className}-${stu.section})") }
                        )
                    }
                }
                OutlinedTextField(parentName, { parentName = it }, label = { Text("Parent / Guardian Full Name*") }, singleLine = true)
                OutlinedTextField(
                    parentPhone,
                    { parentPhone = it },
                    label = { Text("Verified Contact Phone*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                OutlinedTextField(parentEmail, { parentEmail = it }, label = { Text("Parent Email") }, singleLine = true)
                OutlinedTextField(
                    parentUidInput,
                    { parentUidInput = it },
                    label = { Text("Parent Account UID (if registered)") },
                    singleLine = true
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Father", "Mother", "Guardian").forEach { rel ->
                        FilterChip(selected = relationship == rel, onClick = { relationship = rel }, label = { Text(rel) })
                    }
                }
                OutlinedTextField(secGuardianName, { secGuardianName = it }, label = { Text("2nd Guardian Name (Optional)") }, singleLine = true)
                OutlinedTextField(secGuardianPhone, { secGuardianPhone = it }, label = { Text("2nd Guardian Phone (Optional)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isPrimary, onCheckedChange = { isPrimary = it })
                    Text(if (isHindi) "प्राथमिक अभिभावक" else "Primary Guardian")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = verifyNow, onCheckedChange = { verifyNow = it })
                    Text(if (isHindi) "तुरंत सत्यापित करें" else "Verify Link Immediately")
                }
                errorMsg?.let { Text(it, color = RoseDanger, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stu = selectedStudent
                    if (stu == null) {
                        errorMsg = "Select a student"
                    } else if (parentName.trim().length < 2 || parentPhone.trim().length < 7) {
                        errorMsg = "Enter valid parent name and phone"
                    } else {
                        onConfirm(
                            stu,
                            parentName,
                            parentPhone,
                            parentEmail,
                            secGuardianName.ifBlank { null },
                            secGuardianPhone.ifBlank { null },
                            parentUidInput.ifBlank { null },
                            relationship,
                            isPrimary,
                            verifyNow
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_link_parent_button")
            ) {
                Text(if (isHindi) "लिंक सहेजें" else "Save Link")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isHindi) "रद्द करें" else "Cancel") } }
    )
}
