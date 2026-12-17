package com.nanerbs25.vimusicrevamped.utils

import android.content.Context
import android.webkit.CookieManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GoogleAccountInfo(
    val isLoggedIn: Boolean = false,
    val name: String? = null,
    val email: String? = null,
    val avatarUrl: String? = null,
    val cookies: String? = null,
    val sapisid: String? = null
)

object GoogleAccountManager {
    private const val PREFS_NAME = "google_account_prefs"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_NAME = "account_name"
    private const val KEY_EMAIL = "account_email"
    private const val KEY_AVATAR_URL = "account_avatar_url"
    private const val KEY_COOKIES = "account_cookies"
    private const val KEY_SAPISID = "account_sapisid"

    private val _accountInfo = MutableStateFlow(GoogleAccountInfo())
    val accountInfo: StateFlow<GoogleAccountInfo> = _accountInfo.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val name = prefs.getString(KEY_NAME, null)
        val email = prefs.getString(KEY_EMAIL, null)
        val avatarUrl = prefs.getString(KEY_AVATAR_URL, null)
        val cookies = prefs.getString(KEY_COOKIES, null)
        val sapisid = prefs.getString(KEY_SAPISID, null)

        _accountInfo.value = GoogleAccountInfo(
            isLoggedIn = isLoggedIn,
            name = name,
            email = email,
            avatarUrl = avatarUrl,
            cookies = cookies,
            sapisid = sapisid
        )
    }

    fun saveAccount(
        context: Context,
        name: String?,
        email: String?,
        avatarUrl: String?,
        cookies: String?,
        sapisid: String?
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_NAME, name)
            .putString(KEY_EMAIL, email)
            .putString(KEY_AVATAR_URL, avatarUrl)
            .putString(KEY_COOKIES, cookies)
            .putString(KEY_SAPISID, sapisid)
            .apply()

        _accountInfo.value = GoogleAccountInfo(
            isLoggedIn = true,
            name = name,
            email = email,
            avatarUrl = avatarUrl,
            cookies = cookies,
            sapisid = sapisid
        )
    }

    fun logout(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
        }
        _accountInfo.value = GoogleAccountInfo(isLoggedIn = false)
    }
}

@Composable
fun rememberGoogleAccountInfo(): GoogleAccountInfo {
    val accountInfo by GoogleAccountManager.accountInfo.collectAsState()
    return accountInfo
}
