package com.example.khaata.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypts only a salted verifier and retry state; the PIN itself is never persisted. */
class KeystorePinStore(context: Context) : PinStore {
    private val file = File(context.noBackupFilesDir, "pin.v1")
    private val atomicFile = AtomicFile(file)
    private val keyStore: KeyStore get() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    override fun read(): PinRecord? {
        if (!file.exists() && !File(file.path + ".bak").exists()) {
            // A missing credential file on an enrolled installation is not first-run setup.
            check(!keyStore.containsAlias(KEY_ALIAS)) { "PIN credential is missing" }
            return null
        }
        val encrypted = atomicFile.openRead().use { input ->
            val bytes = ByteArray(4097)
            var count = 0
            while (count < bytes.size) {
                val read = input.read(bytes, count, bytes.size - count)
                if (read == -1) break
                count += read
            }
            check(count in 29..4096) { "Invalid PIN credential length" }
            bytes.copyOf(count)
        }
        check(encrypted[0] == FORMAT_VERSION.toByte()) { "Unsupported PIN format" }
        val key = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: error("PIN key is unavailable")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, encrypted.copyOfRange(1, 13)))
        cipher.updateAAD(AAD)
        val plain = cipher.doFinal(encrypted, 13, encrypted.size - 13)
        return try {
            DataInputStream(ByteArrayInputStream(plain)).use { input ->
                check(input.readInt() == FORMAT_VERSION) { "Unsupported verifier version" }
                val salt = ByteArray(Pbkdf2PinHasher.SALT_BYTES).also(input::readFully)
                val hash = ByteArray(Pbkdf2PinHasher.HASH_BYTES).also(input::readFully)
                val failures = input.readInt()
                val retryAt = input.readLong()
                val pinLength = if (input.available() == 0) null else input.readInt()
                check(failures in 0..MAX_FAILURES && retryAt >= 0 && input.available() == 0)
                check(pinLength == null || pinLength == 4 || pinLength in 6..PinPolicy.LEGACY_MAX_LENGTH)
                PinRecord(PinVerifier(salt, hash), failures, retryAt, pinLength)
            }
        } finally {
            plain.fill(0)
        }
    }

    override fun write(record: PinRecord) {
        require(record.verifier.salt.size == Pbkdf2PinHasher.SALT_BYTES)
        require(record.verifier.digest.size == Pbkdf2PinHasher.HASH_BYTES)
        require(record.failures in 0..MAX_FAILURES && record.retryAtMillis >= 0)
        require(record.pinLength == null || record.pinLength == 4 || record.pinLength in 6..PinPolicy.LEGACY_MAX_LENGTH)
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        val key = existingKey ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply {
                init(KeyGenParameterSpec.Builder(KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build())
            }.generateKey()
        val plain = ByteArrayOutputStream().apply {
            DataOutputStream(this).use { output ->
                output.writeInt(FORMAT_VERSION)
                output.write(record.verifier.salt)
                output.write(record.verifier.digest)
                output.writeInt(record.failures)
                output.writeLong(record.retryAtMillis)
                record.pinLength?.let(output::writeInt)
            }
        }.toByteArray()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(AAD)
        val encrypted = try { cipher.doFinal(plain) } finally { plain.fill(0) }
        check(cipher.iv.size == 12)
        val output = atomicFile.startWrite()
        try {
            output.write(FORMAT_VERSION)
            output.write(cipher.iv)
            output.write(encrypted)
            atomicFile.finishWrite(output)
        } catch (exception: Exception) {
            atomicFile.failWrite(output)
            throw exception
        }
    }

    companion object {
        private const val KEY_ALIAS = "khaata.pin.v1"
        private const val FORMAT_VERSION = 1
        const val MAX_FAILURES = 10
        private val AAD = "Khaata/PIN/v1".toByteArray(Charsets.US_ASCII)
    }
}
