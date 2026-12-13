package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AspectRatioOption
import com.example.domain.QualityPreset
import com.example.domain.ThemePreference
import com.example.domain.UserPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "clipforge_prefs")

data class UserSessionState(
    val isLoggedIn: Boolean = false,
    val userId: String = "local-creator",
    val userName: String = "Creator",
    val userEmail: String = "",
    val authToken: String? = null,
    val plan: UserPlan = UserPlan.FREE,
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val backendBaseUrl: String = "http://10.0.2.2:8000",
    val backendConnected: Boolean = false,
    val monthlyMinutesUsed: Int = 6,
    val monthlyExportsUsed: Int = 2,
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.VERTICAL_9_16,
    val defaultQualityPreset: QualityPreset = QualityPreset.STANDARD,
    val notificationsEnabled: Boolean = true
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val USER_PLAN = stringPreferencesKey("user_plan")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PREF = stringPreferencesKey("theme_pref")
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val BACKEND_CONNECTED = booleanPreferencesKey("backend_connected")
        val MONTHLY_MINUTES_USED = intPreferencesKey("monthly_minutes_used")
        val MONTHLY_EXPORTS_USED = intPreferencesKey("monthly_exports_used")
        val DEFAULT_ASPECT = stringPreferencesKey("default_aspect")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val sessionFlow: Flow<UserSessionState> = context.dataStore.data.map { prefs ->
        UserSessionState(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            userId = prefs[Keys.USER_ID] ?: "local-creator",
            userName = prefs[Keys.USER_NAME] ?: "Creator",
            userEmail = prefs[Keys.USER_EMAIL] ?: "",
            authToken = prefs[Keys.AUTH_TOKEN],
            plan = prefs[Keys.USER_PLAN]?.let { raw ->
                UserPlan.entries.firstOrNull { it.name == raw }
            } ?: UserPlan.FREE,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themePreference = prefs[Keys.THEME_PREF]?.let { raw ->
                ThemePreference.entries.firstOrNull { it.name == raw }
            } ?: ThemePreference.DARK,
            backendBaseUrl = prefs[Keys.BACKEND_URL] ?: "http://10.0.2.2:8000",
            backendConnected = prefs[Keys.BACKEND_CONNECTED] ?: false,
            monthlyMinutesUsed = prefs[Keys.MONTHLY_MINUTES_USED] ?: 6,
            monthlyExportsUsed = prefs[Keys.MONTHLY_EXPORTS_USED] ?: 2,
            defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT]?.let { raw ->
                AspectRatioOption.entries.firstOrNull { it.name == raw }
            } ?: AspectRatioOption.VERTICAL_9_16,
            defaultQualityPreset = prefs[Keys.DEFAULT_QUALITY]?.let { raw ->
                QualityPreset.entries.firstOrNull { it.name == raw }
            } ?: QualityPreset.STANDARD,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun completeOnboarding() {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = true }
    }

    suspend fun saveAuthSession(
        userId: String,
        name: String,
        email: String,
        token: String?,
        plan: UserPlan = UserPlan.FREE
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = true
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USER_NAME] = name
            prefs[Keys.USER_EMAIL] = email
            if (token != null) prefs[Keys.AUTH_TOKEN] = token else prefs.remove(Keys.AUTH_TOKEN)
            prefs[Keys.USER_PLAN] = plan.name
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun signOut() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = false
            prefs.remove(Keys.AUTH_TOKEN)
        }
    }

    suspend fun setPlan(plan: UserPlan) {
        context.dataStore.edit { it[Keys.USER_PLAN] = plan.name }
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME_PREF] = theme.name }
    }

    suspend fun setBackendConfig(url: String, connected: Boolean) {
        context.dataStore.edit {
            it[Keys.BACKEND_URL] = url.trimEnd('/')
            it[Keys.BACKEND_CONNECTED] = connected
        }
    }

    suspend fun setDefaultAspect(aspect: AspectRatioOption) {
        context.dataStore.edit { it[Keys.DEFAULT_ASPECT] = aspect.name }
    }

    suspend fun setDefaultQuality(quality: QualityPreset) {
        context.dataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun incrementUsage(minutesDelta: Int = 0, exportsDelta: Int = 0) {
        context.dataStore.edit { prefs ->
            if (minutesDelta > 0) {
                prefs[Keys.MONTHLY_MINUTES_USED] = (prefs[Keys.MONTHLY_MINUTES_USED] ?: 6) + minutesDelta
            }
            if (exportsDelta > 0) {
                prefs[Keys.MONTHLY_EXPORTS_USED] = (prefs[Keys.MONTHLY_EXPORTS_USED] ?: 2) + exportsDelta
            }
        }
    }
}
