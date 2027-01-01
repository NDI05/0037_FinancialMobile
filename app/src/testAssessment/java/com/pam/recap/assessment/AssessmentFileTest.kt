package com.pam.recap.assessment

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.pam.recap.data.prefs.SessionRepositoryImpl
import com.pam.recap.domain.model.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.time.Instant

/** D.9 — reopen a real private-format session file, without provider credentials. */
class AssessmentFileTest {
    @get:Rule val directory = TemporaryFolder()

    @Test fun sessionFileSurvivesReopenAndLogoutClearsTheOwner() = runBlocking {
        val file = directory.root.resolve("pam_session.preferences_pb")
        suspend fun open(block: suspend (SessionRepositoryImpl) -> Unit) {
            val job = Job()
            try {
                val data = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
                block(SessionRepositoryImpl(data, Dispatchers.IO))
            } finally {
                job.cancelAndJoin()
            }
        }
        val example = Session("synthetic", null, null, Instant.fromEpochMilliseconds(100), false)
        open { it.signIn(example) }
        assertTrue(file.isFile && file.length() > 0L)
        open { assertEquals(example, it.current()); it.signOut() }
        open { assertNull(it.current()) }
    }
}
