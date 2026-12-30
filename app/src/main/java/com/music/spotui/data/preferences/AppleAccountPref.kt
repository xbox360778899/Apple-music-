package com.music.spotui.data.preferences

import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/**
 * Local Apple ID / Apple Music–style account profile stored in SharedPreferences.
 * Replaces mandatory Spotify OAuth while leaving YouTube/InnerTube playback
 * and lossless downloads completely untouched.
 */
data class AppleAccount(
    val name: String = "",
    val email: String = "",
    val plan: String = "Apple Music Individual",
    val avatarColorHex: Long = 0xFFFA2D48L,
    val signedIn: Boolean = false,
    val authProvider: String = "apple_local",
    val createdAt: Long = System.currentTimeMillis(),
) {
    val initial: String
        get() = name.trim().firstOrNull()?.uppercase()
            ?: email.trim().firstOrNull()?.uppercase()
            ?: "A"

    val providerLabel: String
        get() = when (authProvider) {
            "youtube_music" -> "YouTube Music Account"
            "google" -> "Google Account"
            "music_account" -> "Spotify Account"
            "guest" -> "Guest Session"
            else -> "Local Profile"
        }
}

data class AppleDevice(
    val name: String,
    val model: String,
    val os: String,
    val isCurrent: Boolean = false,
)

object AppleAccountStore {
    private const val PREF = "apple_account_prefs"
    private const val KEY = "account_json"

    val avatarColors: List<Long> = listOf(
        0xFFFA2D48L, // Apple Music Pink-Red
        0xFF007AFFL, // iOS Blue
        0xFF5856D6L, // Indigo
        0xFF34C759L, // Mint Green
        0xFFFF9500L, // Warm Orange
    )

    val plans: List<String> = listOf(
        "Apple Music Individual",
        "Apple Music Family",
        "Apple Music Student",
    )

    var account by mutableStateOf(AppleAccount())
        private set

    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        account = readFromPrefs(context)
        loaded = true
    }

    fun getAccount(context: Context): AppleAccount {
        if (!loaded) init(context)
        return account
    }

    fun isSignedIn(context: Context): Boolean = getAccount(context).signedIn

    fun signIn(
        context: Context,
        name: String,
        email: String,
        plan: String = "Apple Music Individual",
        avatarColorHex: Long = 0xFFFA2D48L,
        authProvider: String = "apple_local",
    ) {
        val cleanName = name.trim().ifBlank { "Apple Music Listener" }
        val cleanEmail = email.trim().ifBlank { "listener@icloud.com" }
        val updated = AppleAccount(
            name = cleanName,
            email = cleanEmail,
            plan = plan.ifBlank { "Apple Music Individual" },
            avatarColorHex = avatarColorHex,
            signedIn = true,
            authProvider = authProvider.ifBlank { "apple_local" },
            createdAt = if (account.createdAt > 0L) account.createdAt else System.currentTimeMillis(),
        )
        save(context, updated)
    }

    fun updateProfile(
        context: Context,
        name: String,
        email: String,
        plan: String,
        avatarColorHex: Long,
    ) {
        val updated = account.copy(
            name = name.trim().ifBlank { account.name.ifBlank { "Apple Music Listener" } },
            email = email.trim().ifBlank { account.email.ifBlank { "listener@icloud.com" } },
            plan = plan.ifBlank { account.plan },
            avatarColorHex = avatarColorHex,
            signedIn = true,
        )
        save(context, updated)
    }

    /** Signs out of the local Apple Account without deleting playlists or listening history. */
    fun signOut(context: Context) {
        val updated = account.copy(signedIn = false)
        save(context, updated)
    }

    fun getDevices(): List<AppleDevice> {
        val manufacturer = Build.MANUFACTURER.orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        val model = Build.MODEL.orEmpty().ifBlank { "Android Device" }
        val displayName = if (model.startsWith(manufacturer, ignoreCase = true) || manufacturer.isBlank()) {
            model
        } else {
            "$manufacturer $model"
        }
        val osVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { Build.VERSION.SDK_INT.toString() }
        return listOf(
            AppleDevice(
                name = displayName,
                model = Build.DEVICE.orEmpty().ifBlank { model },
                os = "Android $osVersion",
                isCurrent = true,
            ),
        )
    }

    private fun save(context: Context, value: AppleAccount) {
        val obj = JSONObject().apply {
            put("name", value.name)
            put("email", value.email)
            put("plan", value.plan)
            put("avatarColorHex", value.avatarColorHex)
            put("signedIn", value.signedIn)
            put("authProvider", value.authProvider)
            put("createdAt", value.createdAt)
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, obj.toString())
            .apply()
        account = value
        loaded = true
    }

    private fun readFromPrefs(context: Context): AppleAccount {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return AppleAccount()
        return runCatching {
            val obj = JSONObject(raw)
            AppleAccount(
                name = obj.optString("name", ""),
                email = obj.optString("email", ""),
                plan = obj.optString("plan", "Apple Music Individual"),
                avatarColorHex = obj.optLong("avatarColorHex", 0xFFFA2D48L),
                signedIn = obj.optBoolean("signedIn", false),
                authProvider = obj.optString("authProvider", "apple_local"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            )
        }.getOrDefault(AppleAccount())
    }
}
