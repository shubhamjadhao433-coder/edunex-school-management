package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.model.School
import com.example.data.model.UserRole
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkspaceSheet(
    isHindi: Boolean,
    darkMode: Boolean,
    isSuperAdminAccount: Boolean,
    userName: String,
    userEmail: String,
    activeRole: UserRole,
    activeSchool: School?,
    schools: List<School>,
    onSelectRole: (UserRole) -> Unit,
    onSelectSchool: (School) -> Unit,
    onOpenSchoolPicker: (() -> Unit)? = null,
    onOpenOnboarding: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onRaiseTicket: (subject: String, description: String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showTicketDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            HorizontalDivider()

            Text(strings.roleLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val availableRoles = if (isSuperAdminAccount) UserRole.entries else UserRole.entries.filter { it != UserRole.SUPER_ADMIN }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableRoles.forEach { role ->
                    FilterChip(
                        selected = role == activeRole,
                        onClick = {
                            onSelectRole(role)
                            onDismiss()
                        },
                        label = { Text(role.label(isHindi)) }
                    )
                }
            }

            if (schools.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isHindi) "चयनित स्कूल" else "Active School Campus",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (onOpenSchoolPicker != null && schools.size > 1) {
                        TextButton(
                            onClick = {
                                onDismiss()
                                onOpenSchoolPicker()
                            },
                            modifier = Modifier.testTag("sheet_switch_school_button")
                        ) {
                            Text(strings.switchSchoolBtn)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    schools.forEach { school ->
                        val isCurrent = school.id == activeSchool?.id
                        Surface(
                            onClick = {
                                onSelectSchool(school)
                                onDismiss()
                            },
                            shape = MaterialTheme.shapes.small,
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = if (isCurrent) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(school.schoolName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${school.city} • Code: ${school.joinCode}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(school.verificationStatus, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenOnboarding()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.AddBusiness, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("${strings.registerNewSchool} / ${strings.joinWithCode}")
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Language, contentDescription = strings.languageLabel)
                    Text(strings.languageLabel, style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("sheet_language_toggle")
                ) {
                    Text(if (isHindi) AppLanguage.HINDI.label else AppLanguage.ENGLISH.label)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(if (darkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode, contentDescription = strings.themeLabel)
                    Text(if (darkMode) strings.darkMode else strings.lightMode, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(
                    checked = darkMode,
                    onCheckedChange = { onToggleDarkMode() },
                    modifier = Modifier.testTag("sheet_theme_switch")
                )
            }

            OutlinedButton(
                onClick = { showTicketDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.SupportAgent, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.raiseSupportTicket)
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOut)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.signOut)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTicketDialog) {
        var subject by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTicketDialog = false },
            title = { Text(strings.raiseSupportTicket) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text(if (isHindi) "विषय" else "Subject") }, singleLine = true)
                    OutlinedTextField(description, { description = it }, label = { Text(if (isHindi) "विवरण" else "Description") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.trim().length >= 2 && description.trim().length >= 2) {
                        onRaiseTicket(subject, description)
                        showTicketDialog = false
                        onDismiss()
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showTicketDialog = false }) { Text(strings.cancel) } }
        )
    }
}
