package com.pam.recap.data.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.pam.recap.core.di.IoDispatcher
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * FCM transport for the CR-010 push lane.
 *
 * Only `remoteMessage.data` reaches [PushNotificationHandler]; a notification payload is never
 * read, rendered, or logged. A valid DELTA data-map posts the existing generic local notification,
 * while malformed/unknown messages and a disabled local switch post nothing.
 *
 * `onNewToken` rotates the server registration only for an opted-in, signed-in owner. Every
 * callback is best-effort: an install without Firebase config, Play Services, or a session must
 * never crash. The token value is never logged.
 */
@AndroidEntryPoint
class PamFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var notificationHandler: PushNotificationHandler

    @Inject
    lateinit var tokenRotation: PushTokenRotation

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    /** Lazily created because Hilt injects fields after construction, in [onCreate]. */
    private val serviceScope by lazy { CoroutineScope(SupervisorJob() + ioDispatcher) }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        notificationHandler.onMessage(remoteMessage.data)
    }

    override fun onNewToken(token: String) {
        serviceScope.launch {
            runCatching { tokenRotation.onNewToken() }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
