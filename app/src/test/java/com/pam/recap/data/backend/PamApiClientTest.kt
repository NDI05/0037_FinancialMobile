package com.pam.recap.data.backend

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.ErrorKind
import com.pam.recap.core.result.Outcome
import com.pam.recap.core.time.ClockProvider
import com.pam.recap.core.util.PamJson
import com.pam.recap.domain.repository.BackendSessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PamApiClientTest {
    private lateinit var server: MockWebServer
    private lateinit var sessions: FakeSessions
    private lateinit var client: PamApiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        sessions = FakeSessions()
        client = PamApiClient(
            client = OkHttpClient(),
            json = PamJson,
            config = object : BackendEndpoints {
                override val isEnabled = true
                override val analysesUrl: String? = server.url("/v1/analyses").toString()
                override fun endpoint(path: String) = server.url(path).toString()
            },
            sessions = sessions,
            ioDispatcher = UnconfinedTestDispatcher(),
        )
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `summary parses integer money and category identity`() = runTest {
        server.enqueue(json(200, SUMMARY))
        val result = client.summary("u_1", "2026-11") as Outcome.Success
        assertEquals(17_500_000L, result.value.grossOutflowMinor)
        assertEquals("food", result.value.categoryTotals.single().categoryCode)
        assertEquals("Bearer access-1", server.takeRequest().getHeader("authorization"))
    }

    @Test
    fun `manual create sends one idempotency key and parses revision`() = runTest {
        server.enqueue(json(201, TRANSACTION))
        val result = client.createTransaction(
            "u_1", "manual-key-1",
            RemoteTransactionCreate(
                direction = "DEBIT", amountMinor = 17_500_000,
                eventAt = "2026-11-19T04:10:00Z", categoryId = "cat_food", description = "Synthetic",
            ),
        ) as Outcome.Success
        val request = server.takeRequest()
        assertEquals("manual-key-1", request.getHeader("Idempotency-Key"))
        assertEquals(3, result.value.revision)
        assertTrue(request.body.readUtf8().contains("\"amountMinor\":17500000"))
    }

    @Test
    fun `a 401 is renewed once and replayed`() = runTest {
        server.enqueue(json(401, """{"code":"session_stale"}"""))
        server.enqueue(json(200, SUMMARY))
        val result = client.summary("u_1", "2026-11") as Outcome.Success
        assertEquals(17_500_000L, result.value.grossOutflowMinor)
        assertEquals(1, sessions.renewals)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `a failed refresh stops without a retry loop`() = runTest {
        sessions.renewFailure = AppError.Unauthorized("refresh_rejected")
        server.enqueue(json(401, """{"code":"session_stale"}"""))
        val result = client.summary("u_1", "2026-11")
        assertTrue(result is Outcome.Failure)
        assertEquals(ErrorKind.UNAUTHORIZED, (result as Outcome.Failure).error.kind)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `deletion conflict maps to the deletion rule`() = runTest {
        server.enqueue(json(409, """{"code":"deletion_in_progress"}"""))
        val result = client.createTransaction(
            "u_1", "key-1",
            RemoteTransactionCreate("DEBIT", 1_000, eventAt = "2026-11-19T04:10:00Z"),
        )
        val error = (result as Outcome.Failure).error
        assertEquals(ErrorKind.VALIDATION, error.kind)
        assertEquals(AppErrorRules.DELETION_IN_PROGRESS, (error as AppError.Validation).rule)
    }

    @Test
    fun `deletion requires password and returns a receipt`() = runTest {
        server.enqueue(json(202, """{"id":"del_1","state":"PENDING","slaDays":7,"receiptToken":"r_1"}"""))
        val result = client.requestDeletion("u_1", "synthetic-password") as Outcome.Success
        assertEquals("r_1", result.value.receiptToken)
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("DELETE_WORKSPACE"))
        assertTrue(body.contains("synthetic-password"))
    }

    @Test
    fun `category search sends the owner-scoped query and reads the envelope`() = runTest {
        server.enqueue(
            json(
                200,
                """{"categories":[{"id":"cat_food","code":"food","label":"Makanan","kind":"EXPENSE","revision":2,"attributes":null}],
                   "search":{"scanned":3,"truncated":false},"nextCursor":"cat:next"}""",
            ),
        )
        val result = client.categories("u_1", query = "mak", kind = "EXPENSE", limit = 25) as Outcome.Success
        val request = server.takeRequest()
        assertEquals("/v1/categories?limit=25&q=mak&kind=EXPENSE", request.path)
        assertEquals(3, result.value.search?.scanned)
        assertEquals("cat:next", result.value.nextCursor)
        assertEquals("food", result.value.categories.single().code)
    }

    @Test
    fun `category enqueue and drain keep cached rows and terminal failures`() = runTest {
        server.enqueue(json(200, """{"queued":1,"cached":4,"pending":2}"""))
        server.enqueue(
            json(
                200,
                """{"state":"drained","drained":2,"pending":1,"jobs":[
                   {"id":"cj_1","transactionId":"tx_1","state":"FAILED",
                    "reasonCode":"provider_error","errorCode":"category_provider_error"}]}""",
            ),
        )

        val enqueued = client.enqueueCategoryJobs("u_1", listOf("tx_1")) as Outcome.Success
        assertEquals(4, enqueued.value.cached)
        val drained = client.drainCategoryQueue("u_1") as Outcome.Success
        val failed = drained.value.jobs.single()
        assertEquals("FAILED", failed.state)
        assertEquals("category_provider_error", failed.errorCode)
    }

    @Test
    fun `transaction search forwards every contract predicate including source`() = runTest {
        server.enqueue(
            json(
                200,
                """{"items":[],"nextCursor":null,"search":{"scanned":0,"truncated":false}}""",
            ),
        )

        val result = client.searchTransactions(
            ownerId = "u_1",
            monthId = "2026-11",
            query = "kopi",
            categoryId = "cat_food",
            direction = "DEBIT",
            limit = 50,
            cursor = null,
            bankId = "b_mandiri",
            source = "EMAIL",
        ) as Outcome.Success

        val request = server.takeRequest()
        assertEquals(
            "/v1/transactions?month=2026-11&limit=50&q=kopi&categoryId=cat_food&direction=DEBIT" +
                "&bankId=b_mandiri&source=EMAIL",
            request.path,
        )
        assertEquals(0, result.value.search?.scanned)
    }

    @Test
    fun `transaction search sends the optional day inside the month query`() = runTest {
        server.enqueue(
            json(
                200,
                """{"items":[],"nextCursor":null,"search":{"scanned":0,"truncated":false}}""",
            ),
        )

        client.searchTransactions(
            ownerId = "u_1",
            monthId = "2026-11",
            query = "",
            categoryId = null,
            direction = null,
            limit = 50,
            cursor = null,
            dayId = "2026-11-19",
        ) as Outcome.Success

        assertEquals(
            "/v1/transactions?month=2026-11&day=2026-11-19&limit=50",
            server.takeRequest().path,
        )
    }

    @Test
    fun `gmail status maps a runtime disabled backend to its own rule`() = runTest {
        server.enqueue(
            json(503, """{"code":"gmail_disabled","message":"Gmail integration is not enabled"}"""),
        )
        val result = client.gmailStatus("u_1") as Outcome.Failure
        // Not AppError.Network("backend_503"): the UI needs to explain that the server has not
        // enabled Gmail instead of offering a connect button for an outage.
        assertEquals(AppError.Validation(AppErrorRules.GMAIL_DISABLED), result.error)
        assertEquals("/v1/gmail/status", server.takeRequest().path)
    }

    @Test
    fun `gmail connect start and disconnect parse the contract projection`() = runTest {
        server.enqueue(
            json(
                200,
                """{"authorization_url":"https://accounts.google.com/o/oauth2/v2/auth?state=s",
                   "expires_at":"2026-11-24T07:10:00Z"}""",
            ),
        )
        server.enqueue(json(200, """{"disconnected":true}"""))
        val start = client.gmailConnectStart("u_1") as Outcome.Success
        assertEquals(
            "https://accounts.google.com/o/oauth2/v2/auth?state=s",
            start.value.authorizationUrl.toString(),
        )
        assertTrue(client.gmailDisconnect("u_1") is Outcome.Success)
    }

    @Test
    fun `gmail status parses the v2 sync projection additively`() = runTest {
        server.enqueue(
            json(
                200,
                """{"connected":true,"account_email_masked":"p***@gmail.com","sync_state":"backfill",
                   "connected_at":"2026-11-01T00:00:00Z","last_attempt_at":"2026-11-24T04:00:00Z",
                   "last_success_at":"2026-11-24T03:00:00Z","next_sync_at":"2026-11-24T06:00:00Z",
                   "sync_requested_at":"2026-11-24T04:30:00Z","needs_reauth":false,
                   "progress":{"phase":"backfill","month":"2026-08","months_done":2,
                               "months_total":12,"pages_done":7}}""",
            ),
        )
        val result = client.gmailStatus("u_1") as Outcome.Success
        val status = result.value
        assertTrue(status.connected)
        assertEquals("2026-08", status.progress?.month)
        assertEquals(2, status.progress?.monthsDone)
        assertEquals(7, status.progress?.pagesDone)
        assertEquals("2026-11-24T04:30:00Z", status.syncRequestedAt)
        assertEquals("/v1/gmail/status", server.takeRequest().path)
    }

    @Test
    fun `gmail status without the new fields still parses the old contract`() = runTest {
        server.enqueue(json(200, """{"connected":false}"""))
        val result = client.gmailStatus("u_1") as Outcome.Success
        // Additive contract: an older server that knows nothing about §9 must not fail the read.
        assertTrue(!result.value.connected)
        assertEquals(false, result.value.needsReauth)
        assertEquals(null, result.value.progress)
    }

    @Test
    fun `gmail sync posts one empty body and parses a queued 202`() = runTest {
        server.enqueue(
            json(
                202,
                """{"queued":true,"coalesced":false,
                   "requested_at":"2026-11-24T05:00:00Z","next_allowed_at":"2026-11-24T05:01:00Z"}""",
            ),
        )
        val result = client.gmailSync("u_1") as Outcome.Success
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/gmail/sync", request.path)
        assertTrue(result.value.queued)
        assertEquals(false, result.value.coalesced)
        assertEquals("2026-11-24T05:01:00Z", result.value.nextAllowedAt)
    }

    @Test
    fun `gmail sync parses a coalesced ack`() = runTest {
        server.enqueue(json(202, """{"queued":true,"coalesced":true}"""))
        val result = client.gmailSync("u_1") as Outcome.Success
        assertTrue(result.value.coalesced)
    }

    @Test
    fun `gmail sync 429 carries the server cooldown`() = runTest {
        // Body copied from contract §9.3: camelCase `retryAfterSeconds` plus `retryable`.
        server.enqueue(
            json(
                429,
                """{"code": "sync_cooldown", "retryable": true, "retryAfterSeconds": 24}""",
            ),
        )
        val result = client.gmailSync("u_1") as Outcome.Failure
        val error = result.error as AppError.RateLimited
        assertEquals(AppErrorRules.SYNC_COOLDOWN, error.debugDetail)
        assertEquals(24, error.retryAfterSeconds)
    }

    @Test
    fun `gmail sync 429 also tolerates a legacy snake_case retry delay`() = runTest {
        server.enqueue(
            json(429, """{"code":"sync_cooldown","retryable":true,"retry_after_seconds":30}"""),
        )
        val result = client.gmailSync("u_1") as Outcome.Failure
        val error = result.error as AppError.RateLimited
        assertEquals(30, error.retryAfterSeconds)
    }

    @Test
    fun `gmail sync 429 without retryAfterSeconds stays rate limited`() = runTest {
        server.enqueue(json(429, """{"code":"sync_cooldown","message":"wait"}"""))
        val result = client.gmailSync("u_1") as Outcome.Failure
        val error = result.error as AppError.RateLimited
        assertEquals(AppErrorRules.SYNC_COOLDOWN, error.debugDetail)
        assertEquals(null, error.retryAfterSeconds)
    }

    @Test
    fun `gmail sync maps 409 not connected and 503 disabled to their rules`() = runTest {
        server.enqueue(json(409, """{"code":"gmail_not_connected","message":"link first"}"""))
        server.enqueue(json(503, """{"code":"gmail_disabled","message":"off"}"""))
        val notLinked = client.gmailSync("u_1") as Outcome.Failure
        val disabled = client.gmailSync("u_1") as Outcome.Failure
        assertEquals(AppError.Validation(AppErrorRules.GMAIL_NOT_CONNECTED), notLinked.error)
        assertEquals(AppError.Validation(AppErrorRules.GMAIL_DISABLED), disabled.error)
    }

    @Test
    fun `notification preferences parse the default-off projection`() = runTest {
        server.enqueue(json(200, """{"enabled":false,"noticeVersion":"","updatedAt":null}"""))

        val result = client.notificationPreferences("u_1") as Outcome.Success

        assertEquals(false, result.value.enabled)
        assertEquals("", result.value.noticeVersion)
        assertEquals("/v1/me/notification-preferences", server.takeRequest().path)
    }

    @Test
    fun `updating notification preferences sends the accepted notice version`() = runTest {
        server.enqueue(
            json(200, """{"enabled":true,"noticeVersion":"notice-v1","updatedAt":"2026-12-03T00:00:00Z"}"""),
        )

        val result = client.updateNotificationPreferences("u_1", true, "notice-v1") as Outcome.Success

        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/v1/me/notification-preferences", request.path)
        assertTrue(request.body.readUtf8().contains("\"enabled\":true"))
        assertTrue(result.value.enabled)
        assertEquals("notice-v1", result.value.noticeVersion)
    }

    @Test
    fun `device registration sends the install without exposing a token`() = runTest {
        server.enqueue(
            json(
                201,
                """{"deviceId":"dev_1","installId":"install-1","platform":"ANDROID",
                   "hasPushToken":true,"activeAt":"2026-12-03T00:00:00Z","revokedAt":null}""",
            ),
        )

        val result = client.registerDevice("u_1", "install-1", "fcm-token") as Outcome.Success

        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("\"installId\":\"install-1\""))
        assertTrue(body.contains("\"platform\":\"ANDROID\""))
        assertTrue(body.contains("\"pushToken\":\"fcm-token\""))
        assertEquals("dev_1", result.value.deviceId)
        assertTrue(result.value.hasPushToken)
    }

    @Test
    fun `device revoke accepts the no-content response`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        val result = client.revokeDevice("u_1", "dev_1")

        assertTrue(result is Outcome.Success)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/v1/me/devices/dev_1", request.path)
    }

    private fun json(code: Int, body: String) = MockResponse()
        .setResponseCode(code)
        .setHeader("content-type", "application/json")
        .setBody(body)

    private class FakeSessions : BackendSessionRepository {
        override val isEnabled = true
        var renewals = 0
        var renewFailure: AppError? = null
        override suspend fun register(email: String, password: String, displayName: String?) = Outcome.Success(Unit)
        override suspend fun login(email: String, password: String) = Outcome.Success(Unit)
        override suspend fun token(ownerId: String): Outcome<String> = Outcome.Success("access-1")
        override suspend fun renew(ownerId: String, rejectedToken: String?): Outcome<String> {
            renewals++
            return renewFailure?.let { Outcome.Failure(it) } ?: Outcome.Success("access-2")
        }
        override suspend fun revoke() = Unit
        override fun clear() = Unit
    }

    private companion object {
        const val SUMMARY = """{"monthId":"2026-11","inputRevision":2,"coverage":"PARTIAL",
            "grossInflowMinor":500000000,"grossOutflowMinor":17500000,"netMinor":482500000,
            "classifiedIncomeMinor":500000000,"classifiedExpenseMinor":17500000,
            "transactionCount":1,"manualEntryCount":0,"uncategorizedCount":0,
            "categoryTotals":[{"categoryCode":"food","label":"Makan","amountMinor":17500000,"count":1}],
            "generatedAt":"2026-11-22T00:00:00Z","emailDerived":true}"""
        const val TRANSACTION = """{"id":"tx_1","categoryId":"cat_food","categoryCode":"food",
            "categoryKind":"EXPENSE","direction":"DEBIT","source":"MANUAL",
            "amountMinor":17500000,"currency":"IDR","eventAt":"2026-11-19T04:10:00Z",
            "monthId":"2026-11","fingerprint":"abc","categoryOrigin":"USER",
            "isInternalTransfer":false,"revision":3,
            "createdAt":"2026-11-22T00:00:00Z","updatedAt":"2026-11-22T00:00:00Z"}"""
    }
}
