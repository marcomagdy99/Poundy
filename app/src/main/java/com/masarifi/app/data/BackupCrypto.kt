package com.masarifi.app.data

import java.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Optional AES-256-GCM encryption for exported JSON backups using built-in javax.crypto.
 */
object BackupCrypto {
    private const val PREFIX = "POUNDY_ENC_V1:"
    private const val LEGACY_PREFIX = "POUNDLY_ENC_V1:"

    fun isEncrypted(content: String): Boolean =
        content.startsWith(PREFIX) || content.startsWith(LEGACY_PREFIX)

    fun encrypt(plainText: String, password: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return PREFIX + Base64.getEncoder().encodeToString(salt + iv + encrypted)
    }

    fun decrypt(content: String, password: String): Result<String> = runCatching {
        val encoded = when {
            content.startsWith(PREFIX) -> content.removePrefix(PREFIX)
            content.startsWith(LEGACY_PREFIX) -> content.removePrefix(LEGACY_PREFIX)
            else -> content
        }
        val raw = Base64.getDecoder().decode(encoded)
        val salt = raw.copyOfRange(0, 16)
        val iv = raw.copyOfRange(16, 28)
        val encrypted = raw.copyOfRange(28, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, 65_536, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(key, "AES")
    }
}
