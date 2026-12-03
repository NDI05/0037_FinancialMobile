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
 * With no Firebase project configured [FirebasePushTokenSource] returns null, so devices register
 * with `hasPushToken=false` and every push preference/device contract still runs. Tokens are read
 * from Firebase on demand and never cached, fabricated, or replaced by a placeholder.
 */
interface PushTokenSource {
    suspend fun token(): String?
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
