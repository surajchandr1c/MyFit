package com.myfitroutine.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommonUtilsTest {

    @Test
    fun formatSeconds_andMillis_produceMmSs() {
        assertEquals("03:00", TimeUtils.formatSeconds(180))
        assertEquals("01:15", TimeUtils.formatSeconds(75))
        assertEquals("00:00", TimeUtils.formatSeconds(-5))
        assertEquals("00:10", TimeUtils.formatMillis(9500L))
        assertEquals("00:00", TimeUtils.formatMillis(0L))
    }

    @Test
    fun formatTime12h_handlesEdgeCases() {
        assertEquals("12:00 AM", TimeUtils.formatTime12h(0, 0))
        assertEquals("6:00 AM", TimeUtils.formatTime12h(6, 0))
        assertEquals("12:30 PM", TimeUtils.formatTime12h(12, 30))
        assertEquals("6:45 PM", TimeUtils.formatTime12h(18, 45))
    }

    @Test
    fun validation_emailAndPassword() {
        assertTrue(ValidationUtils.isValidEmail("athlete@myfit.app"))
        assertFalse(ValidationUtils.isValidEmail("invalid-email"))
        assertNull(ValidationUtils.validateAuthInput("user@example.com", "strong123"))
        assertNotNull(ValidationUtils.validateAuthInput("bad", "123456"))
        assertNotNull(ValidationUtils.validateAuthInput("user@example.com", "123"))
        assertEquals(8, ValidationUtils.parseRepsDisplay("8-12"))
        assertEquals(10, ValidationUtils.parseRepsDisplay("10"))
    }
}
