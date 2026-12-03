package com.pam.recap.data.push

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.PushNotificationPreferences
import com.pam.recap.domain.model.RegisteredDevice
import com.pam.recap.domain.repository.PushNotificationRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Push opt-in device lane: the preference is written before the device row, a disabled preference
 * never registers, a missing token is legal (`hasPushToken=false`), and revoke targets only this
 * install's active registration.
 */
class PushRegistrationCoordinatorTest {

    private val liveDevice = RegisteredDevice(
        deviceId = "dev_this",
        installId = "install-1",
        platform = "ANDROID",
        hasPushToken = true,
    )

    @Test
    fun `enabled writes the notice version then registers this install with a token`() = runTest {
        val push = FakePushRepository()
        val coordinator = coordinator(push, token = "fcm-token-1")

        val result = coordinator.sync("u_1", enabled = true)

        assertTrue(result is Outcome.Success)
        assertEquals(
            listOf(Triple("u_1", true, PushRegistrationCoordinator.NOTICE_VERSION)),
            push.preferenceCalls,
        )
        assertEquals(listOf(Triple("u_1", "install-1", "fcm-token-1")), push.registerCalls)
    }

    @Test
    fun `disabled writes an empty notice version and never registers`() = runTest {
        val push = FakePushRepository()
        val coordinator = coordinator(push, token = "fcm-token-1")

        val result = coordinator.sync("u_1", enabled = false)

        assertTrue(result is Outcome.Success)
        assertEquals(listOf(Triple("u_1", false, "")), push.preferenceCalls)
        assertTrue(push.registerCalls.isEmpty())
    }

    @Test
    fun `a missing token still registers the install without a token`() = runTest {
        val push = FakePushRepository()
        val coordinator = coordinator(push, token = null)

        val result = coordinator.sync("u_1", enabled = true)

        assertTrue(result is Outcome.Success)
        assertEquals(listOf(Triple("u_1", "install-1", "")), push.registerCalls)
    }

    @Test
    fun `a failed preference write stops before touching the device row`() = runTest {
        val push = FakePushRepository()
        push.preferenceFailure = AppError.Network("backend_unreachable")
        val coordinator = coordinator(push, token = "fcm-token-1")

        val result = coordinator.sync("u_1", enabled = true)

        assertTrue(result is Outcome.Failure)
        assertTrue(push.registerCalls.isEmpty())
    }

    @Test
    fun `revoke only targets this install's active registration`() = runTest {
        val push = FakePushRepository()
        push.devices = listOf(
            liveDevice,
            liveDevice.copy(deviceId = "dev_other", installId = "install-2"),
            liveDevice.copy(deviceId = "dev_revoked", revokedAt = "2026-12-02T00:00:00Z"),
        )
        val coordinator = coordinator(push, token = null)

        val result = coordinator.revoke("u_1")

        assertTrue(result is Outcome.Success)
        assertEquals(listOf("dev_this"), push.revokedDeviceIds)
    }

    private fun coordinator(push: FakePushRepository, token: String?) =
        PushRegistrationCoordinator(
            push = push,
            installationId = { "install-1" },
            tokens = object : PushTokenSource {
                override suspend fun token(): String? = token
            },
        )

    private class FakePushRepository : PushNotificationRepository {
        val preferenceCalls = mutableListOf<Triple<String, Boolean, String>>()
        val registerCalls = mutableListOf<Triple<String, String, String>>()
        val revokedDeviceIds = mutableListOf<String>()

        var devices: List<RegisteredDevice> = emptyList()
        var preferenceFailure: AppError? = null

        override suspend fun preferences(ownerId: String): Outcome<PushNotificationPreferences> =
            Outcome.Success(PushNotificationPreferences(enabled = false, noticeVersion = ""))

        override suspend fun updatePreferences(
            ownerId: String,
            enabled: Boolean,
            noticeVersion: String,
        ): Outcome<PushNotificationPreferences> {
            preferenceFailure?.let { return Outcome.Failure(it) }
            preferenceCalls += Triple(ownerId, enabled, noticeVersion)
            return Outcome.Success(
                PushNotificationPreferences(enabled = enabled, noticeVersion = noticeVersion),
            )
        }

        override suspend fun devices(ownerId: String): Outcome<List<RegisteredDevice>> =
            Outcome.Success(devices)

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

        override suspend fun revokeDevice(ownerId: String, deviceId: String): Outcome<Unit> {
            revokedDeviceIds += deviceId
            return Outcome.Success(Unit)
        }
    }
}
