package com.example.feature.reminders

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.feature.azkar.data.local.SettingsManager
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReminderPolicyTest {
    @get:Rule val folder = TemporaryFolder()
    private val base = AzkarReminderConfig(true, 7, 0, null)
    private val zone = ZoneId.of("Asia/Damascus")
    private val now = Instant.parse("2026-12-17T04:00:00Z")

    @Test fun disabledPausedAndStaleOccurrences() {
        val today = LocalDate.parse("2026-12-17").toEpochDay()
        assertNull(ReminderPolicy.next(base.copy(enabled=false), now, zone))
        assertEquals(now.plusSeconds(86400), ReminderPolicy.next(base.copy(pausedDay=today), now.minusSeconds(1), zone))
        val time = now.toEpochMilli()
        assertTrue(ReminderPolicy.eligible(base, now, time, zone))
        assertFalse(ReminderPolicy.eligible(base.copy(pausedDay=today), now, time, zone))
        assertFalse(ReminderPolicy.eligible(base.copy(lastEvent=time), now, time, zone))
        assertFalse(ReminderPolicy.eligible(base, now.plusSeconds(5401), time, zone))
        assertFalse(ReminderPolicy.eligible(base, now.minusSeconds(1), time, zone))
    }

    @Test fun localClockGapAndRepeatedHour() {
        val berlin = ZoneId.of("Europe/Berlin")
        val config = base.copy(hour=2, minute=30)
        assertEquals(Instant.parse("2026-03-29T01:00:00Z"),
            ReminderPolicy.next(config, Instant.parse("2026-03-28T21:00:00Z"), berlin))
        assertEquals(Instant.parse("2026-10-26T01:30:00Z"),
            ReminderPolicy.next(config, Instant.parse("2026-10-25T00:31:00Z"), berlin))
    }

    @Test fun everyDuaInRotationOpensItsOwnVerifiedRecord() {
        val ids = (0L..6L).map { ReminderPolicy.message(AzkarReminderKind.DUA, LocalDate.ofEpochDay(it)).duaId!! }
        assertEquals(7, ids.distinct().size)
        val edition = java.io.File("src/main/assets/verified_duas.json").readText()
        ids.forEach { assertTrue(ReminderPolicy.validDua(it)); assertTrue(Regex("\"id\"\\s*:\\s*$it\\b").containsMatchIn(edition)) }
        assertFalse(ReminderPolicy.validDua(-1))
    }

    @Test fun freshInstallIsOptInAndNeverOverwritesLaterEdits() = runTest {
        val settings = SettingsManager(PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("fresh.preferences_pb")
        })
        settings.initializeReminders(false)
        assertTrue(settings.morningReminderEnabledFlow.first())
        settings.initializeReminders(true)
        AzkarReminderKind.entries.forEach { assertFalse(settings.reminderConfig(it).first().enabled) }
        settings.setMorningReminder(true, 6, 5)
        settings.setOnlyRemaining(AzkarReminderKind.MORNING, true)
        settings.initializeReminders(true)
        assertTrue(settings.morningReminderEnabledFlow.first())
        assertTrue(settings.reminderConfig(AzkarReminderKind.MORNING).first().onlyRemaining)
    }

    @Test fun legacyKeysSurviveStylePauseAndIndependentEdits() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("test.preferences_pb")
        }
        val settings = SettingsManager(store)
        settings.setMorningReminder(false, 8, 32)
        settings.setEveningReminder(true, 16, 17)
        settings.setReminder("SALAWAT", false, 11, 50)
        settings.recordReminderRun("MORNING", 177L)
        val am = AzkarReminderKind.MORNING
        val pm = AzkarReminderKind.EVENING
        assertEquals(AzkarReminderConfig(false,8,32,177L), settings.reminderConfig(am).first())
        settings.setReminderStyle(pm, ReminderStyle.PROMINENT)
        settings.pauseReminder(pm, 20500L)
        settings.setReminder("DUA", true, 10, 12)
        settings.initializeReminders(true)
        val reopened = SettingsManager(store)
        assertEquals(AzkarReminderConfig(true,16,17,null,ReminderStyle.PROMINENT,20500L), reopened.reminderConfig(pm).first())
        assertEquals(false, reopened.reminderConfig(AzkarReminderKind.SALAWAT).first().enabled)
        assertFalse(reopened.morningReminderEnabledFlow.first())
        assertEquals(32, reopened.morningReminderMinuteFlow.first())
    }
}
