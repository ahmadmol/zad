package com.example.feature.quran.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.quran.domain.model.RecitationPosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReadingAndRecitationPersistenceTest {
    @get:Rule val directory = TemporaryFolder()

    @Test fun playbackOfAnotherSurahDoesNotReplaceReadingAcrossRestarts() = runBlocking {
        val file = directory.root.resolve("test.preferences_pb")
        val recitation = RecitationPosition(18, 10, "Alafasy_128kbps")
        var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        fun preferences() = UserPreferences(PreferenceDataStoreFactory.create(scope = scope) { file })
        try {
            val first = preferences()
            first.saveLastRead(2, 255)
            assertNull(first.lastRecitationPosition.first())
            first.saveLastRecitation(recitation)
            scope.cancel()
            scope.coroutineContext[Job]?.join()
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

            val reopened = preferences()
            assertEquals(2 to 255, reopened.lastReadPosition.first())
            assertEquals(recitation, reopened.lastRecitationPosition.first())
            reopened.saveLastRead(2, 256)
            assertEquals(recitation, reopened.lastRecitationPosition.first())
        } finally {
            scope.cancel()
            scope.coroutineContext[Job]?.join()
        }
    }
}
