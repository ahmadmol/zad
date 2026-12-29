package com.example.feature.core.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

enum class BackupProblem { NOT_A_BACKUP, WRONG_PASSWORD, DAMAGED, TOO_NEW, INCOMPATIBLE, STORAGE }

class BackupException(val problem: BackupProblem, cause: Throwable? = null) : Exception(problem.name, cause)

/**
 * File format of an Ihsan backup, version 1:
 *
 * `IHSANBK` · version (1 byte) · PBKDF2 rounds (4) · salt (16) · nonce (12) · password check (16) · AES-256-GCM of gzip(content)
 *
 * The header is authenticated together with the content, so no part of the file can change unnoticed. The password
 * check comes from the same derivation as the key and only separates "wrong password" from "damaged file".
 */
internal object BackupCodec {
    private val MAGIC = "IHSANBK".toByteArray(Charsets.US_ASCII)
    const val FILE_VERSION: Byte = 1
    private const val ROUNDS = 210_000
    private const val SALT = 16
    private const val NONCE = 12
    private const val CHECK = 16
    private const val KEY = 32
    private const val HEADER = 7 + 1 + 4 + SALT + NONCE + CHECK
    const val MAX_BYTES = 64 * 1024 * 1024

    fun encrypt(content: ByteArray, password: String, rounds: Int = ROUNDS): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT).also(random::nextBytes)
        val nonce = ByteArray(NONCE).also(random::nextBytes)
        val derived = derive(password, salt, rounds)
        val header = ByteBuffer.allocate(HEADER).put(MAGIC).put(FILE_VERSION).putInt(rounds).put(salt).put(nonce)
            .put(derived, KEY, CHECK).array()
        return header + cipher(Cipher.ENCRYPT_MODE, derived, nonce, header).doFinal(gzip(content))
    }

    fun decrypt(file: ByteArray, password: String): ByteArray {
        if (file.size < MAGIC.size + 1 || !file.copyOf(MAGIC.size).contentEquals(MAGIC)) throw BackupException(BackupProblem.NOT_A_BACKUP)
        if (file[MAGIC.size] > FILE_VERSION) throw BackupException(BackupProblem.TOO_NEW)
        if (file.size <= HEADER) throw BackupException(BackupProblem.DAMAGED)
        val header = file.copyOf(HEADER)
        val buffer = ByteBuffer.wrap(header, MAGIC.size + 1, HEADER - MAGIC.size - 1)
        val rounds = buffer.int
        if (rounds !in 1_000..5_000_000) throw BackupException(BackupProblem.DAMAGED)
        val salt = ByteArray(SALT).also(buffer::get)
        val nonce = ByteArray(NONCE).also(buffer::get)
        val check = ByteArray(CHECK).also(buffer::get)
        val derived = derive(password, salt, rounds)
        if (!MessageDigest.isEqual(check, derived.copyOfRange(KEY, KEY + CHECK))) throw BackupException(BackupProblem.WRONG_PASSWORD)
        return try {
            gunzip(cipher(Cipher.DECRYPT_MODE, derived, nonce, header).doFinal(file, HEADER, file.size - HEADER))
        } catch (error: GeneralSecurityException) {
            throw BackupException(BackupProblem.DAMAGED, error)
        } catch (error: IOException) {
            throw BackupException(BackupProblem.DAMAGED, error)
        }
    }

    private fun cipher(mode: Int, derived: ByteArray, nonce: ByteArray, header: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(derived, 0, KEY, "AES"), GCMParameterSpec(128, nonce))
            updateAAD(header)
        }

    private fun derive(password: String, salt: ByteArray, rounds: Int): ByteArray = try {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(password.toCharArray(), salt, rounds, (KEY + CHECK) * 8)).encoded
    } catch (_: java.security.NoSuchAlgorithmException) {
        pbkdf2(password, salt, rounds, KEY + CHECK) // Android 7.1 has no HMAC-SHA256 factory.
    }

    internal fun pbkdf2(password: String, salt: ByteArray, rounds: Int, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(password.toByteArray(Charsets.UTF_8), "HmacSHA256")) }
        val out = ByteArrayOutputStream()
        var block = 1
        while (out.size() < length) {
            var step = mac.doFinal(salt + ByteBuffer.allocate(4).putInt(block++).array())
            val sum = step.copyOf()
            repeat(rounds - 1) {
                step = mac.doFinal(step)
                for (i in sum.indices) sum[i] = (sum[i].toInt() xor step[i].toInt()).toByte()
            }
            out.write(sum)
        }
        return out.toByteArray().copyOf(length)
    }

    fun gzip(content: ByteArray): ByteArray =
        ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(content) } }.toByteArray()

    fun gunzip(content: ByteArray): ByteArray = GZIPInputStream(ByteArrayInputStream(content)).use { it.readAtMost(MAX_BYTES) }
}

/** Reads everything, or fails instead of filling memory with an unexpectedly large file. */
internal fun java.io.InputStream.readAtMost(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val read = read(buffer)
        if (read < 0) return out.toByteArray()
        if (out.size() + read > limit) throw IOException("backup_too_large")
        out.write(buffer, 0, read)
    }
}
