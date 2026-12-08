package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.guildSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mh_legacy_guild_session"
)

const val OWNER_MOBILE_NUMBER = "9168727213"

fun normalizeMobile10(mobile: String): String {
    val digits = mobile.filter { it.isDigit() }
    return if (digits.length > 10) digits.takeLast(10) else digits
}

fun isOwnerMobileNumber(mobile: String): Boolean {
    return normalizeMobile10(mobile) == OWNER_MOBILE_NUMBER
}

@Immutable
data class SessionState(
    val rememberMe: Boolean = true,
    val hasSavedSession: Boolean = false,
    val savedUserId: String = "",
    val savedEmail: String = "",
    val savedDisplayName: String = "",
    val mobileNumber: String = "",
    val playerName: String = "",
    val freeFireUid: String = "",
    val isAdminMode: Boolean = false,
    val lastSignedInAtMs: Long = 0L
) {
    val isOwner: Boolean
        get() = isOwnerMobileNumber(mobileNumber)

    val effectiveAdminMode: Boolean
        get() = isOwner && isAdminMode

    val isProfileComplete: Boolean
        get() = hasSavedSession &&
            mobileNumber.length == 10 &&
            playerName.isNotBlank() &&
            freeFireUid.isNotBlank()
}

object SessionPolicyTracker {
    @Volatile
    var hasEvaluatedColdStart: Boolean = false
}

class SessionPreferences(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.guildSessionDataStore)

    private object Keys {
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val HAS_SAVED_SESSION = booleanPreferencesKey("has_saved_session")
        val SAVED_USER_ID = stringPreferencesKey("saved_user_id")
        val SAVED_EMAIL = stringPreferencesKey("saved_email")
        val SAVED_DISPLAY_NAME = stringPreferencesKey("saved_display_name")
        val MOBILE_NUMBER = stringPreferencesKey("mobile_number")
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val FREE_FIRE_UID = stringPreferencesKey("free_fire_uid")
        val IS_ADMIN_MODE = booleanPreferencesKey("is_admin_mode")
        val LAST_SIGNED_IN_AT_MS = longPreferencesKey("last_signed_in_at_ms")
    }

    val sessionFlow: Flow<SessionState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val mobile = normalizeMobile10(prefs[Keys.MOBILE_NUMBER] ?: "")
            val owner = isOwnerMobileNumber(mobile)
            val resolvedAdminMode = if (owner) {
                prefs[Keys.IS_ADMIN_MODE] ?: true
            } else {
                false
            }
            SessionState(
                rememberMe = prefs[Keys.REMEMBER_ME] ?: true,
                hasSavedSession = prefs[Keys.HAS_SAVED_SESSION] ?: false,
                savedUserId = prefs[Keys.SAVED_USER_ID] ?: "",
                savedEmail = prefs[Keys.SAVED_EMAIL] ?: "",
                savedDisplayName = prefs[Keys.SAVED_DISPLAY_NAME] ?: "",
                mobileNumber = mobile,
                playerName = prefs[Keys.PLAYER_NAME] ?: "",
                freeFireUid = prefs[Keys.FREE_FIRE_UID] ?: "",
                isAdminMode = resolvedAdminMode,
                lastSignedInAtMs = prefs[Keys.LAST_SIGNED_IN_AT_MS] ?: 0L
            )
        }

    suspend fun readSnapshot(): SessionState = sessionFlow.first()

    suspend fun setRememberMe(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.REMEMBER_ME] = enabled
        }
    }

    suspend fun savePlayerOnboardingSession(
        mobileNumber: String,
        playerName: String,
        freeFireUid: String,
        isAdminMode: Boolean? = null
    ) {
        val cleanMobile = normalizeMobile10(mobileNumber).take(10)
        val cleanName = playerName.trim().take(30)
        val cleanUid = freeFireUid.filter { it.isDigit() }.take(12)
        val userId = "player_$cleanMobile"
        val owner = isOwnerMobileNumber(cleanMobile)
        val initialAdmin = if (owner) (isAdminMode ?: true) else false
        dataStore.edit { prefs ->
            prefs[Keys.REMEMBER_ME] = true
            prefs[Keys.HAS_SAVED_SESSION] = true
            prefs[Keys.SAVED_USER_ID] = userId
            prefs[Keys.SAVED_DISPLAY_NAME] = cleanName
            prefs[Keys.MOBILE_NUMBER] = cleanMobile
            prefs[Keys.PLAYER_NAME] = cleanName
            prefs[Keys.FREE_FIRE_UID] = cleanUid
            prefs[Keys.IS_ADMIN_MODE] = initialAdmin
            prefs[Keys.LAST_SIGNED_IN_AT_MS] = System.currentTimeMillis()
        }
    }

    suspend fun updatePlayerProfile(
        playerName: String,
        freeFireUid: String
    ) {
        val cleanName = playerName.trim().take(30)
        val cleanUid = freeFireUid.filter { it.isDigit() }.take(12)
        dataStore.edit { prefs ->
            prefs[Keys.SAVED_DISPLAY_NAME] = cleanName
            prefs[Keys.PLAYER_NAME] = cleanName
            prefs[Keys.FREE_FIRE_UID] = cleanUid
        }
    }

    suspend fun setAdminMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            val currentMobile = normalizeMobile10(prefs[Keys.MOBILE_NUMBER] ?: "")
            prefs[Keys.IS_ADMIN_MODE] = if (isOwnerMobileNumber(currentMobile)) enabled else false
        }
    }

    suspend fun saveSignedInSession(
        rememberMe: Boolean,
        userId: String,
        email: String?,
        displayName: String?
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.REMEMBER_ME] = rememberMe
            prefs[Keys.HAS_SAVED_SESSION] = true
            prefs[Keys.SAVED_USER_ID] = userId
            prefs[Keys.SAVED_EMAIL] = email.orEmpty()
            prefs[Keys.SAVED_DISPLAY_NAME] = displayName.orEmpty()
            prefs[Keys.LAST_SIGNED_IN_AT_MS] = System.currentTimeMillis()
        }
    }

    suspend fun clearSignedInSession() {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_SAVED_SESSION] = false
            prefs.remove(Keys.SAVED_USER_ID)
            prefs.remove(Keys.SAVED_EMAIL)
            prefs.remove(Keys.SAVED_DISPLAY_NAME)
            prefs.remove(Keys.MOBILE_NUMBER)
            prefs.remove(Keys.PLAYER_NAME)
            prefs.remove(Keys.FREE_FIRE_UID)
            prefs.remove(Keys.IS_ADMIN_MODE)
            prefs.remove(Keys.LAST_SIGNED_IN_AT_MS)
        }
    }
}
