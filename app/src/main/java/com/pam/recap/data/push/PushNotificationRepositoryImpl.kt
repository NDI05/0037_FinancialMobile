package com.pam.recap.data.push

import com.pam.recap.core.result.Outcome
import com.pam.recap.core.result.map
import com.pam.recap.data.backend.PamApiClient
import com.pam.recap.data.backend.RemoteDevice
import com.pam.recap.data.backend.RemoteNotificationPreferences
import com.pam.recap.domain.model.PushNotificationPreferences
import com.pam.recap.domain.model.RegisteredDevice
import com.pam.recap.domain.repository.PushNotificationRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Contract adapter for `/v1/me/notification-preferences` and `/v1/me/devices`.
 *
 * The push token travels only in the request body; it is never returned, logged or persisted by
 * this class. The server seals it at rest and exposes only `hasPushToken`.
 */
@Singleton
class PushNotificationRepositoryImpl @Inject constructor(
    private val api: PamApiClient,
) : PushNotificationRepository {

    override suspend fun preferences(ownerId: String): Outcome<PushNotificationPreferences> =
        api.notificationPreferences(ownerId).map { it.toDomain() }

    override suspend fun updatePreferences(
        ownerId: String,
        enabled: Boolean,
        noticeVersion: String,
    ): Outcome<PushNotificationPreferences> =
        api.updateNotificationPreferences(ownerId, enabled, noticeVersion).map { it.toDomain() }

    override suspend fun devices(ownerId: String): Outcome<List<RegisteredDevice>> =
        api.devices(ownerId).map { response -> response.items.map { it.toDomain() } }

    override suspend fun registerDevice(
        ownerId: String,
        installId: String,
        pushToken: String,
    ): Outcome<RegisteredDevice> =
        api.registerDevice(ownerId, installId, pushToken).map { it.toDomain() }

    override suspend fun revokeDevice(ownerId: String, deviceId: String): Outcome<Unit> =
        api.revokeDevice(ownerId, deviceId)

    private fun RemoteNotificationPreferences.toDomain() =
        PushNotificationPreferences(
            enabled = enabled,
            noticeVersion = noticeVersion,
            updatedAt = updatedAt,
        )

    private fun RemoteDevice.toDomain() = RegisteredDevice(
        deviceId = deviceId,
        installId = installId,
        platform = platform,
        hasPushToken = hasPushToken,
        activeAt = activeAt,
        revokedAt = revokedAt,
    )
}
