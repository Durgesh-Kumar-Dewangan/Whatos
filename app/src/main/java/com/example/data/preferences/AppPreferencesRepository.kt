package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.KeystoreCryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wa_assistant_prefs")

data class UserSettings(
    val isMonitoringActive: Boolean = true,
    val isSpeechPaused: Boolean = false,
    val darkModeOverride: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val speechSpeed: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val speechLanguage: String = "en-IN",
    val hinglishNormalization: Boolean = true,
    val audioOutputPreference: String = "AUTO", // AUTO, BLUETOOTH, WIRED, SPEAKER
    val quietHoursEnabled: Boolean = true,
    val quietHoursStart: String = "22:00",
    val quietHoursEnd: String = "07:00",
    val digestIntervalMinutes: Int = 60,
    val retentionDays: Int = 30,
    val cloudAiTransmissionEnabled: Boolean = false,
    val redactSensitiveData: Boolean = true,
    val appLockEnabled: Boolean = false,
    val hasAppLockPin: Boolean = false,
    val primaryProviderId: String = "local_offline",
    val fallbackOrder: List<String> = listOf("local_offline", "gemini_firebase", "groq_proxy", "openrouter_proxy", "huggingface_proxy"),
    val enabledProviders: Set<String> = setOf("local_offline"),
    val dailyAiLimit: Int = 100,
    val lastTestCaptureAt: Long = 0L,
    val lastTestCaptureSummary: String = ""
)

