package com.myfitroutine.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun hashUsesBcryptCost12WithUniqueSaltAndVerifiesCorrectly() {
        val raw = "StrongPass#2026"
        val hash1 = PasswordHasher.hash(raw)
        val hash2 = PasswordHasher.hash(raw)

        assertTrue("Hash must use bcrypt prefix", hash1.startsWith("\$2a\$12\$"))
        assertNotEquals("Each bcrypt hash must use a unique random salt", hash1, hash2)
        assertNotEquals("Plaintext password must never be stored directly", raw, hash1)
        assertTrue(PasswordHasher.verify(raw, hash1))
        assertTrue(PasswordHasher.verify(raw, hash2))
        assertFalse(PasswordHasher.verify("WrongPass", hash1))
        assertFalse(PasswordHasher.verify(raw, "not-a-bcrypt-hash"))
    }
}
