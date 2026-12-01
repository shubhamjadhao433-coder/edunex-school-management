package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SavedSchoolTenant
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "edunex_preferences")

data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val attendanceAlerts: Boolean = true,
    val feeAlerts: Boolean = true,
    val announcements: Boolean = true
)

class UserPreferences(private val context: Context) {
    private val languageKey = stringPreferencesKey("language_code")
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val notificationsEnabledKey = booleanPreferencesKey("notif_enabled")
    private val attendanceAlertsKey = booleanPreferencesKey("notif_attendance")
    private val feeAlertsKey = booleanPreferencesKey("notif_fees")
    private val announcementsKey = booleanPreferencesKey("notif_announcements")
    private val savedTenantsKey = stringPreferencesKey("saved_tenants_json")

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            language = AppLanguage.fromCode(prefs[languageKey]),
            darkMode = prefs[darkModeKey] ?: false,
            notificationsEnabled = prefs[notificationsEnabledKey] ?: true,
            attendanceAlerts = prefs[attendanceAlertsKey] ?: true,
            feeAlerts = prefs[feeAlertsKey] ?: true,
            announcements = prefs[announcementsKey] ?: true
        )
    }

    val savedTenantsFlow: Flow<List<SavedSchoolTenant>> = context.dataStore.data.map { prefs ->
        parseSavedTenants(prefs[savedTenantsKey])
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun setNotificationPrefs(
        enabled: Boolean,
        attendanceAlerts: Boolean,
        feeAlerts: Boolean,
        announcements: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[notificationsEnabledKey] = enabled
            prefs[attendanceAlertsKey] = attendanceAlerts
            prefs[feeAlertsKey] = feeAlerts
            prefs[announcementsKey] = announcements
        }
    }

    suspend fun recordSavedTenant(tenant: SavedSchoolTenant) {
        if (tenant.schoolId.isBlank() || tenant.joinCode.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseSavedTenants(prefs[savedTenantsKey])
                .filterNot { it.schoolId == tenant.schoolId || it.joinCode.equals(tenant.joinCode, ignoreCase = true) }
            val updated = (listOf(tenant) + current).take(6)
            val arr = JSONArray()
            updated.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("schoolId", item.schoolId)
                        put("schoolName", item.schoolName)
                        put("joinCode", item.joinCode)
                        put("roleName", item.roleName)
                        put("credentialId", item.credentialId)
                    }
                )
            }
            prefs[savedTenantsKey] = arr.toString()
        }
    }

    private fun parseSavedTenants(rawJson: String?): List<SavedSchoolTenant> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("schoolId")
                    val name = obj.optString("schoolName")
                    val code = obj.optString("joinCode")
                    val role = obj.optString("roleName")
                    val cred = obj.optString("credentialId")
                    if (id.isNotBlank() && name.isNotBlank() && code.isNotBlank()) {
                        add(SavedSchoolTenant(id, name, code, role, cred))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
