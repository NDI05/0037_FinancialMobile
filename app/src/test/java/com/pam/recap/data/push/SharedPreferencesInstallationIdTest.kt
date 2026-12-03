package com.pam.recap.data.push

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Device registration is idempotent per install id, so the id must survive process restarts and
 * stay within the server's 1–128 character bound. It is a generated UUID, never a hardware id.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SharedPreferencesInstallationIdTest {

    @Test
    fun `install id is stable across instances and bounded`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val first = SharedPreferencesInstallationId(context)
        val second = SharedPreferencesInstallationId(context)

        val installId = first.installId()

        assertTrue(installId.isNotBlank())
        assertTrue(installId.length in 1..128)
        assertEquals(installId, second.installId())

        first.resetForTest()

        assertNotEquals(installId, first.installId())
    }
}
