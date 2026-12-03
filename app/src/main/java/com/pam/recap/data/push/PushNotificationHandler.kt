package com.pam.recap.data.push

import android.content.Context
import com.pam.recap.data.notification.TransactionNotificationSettings
import com.pam.recap.data.notification.TransactionNotifications
import com.pam.recap.domain.model.PushNotificationPayloadParser
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The receiving seam for a future `FirebaseMessagingService`.
 *
 * The service should forward only the data map here. Unknown/malformed payloads are ignored, a
 * disabled local switch posts nothing, and the notification copy is generic: no amount, merchant,
 * email or transaction id from the push is ever read or rendered (BR-11/NFR-18).
 */
@Singleton
class PushNotificationHandler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: TransactionNotificationSettings,
) {

    /** Returns true when the payload was accepted and a notification was posted. */
    fun onMessage(data: Map<String, String>): Boolean {
        PushNotificationPayloadParser.parse(data) ?: return false
        if (!settings.isEnabled()) return false
        TransactionNotifications.postPushDelta(context)
        return true
    }
}
