package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BillingCycle
import com.example.data.model.School
import com.example.data.model.SchoolNavSection
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.SubscriptionStatus
import com.example.data.model.VerificationStatus
import com.example.localization.LocalAppStrings
import com.example.ui.components.BadgeTone
import com.example.ui.components.ComingSoonModuleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatInr
import com.example.ui.components.verificationBadgeLabel
import com.example.ui.components.verificationBadgeTone
import com.example.ui.theme.AmberWarning

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) {
                val name = cursor.getString(idx)
                if (!name.isNullOrBlank()) return name
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "document.jpg"
}

@Composable
fun SchoolProfileScreen(
    isHindi: Boolean,
    school: School,
    isBusy: Boolean,
    canEdit: Boolean,
    onSaveProfileAndSettings: (
        schoolName: String,
        schoolLogoName: String?,
        schoolType: String,
        studentStrength: Long,
        address: String,
        district: String,
        city: String,
        state: String,
        pinCode: String,
        principalName: String,
        contactPhone: String,
        contactEmail: String,
        academicYear: String,
        workingDays: String,
        timeZone: String,
        notificationsEnabled: Boolean
    ) -> Unit,
    onResubmitVerificationInfo: (docName: String) -> Unit,
    onResubmitFullApplication: (
        schoolName: String,
        affiliationBoard: String,
        recognitionDetails: String,
        authorizedAdminName: String,
        website: String,
        address: String,
        district: String,
        state: String,
        pinCode: String,
        principalName: String,
        contactPhone: String,
        contactEmail: String,
        verificationDocName: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val vStatus = VerificationStatus.fromRaw(school.verificationStatus)

    var name by remember(school.id) { mutableStateOf(school.schoolName) }
    var logoName by remember(school.id) { mutableStateOf(school.schoolLogoName) }
    var schoolType by remember(school.id) { mutableStateOf(school.schoolType) }
    var strength by remember(school.id) { mutableStateOf(school.studentStrength.toString()) }
    var address by remember(school.id) { mutableStateOf(school.address) }
    var district by remember(school.id) { mutableStateOf(school.district) }
    var city by remember(school.id) { mutableStateOf(school.city) }
    var state by remember(school.id) { mutableStateOf(school.state) }
    var pin by remember(school.id) { mutableStateOf(school.pinCode) }
    var principal by remember(school.id) { mutableStateOf(school.principalName) }
    var authorizedAdmin by remember(school.id) { mutableStateOf(school.authorizedAdminName.ifBlank { school.principalName }) }
    var website by remember(school.id) { mutableStateOf(school.website) }
    var board by remember(school.id) { mutableStateOf(school.affiliationBoard) }
    var recognition by remember(school.id) { mutableStateOf(school.recognitionDetails) }
    var phone by remember(school.id) { mutableStateOf(school.contactPhone) }
    var email by remember(school.id) { mutableStateOf(school.contactEmail) }
    var updatedDocName by remember(school.id) { mutableStateOf(school.verificationDocName) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logoName = resolveDisplayName(context, uri)
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) updatedDocName = resolveDisplayName(context, uri)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 860.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionHeader(title = strings.schoolProfileTitle)

            // Verification Status & Locked Fields Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(if (isHindi) "लॉक किए गए सत्यापन विवरण" else "Verified & Locked Identity Fields", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        StatusPillBadge(verificationBadgeLabel(vStatus, strings), verificationBadgeTone(vStatus))
                    }
                    Text("${strings.institutionTypeLabel}: ${school.institutionType} • ${school.institutionCode.ifBlank { school.joinCode }}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("${strings.registrationNumber}: ${school.registrationNumber}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${strings.affiliationBoard}: ${school.affiliationBoard}", style = MaterialTheme.typography.bodyMedium)
                    if (school.recognitionDetails.isNotBlank()) {
                        Text("Recognition: ${school.recognitionDetails}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (school.authorizedAdminName.isNotBlank() || school.website.isNotBlank()) {
                        Text("Admin: ${school.authorizedAdminName.ifBlank { school.principalName }} • Web: ${school.website.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${strings.joinCodeShareLabel}: ${school.joinCode}", style = MaterialTheme.typography.bodySmall)
                    Text(strings.lockedFieldsNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if ((vStatus == VerificationStatus.MORE_INFO_REQUIRED || vStatus == VerificationStatus.REJECTED) && canEdit) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = AmberWarning.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, AmberWarning)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = AmberWarning)
                            Text(
                                text = if (vStatus == VerificationStatus.REJECTED) {
                                    if (isHindi) "अस्वीकृत आवेदन — सुधार कर पुनः सबमिट करें" else "Application Rejected — Edit & Resubmit"
                                } else strings.verificationMoreInfoBadge,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = school.rejectionReason?.takeIf { it.isNotBlank() }
                                ?: school.infoRequestMessage
                                ?: "Please review your details, upload an updated verification document, and resubmit.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(board, { board = it }, label = { Text(strings.affiliationBoard) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(recognition, { recognition = it }, label = { Text(if (isHindi) "मान्यता विवरण" else "Recognition Details") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(authorizedAdmin, { authorizedAdmin = it }, label = { Text(if (isHindi) "अधिकृत व्यवस्थापक" else "Authorized Admin") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(website, { website = it }, label = { Text(if (isHindi) "वेबसाइट" else "Website") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Text("${strings.selectedDocLabel}: $updatedDocName", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { docPicker.launch("*/*") }) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.uploadVerificationDoc)
                            }
                            Button(
                                enabled = !isBusy && updatedDocName.isNotBlank(),
                                onClick = {
                                    onResubmitFullApplication(
                                        name, board, recognition, authorizedAdmin, website,
                                        address, district, state, pin, principal, phone, email, updatedDocName
                                    )
                                },
                                modifier = Modifier.testTag("resubmit_application_btn")
                            ) {
                                Text(strings.resubmitInfoBtn)
                            }
                        }
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = canEdit,
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pickSchoolLogo)
                        }
                        if (!logoName.isNullOrBlank()) {
                            Text(logoName!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    OutlinedTextField(name, { name = it }, enabled = canEdit, label = { Text(strings.schoolName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(schoolType, { schoolType = it }, enabled = canEdit, label = { Text(strings.schoolTypeLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(strength, { strength = it.filter(Char::isDigit) }, enabled = canEdit, label = { Text(strings.studentStrengthLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(principal, { principal = it }, enabled = canEdit, label = { Text(strings.principalName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(phone, { phone = it }, enabled = canEdit, label = { Text(strings.contactPhone) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(email, { email = it }, enabled = canEdit, label = { Text(strings.contactEmail) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(address, { address = it }, enabled = canEdit, label = { Text(strings.address) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(district, { district = it }, enabled = canEdit, label = { Text(strings.district) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(city, { city = it }, enabled = canEdit, label = { Text(strings.city) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(state, { state = it }, enabled = canEdit, label = { Text(strings.state) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(pin, { pin = it.filter(Char::isDigit) }, enabled = canEdit, label = { Text(strings.pinCode) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    if (canEdit) {
                        Button(
                            enabled = !isBusy,
                            onClick = {
                                onSaveProfileAndSettings(
                                    name, logoName, schoolType, strength.toLongOrNull() ?: school.studentStrength,
                                    address, district, city, state, pin, principal, phone, email,
                                    school.academicYear, school.workingDays, school.timeZone, school.notificationsEnabled
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_school_profile_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.saveSettingsBtn)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolSettingsScreen(
    isHindi: Boolean,
    darkMode: Boolean,
    school: School,
    isBusy: Boolean,
    canEdit: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSaveSettings: (
        academicYear: String,
        workingDays: String,
        timeZone: String,
        notificationsEnabled: Boolean,
        address: String,
        contactPhone: String,
        contactEmail: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var academicYear by remember(school.id) { mutableStateOf(school.academicYear.ifBlank { "2026-27" }) }
    var workingDays by remember(school.id) { mutableStateOf(school.workingDays.ifBlank { "Mon-Sat" }) }
    var timeZone by remember(school.id) { mutableStateOf(school.timeZone.ifBlank { "Asia/Kolkata" }) }
    var notificationsEnabled by remember(school.id) { mutableStateOf(school.notificationsEnabled) }
    var address by remember(school.id) { mutableStateOf(school.address) }
    var phone by remember(school.id) { mutableStateOf(school.contactPhone) }
    var email by remember(school.id) { mutableStateOf(school.contactEmail) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 860.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionHeader(title = strings.schoolSettingsTitle)

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(academicYear, { academicYear = it }, enabled = canEdit, label = { Text(strings.academicYearLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Text(strings.workingDaysLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Mon-Sat", "Mon-Fri", "Mon-Sat (2nd Sat Off)").forEach { option ->
                            FilterChip(
                                enabled = canEdit,
                                selected = workingDays == option,
                                onClick = { workingDays = option },
                                label = { Text(option) }
                            )
                        }
                    }

                    OutlinedTextField(timeZone, { timeZone = it }, enabled = canEdit, label = { Text(strings.timeZoneLabel) }, leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, enabled = canEdit, label = { Text(strings.address) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(phone, { phone = it }, enabled = canEdit, label = { Text(strings.contactPhone) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(email, { email = it }, enabled = canEdit, label = { Text(strings.contactEmail) }, singleLine = true, modifier = Modifier.weight(1f))
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Notifications, contentDescription = null)
                            Text(strings.notificationsPrefLabel, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = notificationsEnabled, enabled = canEdit, onCheckedChange = { notificationsEnabled = it })
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = onToggleLanguage) { Text(if (isHindi) "English" else "हिन्दी") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.themeLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = darkMode, onCheckedChange = { onToggleDarkMode() })
                    }

                    if (canEdit) {
                        Button(
                            enabled = !isBusy,
                            onClick = { onSaveSettings(academicYear, workingDays, timeZone, notificationsEnabled, address, phone, email) },
                            modifier = Modifier.fillMaxWidth().testTag("save_school_settings_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.saveSettingsBtn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolSubscriptionScreen(
    isHindi: Boolean,
    school: School,
    plans: List<SubscriptionPlanConfig>,
    studentCount: Int,
    teacherCount: Int,
    onRaiseSupportTicket: () -> Unit
) {
    val strings = LocalAppStrings.current
    val subStatus = SubscriptionStatus.fromRaw(school.subscriptionStatus)
    val cycle = BillingCycle.fromRaw(school.billingCycle)
    val matchedPlan = plans.firstOrNull { it.id == school.subscriptionPlanId || it.code == school.subscriptionPlan }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 860.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionHeader(title = strings.schoolSubscriptionTitle)

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Subscriptions, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(school.subscriptionPlan, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        StatusPillBadge(
                            label = subStatus.name,
                            tone = when (subStatus) {
                                SubscriptionStatus.ACTIVE -> BadgeTone.SUCCESS
                                SubscriptionStatus.TRIAL -> BadgeTone.WARNING
                                SubscriptionStatus.EXPIRED -> BadgeTone.DANGER
                            }
                        )
                    }
                    Text("${strings.selectBillingCycle}: ${cycle.label(isHindi)} • ${formatInr(school.monthlyPriceInr)}/mo", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    if (matchedPlan != null) {
                        Text(if (isHindi) matchedPlan.featuresSummaryHi else matchedPlan.featuresSummaryEn, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (isHindi) "सीमा: ${matchedPlan.maxStudents} छात्र (वर्तमान $studentCount) • ${matchedPlan.maxStaff} स्टाफ (वर्तमान $teacherCount)"
                            else "Capacity: ${matchedPlan.maxStudents} students (used $studentCount) • ${matchedPlan.maxStaff} staff (used $teacherCount)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("Current usage: $studentCount students • $teacherCount teachers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                        Text(
                            text = if (isHindi) "प्लान अपग्रेड या बिलिंग सहायता के लिए सपोर्ट टिकट बनाएँ।" else "Contact EduNexOne billing support via Support Ticket to upgrade or renew your campus plan.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedButton(onClick = onRaiseSupportTicket) {
                        Icon(Icons.Filled.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.raiseSupportTicket)
                    }
                }
            }
        }
    }
}

@Composable
fun ComingSoonModuleScreen(
    isHindi: Boolean,
    section: SchoolNavSection,
    icon: ImageVector,
    onBackToDashboard: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.widthIn(max = 620.dp)) {
            ComingSoonModuleCard(
                moduleTitle = section.label(isHindi),
                comingSoonTitle = strings.comingSoonTitle,
                comingSoonDesc = strings.comingSoonDesc,
                icon = icon,
                backLabel = strings.navDashboard,
                onBackToDashboard = onBackToDashboard
            )
        }
    }
}
