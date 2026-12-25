package com.masarifi.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {
    @Test
    fun encryptAndDecryptRoundTrip() {
        val sample = """{"accounts":[{"name":"CIB","balance":1250.5}]}"""
        val encrypted = BackupCrypto.encrypt(sample, "my-secret-pass")

        assertTrue(BackupCrypto.isEncrypted(encrypted))
        assertTrue(encrypted.startsWith("POUNDY_ENC_V1:"))
        assertEquals(sample, BackupCrypto.decrypt(encrypted, "my-secret-pass").getOrThrow())
    }

    @Test
    fun decryptFailsWithWrongPassword() {
        val encrypted = BackupCrypto.encrypt("""{"ok":true}""", "right-pass")
        assertTrue(BackupCrypto.decrypt(encrypted, "wrong-pass").isFailure)
    }

    @Test
    fun isEncryptedDetectsLegacyPrefixAndPlainJson() {
        assertTrue(BackupCrypto.isEncrypted("POUNDLY_ENC_V1:abc"))
        assertFalse(BackupCrypto.isEncrypted("""{"accounts":[]}"""))
    }
}
