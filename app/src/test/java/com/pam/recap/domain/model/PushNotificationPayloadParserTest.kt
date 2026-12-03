package com.pam.recap.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Push data is a delta signal only (BR-11/NFR-18): anything that is not `type=DELTA` with a
 * bounded event id is ignored, and financial fields carried by a payload are never modelled.
 */
class PushNotificationPayloadParserTest {

    @Test
    fun `accepts a delta event id`() {
        val parsed = PushNotificationPayloadParser.parse(
            mapOf("type" to "DELTA", "eventId" to "evt_123"),
        )

        assertEquals(PushNotificationPayload.Delta("evt_123"), parsed)
    }

    @Test
    fun `trims the event id`() {
        val parsed = PushNotificationPayloadParser.parse(
            mapOf("type" to "DELTA", "eventId" to "  evt_123  "),
        )

        assertEquals(PushNotificationPayload.Delta("evt_123"), parsed)
    }

    @Test
    fun `ignores financial fields on an otherwise valid payload`() {
        val parsed = PushNotificationPayloadParser.parse(
            mapOf(
                "type" to "DELTA",
                "eventId" to "evt_123",
                "amount" to "150000",
                "merchant" to "Kopi Kenangan",
                "emailBody" to "secret",
            ),
        )

        assertEquals(PushNotificationPayload.Delta("evt_123"), parsed)
    }

    @Test
    fun `rejects a missing or unknown type`() {
        assertNull(PushNotificationPayloadParser.parse(mapOf("eventId" to "evt_123")))
        assertNull(
            PushNotificationPayloadParser.parse(
                mapOf("type" to "BACKFILL", "eventId" to "evt_123"),
            ),
        )
    }

    @Test
    fun `rejects a blank event id`() {
        assertNull(
            PushNotificationPayloadParser.parse(
                mapOf("type" to "DELTA", "eventId" to "   "),
            ),
        )
        assertNull(PushNotificationPayloadParser.parse(mapOf("type" to "DELTA")))
    }

    @Test
    fun `rejects an oversized event id`() {
        val oversized = "e".repeat(129)

        assertNull(
            PushNotificationPayloadParser.parse(
                mapOf("type" to "DELTA", "eventId" to oversized),
            ),
        )
        assertTrue(
            PushNotificationPayloadParser.parse(
                mapOf("type" to "DELTA", "eventId" to "e".repeat(128)),
            ) is PushNotificationPayload.Delta,
        )
    }
}
