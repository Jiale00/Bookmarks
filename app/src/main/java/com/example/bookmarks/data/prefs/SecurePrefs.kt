package com.example.bookmarks.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** WebDAV 凭据安全存储：用户名/密码/自签名开关用 EncryptedSharedPreferences，绝不写日志。 */
@Singleton
class SecurePrefs @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "webdav_secure",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    var serverUrl: String
        get() = prefs.getString(KEY_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_URL, value).apply()

    var port: Int
        get() = prefs.getInt(KEY_PORT, 0)
        set(value) = prefs.edit().putInt(KEY_PORT, value).apply()

    var path: String
        get() = prefs.getString(KEY_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PATH, value).apply()

    var username: String
        get() = prefs.getString(KEY_USER, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER, value).apply()

    var password: String
        get() = prefs.getString(KEY_PASS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PASS, value).apply()

    var trustSelfSigned: Boolean
        get() = prefs.getBoolean(KEY_TRUST, false)
        set(value) = prefs.edit().putBoolean(KEY_TRUST, value).apply()

    fun isConfigured(): Boolean = serverUrl.isNotBlank() && username.isNotBlank()

    private companion object {
        const val KEY_URL = "server_url"
        const val KEY_PORT = "port"
        const val KEY_PATH = "path"
        const val KEY_USER = "username"
        const val KEY_PASS = "password"
        const val KEY_TRUST = "trust_self_signed"
    }
}
