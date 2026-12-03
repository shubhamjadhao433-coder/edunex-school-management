package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PersonDocument
import com.example.data.model.Phase3Permissions
import com.example.data.model.Phase3Validator
import com.example.data.model.School
import com.example.data.model.StaffCategory
import com.example.data.model.StaffMember
import com.example.data.model.Teacher
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import com.example.util.PdfExportHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Phase3StaffScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    school: School,
    todayDateKey: String,
    staffList: List<StaffMember>,
    teachers: List<Teacher>,
    employeeDocuments: List<PersonDocument>,
    onSaveStaff: (
        editingStaff: StaffMember?,
        employeeCode: String,
        fullName: String,
        category: StaffCategory,
        department: String,
        designation: String,
        phone: String,
        email: String,
        address: String,
        joiningDate: String,
        photoName: String?,
        photoUri: String?,
        monthlySalaryInr: Long,
        status: String
    ) -> Unit,
    onArchiveOrRestoreStaff: (StaffMember, Boolean) -> Unit,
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
    onNotify: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isInstitutionApproved = school.verificationStatus == VerificationStatus.APPROVED.name
    val canManage = Phase3Permissions.canManageStaff(activeRole) && isInstitutionApproved
    val canSeeSalary = Phase3Permissions.canViewSensitiveSalaryData(activeRole)
    val canRestrictedDocs = Phase3Permissions.canAccessRestrictedDocuments(activeRole)

    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var showArchived by remember { mutableStateOf(false) }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffMember?>(null) }
    var docTargetStaff by remember { mutableStateOf<StaffMember?>(null) }
    var pendingPdfStaff by remember { mutableStateOf<Pair<StaffMember, String>?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val pair = pendingPdfStaff
        if (uri != null && pair != null) {
            val (stf, serial) = pair
            PdfExportHelper.writeIdCardPdfToUri(
                context = context,
                uri = uri,
                school = school,
                personTypeLabel = "STAFF",
                personName = stf.fullName,
                identifierLabel = "Staff ID",
                identifierCode = stf.employeeCode,
                primarySubtitle = stf.designation.ifBlank { StaffCategory.fromRaw(stf.category).titleEn },
                secondarySubtitle = stf.department,
                contactPhone = stf.phone,
                cardSerial = serial
            ).onSuccess { onNotify("Saved Staff ID Card PDF") }
                .onFailure { onNotify(it.localizedMessage ?: "PDF export failed") }
        }
    }

    val activeCount = remember(staffList) { staffList.count { !it.archived && it.status == "ACTIVE" } }
    val filtered = remember(staffList, search, categoryFilter, showArchived) {
        val q = search.trim()
        staffList.filter { s ->
            val matchesQ = q.isBlank() ||
                s.fullName.contains(q, ignoreCase = true) ||
                s.employeeCode.contains(q, ignoreCase = true) ||
                s.department.contains(q, ignoreCase = true) ||
                s.designation.contains(q, ignoreCase = true)
            val matchesCat = categoryFilter == "ALL" || s.category == categoryFilter
            val matchesArch = if (showArchived) true else !s.archived
            matchesQ && matchesCat && matchesArch
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = {
                        editingStaff = null
                        showFormDialog = true
                    },
                    modifier = Modifier.testTag("add_staff_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Staff")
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

            if (!isInstitutionApproved && Phase3Permissions.canManageStaff(activeRole)) {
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
                            title = if (isHindi) "कुल गैर-शिक्षण स्टाफ" else "Non-Teaching Staff",
                            value = staffList.count { !it.archived }.toString(),
                            icon = Icons.Filled.Groups,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = if (isHindi) "सक्रिय स्टाफ" else "Active Staff",
                            value = activeCount.toString(),
                            icon = Icons.Filled.VerifiedUser,
                            accentColor = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text(if (isHindi) "स्टाफ का नाम, कोड या विभाग..." else "Search staff name, code, or department...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_search_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = categoryFilter == "ALL",
                            onClick = { categoryFilter = "ALL" },
                            label = { Text(if (isHindi) "सभी श्रेणियाँ" else "All Categories") }
                        )
                        StaffCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat.name,
                                onClick = { categoryFilter = if (categoryFilter == cat.name) "ALL" else cat.name },
                                label = { Text(cat.label(isHindi)) }
                            )
                        }
                        FilterChip(
                            selected = showArchived,
                            onClick = { showArchived = !showArchived },
                            label = { Text(if (isHindi) "संग्रहीत दिखाएँ" else "Include Archived") }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 920.dp)) {
                        EmptyStateCard(
                            title = strings.noRecordsTitle,
                            subtitle = if (isHindi) "लेखाकार, लाइब्रेरियन, रिसेप्शनिस्ट, ट्रांसपोर्ट और अन्य स्टाफ जोड़ें।" else "Add Accountant, Receptionist, Librarian, Transport, Office, Security, or Other staff.",
                            actionLabel = if (canManage) (if (isHindi) "स्टाफ जोड़ें" else "Add Staff Member") else null,
                            onActionClick = if (canManage) {
                                {
                                    editingStaff = null
                                    showFormDialog = true
                                }
                            } else null
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { staff ->
                    val catLabel = StaffCategory.fromRaw(staff.category).label(isHindi)
                    val docsCount = employeeDocuments.count { it.ownerEntityId == staff.id }
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxWidth()
                            .testTag("staff_card_${staff.id}")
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
                                    if (!staff.photoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = staff.photoUri,
                                            contentDescription = staff.fullName,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Badge, contentDescription = staff.fullName)
                                            }
                                        }
                                    }
                                    Column {
                                        Text(staff.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${staff.employeeCode} • $catLabel • ${staff.department}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${staff.designation.ifBlank { catLabel }} • ${staff.phone} • Docs: $docsCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (canSeeSalary && staff.monthlySalaryInr > 0L) {
                                            Text("Salary: ${formatInr(staff.monthlySalaryInr)}/mo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                StatusPillBadge(
                                    label = if (staff.archived) "ARCHIVED" else staff.status,
                                    tone = if (staff.archived) BadgeTone.DANGER else BadgeTone.SUCCESS
                                )
                            }

                            if (canManage) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = {
                                        editingStaff = staff
                                        showFormDialog = true
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    OutlinedButton(onClick = { docTargetStaff = staff }) {
                                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Docs")
                                    }
                                    OutlinedButton(onClick = {
                                        onRecordIdCard(
                                            "STAFF",
                                            staff.id,
                                            staff.fullName,
                                            staff.employeeCode,
                                            staff.designation.ifBlank { catLabel },
                                            staff.department,
                                            staff.phone
                                        ) { serial ->
                                            pendingPdfStaff = staff to serial
                                            savePdfLauncher.launch("${staff.employeeCode}_staff_id.pdf")
                                        }
                                    }) {
                                        Icon(Icons.Filled.Badge, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ID PDF")
                                    }
                                    OutlinedButton(onClick = {
                                        PdfExportHelper.printIdCardPdf(
                                            context = context,
                                            jobName = "${staff.fullName} Staff ID",
                                            school = school,
                                            personTypeLabel = "STAFF",
                                            personName = staff.fullName,
                                            identifierLabel = "Staff ID",
                                            identifierCode = staff.employeeCode,
                                            primarySubtitle = staff.designation.ifBlank { catLabel },
                                            secondarySubtitle = staff.department,
                                            contactPhone = staff.phone,
                                            cardSerial = "ID-${school.joinCode}-${staff.employeeCode}"
                                        )
                                    }) {
                                        Icon(Icons.Filled.Print, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Print")
                                    }
                                    OutlinedButton(onClick = { onArchiveOrRestoreStaff(staff, !staff.archived) }) {
                                        Icon(if (staff.archived) Icons.Filled.Restore else Icons.Filled.Archive, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (staff.archived) "Restore" else "Archive")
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
        StaffRegistrationDialog(
            isHindi = isHindi,
            todayDateKey = todayDateKey,
            existingStaff = staffList,
            existingTeachers = teachers,
            editingStaff = editingStaff,
            canEditSalary = canSeeSalary,
            onDismiss = { showFormDialog = false },
            onSubmit = { code, name, cat, dept, desig, phone, email, addr, joinDate, pName, pUri, sal, st ->
                onSaveStaff(editingStaff, code, name, cat, dept, desig, phone, email, addr, joinDate, pName, pUri, sal, st)
                showFormDialog = false
            }
        )
    }

    docTargetStaff?.let { stf ->
        UploadPersonDocumentDialog(
            isHindi = isHindi,
            ownerName = stf.fullName,
            allowRestricted = canRestrictedDocs,
            categories = listOf("ID Proof / Aadhaar", "Appointment Letter", "Driver License / Police Verification", "Qualification Doc"),
            onDismiss = { docTargetStaff = null },
            onUpload = { cat, fileName, uri, restricted ->
                onUploadEmployeeDoc(stf.id, stf.fullName, cat, fileName, uri, restricted)
                docTargetStaff = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffRegistrationDialog(
    isHindi: Boolean,
    todayDateKey: String,
    existingStaff: List<StaffMember>,
    existingTeachers: List<Teacher>,
    editingStaff: StaffMember?,
    canEditSalary: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        employeeCode: String,
        fullName: String,
        category: StaffCategory,
        department: String,
        designation: String,
        phone: String,
        email: String,
        address: String,
        joiningDate: String,
        photoName: String?,
        photoUri: String?,
        monthlySalaryInr: Long,
        status: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var code by remember { mutableStateOf(editingStaff?.employeeCode ?: "STF-${(210..999).random()}") }
    var name by remember { mutableStateOf(editingStaff?.fullName ?: "") }
    var category by remember { mutableStateOf(StaffCategory.fromRaw(editingStaff?.category)) }
    var dept by remember { mutableStateOf(editingStaff?.department ?: "Administration") }
    var desig by remember { mutableStateOf(editingStaff?.designation ?: "") }
    var phone by remember { mutableStateOf(editingStaff?.phone ?: "") }
    var email by remember { mutableStateOf(editingStaff?.email ?: "") }
    var addr by remember { mutableStateOf(editingStaff?.address ?: "") }
    var joinDate by remember { mutableStateOf(editingStaff?.joiningDate?.ifBlank { todayDateKey } ?: todayDateKey) }
    var photoName by remember { mutableStateOf(editingStaff?.photoName) }
    var photoUri by remember { mutableStateOf(editingStaff?.photoUri) }
    var salaryText by remember { mutableStateOf((editingStaff?.monthlySalaryInr ?: 22000L).toString()) }
    var status by remember { mutableStateOf(editingStaff?.status ?: "ACTIVE") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUri = uri.toString()
            photoName = uri.lastPathSegment?.substringAfterLast('/') ?: "staff_photo.jpg"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editingStaff == null) "Add Staff Member" else "Edit Staff Member") },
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
                    Text(photoName ?: "Pick Staff Photo")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Employee ID*") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(joinDate, { joinDate = it }, label = { Text("Joining Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(name, { name = it }, label = { Text("Full Name*") }, singleLine = true, modifier = Modifier.testTag("staff_name_input"))
                Text("Staff Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StaffCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label(isHindi)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dept, { dept = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(desig, { desig = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(addr, { addr = it }, label = { Text("Address") }, maxLines = 2)
                if (canEditSalary) {
                    OutlinedTextField(
                        salaryText,
                        { salaryText = it.filter { c -> c.isDigit() } },
                        label = { Text("Monthly Salary (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                errorMsg?.let { Text(it, color = RoseDanger, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.trim().length < 2 || phone.trim().length < 7) {
                    errorMsg = "Enter valid name and phone."
                } else if (!Phase3Validator.isEmployeeCodeUnique(code, existingTeachers, existingStaff, editingStaff?.id)) {
                    errorMsg = "Employee ID ${code.trim()} already exists in this school."
                } else {
                    onSubmit(
                        code, name, category, dept, desig, phone, email, addr,
                        joinDate, photoName, photoUri, salaryText.toLongOrNull() ?: 0L, status
                    )
                }
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
