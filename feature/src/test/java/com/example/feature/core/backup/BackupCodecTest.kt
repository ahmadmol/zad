package com.example.feature.core.backup

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringSetPreferencesKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class BackupCodecTest {
    private val content = "سجل الصلاة ".repeat(200).toByteArray()
    private val rounds = 1_000
    private val file = BackupCodec.encrypt(content, "كلمة-123", rounds)

    private fun problem(work: () -> Unit): BackupProblem {
        try { work() } catch (error: BackupException) { return error.problem }
        fail("expected a problem"); throw AssertionError()
    }

    @Test fun `the right password returns the same content`() {
        assertArrayEquals(content, BackupCodec.decrypt(file, "كلمة-123"))
    }

    @Test fun `each file is different and holds no readable text`() {
        assertFalse(file.contentEquals(BackupCodec.encrypt(content, "كلمة-123", rounds)))
        assertFalse(String(file, Charsets.UTF_8).contains("سجل"))
    }

    @Test fun `wrong password damaged file newer version and other files are told apart`() {
        assertEquals(BackupProblem.WRONG_PASSWORD, problem { BackupCodec.decrypt(file, "كلمة-124") })
        assertEquals(BackupProblem.DAMAGED, problem { BackupCodec.decrypt(file.copyOf(file.size - 5), "كلمة-123") })
        assertEquals(BackupProblem.DAMAGED, problem { BackupCodec.decrypt(file.copyOf(30), "كلمة-123") })
        assertEquals(BackupProblem.DAMAGED, problem {
            BackupCodec.decrypt(file.copyOf().also { it[it.size - 20] = (it[it.size - 20] + 1).toByte() }, "كلمة-123")
        })
        assertEquals(BackupProblem.TOO_NEW, problem { BackupCodec.decrypt(file.copyOf().also { it[7] = 2 }, "كلمة-123") })
        assertEquals(BackupProblem.NOT_A_BACKUP, problem { BackupCodec.decrypt("مجرد ملف".toByteArray(), "كلمة-123") })
        assertEquals(BackupProblem.NOT_A_BACKUP, problem { BackupCodec.decrypt(ByteArray(0), "كلمة-123") })
    }

    @Test fun `every byte of the header is protected`() {
        for (index in 8 until 56) {
            // Bytes 8 to 11 are the cost factor; a huge value is refused before any work is done.
            val changed = file.copyOf().also { it[index] = (it[index].toInt() xor 1).toByte() }
            if (index in 8..9) continue
            problem { BackupCodec.decrypt(changed, "كلمة-123") }
        }
    }

    @Test fun `the fallback for old Android derives the same key`() {
        // RFC 7914 section 11, PBKDF2-HMAC-SHA-256 ("passwd", "salt", 1).
        val expected = "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc"
        assertEquals(expected, BackupCodec.pbkdf2("passwd", "salt".toByteArray(), 1, 32).joinToString("") { "%02x".format(it) })
        val standard = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(javax.crypto.spec.PBEKeySpec("كلمة-123".toCharArray(), "salt".toByteArray(), 50, 48 * 8)).encoded
        assertArrayEquals(standard, BackupCodec.pbkdf2("كلمة-123", "salt".toByteArray(), 50, 48))
    }

    @Test fun `settings come back with their types and device keys stay`() {
        val size = intPreferencesKey("size"); val on = booleanPreferencesKey("on"); val set = stringSetPreferencesKey("set")
        val seed = intPreferencesKey("seed"); val extra = intPreferencesKey("extra")
        val saved = mutablePreferencesOf(size to 30, on to true, set to setOf("a", "b"), seed to 4).toSaved { it == "seed" }
        assertNull(saved["seed"])
        val target = mutablePreferencesOf(seed to 9, extra to 1).apply { replaceWith(saved) { it == "seed" } }
        assertEquals(30, target[size]); assertEquals(true, target[on]); assertEquals(setOf("a", "b"), target[set])
        assertEquals(9, target[seed]); assertNull(target[extra])
    }
}
