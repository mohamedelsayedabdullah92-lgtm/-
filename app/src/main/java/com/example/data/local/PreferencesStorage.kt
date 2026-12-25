package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CurrencyOption
import com.example.data.model.DeveloperProfile
import com.example.data.model.ThemeModeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.masroufiDataStore: DataStore<Preferences> by preferencesDataStore(name = "masroufi_prefs")

class PreferencesStorage(private val context: Context) {

    private object Keys {
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_ADD_BANK_TX = booleanPreferencesKey("auto_add_bank_tx")
        val DEV_NAME = stringPreferencesKey("dev_name")
        val DEV_EMAIL = stringPreferencesKey("dev_email")
        val DEV_PHONE = stringPreferencesKey("dev_phone")
        val DEV_WEBSITE = stringPreferencesKey("dev_website")
    }

    val currencyOption: Flow<CurrencyOption> = context.masroufiDataStore.data.map { prefs ->
        CurrencyOption.fromCode(prefs[Keys.CURRENCY_CODE] ?: CurrencyOption.EGP.code)
    }

    val themeMode: Flow<ThemeModeOption> = context.masroufiDataStore.data.map { prefs ->
        ThemeModeOption.fromName(prefs[Keys.THEME_MODE] ?: ThemeModeOption.SYSTEM.name)
    }

    val autoAddBankTransactions: Flow<Boolean> = context.masroufiDataStore.data.map { prefs ->
        prefs[Keys.AUTO_ADD_BANK_TX] ?: true
    }

    val developerProfile: Flow<DeveloperProfile> = context.masroufiDataStore.data.map { prefs ->
        DeveloperProfile(
            name = prefs[Keys.DEV_NAME]?.takeIf { it.isNotBlank() } ?: "MSA Tech",
            email = prefs[Keys.DEV_EMAIL]?.takeIf { it.isNotBlank() } ?: "ceo.msatech@gmail.com",
            phone = prefs[Keys.DEV_PHONE] ?: "",
            website = prefs[Keys.DEV_WEBSITE] ?: ""
        )
    }

    suspend fun setCurrency(option: CurrencyOption) {
        context.masroufiDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = option.code
        }
    }

    suspend fun setThemeMode(mode: ThemeModeOption) {
        context.masroufiDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setAutoAddBankTransactions(enabled: Boolean) {
        context.masroufiDataStore.edit { prefs ->
            prefs[Keys.AUTO_ADD_BANK_TX] = enabled
        }
    }

    suspend fun setDeveloperProfile(profile: DeveloperProfile) {
        context.masroufiDataStore.edit { prefs ->
            prefs[Keys.DEV_NAME] = profile.name.trim().ifBlank { "MSA Tech" }
            prefs[Keys.DEV_EMAIL] = profile.email.trim().ifBlank { "ceo.msatech@gmail.com" }
            prefs[Keys.DEV_PHONE] = profile.phone.trim()
            prefs[Keys.DEV_WEBSITE] = profile.website.trim()
        }
    }
}
