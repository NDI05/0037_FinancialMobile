package com.pam.recap.domain.model

/**
 * Server-side notification opt-in (contract `/v1/me/notification-preferences`). It mirrors the
 * local switch so a push delivery decision is not made only on the device. The notice version is
 * the disclosure the owner accepted; an enabled preference always carries one.
 */
data class PushNotificationPreferences(
    val enabled: Boolean,
    val noticeVersion: String,
    val updatedAt: String? = null,
)

/** One registered Android install; the server never returns the sealed push token. */
data class RegisteredDevice(
    val deviceId: String,
    val installId: String,
    val platform: String,
    val hasPushToken: Boolean,
    val activeAt: String? = null,
    val revokedAt: String? = null,
)

/**
 * A push data payload from the backend. Only the delta signal is accepted; transaction amounts,
 * merchant names, email text and any other financial field are deliberately not modelled, so they
 * can never be logged or rendered from a push (NFR-18/BR-11).
 */
sealed interface PushNotificationPayload {
    data class Delta(val eventId: String) : PushNotificationPayload
}

object PushNotificationPayloadParser {
    private const val MAX_EVENT_ID = 128

    /** Returns null for every payload this app must ignore, including malformed or unknown types. */
    fun parse(data: Map<String, String>): PushNotificationPayload.Delta? {
        if (data["type"] != "DELTA") return null
        val eventId = data["eventId"]?.trim().orEmpty()
        if (eventId.isEmpty() || eventId.length > MAX_EVENT_ID) return null
        return PushNotificationPayload.Delta(eventId)
    }
}
