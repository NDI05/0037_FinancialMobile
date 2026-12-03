package com.pam.recap.data.push

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pam.recap.core.result.Outcome
import com.pam.recap.data.notification.TransactionNotificationSettings
import com.pam.recap.domain.model.PushNotificationPreferences
import com.pam.recap.domain.model.RegisteredDevice
import com.pam.recap.domain.model.Session
import com.pam.recap.domain.repository.PushNotificationRepository
import com.pam.recap.testing.FakeSessionRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * `onNewToken` may arrive in the background at any time. Rotation is allowed only after the owner
 * opted in and a session is signed in; otherwise it must be a strict no-op. When allowed, the
 * coordinator performs one idempotent device sync, never a second hidden write.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PushTokenRotationTest {

    private lateinit var settings: TransactionNotificationSettings
    private lateinit var sessions: FakeSessionRepository
    private lateinit var push: FakePushRepository
    private lateinit var rotation: PushTokenRotation

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        settings = TransactionNotificationSettings(context)
        settings.clearAllForTest()
        sessions = FakeSessionRepository()
        push = FakePushRepository()
        rotation = PushTokenRotation(
            settings = settings,
            sessions = sessions,
            registration = PushRegistrationCoordinator(
                push = push,
                installationId = { "install-1" },
                tokens = object : PushTokenSource {
                    override suspend fun token(): String = "fcm-token-1"
                },
            ),
        )
    }

    @Test
    fun `enabled with a signed-in session triggers exactly one sync`() = runTest {
        settings.setEnabled(true)
        sessions.signIn(session())

        rotation.onNewToken()

        assertEquals(
            listOf(Triple("u_1", true, PushRegistrationCoordinator.NOTICE_VERSION)),
            push.preferenceCalls,
        )
        assertEquals(listOf(Triple("u_1", "install-1", "fcm-token-1")), push.registerCalls)
    }

    @Test
    fun `disabled switch does not sync even with a session`() = runTest {
        sessions.signIn(session())

        rotation.onNewToken()

        assertTrue(push.preferenceCalls.isEmpty())
        assertTrue(push.registerCalls.isEmpty())
    }

    @Test
    fun `enabled without a session does not sync`() = runTest {
        settings.setEnabled(true)

        rotation.onNewToken()

        assertTrue(push.preferenceCalls.isEmpty())
        assertTrue(push.registerCalls.isEmpty())
    }

    private fun session() = Session(
        ownerId = "u_1",
        displayName = "Owner",
        mailboxLabel = null,
        signedInAt = Instant.parse("2026-12-03T00:00:00Z"),
        isDemo = false,
    )

    private class FakePushRepository : PushNotificationRepository {
        val preferenceCalls = mutableListOf<Triple<String, Boolean, String>>()
        val registerCalls = mutableListOf<Triple<String, String, String>>()

        override suspend fun preferences(ownerId: String): Outcome<PushNotificationPreferences> =
            Outcome.Success(PushNotificationPreferences(enabled = false, noticeVersion = ""))

        override suspend fun updatePreferences(
            ownerId: String,
            enabled: Boolean,
            noticeVersion: String,
        ): Outcome<PushNotificationPreferences> {
            preferenceCalls += Triple(ownerId, enabled, noticeVersion)
            return Outcome.Success(
                PushNotificationPreferences(enabled = enabled, noticeVersion = noticeVersion),
            )
        }

        override suspend fun devices(ownerId: String): Outcome<List<RegisteredDevice>> =
            Outcome.Success(emptyList())

        override suspend fun registerDevice(
            ownerId: String,
            installId: String,
            pushToken: String,
        ): Outcome<RegisteredDevice> {
            registerCalls += Triple(ownerId, installId, pushToken)
            return Outcome.Success(
                RegisteredDevice(
                    deviceId = "dev_this",
                    installId = installId,
                    platform = "ANDROID",
                    hasPushToken = pushToken.isNotEmpty(),
                ),
            )
        }

        override suspend fun revokeDevice(ownerId: String, deviceId: String): Outcome<Unit> =
            Outcome.Success(Unit)
    }
}
