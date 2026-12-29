package com.example.feature.core.backup

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.feature.azkar.data.local.entity.ZikrEntity
import com.example.feature.core.data.local.database.IhsanDatabase
import com.example.feature.ehsan.data.local.entity.DonationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.UUID

class BackupRestoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val folder = File(context.cacheDir, "backup-test-${UUID.randomUUID()}").apply { mkdirs() }
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val db = Room.inMemoryDatabaseBuilder(context, IhsanDatabase::class.java).build()
    private val settings = PreferenceDataStoreFactory.create(scope = scope) { File(folder, "settings.preferences_pb") }
    private val preferences = PreferenceDataStoreFactory.create(scope = scope) { File(folder, "user.preferences_pb") }
    private val manager = BackupManager(context, db, settings, preferences, {}, {})
    private val file = Uri.fromFile(File(folder, "copy.ihsan").apply { createNewFile() })
    private val size = intPreferencesKey("font_size")
    private val chosen = longPreferencesKey("tasbih_selected_id")

    @Before fun fill() = runBlocking {
        db.azkarDao().insertZikr(ZikrEntity(id = 1, title = "أ", text = "سبحان الله", category = "تسبيح", targetCount = 33, currentCount = 40))
        db.azkarDao().insertZikr(ZikrEntity(id = 7, title = "ذكر خاص", text = "ذكري", category = "أذكاري الخاصة", targetCount = 10, currentCount = 2))
        db.donationDao().insertDonation(DonationEntity(id = 3, title = "كتب مدرسية", description = "", category = "صدقة", location = "",
            type = "OFFER", status = "COMPLETED", donorName = "", phoneNumber = "", createdAt = 5, origin = "PRIVATE"))
        settings.edit { it[size] = 30; it[chosen] = 7L }
        Unit
    }

    @After fun close() = runBlocking {
        db.close(); scope.coroutineContext.job.cancelAndJoin(); folder.deleteRecursively()
        File(context.filesDir, "before_restore.bin").delete(); Unit
    }

    /** The same app on another phone: the built-in dhikr has another row id and nothing else is there. */
    private suspend fun becomeAnotherPhone() {
        db.azkarDao().deleteAllAzkar()
        db.azkarDao().insertZikr(ZikrEntity(id = 20, title = "أ", text = "سبحان الله", category = "تسبيح", targetCount = 33))
        db.donationDao().getAllDonations().first().forEach { db.donationDao().deleteDonation(it) }
        settings.edit { it.clear(); it[size] = 18 }
    }

    @Test fun aSavedCopyBringsEverythingBackAndCanBeUndone() = runBlocking {
        manager.save(file, "secret-1")
        assertTrue(requireNotNull(manager.lastBackupAt.first()) > 0)
        becomeAnotherPhone()

        val content = manager.open(file, "secret-1")
        assertEquals(1, content.summary().contributions)
        assertEquals("opening changes nothing", 0, db.donationDao().getAllDonations().first().size)

        manager.restore(content)
        assertEquals(40, db.azkarDao().getZikrById(20)?.currentCount)
        val own = db.azkarDao().getAllAzkar().first().single { it.text == "ذكري" }
        assertEquals(2, own.currentCount)
        assertEquals("the chosen dhikr follows its new row", own.id, settings.data.first()[chosen])
        assertEquals(30, settings.data.first()[size])
        assertEquals("COMPLETED", db.donationDao().getAllDonations().first().single().status)

        assertTrue(manager.canUndoRestore())
        manager.undoRestore()
        assertEquals(0, db.azkarDao().getZikrById(20)?.currentCount)
        assertEquals(18, settings.data.first()[size])
        assertEquals(0, db.donationDao().getAllDonations().first().size)
        assertFalse(manager.canUndoRestore())
    }

    @Test fun aWrongPasswordOrAnUnusableCopyChangesNothing() = runBlocking {
        manager.save(file, "secret-1")
        try { manager.open(file, "secret-2"); fail("must not open") }
        catch (error: BackupException) { assertEquals(BackupProblem.WRONG_PASSWORD, error.problem) }

        val broken = manager.open(file, "secret-1").let { it.copy(tables = it.tables + ("prayer_log" to listOf(JsonObject(emptyMap())))) }
        try { manager.restore(broken); fail("must not restore") }
        catch (error: BackupException) { assertEquals(BackupProblem.INCOMPATIBLE, error.problem) }
        assertEquals(40, db.azkarDao().getZikrById(1)?.currentCount)
        assertEquals("كتب مدرسية", db.donationDao().getAllDonations().first().single().title)
        assertEquals(30, settings.data.first()[size])
    }
}
