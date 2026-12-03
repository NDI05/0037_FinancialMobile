package com.pam.recap.domain.repository

import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.PushNotificationPreferences
import com.pam.recap.domain.model.RegisteredDevice

/**
 * Server-side push opt-in and Android install registration (FR-103…FR-107).
 *
 * The transport is intentionally a seam: this repository stores the explicit preference and the
 * device row, while the Firebase token source supplies the token when configured. Registering without a token
 * is valid (the server stores `hasPushToken=false`), so the app works without
 * `google-services.json` and never fabricates a token.
 */
interface PushNotificationRepository {

    suspend fun preferences(ownerId: String): Outcome<PushNotificationPreferences>

    suspend fun updatePreferences(
        ownerId: String,
        enabled: Boolean,
        noticeVersion: String,
    ): Outcome<PushNotificationPreferences>

    suspend fun devices(ownerId: String): Outcome<List<RegisteredDevice>>

    /** Idempotent per (owner, install); an empty [pushToken] clears the stored token. */
    suspend fun registerDevice(
        ownerId: String,
        installId: String,
        pushToken: String,
    ): Outcome<RegisteredDevice>

    suspend fun revokeDevice(ownerId: String, deviceId: String): Outcome<Unit>
}
