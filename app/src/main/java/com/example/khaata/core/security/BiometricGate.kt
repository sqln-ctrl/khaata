package com.example.khaata.core.security

import android.app.Activity
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.annotation.RequiresApi
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Biometric-gated proof, invalidated when the device's biometric enrollment changes. */
@RequiresApi(28)
class BiometricGate(private val activity: Activity) {
    private val proofFile = File(activity.noBackupFilesDir, "biometric-proof.v1")
    private val store get() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private var signal: CancellationSignal? = null
    private val marker = "Khaata biometric proof v1".toByteArray(Charsets.UTF_8)

    fun isConfigured(): Boolean = proofFile.isFile && runCatching { store.containsAlias(ALIAS) }.getOrDefault(false)
    fun cancel() { signal?.cancel(); signal = null }

    fun disable() { cancel(); proofFile.delete(); store.deleteEntry(ALIAS) }

    fun setup(stillAuthorized: () -> Boolean, complete: (String?) -> Unit) {
        try {
            disable()
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true).build())
            val key = generator.generateKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
            prompt(cipher, "Enable biometric access") { authenticated ->
                if (authenticated != null && stillAuthorized()) {
                    try {
                        val encrypted = authenticated.doFinal(marker)
                        val temp = File(activity.noBackupFilesDir, "biometric-proof.tmp")
                        temp.outputStream().use { it.write(authenticated.iv); it.write(encrypted); it.fd.sync() }
                        check(temp.renameTo(proofFile))
                        complete(null)
                    } catch (_: Exception) { disable(); complete("Could not enable biometric access.") }
                } else { disable(); complete("Biometric setup was cancelled.") }
            }
        } catch (_: Exception) { runCatching { disable() }; complete("Biometric access is unavailable. Check your device enrollment.") }
    }

    fun authenticate(title: String, stillAuthorized: () -> Boolean, complete: (Boolean) -> Unit) {
        try {
            val bytes = proofFile.readBytes()
            require(bytes.size in 29..256)
            val key = store.getKey(ALIAS, null) as SecretKey
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes.copyOfRange(0, 12))) }
            prompt(cipher, title) { authenticated ->
                val valid = try { authenticated != null && stillAuthorized() && authenticated.doFinal(bytes, 12, bytes.size - 12).contentEquals(marker) } catch (_: Exception) { false }
                complete(valid)
            }
        } catch (_: Exception) { complete(false) }
    }

    private fun prompt(cipher: Cipher, title: String, complete: (Cipher?) -> Unit) {
        cancel()
        val cancellation = CancellationSignal().also { signal = it }
        var completed = false
        fun finish(result: Cipher?) { if (!completed) { completed = true; if (signal === cancellation) signal = null; complete(result) } }
        val builder = BiometricPrompt.Builder(activity).setTitle(title).setNegativeButton("Cancel", activity.mainExecutor) { _, _ -> cancellation.cancel(); finish(null) }
        if (Build.VERSION.SDK_INT >= 30) builder.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG)
        builder.build().authenticate(BiometricPrompt.CryptoObject(cipher), cancellation, activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { finish(result.cryptoObject?.cipher) }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { finish(null) }
            })
    }
    private companion object { const val ALIAS = "khaata.biometric.v1" }
}
