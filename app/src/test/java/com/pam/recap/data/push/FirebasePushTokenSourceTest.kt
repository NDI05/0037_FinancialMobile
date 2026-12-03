package com.pam.recap.data.push

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The FCM token source must be usable with no Firebase project at all. A test double supplies the
 * token; only manual [FirebaseOptions] (never google-services resources or network) is used to
 * create an in-process app for the "existing default app" and "runtime config" cases.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FirebasePushTokenSourceTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        deleteDefaultApps()
    }

    @After
    fun tearDown() {
        deleteDefaultApps()
    }

    private fun deleteDefaultApps() {
        FirebaseApp.getApps(context).forEach { runCatching { it.delete() } }
    }

    private fun testOptions() = FirebaseOptions.Builder()
        .setApplicationId("1:1234567890:android:pam-test")
        .setProjectId("pam-test")
        .setApiKey("test-api-key")
        .setGcmSenderId("1234567890")
        .build()

    private fun source(
        dispatcher: CoroutineDispatcher,
        options: FirebaseOptions?,
        provider: FirebaseTokenProvider,
    ) = FirebasePushTokenSource(
        context = context,
        tokenProvider = provider,
        optionsProvider = { options },
        ioDispatcher = dispatcher,
    )

    @Test
    fun `returns null without config or a default app and never asks the provider`() = runTest {
        var providerCalls = 0
        val source = source(
            dispatcher = UnconfinedTestDispatcher(testScheduler),
            options = null,
            provider = {
                providerCalls += 1
                "must-not-be-used"
            },
        )

        assertNull(source.token())
        assertEquals(0, providerCalls)
    }

    @Test
    fun `returns the provider token when a default app already exists`() = runTest {
        FirebaseApp.initializeApp(context, testOptions())
        var providerCalls = 0
        val source = source(
            dispatcher = UnconfinedTestDispatcher(testScheduler),
            options = null,
            provider = {
                providerCalls += 1
                "fcm-token-1"
            },
        )

        assertEquals("fcm-token-1", source.token())
        assertEquals(1, providerCalls)
    }

    @Test
    fun `initializes a default app from complete runtime options`() = runTest {
        val source = source(
            dispatcher = UnconfinedTestDispatcher(testScheduler),
            options = testOptions(),
            provider = {
                FirebaseApp.getInstance().options.projectId
            },
        )

        assertEquals("pam-test", source.token())
        assertNotNull(FirebaseApp.getInstance())
    }

    @Test
    fun `returns null when the provider throws`() = runTest {
        FirebaseApp.initializeApp(context, testOptions())
        val source = source(
            dispatcher = UnconfinedTestDispatcher(testScheduler),
            options = null,
            provider = { error("transport unavailable") },
        )

        assertNull(source.token())
    }

    @Test
    fun `returns null for a blank provider token`() = runTest {
        FirebaseApp.initializeApp(context, testOptions())
        val source = source(
            dispatcher = UnconfinedTestDispatcher(testScheduler),
            options = null,
            provider = { "   " },
        )

        assertNull(source.token())
    }

    @Test
    fun `blank or partial runtime values never build options`() {
        assertNull(FirebasePushTokenSource.optionsFromConfig("", "", "", ""))
        assertNull(
            FirebasePushTokenSource.optionsFromConfig(
                applicationId = "",
                projectId = "pam-test",
                apiKey = "key",
                senderId = "123",
            ),
        )
        assertNull(
            FirebasePushTokenSource.optionsFromConfig(
                applicationId = "1:123:android:pam",
                projectId = "pam-test",
                apiKey = "",
                senderId = "123",
            ),
        )
        assertNull(
            FirebasePushTokenSource.optionsFromConfig(
                applicationId = "1:123:android:pam",
                projectId = "pam-test",
                apiKey = "key",
                senderId = " ",
            ),
        )
    }

    @Test
    fun `complete runtime values build options without any Firebase resource`() {
        val options = FirebasePushTokenSource.optionsFromConfig(
            applicationId = "1:1234567890:android:pam-test",
            projectId = "pam-test",
            apiKey = "test-api-key",
            senderId = "1234567890",
        )

        assertNotNull(options)
        assertEquals("1:1234567890:android:pam-test", options?.applicationId)
        assertEquals("pam-test", options?.projectId)
        assertEquals("test-api-key", options?.apiKey)
        assertEquals("1234567890", options?.gcmSenderId)
        assertTrue(options?.applicationId?.isNotBlank() == true)
    }
}
