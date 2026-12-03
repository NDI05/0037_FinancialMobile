package com.pam.recap.data.push

import com.pam.recap.data.notification.TransactionNotificationSettings
import com.pam.recap.domain.repository.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Rotates the server copy of the FCM token after `FirebaseMessagingService.onNewToken`.
 *
 * The rotation is a no-op when the owner has not opted in or no session is signed in. That keeps a
 * background token callback from writing a device row for an account that should not receive push.
 * The coordinator remains the single writer: it re-reads the current token and performs the same
 * idempotent `/v1/me/devices` sync as the settings screen.
 */
@Singleton
class PushTokenRotation @Inject constructor(
    private val settings: TransactionNotificationSettings,
    private val sessions: SessionRepository,
    private val registration: PushRegistrationCoordinator,
) {

    suspend fun onNewToken() {
        if (!settings.isEnabled()) return
        val ownerId = sessions.current()?.ownerId ?: return
        registration.sync(ownerId, enabled = true)
    }
}
