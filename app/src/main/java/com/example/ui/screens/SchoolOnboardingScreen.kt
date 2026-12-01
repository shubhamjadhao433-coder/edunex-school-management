package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilePresent
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BillingCycle
import com.example.data.model.InstitutionType
import com.example.data.model.SubscriptionPlanConfig
import com.example.data.model.UserRole
import com.example.localization.LocalAppStrings
import com.example.ui.components.formatInr

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolOnboardingScreen(
    isHindi: Boolean,
    isSuperAdminAccount: Boolean,
    isBusy: Boolean,
    defaultEmail: String,
    subscriptionPlans: List<SubscriptionPlanConfig>,
    onRegisterSchool: (
        institutionType: InstitutionType,
        schoolName: String,
        schoolLogoName: String?,
        schoolType: String,
        registrationNumber: String,
        affiliationBoard: String,
        studentStrength: Long,
        address: String,
        district: String,
        city: String,
        state: String,
        pinCode: String,
        principalName: String,
        authorizedAdminName: String,
        contactPhone: String,
        contactEmail: String,
        website: String,
        recognitionDetails: String,
        verificationDocName: String,
        dpdpConsentAccepted: Boolean,
        selectedPlan: SubscriptionPlanConfig?,
        billingCycle: BillingCycle
    ) -> Unit,
    onJoinSchool: (code: String, role: UserRole) -> Unit,
    onOpenSuperAdmin: (() -> Unit)? = null,
    initialModeIndex: Int = 0,
    prefillSchoolName: String = "",
    prefillPrincipalName: String = "",
    prefillInstitutionType: InstitutionType = InstitutionType.SCHOOL
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var modeIndex by remember { mutableStateOf(initialModeIndex) } // 0 = Register, 1 = Join
    var institutionType by remember { mutableStateOf(prefillInstitutionType) }
    var schoolName by remember { mutableStateOf(prefillSchoolName) }
    var schoolType by remember {
        mutableStateOf(if (prefillInstitutionType == InstitutionType.COLLEGE) "Degree College" else "K-12")
    }
    var regNo by remember { mutableStateOf("") }
    var board by remember {
        mutableStateOf(if (prefillInstitutionType == InstitutionType.COLLEGE) "UGC" else "CBSE")
    }
    var strengthText by remember { mutableStateOf("450") }
    var address by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("") }
    var principalName by remember { mutableStateOf(prefillPrincipalName) }
    var authorizedAdminName by remember { mutableStateOf(prefillPrincipalName) }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf(defaultEmail) }
    var website by remember { mutableStateOf("") }
    var recognitionDetails by remember { mutableStateOf("") }
    var billingCycle by remember { mutableStateOf(BillingCycle.MONTHLY) }
    var selectedPlanId by remember { mutableStateOf<String?>(null) }
    var dpdpConsent by remember { mutableStateOf(false) }

    var pickedLogoUri by remember { mutableStateOf<Uri?>(null) }
    var pickedLogoName by remember { mutableStateOf<String?>(null) }
    var pickedDocUri by remember { mutableStateOf<Uri?>(null) }
    var pickedDocName by remember { mutableStateOf("affiliation_certificate.jpg") }
    var formError by remember { mutableStateOf<String?>(null) }

    var joinCode by remember { mutableStateOf("") }
    var joinRole by remember { mutableStateOf(UserRole.TEACHER) }

    LaunchedEffect(initialModeIndex, prefillSchoolName, prefillPrincipalName, prefillInstitutionType) {
        modeIndex = initialModeIndex
        institutionType = prefillInstitutionType
        if (prefillInstitutionType == InstitutionType.COLLEGE) {
            if (schoolType == "K-12") schoolType = "Degree College"
            if (board == "CBSE") board = "UGC"
        }
        if (prefillSchoolName.isNotBlank() && schoolName.isBlank()) {
            schoolName = prefillSchoolName
        }
        if (prefillPrincipalName.isNotBlank() && principalName.isBlank()) {
            principalName = prefillPrincipalName
            if (authorizedAdminName.isBlank()) authorizedAdminName = prefillPrincipalName
        }
    }

    val activePlans = remember(subscriptionPlans) {
        subscriptionPlans.filter { it.active }
    }

    LaunchedEffect(activePlans) {
        if (selectedPlanId == null && activePlans.isNotEmpty()) {
            selectedPlanId = activePlans.first().id
        } else if (selectedPlanId != null && activePlans.none { it.id == selectedPlanId }) {
            selectedPlanId = activePlans.firstOrNull()?.id
        }
    }

    fun resolveDisplayName(uri: Uri, fallback: String): String {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        val name = cursor?.use {
            val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (it.moveToFirst() && idx >= 0) it.getString(idx) else null
        }
        return (name ?: fallback).take(120)
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedLogoUri = uri
            pickedLogoName = resolveDisplayName(uri, "school_logo.jpg")
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedDocUri = uri
            pickedDocName = resolveDisplayName(uri, "verification_document.jpg")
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
            modifier = Modifier.widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.onboardingTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.onboardingSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isSuperAdminAccount && onOpenSuperAdmin != null) {
                OutlinedButton(
                    onClick = onOpenSuperAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_super_admin_button")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = strings.openSuperAdmin)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.openSuperAdmin)
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = modeIndex == 0,
                    onClick = { modeIndex = 0; formError = null },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text(strings.registerNewSchool)
                }
                SegmentedButton(
                    selected = modeIndex == 1,
                    onClick = { modeIndex = 1; formError = null },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text(strings.joinWithCode)
                }
            }

            if (formError != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = formError ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (modeIndex == 0) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Zero-permission Photo Picker for optional school logo
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        logoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (pickedLogoUri != null) {
                                    AsyncImage(
                                        model = pickedLogoUri,
                                        contentDescription = strings.pickSchoolLogo,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Image,
                                        contentDescription = strings.pickSchoolLogo,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.pickSchoolLogo, style = MaterialTheme.typography.titleSmall)
                                    if (!pickedLogoName.isNullOrBlank()) {
                                        Text(
                                            text = "${strings.selectedDocLabel}: $pickedLogoName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (isHindi) "संस्थान का प्रकार" else "Institution Category",
                            style = MaterialTheme.typography.labelLarge
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = institutionType == InstitutionType.SCHOOL,
                                onClick = {
                                    institutionType = InstitutionType.SCHOOL
                                    if (schoolType !in listOf("K-12", "Primary", "Secondary", "Senior Secondary", "Pre-School")) {
                                        schoolType = "K-12"
                                    }
                                    if (board !in listOf("CBSE", "ICSE", "State Board", "IB", "NIOS")) {
                                        board = "CBSE"
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                modifier = Modifier.testTag("onboarding_type_school")
                            ) {
                                Text(strings.registerInstitutionSchoolBtn)
                            }
                            SegmentedButton(
                                selected = institutionType == InstitutionType.COLLEGE,
                                onClick = {
                                    institutionType = InstitutionType.COLLEGE
                                    if (schoolType !in listOf("Degree College", "Engineering", "Medical", "Polytechnic", "University Campus")) {
                                        schoolType = "Degree College"
                                    }
                                    if (board !in listOf("UGC", "AICTE", "NAAC Accredited", "State University", "Autonomous")) {
                                        board = "UGC"
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                modifier = Modifier.testTag("onboarding_type_college")
                            ) {
                                Text(strings.registerInstitutionCollegeBtn)
                            }
                        }

                        OutlinedTextField(
                            value = schoolName,
                            onValueChange = { schoolName = it },
                            label = {
                                Text(
                                    if (institutionType == InstitutionType.COLLEGE) {
                                        if (isHindi) "कॉलेज / विश्वविद्यालय का नाम" else "College / Institution Name"
                                    } else {
                                        strings.schoolName
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_school_name")
                        )

                        Text(text = strings.schoolTypeLabel, style = MaterialTheme.typography.labelLarge)
                        val typeOptions = if (institutionType == InstitutionType.COLLEGE) {
                            listOf("Degree College", "Engineering", "Medical", "Polytechnic", "University Campus")
                        } else {
                            listOf("K-12", "Primary", "Secondary", "Senior Secondary", "Pre-School")
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            typeOptions.forEach { option ->
                                FilterChip(
                                    selected = schoolType == option,
                                    onClick = { schoolType = option },
                                    label = { Text(option) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = regNo,
                                onValueChange = { regNo = it },
                                label = { Text(strings.registrationNumber) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("input_reg_number")
                            )
                            OutlinedTextField(
                                value = strengthText,
                                onValueChange = { strengthText = it.filter { ch -> ch.isDigit() } },
                                label = { Text(strings.studentStrengthLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = if (institutionType == InstitutionType.COLLEGE) {
                                if (isHindi) "संबद्धता / विश्वविद्यालय / मान्यता" else "University / Accreditation / Regulatory Body"
                            } else {
                                strings.affiliationBoard
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                        val boardOptions = if (institutionType == InstitutionType.COLLEGE) {
                            listOf("UGC", "AICTE", "NAAC Accredited", "State University", "Autonomous")
                        } else {
                            listOf("CBSE", "ICSE", "State Board", "IB", "NIOS")
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            boardOptions.forEach { option ->
                                FilterChip(
                                    selected = board == option,
                                    onClick = { board = option },
                                    label = { Text(option) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text(strings.address) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = district,
                                onValueChange = { district = it },
                                label = { Text(strings.district) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text(strings.city) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state,
                                onValueChange = { state = it },
                                label = { Text(strings.state) },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = pinCode,
                                onValueChange = { pinCode = it.filter { ch -> ch.isDigit() }.take(6) },
                                label = { Text(strings.pinCode) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.8f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = principalName,
                                onValueChange = { principalName = it },
                                label = {
                                    Text(
                                        if (institutionType == InstitutionType.COLLEGE) {
                                            if (isHindi) "प्रधानाचार्य / डीन का नाम" else "Principal / Dean Name"
                                        } else {
                                            strings.principalName
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = authorizedAdminName,
                                onValueChange = { authorizedAdminName = it },
                                label = { Text(if (isHindi) "अधिकृत एडमिन का नाम" else "Authorized Admin Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = { contactPhone = it },
                                label = { Text(strings.contactPhone) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = contactEmail,
                                onValueChange = { contactEmail = it },
                                label = { Text(strings.contactEmail) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = website,
                                onValueChange = { website = it },
                                label = { Text(if (isHindi) "वेबसाइट (वैकल्पिक)" else "Official Website (Optional)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = recognitionDetails,
                                onValueChange = { recognitionDetails = it },
                                label = { Text(if (isHindi) "मान्यता विवरण (वैकल्पिक)" else "Recognition Details (Optional)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Zero-permission Photo Picker for verification document
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        docPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (pickedDocUri != null) {
                                    AsyncImage(
                                        model = pickedDocUri,
                                        contentDescription = strings.selectedDocLabel,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.UploadFile,
                                        contentDescription = strings.uploadVerificationDoc,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.uploadVerificationDoc,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${strings.selectedDocLabel}: $pickedDocName",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.FilePresent,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        Text(
                            text = strings.selectBillingCycle,
                            style = MaterialTheme.typography.labelLarge
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            BillingCycle.entries.forEachIndexed { index, cycle ->
                                SegmentedButton(
                                    selected = billingCycle == cycle,
                                    onClick = { billingCycle = cycle },
                                    shape = SegmentedButtonDefaults.itemShape(index, BillingCycle.entries.size)
                                ) {
                                    Text(cycle.label(isHindi))
                                }
                            }
                        }

                        Text(
                            text = strings.selectSubscriptionPlan,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        if (activePlans.isEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.noPlansConfiguredNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                activePlans.forEach { plan ->
                                    val isSelected = selectedPlanId == plan.id
                                    val cyclePrice = plan.priceForCycle(billingCycle)
                                    val cycleSuffix = if (billingCycle == BillingCycle.ANNUAL) {
                                        if (isHindi) "/ वर्ष" else "/ yr"
                                    } else {
                                        if (isHindi) "/ माह" else "/ mo"
                                    }
                                    Surface(
                                        onClick = { selectedPlanId = plan.id },
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isHindi) plan.nameHi else plan.nameEn,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (isHindi) plan.featuresSummaryHi else plan.featuresSummaryEn,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${formatInr(cyclePrice)} $cycleSuffix",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (isSelected) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // DPDP Act 2023 Compliance Consent
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dpdpConsent = !dpdpConsent }
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = dpdpConsent,
                                    onCheckedChange = { dpdpConsent = it },
                                    modifier = Modifier.testTag("dpdp_consent_checkbox")
                                )
                                Text(
                                    text = strings.dpdpConsentLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val strength = strengthText.toLongOrNull() ?: 0L
                                val chosenPlan = activePlans.firstOrNull { it.id == selectedPlanId }
                                if (schoolName.trim().length < 2 || regNo.trim().length < 2 ||
                                    address.trim().length < 3 || district.trim().length < 2 ||
                                    state.trim().length < 2 || pinCode.trim().length < 4 ||
                                    principalName.trim().length < 2 || contactPhone.trim().length < 7 ||
                                    contactEmail.trim().length < 3 || strength < 1L
                                ) {
                                    formError = if (isHindi) "कृपया संस्थान के सभी आवश्यक विवरण भरें।" else "Please complete all required institution registration fields."
                                } else if (!dpdpConsent) {
                                    formError = if (isHindi) "कृपया आगे बढ़ने के लिए DPDP डेटा सहमति स्वीकार करें।" else "Please accept DPDP Act 2023 data processing consent to proceed."
                                } else {
                                    formError = null
                                    onRegisterSchool(
                                        institutionType,
                                        schoolName,
                                        pickedLogoName,
                                        schoolType,
                                        regNo,
                                        board,
                                        strength,
                                        address,
                                        district,
                                        city.ifBlank { district },
                                        state,
                                        pinCode,
                                        principalName,
                                        authorizedAdminName.ifBlank { principalName },
                                        contactPhone,
                                        contactEmail,
                                        website,
                                        recognitionDetails,
                                        pickedDocName,
                                        dpdpConsent,
                                        chosenPlan,
                                        billingCycle
                                    )
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_school_registration")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text(strings.submitRegistration)
                            }
                        }
                    }
                }
            } else {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it.uppercase() },
                            label = { Text(strings.enterJoinCode) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_join_code")
                        )
                        Text(
                            text = strings.roleLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                UserRole.SCHOOL_ADMIN,
                                UserRole.COLLEGE_ADMIN,
                                UserRole.PRINCIPAL,
                                UserRole.TEACHER,
                                UserRole.ACCOUNTANT,
                                UserRole.PARENT,
                                UserRole.STUDENT
                            ).forEach { role ->
                                FilterChip(
                                    selected = joinRole == role,
                                    onClick = { joinRole = role },
                                    label = { Text(role.label(isHindi)) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (joinCode.trim().length < 4) {
                                    formError = if (isHindi) "मान्य कैंपस कोड दर्ज करें।" else "Enter a valid institution join code."
                                } else {
                                    formError = null
                                    onJoinSchool(joinCode.trim(), joinRole)
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("join_school_button")
                        ) {
                            Text(strings.joinSchoolBtn)
                        }
                    }
                }
            }
        }
    }
}
