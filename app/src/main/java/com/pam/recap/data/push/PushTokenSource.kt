package com.pam.recap.data.push

import android.content.Context
import androidx.annotation.VisibleForTesting
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supplies the FCM registration token when a Firebase transport is installed.
 *
 * The default build has no `google-services.json` and no Firebase dependency, so
 * [NoOpPushTokenSource] returns null and devices register with `hasPushToken=false`. Swapping in a
 * Firebase-backed implementation is a binding-only change; nothing else in the app reads the
 * Firebase SDK.
 */
interface PushTokenSource {
    suspend fun token(): String?
}

@Singleton
class NoOpPushTokenSource @Inject constructor() : PushTokenSource {
    override suspend fun token(): String? = null
}

/** Stable per-install identity for `POST /v1/me/devices` (never a hardware identifier). */
fun interface InstallationIdProvider {
    fun installId(): String
}

@Singleton
class SharedPreferencesInstallationId @Inject constructor(
    @ApplicationContext context: Context,
) : InstallationIdProvider {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun installId(): String = prefs.getString(KEY_INSTALL_ID, null)
        ?: UUID.randomUUID().toString().also { generated ->
            prefs.edit().putString(KEY_INSTALL_ID, generated).apply()
        }

    @VisibleForTesting
    internal fun resetForTest() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "pam_push_install"
        const val KEY_INSTALL_ID = "install_id"
    }
}
