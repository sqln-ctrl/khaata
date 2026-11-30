package com.example.khaata.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator
import org.bouncycastle.crypto.params.KeyParameter

// Deliberately not data classes: generated toString must not reveal credential material.
class PinVerifier(val salt: ByteArray, val digest: ByteArray)

interface PinHasher {
    fun create(pin: CharArray): PinVerifier
    fun matches(pin: CharArray, verifier: PinVerifier): Boolean
}

class Pbkdf2PinHasher : PinHasher {
    override fun create(pin: CharArray): PinVerifier {
        require(PinPolicy.isValid(pin))
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        return PinVerifier(salt, derive(pin, salt))
    }

    override fun matches(pin: CharArray, verifier: PinVerifier): Boolean {
        require(verifier.salt.size == SALT_BYTES && verifier.digest.size == HASH_BYTES)
        val candidate = derive(pin, verifier.salt)
        return try {
            MessageDigest.isEqual(verifier.digest, candidate)
        } finally {
            candidate.fill(0)
        }
    }

    private fun derive(pin: CharArray, salt: ByteArray): ByteArray {
        // PIN input is ASCII digits. No plaintext String or installed JCA provider is needed.
        val bytes = ByteArray(pin.size) { pin[it].code.toByte() }
        return try {
            val generator = PKCS5S2ParametersGenerator(SHA256Digest())
            generator.init(bytes, salt, ITERATIONS)
            (generator.generateDerivedParameters(HASH_BYTES * 8) as KeyParameter).key
        } finally {
            bytes.fill(0)
        }
    }

    companion object {
        const val ITERATIONS = 600_000
        const val SALT_BYTES = 16
        const val HASH_BYTES = 32
    }
}
