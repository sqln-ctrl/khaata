package com.example.khaata.core.security

class PinRecord(
    val verifier: PinVerifier,
    val failures: Int = 0,
    val retryAtMillis: Long = 0,
    val pinLength: Int? = null,
)

interface PinStore {
    /** Null means never enrolled. Corrupt or unavailable storage must throw, never return null. */
    fun read(): PinRecord?
    fun write(record: PinRecord)
}
