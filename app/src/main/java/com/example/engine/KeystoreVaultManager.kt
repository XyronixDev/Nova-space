package com.example.engine

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES-256-GCM sealer for virtual workspace manifests.
 * Never hardcodes cryptographic keys; transparently reports whether Keystore sealing is active.
 */
class KeystoreVaultManager {
    private val keyAlias = "nexus_space_manifest_aes256_v1"
    private val transformation = "AES/GCM/NoPadding"

    data class SealedPayload(
        val encoded: String,
        val encryptedWithKeystore: Boolean
    )

    fun isKeystoreAvailable(): Boolean {
        return runCatching {
            val ks = KeyStore.getInstance("AndroidKeyStore")
            ks.load(null)
            true
        }.getOrDefault(false)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun seal(plaintext: String, encryptEnabled: Boolean): SealedPayload {
        if (!encryptEnabled) {
            return SealedPayload(
                encoded = plaintext,
                encryptedWithKeystore = false
            )
        }
        return runCatching {
            val key = getOrCreateKey()
            val cipher = Cipher.getInstance(transformation)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            SealedPayload(
                encoded = "NEXUS_GCM_V1:$ivB64:$dataB64",
                encryptedWithKeystore = true
            )
        }.getOrElse {
            SealedPayload(
                encoded = plaintext,
                encryptedWithKeystore = false
            )
        }
    }

    fun unseal(payload: String): String? {
        if (!payload.startsWith("NEXUS_GCM_V1:")) return payload
        return runCatching {
            val parts = payload.split(":")
            if (parts.size != 3) return null
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[2], Base64.NO_WRAP)
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val key = (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
                ?: return null
            val cipher = Cipher.getInstance(transformation)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }
}
