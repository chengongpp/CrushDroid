package com.crushdroid.state

import com.crushdroid.api.CrushJson
import com.crushdroid.api.ServerConnectionConfig
import com.crushdroid.platform.SettingsStorage
import com.crushdroid.platform.generateUuidV4
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Serializable
data class ConnectionProfile(
    val id: String = generateUuidV4(),
    val name: String = "Local Crush Server",
    val baseUrl: String = "http://127.0.0.1:8080",
    val apiKey: String = "",
    val authHeaderName: String = "Authorization",
    val authHeaderValue: String = "",
    val trustAllCerts: Boolean = false,
    val recentPaths: List<String> = emptyList(),
) {
    fun toConnectionConfig(): ServerConnectionConfig {
        val headers = buildMap {
            val normalizedKey = apiKey.trim().removePrefix("Bearer ").removePrefix("bearer ").trim()
            if (normalizedKey.isNotEmpty()) {
                put("Authorization", "Bearer $normalizedKey")
            }
            if (authHeaderName.isNotBlank() && authHeaderValue.isNotBlank()) {
                val hName = authHeaderName.trim()
                if (!hName.equals("Authorization", ignoreCase = true) || normalizedKey.isEmpty()) {
                    put(hName, authHeaderValue.trim())
                }
            }
        }
        return ServerConnectionConfig(
            baseUrl = baseUrl,
            customHeaders = headers,
            trustAllCerts = trustAllCerts,
        )
    }
}

class ProfileRepository(private val storage: SettingsStorage) {
    companion object {
        private const val KEY_PROFILES = "crush_profiles_v1"
        private const val KEY_LAST_PROFILE_ID = "crush_last_profile_id_v1"
        private const val KEY_LANGUAGE = "crush_language_v1"
        private const val KEY_THEME_ID = "crush_theme_id_v1"
        private const val KEY_EMBEDDED_API_KEY = "crush_embedded_api_key_v1"
    }

    fun getEmbeddedApiKey(): String? = storage.getString(KEY_EMBEDDED_API_KEY)?.takeIf { it.isNotBlank() }

    fun setEmbeddedApiKey(token: String) {
        if (token.isBlank()) {
            storage.remove(KEY_EMBEDDED_API_KEY)
        } else {
            storage.putString(KEY_EMBEDDED_API_KEY, token)
        }
    }

    fun clearEmbeddedApiKey() {
        storage.remove(KEY_EMBEDDED_API_KEY)
    }

    fun getLanguageCode(): String? = storage.getString(KEY_LANGUAGE)

    fun setLanguageCode(code: String) {
        storage.putString(KEY_LANGUAGE, code)
    }

    fun getThemeId(): String? = storage.getString(KEY_THEME_ID)

    fun setThemeId(id: String) {
        storage.putString(KEY_THEME_ID, id)
    }

    fun loadProfiles(): List<ConnectionProfile> {
        val raw = storage.getString(KEY_PROFILES) ?: return defaultProfiles()
        return runCatching {
            val list = CrushJson.decodeFromString<List<ConnectionProfile>>(raw)
            list.ifEmpty { defaultProfiles() }
        }.getOrElse { defaultProfiles() }
    }

    fun saveProfiles(profiles: List<ConnectionProfile>) {
        storage.putString(KEY_PROFILES, CrushJson.encodeToString(profiles))
    }

    fun getLastProfileId(): String? = storage.getString(KEY_LAST_PROFILE_ID)

    fun setLastProfileId(id: String) {
        storage.putString(KEY_LAST_PROFILE_ID, id)
    }

    private fun defaultProfiles(): List<ConnectionProfile> = listOf(
        ConnectionProfile(
            id = "default-lan",
            name = "Crush LAN / Local",
            baseUrl = "http://10.0.2.2:8080",
        ),
        ConnectionProfile(
            id = "default-localhost",
            name = "Localhost 8080",
            baseUrl = "http://127.0.0.1:8080",
        ),
    )
}
