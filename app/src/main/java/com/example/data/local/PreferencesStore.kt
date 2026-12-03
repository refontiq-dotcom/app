package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sejoura_prefs")

data class AppPreferences(
    val language: String = "fr",
    val darkTheme: Boolean = false,
    val currencyCode: String = "XOF",
    val subscriptionPlan: String = "entreprise",
    val activeAccommodationId: String? = null,
    val companyName: String = "Groupe Palm Hospitality",
    val loggedInRole: String? = null,
    val loggedInUserName: String = "Koné Moussa",
    val loggedInStaffId: String = "st_admin"
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val SUBSCRIPTION_PLAN = stringPreferencesKey("subscription_plan")
        val ACTIVE_ACCOMMODATION_ID = stringPreferencesKey("active_accommodation_id")
        val COMPANY_NAME = stringPreferencesKey("company_name")
        val LOGGED_IN_ROLE = stringPreferencesKey("logged_in_role")
        val LOGGED_IN_USER_NAME = stringPreferencesKey("logged_in_user_name")
        val LOGGED_IN_STAFF_ID = stringPreferencesKey("logged_in_staff_id")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            language = prefs[Keys.LANGUAGE] ?: "fr",
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "XOF",
            subscriptionPlan = prefs[Keys.SUBSCRIPTION_PLAN] ?: "entreprise",
            activeAccommodationId = prefs[Keys.ACTIVE_ACCOMMODATION_ID]?.takeIf { it.isNotBlank() },
            companyName = prefs[Keys.COMPANY_NAME] ?: "Groupe Palm Hospitality",
            loggedInRole = prefs[Keys.LOGGED_IN_ROLE],
            loggedInUserName = prefs[Keys.LOGGED_IN_USER_NAME] ?: "Koné Moussa",
            loggedInStaffId = prefs[Keys.LOGGED_IN_STAFF_ID] ?: "st_admin"
        )
    }

    suspend fun setLanguage(lang: String) = context.dataStore.edit { it[Keys.LANGUAGE] = lang }
    suspend fun setDarkTheme(dark: Boolean) = context.dataStore.edit { it[Keys.DARK_THEME] = dark }
    suspend fun setCurrency(code: String) = context.dataStore.edit { it[Keys.CURRENCY_CODE] = code }
    suspend fun setSubscriptionPlan(plan: String) = context.dataStore.edit { it[Keys.SUBSCRIPTION_PLAN] = plan }
    suspend fun setActiveAccommodation(id: String?) = context.dataStore.edit {
        if (id == null) it.remove(Keys.ACTIVE_ACCOMMODATION_ID) else it[Keys.ACTIVE_ACCOMMODATION_ID] = id
    }
    suspend fun setCompanyName(name: String) = context.dataStore.edit { it[Keys.COMPANY_NAME] = name }
    suspend fun setSession(role: String?, userName: String, staffId: String) = context.dataStore.edit {
        if (role == null) it.remove(Keys.LOGGED_IN_ROLE) else it[Keys.LOGGED_IN_ROLE] = role
        it[Keys.LOGGED_IN_USER_NAME] = userName
        it[Keys.LOGGED_IN_STAFF_ID] = staffId
    }
}
