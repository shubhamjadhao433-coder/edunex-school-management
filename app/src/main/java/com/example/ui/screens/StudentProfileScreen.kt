package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AcademicYear
import com.example.data.model.AttendanceRecord
import com.example.data.model.ClassSection
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.IdCardRecord
import com.example.data.model.ParentLinkStatus
import com.example.data.model.ParentStudentLink
import com.example.data.model.PersonDocument
import com.example.data.model.Phase3Permissions
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.StudentEnrollment
import com.example.data.model.StudentMedicalNote
import com.example.data.model.StudentProfileTab
import com.example.data.model.StudentPromotionRecord
import com.example.data.model.StudentTransferRecord
import com.example.data.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EduNexQrCode
import com.example.ui.components.QrCodeMatrixView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import com.example.util.PdfExportHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentProfileScreen(
    isHindi: Boolean,
    activeRole: UserRole,
    school: School,
    todayDateKey: String,
    student: Student,
    allStudents: List<Student>,
    academicYears: List<AcademicYear>,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    enrollments: List<StudentEnrollment>,
    attendance: List<AttendanceRecord>,
    fees: List<FeeRecord>,
    parentLinks: List<ParentStudentLink>,
    medicalNote: StudentMedicalNote?,
    documents: List<PersonDocument>,
    transfers: List<StudentTransferRecord>,
    promotions: List<StudentPromotionRecord>,
    idCards: List<IdCardRecord>,
    onBack: () -> Unit,
    onSaveStudentEdit: (
        editingStudent: Student,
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
    onArchiveOrRestore: (Student, Boolean, String) -> Unit,
    onSaveMedicalNote: (Student, String, String, String, String) -> Unit,
    onTransferStudent: (Student, String, String, String, String, Long, String, String, Boolean) -> Unit,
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
    onUploadDocument: (
        ownerEntityId: String,
        ownerName: String,
        category: String,
        fileName: String,
        fileUri: String?,
        restrictedAccess: Boolean,
        extraAccessibleUids: List<String>
    ) -> Unit,
    onRecordIdCardIssuance: (
        personType: String,
        personId: String,
        personName: String,
        identifierCode: String,
        subtitle: String,
        academicYear: String,
        contactPhone: String,
        parentUids: List<String>,
        onIssued: (String) -> Unit
    ) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val canEdit = Phase3Permissions.canAdmitOrEditStudents(activeRole)
    val canArchiveTransfer = Phase3Permissions.canArchiveOrTransferStudents(activeRole)
    val canViewMedical = Phase3Permissions.canViewMedicalNotes(activeRole)
    val canEditMedical = Phase3Permissions.canEditMedicalNotes(activeRole)
    val canLinkParent = Phase3Permissions.canManageParentLinks(activeRole)
    val canRestrictedDocs = Phase3Permissions.canAccessRestrictedDocuments(activeRole)

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showMedicalDialog by remember { mutableStateOf(false) }
    var showLinkParentDialog by remember { mutableStateOf(false) }
    var showUploadDocDialog by remember { mutableStateOf(false) }
    var pendingIdCardSerial by remember { mutableStateOf<String?>(null) }

    val studentLinks = remember(parentLinks, student.id) {
        parentLinks.filter { it.studentId == student.id }
    }
    val studentAttendance = remember(attendance, student.id) {
        attendance.filter { it.studentId == student.id }.sortedByDescending { it.dateKey }
    }
    val studentFees = remember(fees, student.id) {
        fees.filter { it.studentId == student.id }
    }
    val studentEnrollments = remember(enrollments, student.id) {
        enrollments.filter { it.studentId == student.id }
    }
    val studentTransfers = remember(transfers, student.id) {
        transfers.filter { it.studentId == student.id }
    }
    val studentPromotions = remember(promotions, student.id) {
        promotions.filter { it.studentId == student.id }
    }
    val studentDocs = remember(documents, student.id, canRestrictedDocs) {
        documents.filter { doc ->
            doc.ownerEntityId == student.id && (!doc.restrictedAccess || canRestrictedDocs)
        }
    }
    val latestCardSerial = remember(idCards, student.id) {
        idCards.firstOrNull { it.personId == student.id }?.cardSerial
    }

    val saveIdCardPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            val serial = pendingIdCardSerial ?: latestCardSerial ?: "ID-${school.joinCode}-NEW"
            PdfExportHelper.writeIdCardPdfToUri(
                context = context,
                uri = uri,
                school = school,
                personTypeLabel = "STUDENT",
                personName = student.fullName,
                identifierLabel = "Admission No",
                identifierCode = student.admissionNo,
                primarySubtitle = "${student.className}-${student.section} • Roll #${student.rollNumber}",
                secondarySubtitle = student.academicYear.ifBlank { school.academicYear },
                contactPhone = student.parentPhone,
                cardSerial = serial
            ).onSuccess { onNotify("Saved Student ID Card PDF") }
                .onFailure { onNotify(it.localizedMessage ?: "PDF export failed") }
        }
    }

    val saveProfilePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            PdfExportHelper.writeStudentProfilePdfToUri(
                context = context,
                uri = uri,
                school = school,
                student = student,
                links = studentLinks,
                attendance = studentAttendance,
                fees = studentFees,
                transfers = studentTransfers,
                medicalNote = if (canViewMedical) medicalNote else null
            ).onSuccess { onNotify("Downloaded full student dossier PDF") }
                .onFailure { onNotify(it.localizedMessage ?: "Profile PDF failed") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 920.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar with Back + Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("student_profile_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = if (isHindi) "छात्र प्रोफ़ाइल" else "Student Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPillBadge(
                    label = if (student.archived && student.status != "TRANSFERRED") "ARCHIVED" else student.status,
                    tone = when {
                        student.archived -> BadgeTone.WARNING
                        student.status == "TRANSFERRED" -> BadgeTone.DANGER
                        else -> BadgeTone.SUCCESS
                    }
                )
            }

            // Hero summary card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!student.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = student.photoUri,
                                contentDescription = student.fullName,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Person,
                                        contentDescription = student.fullName,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${student.className}-${student.section} • Roll #${student.rollNumber} • ${student.admissionNo}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Academic Year: ${student.academicYear.ifBlank { school.academicYear }} • Primary Contact: ${student.parentPhone}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Action Buttons
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canEdit) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("profile_edit_student_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isHindi) "संपादित करें" else "Edit")
                            }
                        }
                        if (canArchiveTransfer) {
                            OutlinedButton(
                                onClick = { showTransferDialog = true },
                                modifier = Modifier.testTag("profile_transfer_student_button")
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isHindi) "वर्ग/स्थानांतरण" else "Transfer / Section")
                            }
                            OutlinedButton(
                                onClick = { showArchiveDialog = true },
                                modifier = Modifier.testTag("profile_archive_student_button")
                            ) {
                                Icon(if (student.archived) Icons.Filled.Restore else Icons.Filled.Archive, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (student.archived) (if (isHindi) "पुनर्स्थापित करें" else "Restore")
                                    else (if (isHindi) "संग्रहीत करें" else "Archive")
                                )
                            }
                        }
                        if (canLinkParent) {
                            OutlinedButton(
                                onClick = { showLinkParentDialog = true },
                                modifier = Modifier.testTag("profile_link_parent_button")
                            ) {
                                Icon(Icons.Filled.AddLink, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isHindi) "अभिभावक जोड़ें" else "Link Parent")
                            }
                        }
                        Button(
                            onClick = {
                                val familyUids = (student.parentUids + listOfNotNull(student.studentUid)).distinct()
                                onRecordIdCardIssuance(
                                    "STUDENT",
                                    student.id,
                                    student.fullName,
                                    student.admissionNo,
                                    "${student.className}-${student.section} • Roll #${student.rollNumber}",
                                    student.academicYear.ifBlank { school.academicYear },
                                    student.parentPhone,
                                    familyUids
                                ) { serial ->
                                    pendingIdCardSerial = serial
                                    saveIdCardPdfLauncher.launch("${student.admissionNo}_id_card.pdf")
                                }
                            },
                            modifier = Modifier.testTag("profile_generate_id_pdf_button")
                        ) {
                            Icon(Icons.Filled.Badge, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ID Card PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val serial = latestCardSerial ?: "ID-${school.joinCode}-${student.admissionNo}"
                                PdfExportHelper.printIdCardPdf(
                                    context = context,
                                    jobName = "${student.fullName} ID Card",
                                    school = school,
                                    personTypeLabel = "STUDENT",
                                    personName = student.fullName,
                                    identifierLabel = "Admission No",
                                    identifierCode = student.admissionNo,
                                    primarySubtitle = "${student.className}-${student.section} • Roll #${student.rollNumber}",
                                    secondarySubtitle = student.academicYear.ifBlank { school.academicYear },
                                    contactPhone = student.parentPhone,
                                    cardSerial = serial
                                )
                            },
                            modifier = Modifier.testTag("profile_print_id_button")
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isHindi) "प्रिंट ID" else "Print ID")
                        }
                        OutlinedButton(
                            onClick = { saveProfilePdfLauncher.launch("${student.admissionNo}_profile.pdf") },
                            modifier = Modifier.testTag("profile_download_pdf_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Profile PDF")
                        }
                    }
                }
            }

            // 9-Tab ScrollableTabRow
            val tabs = StudentProfileTab.entries
            ScrollableTabRow(selectedTabIndex = selectedTabIndex, edgePadding = 0.dp) {
                tabs.forEachIndexed { idx, tab ->
                    Tab(
                        selected = selectedTabIndex == idx,
                        onClick = { selectedTabIndex = idx },
                        text = { Text(tab.label(isHindi)) },
                        modifier = Modifier.testTag("student_profile_tab_${tab.name.lowercase()}")
                    )
                }
            }

            when (tabs[selectedTabIndex]) {
                StudentProfileTab.OVERVIEW -> {
                    val present = studentAttendance.count { it.status == "PRESENT" || it.status == "LATE" }
                    val attPct = if (studentAttendance.isEmpty()) 0 else (present * 100) / studentAttendance.size
                    val paidInr = studentFees.sumOf { it.effectivePaidAmountInr }
                    val pendInr = studentFees.sumOf { it.pendingAmountInr }

                    ProfileSectionCard(title = if (isHindi) "शैक्षणिक व उपस्थिति सारांश" else "Academic & Campus Snapshot") {
                        ProfileRow("Class & Section", "${student.className}-${student.section}")
                        ProfileRow("Roll Number", "#${student.rollNumber}")
                        ProfileRow("Academic Year", student.academicYear.ifBlank { school.academicYear })
                        ProfileRow("Attendance", "${studentAttendance.size} day(s) logged • $attPct% present/late")
                        ProfileRow("Fees Paid / Pending", "${formatInr(paidInr)} / ${formatInr(pendInr)}")
                        latestCardSerial?.let { ProfileRow("Latest ID Card Serial", it) }
                    }

                    val qrSerial = latestCardSerial ?: "ID-${school.joinCode}-${student.admissionNo}"
                    val studentQrPayload = remember(school.id, school.joinCode, student.id, student.admissionNo, student.academicYear, qrSerial) {
                        EduNexQrCode.buildStudentQrPayload(
                            schoolId = school.id,
                            schoolCode = school.joinCode,
                            studentId = student.id,
                            admissionNo = student.admissionNo,
                            academicYear = student.academicYear.ifBlank { school.academicYear },
                            cardSerial = qrSerial
                        )
                    }
                    ProfileSectionCard(title = if (isHindi) "डिजिटल QR छात्र पहचान पत्र" else "Digital Student QR Pass") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QrCodeMatrixView(
                                payload = studentQrPayload,
                                label = qrSerial,
                                size = 128.dp,
                                modifier = Modifier.testTag("student_profile_qr_card")
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(student.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${student.className}-${student.section} • Adm ${student.admissionNo}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (isHindi) "कैंपस गेट और पुस्तकालय सत्यापन के लिए स्कैन करें।" else "Scan at campus gate or fee desk for instant offline/online verification.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (canViewMedical) {
                        ProfileSectionCard(title = if (isHindi) "प्रतिबंधित चिकित्सा नोट्स" else "Restricted Medical Notes") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = RoseDanger)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Authorized Staff & Principal Access Only", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                if (canEditMedical) {
                                    TextButton(onClick = { showMedicalDialog = true }) {
                                        Text(if (medicalNote == null) "Add Note" else "Edit Note")
                                    }
                                }
                            }
                            if (medicalNote == null) {
                                Text("No medical alerts recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                ProfileRow("Allergies", medicalNote.allergies.ifBlank { "None" })
                                ProfileRow("Conditions", medicalNote.conditions.ifBlank { "None" })
                                ProfileRow("Instructions", medicalNote.emergencyInstructions.ifBlank { "-" })
                                ProfileRow("Doctor / Emergency", medicalNote.doctorContact.ifBlank { "-" })
                            }
                        }
                    }
                }

                StudentProfileTab.PERSONAL -> {
                    ProfileSectionCard(title = if (isHindi) "व्यक्तिगत विवरण" else "Personal Details") {
                        ProfileRow("Full Name", student.fullName)
                        ProfileRow("Date of Birth", student.dateOfBirth.ifBlank { "Not specified" })
                        ProfileRow("Gender", student.gender.ifBlank { "Not specified" })
                        ProfileRow("Blood Group", student.bloodGroup ?: "Not specified")
                        ProfileRow("Nationality", student.nationality.ifBlank { "Indian" })
                        ProfileRow("Address", student.address.ifBlank { "Not specified" })
                        ProfileRow("PIN Code", student.pinCode.ifBlank { "-" })
                        ProfileRow("Admission Date", student.admissionDate.ifBlank { "-" })
                    }
                }

                StudentProfileTab.PARENTS -> {
                    ProfileSectionCard(title = if (isHindi) "अभिभावक संपर्क" else "Parent & Guardian Info") {
                        ProfileRow("Father Name", student.fatherName.ifBlank { student.parentName })
                        ProfileRow("Mother Name", student.motherName.ifBlank { "-" })
                        ProfileRow("Guardian", student.guardianName ?: "-")
                        ProfileRow("Relationship", student.relationship.ifBlank { "Parent" })
                        ProfileRow("Primary Phone", student.parentPhone)
                        ProfileRow("Secondary Phone", student.secondaryPhone ?: "-")
                        ProfileRow("Email", student.parentEmail ?: "-")
                        ProfileRow("Emergency Contact", student.emergencyContact.ifBlank { student.parentPhone })
                        ProfileRow("Guardian Address", student.guardianAddress.ifBlank { student.address.ifBlank { "-" } })
                    }
                    ProfileSectionCard(title = if (isHindi) "लिंक्ड अभिभावक खाते (${studentLinks.size})" else "Linked Parent Accounts (${studentLinks.size})") {
                        if (studentLinks.isEmpty()) {
                            Text("No verified portal links recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            studentLinks.forEach { link ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${link.parentName} (${link.relationship})", fontWeight = FontWeight.SemiBold)
                                        Text("${link.parentPhone} • Code ${link.inviteCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPillBadge(
                                        label = link.status,
                                        tone = when (ParentLinkStatus.fromRaw(link.status)) {
                                            ParentLinkStatus.VERIFIED -> BadgeTone.SUCCESS
                                            ParentLinkStatus.PENDING -> BadgeTone.WARNING
                                            ParentLinkStatus.REVOKED -> BadgeTone.DANGER
                                        }
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }

                StudentProfileTab.ACADEMIC -> {
                    ProfileSectionCard(title = if (isHindi) "शैक्षणिक नामांकन इतिहास" else "Academic Enrollments") {
                        ProfileRow("Previous School", student.previousSchool ?: "None")
                        ProfileRow("Previous Class", student.previousClass ?: "-")
                        HorizontalDivider()
                        if (studentEnrollments.isEmpty()) {
                            ProfileRow("Current Session", "${student.academicYear.ifBlank { school.academicYear }} • ${student.className}-${student.section}")
                        } else {
                            studentEnrollments.forEach { enr ->
                                ProfileRow(
                                    label = enr.academicYearName,
                                    value = "${enr.className}-${enr.sectionName} • Roll #${enr.rollNumber} (${enr.status})"
                                )
                            }
                        }
                    }
                    ProfileSectionCard(title = if (isHindi) "पदोन्नति व स्थानांतरण" else "Transfers & Promotions") {
                        if (studentTransfers.isEmpty() && studentPromotions.isEmpty()) {
                            Text("No section transfers or promotions recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            studentPromotions.forEach { pr ->
                                ProfileRow(
                                    label = "Promoted (${pr.promotionDate})",
                                    value = "${pr.fromClass}-${pr.fromSection} -> ${pr.toClass}-${pr.toSection} (${pr.toAcademicYearName})"
                                )
                            }
                            studentTransfers.forEach { tr ->
                                ProfileRow(
                                    label = "${tr.transferType} (${tr.transferDate})",
                                    value = "${tr.previousClass}-${tr.previousSection} -> ${tr.newClass}-${tr.newSection} (${tr.reason})"
                                )
                            }
                        }
                    }
                }

                StudentProfileTab.ATTENDANCE -> {
                    ProfileSectionCard(title = if (isHindi) "उपस्थिति लॉग (${studentAttendance.size})" else "Attendance Log (${studentAttendance.size})") {
                        if (studentAttendance.isEmpty()) {
                            Text("No attendance records marked for this student yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            studentAttendance.take(30).forEach { rec ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${rec.dateKey} • ${rec.className}-${rec.section}", style = MaterialTheme.typography.bodySmall)
                                    StatusPillBadge(
                                        label = rec.status,
                                        tone = when (rec.status) {
                                            "PRESENT" -> BadgeTone.SUCCESS
                                            "LATE", "LEAVE" -> BadgeTone.WARNING
                                            else -> BadgeTone.DANGER
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                StudentProfileTab.FEES -> {
                    ProfileSectionCard(title = if (isHindi) "फीस इतिहास (${studentFees.size})" else "Fee History (${studentFees.size})") {
                        if (studentFees.isEmpty()) {
                            Text("No fee invoices issued for this student yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            studentFees.forEach { fee ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fee.title, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Due ${fee.dueDate} • Paid ${formatInr(fee.effectivePaidAmountInr)} • Bal ${formatInr(fee.pendingAmountInr)}${fee.receiptNumber?.let { " • $it" } ?: ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatInr(fee.netPayableInr), fontWeight = FontWeight.Bold)
                                        StatusPillBadge(
                                            label = fee.status,
                                            tone = when (fee.status) {
                                                FeeStatus.PAID.name -> BadgeTone.SUCCESS
                                                FeeStatus.PARTIAL.name,
                                                FeeStatus.AWAITING_VERIFICATION.name -> BadgeTone.WARNING
                                                else -> BadgeTone.DANGER
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }

                StudentProfileTab.EXAMS -> {
                    ProfileSectionCard(title = if (isHindi) "परीक्षा सारांश" else "Examinations & Report Card") {
                        StatusPillBadge("PHASE 4 MODULE", BadgeTone.INFO)
                        Text(
                            text = if (isHindi) {
                                "विस्तृत परीक्षा अंक, विषयवार ग्रेड और रिपोर्ट कार्ड चरण 4 (Examinations) में सक्रिय होंगे। शैक्षणिक वर्ष नामांकन व पदोन्नति रिकॉर्ड यहाँ सुरक्षित हैं।"
                            } else {
                                "Subject-wise marksheets, exam schedules, and report cards activate in Phase 4 (Examinations). Current enrollment (${student.className}-${student.section}) and annual promotion history are tracked in the Academic tab."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                StudentProfileTab.DOCUMENTS -> {
                    ProfileSectionCard(title = if (isHindi) "छात्र दस्तावेज़ (${studentDocs.size})" else "Student Documents (${studentDocs.size})") {
                        if (canEdit) {
                            OutlinedButton(
                                onClick = { showUploadDocDialog = true },
                                modifier = Modifier.testTag("student_upload_doc_button")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isHindi) "दस्तावेज़ अपलोड करें" else "Upload Document")
                            }
                        }
                        if (studentDocs.isEmpty()) {
                            Text("No documents uploaded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            studentDocs.forEach { doc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(doc.fileName, fontWeight = FontWeight.SemiBold)
                                            Text("${doc.category} • By ${doc.uploadedByName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (doc.restrictedAccess) {
                                        StatusPillBadge("RESTRICTED", BadgeTone.DANGER)
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }

                StudentProfileTab.ACTIVITY -> {
                    ProfileSectionCard(title = if (isHindi) "छात्र गतिविधि इतिहास" else "Student Activity Timeline") {
                        studentTransfers.forEach { tr ->
                            ProfileRow("Transfer (${tr.transferDate})", "${tr.previousClass}-${tr.previousSection} -> ${tr.newClass}-${tr.newSection} by ${tr.authorizedByName}")
                        }
                        studentPromotions.forEach { pr ->
                            ProfileRow("Promotion (${pr.promotionDate})", "To ${pr.toClass}-${pr.toSection} (${pr.toAcademicYearName}) by ${pr.promotedByName}")
                        }
                        idCards.filter { it.personId == student.id }.forEach { card ->
                            ProfileRow("ID Card Issued", "${card.cardSerial} (${card.academicYear}) by ${card.issuedByName}")
                        }
                        if (studentTransfers.isEmpty() && studentPromotions.isEmpty() && idCards.none { it.personId == student.id }) {
                            Text("Admission record created (${student.admissionDate.ifBlank { todayDateKey }}).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    if (showEditDialog && canEdit) {
        StudentRegistrationDialog(
            isHindi = isHindi,
            school = school,
            todayDateKey = todayDateKey,
            existingStudents = allStudents,
            academicYears = academicYears.filter { !it.archived },
            classes = classes.filter { !it.archived },
            sections = sections.filter { !it.archived },
            editingStudent = student,
            canEditMedical = canEditMedical,
            onDismiss = { showEditDialog = false },
            onSubmit = { admNo, name, pName, pUri, dob, gender, bg, nat, addr, pin, admDate, ayId, ayName, cId, cName, sId, sName, roll, prevSch, prevCls, father, mother, guardian, pPhone, secPhone, pEmail, rel, gAddr, emerg, medAllergies, medCond, medInstr ->
                onSaveStudentEdit(
                    student, admNo, name, pName, pUri, dob, gender, bg, nat, addr, pin, admDate,
                    ayId, ayName, cId, cName, sId, sName, roll, prevSch, prevCls, father, mother, guardian,
                    pPhone, secPhone, pEmail, rel, gAddr, emerg, medAllergies, medCond, medInstr
                )
                showEditDialog = false
            }
        )
    }

    if (showTransferDialog && canArchiveTransfer) {
        TransferStudentDialog(
            isHindi = isHindi,
            student = student,
            classes = classes.filter { !it.archived },
            sections = sections.filter { !it.archived },
            onDismiss = { showTransferDialog = false },
            onConfirm = { newCId, newCName, newSId, newSName, newRoll, type, reason, transOut ->
                onTransferStudent(student, newCId, newCName, newSId, newSName, newRoll, type, reason, transOut)
                showTransferDialog = false
            }
        )
    }

    if (showArchiveDialog && canArchiveTransfer) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text(if (student.archived) "Restore Student Record" else "Archive Student Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (student.archived) "Restore ${student.fullName} to ACTIVE status?"
                        else "Archiving ${student.fullName} marks them INACTIVE/ARCHIVED while strictly preserving attendance, fee receipts, enrollments, and transfer history."
                    )
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason / Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onArchiveOrRestore(student, !student.archived, reason)
                    showArchiveDialog = false
                }) { Text(if (student.archived) "Restore" else "Archive") }
            },
            dismissButton = { TextButton(onClick = { showArchiveDialog = false }) { Text("Cancel") } }
        )
    }

    if (showMedicalDialog && canEditMedical) {
        var allergies by remember { mutableStateOf(medicalNote?.allergies.orEmpty()) }
        var conditions by remember { mutableStateOf(medicalNote?.conditions.orEmpty()) }
        var instructions by remember { mutableStateOf(medicalNote?.emergencyInstructions.orEmpty()) }
        var doctorContact by remember { mutableStateOf(medicalNote?.doctorContact ?: student.emergencyContact) }
        AlertDialog(
            onDismissRequest = { showMedicalDialog = false },
            title = { Text("Restricted Medical Notes") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(allergies, { allergies = it }, label = { Text("Allergies") })
                    OutlinedTextField(conditions, { conditions = it }, label = { Text("Medical Conditions") })
                    OutlinedTextField(instructions, { instructions = it }, label = { Text("Emergency Instructions") }, minLines = 2)
                    OutlinedTextField(doctorContact, { doctorContact = it }, label = { Text("Doctor / Emergency Phone") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveMedicalNote(student, allergies, conditions, instructions, doctorContact)
                    showMedicalDialog = false
                }) { Text("Save Notes") }
            },
            dismissButton = { TextButton(onClick = { showMedicalDialog = false }) { Text("Cancel") } }
        )
    }

    if (showLinkParentDialog && canLinkParent) {
        LinkParentStudentDialog(
            isHindi = isHindi,
            students = listOf(student),
            existingLinks = parentLinks,
            initialStudent = student,
            onDismiss = { showLinkParentDialog = false },
            onConfirm = { stu, name, phone, email, secName, secPhone, pUid, rel, isPrim, verNow ->
                onLinkParentToStudent(stu, name, phone, email, secName, secPhone, pUid, rel, isPrim, verNow)
                showLinkParentDialog = false
            }
        )
    }

    if (showUploadDocDialog && canEdit) {
        UploadPersonDocumentDialog(
            isHindi = isHindi,
            ownerName = student.fullName,
            allowRestricted = canRestrictedDocs,
            categories = listOf("Birth Certificate", "Transfer Certificate", "ID Proof / Aadhaar", "Previous Marksheet", "Medical Record"),
            onDismiss = { showUploadDocDialog = false },
            onUpload = { cat, fileName, uri, restricted ->
                onUploadDocument(student.id, student.fullName, cat, fileName, uri, restricted, student.parentUids)
                showUploadDocDialog = false
            }
        )
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeader(title = title)
            content()
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.45f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.55f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransferStudentDialog(
    isHindi: Boolean,
    student: Student,
    classes: List<SchoolClass>,
    sections: List<ClassSection>,
    onDismiss: () -> Unit,
    onConfirm: (
        newClassId: String,
        newClassName: String,
        newSectionId: String,
        newSectionName: String,
        newRollNumber: Long,
        transferType: String,
        reason: String,
        markAsTransferredOut: Boolean
    ) -> Unit
) {
    var newClassId by remember { mutableStateOf(student.classId) }
    var newClassName by remember { mutableStateOf(student.className) }
    var newSectionId by remember { mutableStateOf(student.sectionId) }
    var newSectionName by remember { mutableStateOf(student.section) }
    var newRollText by remember { mutableStateOf(student.rollNumber.toString()) }
    var transferType by remember { mutableStateOf("SECTION_TRANSFER") }
    var reason by remember { mutableStateOf("") }
    var transferredOut by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHindi) "छात्र स्थानांतरण / वर्ग बदलें" else "Transfer Student / Change Section") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Current: ${student.className}-${student.section} (Roll #${student.rollNumber})", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SECTION_TRANSFER", "CLASS_CHANGE", "SCHOOL_TRANSFER_OUT").forEach { t ->
                        FilterChip(
                            selected = transferType == t,
                            onClick = {
                                transferType = t
                                transferredOut = (t == "SCHOOL_TRANSFER_OUT")
                            },
                            label = { Text(t.replace('_', ' ')) }
                        )
                    }
                }
                if (classes.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { cls ->
                            FilterChip(
                                selected = newClassName == cls.name,
                                onClick = {
                                    newClassId = cls.id
                                    newClassName = cls.name
                                },
                                label = { Text(cls.name) }
                            )
                        }
                    }
                }
                val matchingSections = sections.filter { it.classId == newClassId || it.className == newClassName }
                if (matchingSections.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingSections.forEach { sec ->
                            FilterChip(
                                selected = newSectionName.equals(sec.name, ignoreCase = true),
                                onClick = {
                                    newSectionId = sec.id
                                    newSectionName = sec.name
                                },
                                label = { Text("Sec ${sec.name}") }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newClassName, { newClassName = it }, label = { Text("New Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(newSectionName, { newSectionName = it }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.weight(0.55f))
                    OutlinedTextField(
                        newRollText,
                        { newRollText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Roll") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                OutlinedTextField(reason, { reason = it }, label = { Text("Transfer Reason*") }, minLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = transferredOut, onCheckedChange = { transferredOut = it })
                    Text("Mark Student as Transferred Out (Archived)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newClassName.isNotBlank() && newSectionName.isNotBlank()) {
                        onConfirm(
                            newClassId,
                            newClassName,
                            newSectionId,
                            newSectionName,
                            newRollText.toLongOrNull() ?: student.rollNumber,
                            transferType,
                            reason.ifBlank { "Administrative section/class assignment" },
                            transferredOut
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_transfer_student_button")
            ) { Text("Confirm Transfer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadPersonDocumentDialog(
    isHindi: Boolean,
    ownerName: String,
    allowRestricted: Boolean,
    categories: List<String>,
    onDismiss: () -> Unit,
    onUpload: (category: String, fileName: String, fileUri: String?, restricted: Boolean) -> Unit
) {
    var category by remember { mutableStateOf(categories.first()) }
    var fileName by remember { mutableStateOf("") }
    var fileUri by remember { mutableStateOf<String?>(null) }
    var restricted by remember { mutableStateOf(false) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            fileUri = uri.toString()
            if (fileName.isBlank()) {
                fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "document.pdf"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHindi) "दस्तावेज़ अपलोड करें ($ownerName)" else "Upload Document ($ownerName)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedButton(
                    onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) }
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (fileUri == null) "Select File (PDF/Image)" else "File Selected")
                }
                OutlinedTextField(fileName, { fileName = it }, label = { Text("Document Title / Filename*") }, singleLine = true)
                if (allowRestricted) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = restricted, onCheckedChange = { restricted = it })
                        Text("Restricted Access (Admin / Principal Only)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fileName.trim().isNotEmpty()) {
                        onUpload(category, fileName, fileUri, restricted)
                    }
                },
                modifier = Modifier.testTag("confirm_upload_document_button")
            ) { Text("Upload") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
