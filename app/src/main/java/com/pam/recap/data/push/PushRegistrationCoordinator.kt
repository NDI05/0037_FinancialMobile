package com.pam.recap.data.push

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.repository.PushNotificationRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Writes the explicit push opt-in before touching the device row, then registers this install.
 *
 * A disabled preference never registers a token: turning notifications off must stop the server
 * from producing DELTA events at all. When enabled without a Firebase project the install is still
 * recorded (server `hasPushToken=false`); with Firebase configured the [PushTokenSource] supplies
 * the real FCM token. The registration contract is identical in both cases.
 */
@Singleton
class PushRegistrationCoordinator @Inject constructor(
    private val push: PushNotificationRepository,
    private val installationId: InstallationIdProvider,
    private val tokens: PushTokenSource,
) {

    suspend fun sync(ownerId: String, enabled: Boolean): Outcome<Unit> {
        val noticeVersion = if (enabled) NOTICE_VERSION else ""
        val preferences = push.updatePreferences(ownerId, enabled, noticeVersion)
        if (preferences is Outcome.Failure) return preferences
        if (!enabled) return Outcome.Success(Unit)
        // A missing provider/token is not an error: the server accepts a device without a token.
        val token = runCatching { tokens.token() }.getOrNull().orEmpty()
        return when (val device = push.registerDevice(ownerId, installationId.installId(), token)) {
            is Outcome.Success -> Outcome.Success(Unit)
            is Outcome.Failure -> device
        }
    }

    /**
     * Sign-out: revoke this install's active registration for [ownerId] so a later push cannot
     * reach a signed-out account. Idempotent: other installs and already-revoked rows are ignored.
     */
    suspend fun revoke(ownerId: String): Outcome<Unit> {
        val devices = when (val result = push.devices(ownerId)) {
            is Outcome.Failure -> return result
            is Outcome.Success -> result.value
        }
        val installId = installationId.installId()
        var firstFailure: AppError? = null
        devices
            .filter { it.installId == installId && it.revokedAt == null }
            .forEach { device ->
                when (val result = push.revokeDevice(ownerId, device.deviceId)) {
                    is Outcome.Failure -> if (firstFailure == null) firstFailure = result.error
                    is Outcome.Success -> Unit
                }
            }
        return firstFailure?.let { Outcome.Failure(it) } ?: Outcome.Success(Unit)
    }

    companion object {
        /** Bounded disclosure id; the server rejects an enabled preference without one. */
        const val NOTICE_VERSION = "push-notice-v1"
    }
}
