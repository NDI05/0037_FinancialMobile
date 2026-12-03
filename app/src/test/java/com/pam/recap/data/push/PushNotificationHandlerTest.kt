package com.pam.recap.data.push

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.data.notification.TransactionNotificationSettings
import com.pam.recap.data.notification.TransactionNotifications
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/**
 * The FCM data path is a delta signal only. A valid DELTA map posts the existing generic local
 * notification once; malformed/disabled messages post nothing; and no amount, merchant, event id,
 * or email from the payload is rendered in the notification or written to logcat.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PushNotificationHandlerTest {

    private lateinit var context: Context
    private lateinit var settings: TransactionNotificationSettings
    private lateinit var handler: PushNotificationHandler
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        context = app
        settings = TransactionNotificationSettings(context)
        settings.clearAllForTest()
        settings.setEnabled(true)
        handler = PushNotificationHandler(context, settings)
        notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.cancelAll()
        ShadowLog.clear()
    }

    @Test
    fun `valid delta data posts exactly one notification`() {
        val accepted = handler.onMessage(mapOf("type" to "DELTA", "eventId" to "evt_123"))

        assertTrue(accepted)
        val shadow = shadowOf(notificationManager)
        assertEquals(1, shadow.size())
        val notification = shadow.getNotification(TransactionNotifications.NOTIFICATION_ID)
        val title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()
            .orEmpty()
        val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT)
            ?.toString()
            .orEmpty()
        assertTrue(title.isNotBlank())
        assertTrue(text.isNotBlank())
    }

    @Test
    fun `malformed or unknown payload posts nothing`() {
        assertFalse(handler.onMessage(mapOf("type" to "BACKFILL", "eventId" to "evt_123")))
        assertFalse(handler.onMessage(mapOf("eventId" to "evt_123")))
        assertFalse(handler.onMessage(emptyMap()))

        assertEquals(0, shadowOf(notificationManager).size())
    }

    @Test
    fun `disabled local switch posts nothing`() {
        settings.setEnabled(false)

        val accepted = handler.onMessage(mapOf("type" to "DELTA", "eventId" to "evt_123"))

        assertFalse(accepted)
        assertEquals(0, shadowOf(notificationManager).size())
    }

    @Test
    fun `payload financial fields are never rendered or logged`() {
        val eventId = "evt_999"
        val amount = "150000"
        val merchant = "Kopi Kenangan"
        val email = "rahasia@example.com"

        val accepted = handler.onMessage(
            mapOf(
                "type" to "DELTA",
                "eventId" to eventId,
                "amount" to amount,
                "merchant" to merchant,
                "email" to email,
            ),
        )

        assertTrue(accepted)
        val notification =
            shadowOf(notificationManager).getNotification(TransactionNotifications.NOTIFICATION_ID)
        val rendered = notification.extras.toString()
        listOf(eventId, amount, merchant, email).forEach { secret ->
            assertFalse("payload value leaked into the notification: $secret", rendered.contains(secret))
            assertFalse(
                "payload value leaked into logcat: $secret",
                ShadowLog.getLogs().any { log -> log.msg.orEmpty().contains(secret) },
            )
        }
    }
}
