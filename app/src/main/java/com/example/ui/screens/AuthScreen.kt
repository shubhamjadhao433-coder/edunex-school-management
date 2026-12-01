package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.model.InstitutionType
import com.example.data.model.PendingAuthAction
import com.example.data.model.SavedSchoolTenant
import com.example.data.model.TenantAuthValidator
import com.example.data.model.UserRole
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    language: AppLanguage,
    darkMode: Boolean,
    savedTenants: List<SavedSchoolTenant> = emptyList(),
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSetPendingAction: (PendingAuthAction) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = language == AppLanguage.HINDI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // 0 = Login, 1 = Register
    var authTabIndex by remember { mutableIntStateOf(0) }

    // Sign In sub-mode: 0 = School/College Portal, 1 = Activate / Sign In with Generated ID
    var signInSubMode by remember { mutableIntStateOf(0) }
    var claimGeneratedId by remember { mutableStateOf("") }
    var claimActivationCode by remember { mutableStateOf("") }
    var claimPortalHint by remember { mutableStateOf("STUDENT") }

    // Sign In tab state
    var signInJoinCode by remember(savedTenants) {
        mutableStateOf(savedTenants.firstOrNull()?.joinCode ?: "")
    }
    var signInRole by remember(savedTenants) {
        mutableStateOf(
            savedTenants.firstOrNull()?.roleName?.let { UserRole.fromRaw(it) } ?: UserRole.SCHOOL_OWNER
        )
    }
    var signInCredentialId by remember(savedTenants) {
        mutableStateOf(savedTenants.firstOrNull()?.credentialId ?: "")
    }

    // Register tab state: 0 = Join Campus, 1 = Register School, 2 = Register College
    var registerSubMode by remember { mutableIntStateOf(0) }
    var regFullName by remember { mutableStateOf("") }
    var regJoinCode by remember { mutableStateOf("") }
    var regRole by remember { mutableStateOf(UserRole.TEACHER) }
    var regCredentialId by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regDpdpConsent by remember { mutableStateOf(false) }

    var newSchoolName by remember { mutableStateOf("") }
    var newPrincipalName by remember { mutableStateOf("") }

    fun launchGoogleAuth(pendingAction: PendingAuthAction) {
        errorMessage = null
        isLoading = true
        onSetPendingAction(pendingAction)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    val signInRoles = remember {
        listOf(
            UserRole.SCHOOL_OWNER,
            UserRole.SCHOOL_ADMIN,
            UserRole.COLLEGE_ADMIN,
            UserRole.PRINCIPAL,
            UserRole.TEACHER,
            UserRole.ACCOUNTANT,
            UserRole.PARENT,
            UserRole.STUDENT
        )
    }

    val registerJoinRoles = remember {
        listOf(
            UserRole.SCHOOL_ADMIN,
            UserRole.COLLEGE_ADMIN,
            UserRole.PRINCIPAL,
            UserRole.TEACHER,
            UserRole.ACCOUNTANT,
            UserRole.PARENT,
            UserRole.STUDENT
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Brand + Language/Theme Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = strings.appName,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("auth_language_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = strings.languageLabel,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isHindi) "EN" else "हिन्दी")
                        }
                        FilledTonalIconButton(
                            onClick = onToggleDarkMode,
                            modifier = Modifier.testTag("auth_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = strings.themeLabel
                            )
                        }
                    }
                }

                // Compact Campus Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_campus),
                        contentDescription = strings.signInTitle,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x330B1120),
                                        Color(0xD90B1120)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Text(
                                text = "Multi-Tenant SaaS • India K-12",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = strings.signInTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = strings.signInSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0),
                            maxLines = 2
                        )
                    }
                }

                // Login vs Register Segmented Control
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = authTabIndex == 0,
                        onClick = {
                            authTabIndex = 0
                            errorMessage = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("auth_tab_login")
                    ) {
                        Text(strings.loginTabLabel)
                    }
                    SegmentedButton(
                        selected = authTabIndex == 1,
                        onClick = {
                            authTabIndex = 1
                            errorMessage = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("auth_tab_register")
                    ) {
                        Text(strings.registerTabLabel)
                    }
                }

                // Main Authentication Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (errorMessage != null) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_error_banner")
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (authTabIndex == 0) {
                            // SIGN IN MODE SWITCH: CAMPUS PORTAL vs GENERATED ID ACTIVATION
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = signInSubMode == 0,
                                    onClick = {
                                        signInSubMode = 0
                                        errorMessage = null
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("auth_signin_subtab_campus")
                                ) {
                                    Text(if (isHindi) "कैंपस लॉगिन" else "Campus Login", maxLines = 1)
                                }
                                SegmentedButton(
                                    selected = signInSubMode == 1,
                                    onClick = {
                                        signInSubMode = 1
                                        errorMessage = null
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("auth_signin_subtab_generated_id")
                                ) {
                                    Text(if (isHindi) "ID सक्रियण" else "Activate ID", maxLines = 1)
                                }
                            }

                            if (signInSubMode == 1) {
                                Text(
                                    text = if (isHindi) "EduNex जनरेटेड ID और सक्रियण कोड से जुड़ें" else "Sign In & Activate with EduNex Generated ID",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isHindi) {
                                        "अपने स्कूल/कॉलेज एडमिन द्वारा दिया गया जनरेटेड ID (जैसे EDU-SCH001-STU-0001) और वन-टाइम कोड दर्ज करें।"
                                    } else {
                                        "Enter the Generated ID (e.g. EDU-SCH001-STU-0001) and 8-character Activation Code issued by your campus admin, then verify via Google Sign-In."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("STUDENT" to (if (isHindi) "छात्र ID" else "Student ID"), "TEACHER" to (if (isHindi) "शिक्षक ID" else "Teacher ID")).forEach { (portal, label) ->
                                        FilterChip(
                                            selected = claimPortalHint == portal,
                                            onClick = { claimPortalHint = portal },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("auth_claim_portal_$portal")
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = claimGeneratedId,
                                    onValueChange = { claimGeneratedId = it.uppercase().replace(" ", "") },
                                    label = { Text(strings.generatedIdLabel) },
                                    placeholder = {
                                        Text(
                                            if (claimPortalHint == "TEACHER") "EDU-INST01-TCH-0001" else "EDU-INST01-STU-0001"
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_claim_generated_id")
                                )
                                OutlinedTextField(
                                    value = claimActivationCode,
                                    onValueChange = { claimActivationCode = it.uppercase().replace(" ", "") },
                                    label = { Text(strings.activationCodeLabel) },
                                    placeholder = { Text("8-CHAR INVITE CODE") },
                                    leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_claim_activation_code")
                                )
                                Button(
                                    onClick = {
                                        val cleanId = claimGeneratedId.trim().uppercase()
                                        val cleanCode = claimActivationCode.trim().uppercase()
                                        if (!cleanId.startsWith("EDU-") || cleanCode.length < 6) {
                                            errorMessage = if (isHindi) {
                                                "कृपया मान्य EduNex जनरेटेड ID और सक्रियण कोड दर्ज करें।"
                                            } else {
                                                "Please enter a valid EduNex Generated ID (EDU-...) and Activation Code."
                                            }
                                        } else {
                                            launchGoogleAuth(
                                                PendingAuthAction.ClaimGeneratedAccount(
                                                    generatedId = cleanId,
                                                    activationCode = cleanCode
                                                )
                                            )
                                        }
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("auth_claim_google_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(strings.signingIn)
                                    } else {
                                        Text(strings.activateWithIdBtn, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            } else {
                                // SIGN IN WITH SCHOOL CREDENTIALS + FIREBASE GOOGLE AUTH
                                Text(
                                    text = strings.signInToSchoolTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                if (savedTenants.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = strings.savedSchoolsQuickPick,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            savedTenants.forEach { tenant ->
                                                val selected = signInJoinCode.equals(tenant.joinCode, ignoreCase = true)
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = {
                                                        signInJoinCode = tenant.joinCode
                                                        signInRole = UserRole.fromRaw(tenant.roleName)
                                                        if (tenant.credentialId.isNotBlank()) {
                                                            signInCredentialId = tenant.credentialId
                                                        }
                                                        errorMessage = null
                                                    },
                                                    label = {
                                                        Text("${tenant.schoolName} (${tenant.joinCode})")
                                                    },
                                                    modifier = Modifier.testTag("saved_tenant_chip_${tenant.joinCode}")
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = signInJoinCode,
                                    onValueChange = { signInJoinCode = TenantAuthValidator.normalizeJoinCode(it) },
                                    label = { Text(strings.schoolJoinCodeLabel) },
                                    placeholder = { Text("e.g. BVM101") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Domain, contentDescription = null)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_signin_school_code")
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = strings.campusRoleLabel,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        signInRoles.forEach { role ->
                                            FilterChip(
                                                selected = signInRole == role,
                                                onClick = { signInRole = role },
                                                label = { Text(role.label(isHindi)) },
                                                modifier = Modifier.testTag("signin_role_chip_${role.name}")
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = signInCredentialId,
                                    onValueChange = { signInCredentialId = it },
                                    label = { Text(strings.campusCredentialIdLabel) },
                                    placeholder = { Text(strings.campusCredentialHint) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Badge, contentDescription = null)
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_signin_credential_id")
                                )

                                Button(
                                    onClick = {
                                        val validationError = TenantAuthValidator.validateSignInCredentials(
                                            joinCode = signInJoinCode,
                                            credentialId = signInCredentialId,
                                            isHindi = isHindi
                                        )
                                        if (validationError != null) {
                                            errorMessage = validationError
                                        } else {
                                            launchGoogleAuth(
                                                PendingAuthAction.SignInToSchool(
                                                    joinCode = TenantAuthValidator.normalizeJoinCode(signInJoinCode),
                                                    role = signInRole,
                                                    credentialId = signInCredentialId.trim()
                                                )
                                            )
                                        }
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("google_signin_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(strings.signingIn)
                                    } else {
                                        Text(
                                            text = strings.continueWithSchoolSignIn,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        launchGoogleAuth(PendingAuthAction.DirectSignIn)
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("direct_google_signin_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Text(strings.signInBrowseSchools)
                                }
                            }
                        } else {
                            // REGISTER TAB: JOIN CAMPUS, REGISTER SCHOOL, OR REGISTER COLLEGE
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = registerSubMode == 0,
                                    onClick = {
                                        registerSubMode = 0
                                        errorMessage = null
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                                    modifier = Modifier.testTag("auth_reg_subtab_join")
                                ) {
                                    Text(if (isHindi) "कैंपस" else "Join", maxLines = 1)
                                }
                                SegmentedButton(
                                    selected = registerSubMode == 1,
                                    onClick = {
                                        registerSubMode = 1
                                        errorMessage = null
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                                    modifier = Modifier.testTag("auth_reg_subtab_new_school")
                                ) {
                                    Text(if (isHindi) "स्कूल" else "School", maxLines = 1)
                                }
                                SegmentedButton(
                                    selected = registerSubMode == 2,
                                    onClick = {
                                        registerSubMode = 2
                                        errorMessage = null
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                                    modifier = Modifier.testTag("auth_reg_subtab_new_college")
                                ) {
                                    Text(if (isHindi) "कॉलेज" else "College", maxLines = 1)
                                }
                            }

                            if (registerSubMode == 0) {
                                OutlinedTextField(
                                    value = regFullName,
                                    onValueChange = { regFullName = it },
                                    label = { Text(strings.fullNameLabel) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.AccountCircle, contentDescription = null)
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_reg_full_name")
                                )

                                OutlinedTextField(
                                    value = regJoinCode,
                                    onValueChange = { regJoinCode = TenantAuthValidator.normalizeJoinCode(it) },
                                    label = { Text(strings.schoolJoinCodeLabel) },
                                    placeholder = { Text("e.g. BVM101") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Domain, contentDescription = null)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_reg_school_code")
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = strings.campusRoleLabel,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        registerJoinRoles.forEach { role ->
                                            FilterChip(
                                                selected = regRole == role,
                                                onClick = { regRole = role },
                                                label = { Text(role.label(isHindi)) },
                                                modifier = Modifier.testTag("reg_role_chip_${role.name}")
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = regCredentialId,
                                    onValueChange = { regCredentialId = it },
                                    label = { Text(strings.campusCredentialIdLabel) },
                                    placeholder = { Text(strings.campusCredentialHint) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Badge, contentDescription = null)
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_reg_credential_id")
                                )

                                OutlinedTextField(
                                    value = regPhone,
                                    onValueChange = { regPhone = it.take(20) },
                                    label = { Text(strings.contactPhoneOptionalLabel) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Phone, contentDescription = null)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_reg_phone")
                                )

                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { regDpdpConsent = !regDpdpConsent }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = regDpdpConsent,
                                            onCheckedChange = { regDpdpConsent = it },
                                            modifier = Modifier.testTag("auth_reg_dpdp_checkbox")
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
                                        val validationError = TenantAuthValidator.validateRegistrationCredentials(
                                            fullName = regFullName,
                                            joinCode = regJoinCode,
                                            credentialId = regCredentialId,
                                            contactPhone = regPhone,
                                            dpdpAccepted = regDpdpConsent,
                                            isHindi = isHindi
                                        )
                                        if (validationError != null) {
                                            errorMessage = validationError
                                        } else {
                                            launchGoogleAuth(
                                                PendingAuthAction.RegisterWithSchool(
                                                    fullName = regFullName.trim(),
                                                    joinCode = TenantAuthValidator.normalizeJoinCode(regJoinCode),
                                                    role = TenantAuthValidator.sanitizeJoinRole(regRole),
                                                    credentialId = regCredentialId.trim(),
                                                    contactPhone = regPhone.trim()
                                                )
                                            )
                                        }
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("google_register_join_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(strings.signingIn)
                                    } else {
                                        Text(
                                            text = strings.registerJoinSchoolWithGoogle,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            } else {
                                val targetInstitutionType = if (registerSubMode == 2) InstitutionType.COLLEGE else InstitutionType.SCHOOL
                                Text(
                                    text = if (targetInstitutionType == InstitutionType.COLLEGE) {
                                        strings.registerInstitutionCollegeBtn
                                    } else {
                                        strings.registerInstitutionSchoolBtn
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = newSchoolName,
                                    onValueChange = { newSchoolName = it },
                                    label = {
                                        Text(
                                            if (targetInstitutionType == InstitutionType.COLLEGE) {
                                                if (isHindi) "कॉलेज / संस्थान का नाम" else "College / Institution Name"
                                            } else {
                                                strings.schoolName
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.School, contentDescription = null)
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_reg_new_school_name")
                                )

                                OutlinedTextField(
                                    value = newPrincipalName,
                                    onValueChange = { newPrincipalName = it },
                                    label = {
                                        Text(
                                            if (targetInstitutionType == InstitutionType.COLLEGE) {
                                                if (isHindi) "प्रधानाचार्य / डीन / अधिकृत एडमिन का नाम" else "Principal / Dean / Authorized Admin Name"
                                            } else {
                                                strings.principalName
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.AccountCircle, contentDescription = null)
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_reg_new_principal")
                                )

                                Button(
                                    onClick = {
                                        if (newSchoolName.trim().length < 2 || newPrincipalName.trim().length < 2) {
                                            errorMessage = if (isHindi) {
                                                "कृपया संस्थान का नाम और प्रधानाचार्य/अधिकृत एडमिन का नाम दर्ज करें।"
                                            } else {
                                                "Please enter the Institution Name and Principal / Authorized Admin Name."
                                            }
                                        } else {
                                            launchGoogleAuth(
                                                PendingAuthAction.StartNewSchoolRegistration(
                                                    schoolName = newSchoolName.trim(),
                                                    principalName = newPrincipalName.trim(),
                                                    institutionType = targetInstitutionType
                                                )
                                            )
                                        }
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("google_register_school_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(strings.signingIn)
                                    } else {
                                        Text(
                                            text = if (targetInstitutionType == InstitutionType.COLLEGE) {
                                                "${strings.registerInstitutionCollegeBtn} • Google"
                                            } else {
                                                "${strings.registerInstitutionSchoolBtn} • Google"
                                            },
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HighlightRow(Icons.Filled.VerifiedUser, strings.authGoogleProviderNote)
                            HighlightRow(Icons.Filled.Security, strings.heroHighlight2)
                            HighlightRow(Icons.Filled.Translate, strings.heroHighlight3)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightRow(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .padding(8.dp)
                    .size(18.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
