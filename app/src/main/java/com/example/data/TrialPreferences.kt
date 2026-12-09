package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.strikePrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "strikecut_session_prefs")

class TrialPreferences(private val context: Context) {

    private object Keys {
        val GUEST_EDITOR_USES = intPreferencesKey("guest_editor_uses")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BIOMETRIC_USER_UID = stringPreferencesKey("biometric_user_uid")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
    }

    val guestEditorUses: Flow<Int> = context.strikePrefsDataStore.data
        .map { prefs -> prefs[Keys.GUEST_EDITOR_USES] ?: 0 }

    val biometricEnabled: Flow<Boolean> = context.strikePrefsDataStore.data
        .map { prefs -> prefs[Keys.BIOMETRIC_ENABLED] ?: false }

    val biometricUserUid: Flow<String?> = context.strikePrefsDataStore.data
        .map { prefs -> prefs[Keys.BIOMETRIC_USER_UID] }

    val githubRepo: Flow<String> = context.strikePrefsDataStore.data
        .map { prefs -> prefs[Keys.GITHUB_REPO] ?: StrikePolicyConstants.DEFAULT_GITHUB_REPO }

    suspend fun incrementGuestEditorUse() {
        context.strikePrefsDataStore.edit { prefs ->
            val current = prefs[Keys.GUEST_EDITOR_USES] ?: 0
            prefs[Keys.GUEST_EDITOR_USES] = current + 1
        }
    }

    suspend fun setBiometricConfig(enabled: Boolean, uid: String?) {
        context.strikePrefsDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
            if (uid != null) {
                prefs[Keys.BIOMETRIC_USER_UID] = uid
            }
        }
    }

    suspend fun setGithubRepo(repo: String) {
        context.strikePrefsDataStore.edit { prefs ->
            prefs[Keys.GITHUB_REPO] = repo.trim()
        }
    }
}