class AppPreferencesRepository(
    private val context: Context,
    private val cryptoManager: KeystoreCryptoManager
) {
    private object Keys {
        val MONITORING_ACTIVE = booleanPreferencesKey("monitoring_active")
        val SPEECH_PAUSED = booleanPreferencesKey("speech_paused")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val SPEECH_LANGUAGE = stringPreferencesKey("speech_language")
        val HINGLISH_NORM = booleanPreferencesKey("hinglish_norm")
        val AUDIO_OUTPUT = stringPreferencesKey("audio_output")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_enabled")
        val QUIET_START = stringPreferencesKey("quiet_start")
        val QUIET_END = stringPreferencesKey("quiet_end")
        val DIGEST_INTERVAL = intPreferencesKey("digest_interval")
        val RETENTION_DAYS = intPreferencesKey("retention_days")
        val CLOUD_AI_CONSENT = booleanPreferencesKey("cloud_ai_consent")
        val REDACT_SENSITIVE = booleanPreferencesKey("redact_sensitive")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN_ENC = stringPreferencesKey("app_lock_pin_enc")
        val PRIMARY_PROVIDER = stringPreferencesKey("primary_provider")
        val FALLBACK_ORDER = stringPreferencesKey("fallback_order")
        val ENABLED_PROVIDERS = stringPreferencesKey("enabled_providers")
        val DAILY_AI_LIMIT = intPreferencesKey("daily_ai_limit")
        val LAST_TEST_CAPTURE_AT = stringPreferencesKey("last_test_capture_at")
        val LAST_TEST_CAPTURE_SUMMARY = stringPreferencesKey("last_test_capture_summary")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            isMonitoringActive = prefs[Keys.MONITORING_ACTIVE] ?: true,
            isSpeechPaused = prefs[Keys.SPEECH_PAUSED] ?: false,
            darkModeOverride = prefs[Keys.DARK_MODE] ?: "SYSTEM",
            speechSpeed = prefs[Keys.SPEECH_SPEED] ?: 1.0f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
            speechLanguage = prefs[Keys.SPEECH_LANGUAGE] ?: "en-IN",
            hinglishNormalization = prefs[Keys.HINGLISH_NORM] ?: true,
            audioOutputPreference = prefs[Keys.AUDIO_OUTPUT] ?: "AUTO",
            quietHoursEnabled = prefs[Keys.QUIET_ENABLED] ?: true,
            quietHoursStart = prefs[Keys.QUIET_START] ?: "22:00",
            quietHoursEnd = prefs[Keys.QUIET_END] ?: "07:00",
            digestIntervalMinutes = prefs[Keys.DIGEST_INTERVAL] ?: 60,
            retentionDays = prefs[Keys.RETENTION_DAYS] ?: 30,
            cloudAiTransmissionEnabled = prefs[Keys.CLOUD_AI_CONSENT] ?: false,
            redactSensitiveData = prefs[Keys.REDACT_SENSITIVE] ?: true,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            hasAppLockPin = !prefs[Keys.APP_LOCK_PIN_ENC].isNullOrBlank(),
            primaryProviderId = prefs[Keys.PRIMARY_PROVIDER] ?: "local_offline",
            fallbackOrder = prefs[Keys.FALLBACK_ORDER]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.takeIf { it.isNotEmpty() }
                ?: listOf("local_offline", "gemini_firebase", "groq_proxy", "openrouter_proxy", "huggingface_proxy"),
            enabledProviders = prefs[Keys.ENABLED_PROVIDERS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: setOf("local_offline"),
            dailyAiLimit = prefs[Keys.DAILY_AI_LIMIT] ?: 100,
            lastTestCaptureAt = prefs[Keys.LAST_TEST_CAPTURE_AT]?.toLongOrNull() ?: 0L,
            lastTestCaptureSummary = prefs[Keys.LAST_TEST_CAPTURE_SUMMARY] ?: ""
        )
    }

    suspend fun setMonitoringActive(active: Boolean) {
        context.dataStore.edit { it[Keys.MONITORING_ACTIVE] = active }
    }

    suspend fun setSpeechPaused(paused: Boolean) {
        context.dataStore.edit { it[Keys.SPEECH_PAUSED] = paused }
    }

    suspend fun setDarkMode(mode: String) {
        context.dataStore.edit { it[Keys.DARK_MODE] = mode }
    }

    suspend fun updateSpeechConfig(
        speed: Float? = null,
        pitch: Float? = null,
        language: String? = null,
        hinglishNorm: Boolean? = null,
        audioRoute: String? = null
    ) {
        context.dataStore.edit { prefs ->
            speed?.let { prefs[Keys.SPEECH_SPEED] = it.coerceIn(0.5f, 2.0f) }
            pitch?.let { prefs[Keys.SPEECH_PITCH] = it.coerceIn(0.6f, 1.8f) }
            language?.let { prefs[Keys.SPEECH_LANGUAGE] = it }
            hinglishNorm?.let { prefs[Keys.HINGLISH_NORM] = it }
            audioRoute?.let { prefs[Keys.AUDIO_OUTPUT] = it }
        }
    }

    suspend fun updatePrivacyAndRetention(
        quietEnabled: Boolean? = null,
        quietStart: String? = null,
        quietEnd: String? = null,
        digestMinutes: Int? = null,
        retentionDays: Int? = null,
        cloudAiConsent: Boolean? = null,
        redactSensitive: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            quietEnabled?.let { prefs[Keys.QUIET_ENABLED] = it }
            quietStart?.let { prefs[Keys.QUIET_START] = it }
            quietEnd?.let { prefs[Keys.QUIET_END] = it }
            digestMinutes?.let { prefs[Keys.DIGEST_INTERVAL] = it }
            retentionDays?.let { prefs[Keys.RETENTION_DAYS] = it }
            cloudAiConsent?.let { prefs[Keys.CLOUD_AI_CONSENT] = it }
            redactSensitive?.let { prefs[Keys.REDACT_SENSITIVE] = it }
        }
    }

    suspend fun setAppLock(enabled: Boolean, newPin: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
            if (!newPin.isNullOrBlank()) {
                val hash = cryptoManager.hashPin(newPin)
                prefs[Keys.APP_LOCK_PIN_ENC] = cryptoManager.encrypt(hash)
            }
        }
    }

    suspend fun verifyPin(pin: String, currentPrefs: Preferences? = null): Boolean {
        var storedHash: String? = null
        context.dataStore.edit { prefs ->
            val enc = prefs[Keys.APP_LOCK_PIN_ENC]
            if (!enc.isNullOrBlank()) {
                storedHash = cryptoManager.decrypt(enc)
            }
        }
        return storedHash != null && storedHash == cryptoManager.hashPin(pin)
    }

    suspend fun updateProviders(
        primaryId: String? = null,
        fallbackOrder: List<String>? = null,
        enabledProviders: Set<String>? = null,
        dailyLimit: Int? = null
    ) {
        context.dataStore.edit { prefs ->
            primaryId?.let { prefs[Keys.PRIMARY_PROVIDER] = it }
            fallbackOrder?.let { prefs[Keys.FALLBACK_ORDER] = it.joinToString(",") }
            enabledProviders?.let { prefs[Keys.ENABLED_PROVIDERS] = it.joinToString(",") }
            dailyLimit?.let { prefs[Keys.DAILY_AI_LIMIT] = it.coerceIn(10, 1000) }
        }
    }

    suspend fun recordTestCapture(timestamp: Long, summary: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_TEST_CAPTURE_AT] = timestamp.toString()
            prefs[Keys.LAST_TEST_CAPTURE_SUMMARY] = summary
        }
    }
}
