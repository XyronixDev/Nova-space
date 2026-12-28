package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.nexusDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexus_settings")

enum class ThemeMode(val label: String) {
    LIGHT("CloneX Light"),
    OBSIDIAN("Obsidian Dark"),
    SYSTEM("System Default")
}

enum class PerformanceProfile(val label: String, val description: String) {
    BALANCED("Balanced", "Standard background polling and memory footprint"),
    LOW_MEMORY("Low Memory", "Conservative caching for 2–4 GB RAM devices"),
    DIAGNOSTICS("Deep Diagnostics", "Aggressive SHA-256 verification and expanded logs")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val performanceProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val autoVerifySha256: Boolean = true,
    val encryptManifests: Boolean = true,
    val preferLandscapeForGames: Boolean = true,
    val showTechnicalNotices: Boolean = true,
    val showGoogleSuiteCard: Boolean = true,
    val secretInstanceIds: Set<String> = emptySet(),
    val secretPinHash: String = "",
    val secretPinSalt: String = ""
) {
    val hasSecretPin: Boolean
        get() = secretPinHash.isNotBlank() && secretPinSalt.isNotBlank()
}

class PreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PERF_PROFILE = stringPreferencesKey("perf_profile")
        val AUTO_VERIFY_SHA256 = booleanPreferencesKey("auto_verify_sha256")
        val ENCRYPT_MANIFESTS = booleanPreferencesKey("encrypt_manifests")
        val PREFER_LANDSCAPE = booleanPreferencesKey("prefer_landscape")
        val SHOW_TECH_NOTICES = booleanPreferencesKey("show_tech_notices")
        val SHOW_GOOGLE_SUITE = booleanPreferencesKey("show_google_suite_card")
        val SECRET_IDS = stringSetPreferencesKey("secret_instance_ids")
        val SECRET_PIN_HASH = stringPreferencesKey("secret_pin_hash")
        val SECRET_PIN_SALT = stringPreferencesKey("secret_pin_salt")
    }

    val preferencesFlow: Flow<UserPreferences> = context.nexusDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.LIGHT
        val profile = prefs[Keys.PERF_PROFILE]?.let { runCatching { PerformanceProfile.valueOf(it) }.getOrNull() }
            ?: PerformanceProfile.BALANCED
        UserPreferences(
            themeMode = theme,
            performanceProfile = profile,
            autoVerifySha256 = prefs[Keys.AUTO_VERIFY_SHA256] ?: true,
            encryptManifests = prefs[Keys.ENCRYPT_MANIFESTS] ?: true,
            preferLandscapeForGames = prefs[Keys.PREFER_LANDSCAPE] ?: true,
            showTechnicalNotices = prefs[Keys.SHOW_TECH_NOTICES] ?: true,
            showGoogleSuiteCard = prefs[Keys.SHOW_GOOGLE_SUITE] ?: true,
            secretInstanceIds = prefs[Keys.SECRET_IDS] ?: emptySet(),
            secretPinHash = prefs[Keys.SECRET_PIN_HASH] ?: "",
            secretPinSalt = prefs[Keys.SECRET_PIN_SALT] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.nexusDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPerformanceProfile(profile: PerformanceProfile) {
        context.nexusDataStore.edit { it[Keys.PERF_PROFILE] = profile.name }
    }

    suspend fun setAutoVerifySha256(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.AUTO_VERIFY_SHA256] = enabled }
    }

    suspend fun setEncryptManifests(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.ENCRYPT_MANIFESTS] = enabled }
    }

    suspend fun setPreferLandscape(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.PREFER_LANDSCAPE] = enabled }
    }

    suspend fun setShowTechnicalNotices(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.SHOW_TECH_NOTICES] = enabled }
    }

    suspend fun setShowGoogleSuiteCard(enabled: Boolean) {
        context.nexusDataStore.edit { it[Keys.SHOW_GOOGLE_SUITE] = enabled }
    }

    suspend fun setSecretInstance(instanceId: String, hidden: Boolean) {
        context.nexusDataStore.edit { prefs ->
            val current = prefs[Keys.SECRET_IDS]?.toMutableSet() ?: mutableSetOf()
            if (hidden) current.add(instanceId) else current.remove(instanceId)
            prefs[Keys.SECRET_IDS] = current
        }
    }

    suspend fun setSecretPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = saltBytes.joinToString("") { "%02x".format(it) }
        val hash = hashPin(pin, salt)
        context.nexusDataStore.edit { prefs ->
            prefs[Keys.SECRET_PIN_SALT] = salt
            prefs[Keys.SECRET_PIN_HASH] = hash
        }
    }

    fun verifyPin(pin: String, prefs: UserPreferences): Boolean {
        if (!prefs.hasSecretPin) return false
        return hashPin(pin, prefs.secretPinSalt) == prefs.secretPinHash
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
