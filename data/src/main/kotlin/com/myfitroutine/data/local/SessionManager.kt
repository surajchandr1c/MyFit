package com.myfitroutine.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.myfitroutine.core.common.AppConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.mindrot.jbcrypt.BCrypt
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores active user session metadata and encrypted tokens.
 * Offline/local account passwords are NEVER stored in plaintext — they are hashed
 * with bcrypt (cost factor 12, unique per-user random salt).
 * When connected to Supabase Auth, password hashing is performed server-side by
 * Supabase GoTrue using bcrypt.
 */
object PasswordHasher {
    private const val BCRYPT_COST = 12

    fun hash(password: String): String = BCrypt.hashpw(password, BCrypt.gensalt(BCRYPT_COST))

    fun verify(password: String, storedHash: String): Boolean {
        if (!storedHash.startsWith("\$2")) return false
        return runCatching { BCrypt.checkpw(password, storedHash) }.getOrDefault(false)
    }
}

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "myfit_secure_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        context.getSharedPreferences("myfit_session_fallback", Context.MODE_PRIVATE)
    }

    private val _activeUserId = MutableStateFlow(
        prefs.getString(KEY_ACTIVE_USER_ID, AppConstants.GUEST_USER_ID) ?: AppConstants.GUEST_USER_ID
    )
    val activeUserId: StateFlow<String> = _activeUserId.asStateFlow()

    private val _isSignedIn = MutableStateFlow(prefs.getBoolean(KEY_IS_SIGNED_IN, false))
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    var accessToken: String?
        get() = prefs.getString(KEY_ACCESS_TOKEN, null)
        set(value) { prefs.edit().putString(KEY_ACCESS_TOKEN, value).apply() }

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)
        set(value) { prefs.edit().putString(KEY_REFRESH_TOKEN, value).apply() }

    fun setActiveSignedInUser(userId: String) {
        prefs.edit()
            .putString(KEY_ACTIVE_USER_ID, userId)
            .putBoolean(KEY_IS_SIGNED_IN, true)
            .apply()
        _activeUserId.value = userId
        _isSignedIn.value = true
    }

    fun setActiveUser(userId: String) {
        prefs.edit().putString(KEY_ACTIVE_USER_ID, userId).apply()
        _activeUserId.value = userId
    }

    fun hasLocalCredential(email: String): Boolean = prefs.contains(credentialKey(email))

    fun saveLocalCredential(email: String, password: String) {
        val bcryptHash = PasswordHasher.hash(password)
        prefs.edit().putString(credentialKey(email), bcryptHash).apply()
    }

    fun verifyLocalCredential(email: String, password: String): Boolean {
        val stored = prefs.getString(credentialKey(email), null) ?: return false
        return PasswordHasher.verify(password, stored)
    }

    fun removeLocalCredential(email: String) {
        if (email.isBlank()) return
        prefs.edit().remove(credentialKey(email)).apply()
    }

    fun clearAuthTokensAndSignOut() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .putBoolean(KEY_IS_SIGNED_IN, false)
            .putString(KEY_ACTIVE_USER_ID, AppConstants.GUEST_USER_ID)
            .apply()
        _activeUserId.value = AppConstants.GUEST_USER_ID
        _isSignedIn.value = false
    }

    private fun credentialKey(email: String) = "cred_bcrypt_${email.trim().lowercase()}"

    companion object {
        private const val KEY_ACTIVE_USER_ID = "active_user_id"
        private const val KEY_IS_SIGNED_IN = "is_signed_in"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
    }
}
