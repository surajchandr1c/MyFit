package com.myfitroutine.data.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmSchedulerTest {

    @Test
    fun computeNextTriggerMillis_advancesToNextWeekWhenTimePassed() {
        // Monday 2026-12-28 08:00
        val now = LocalDateTime.of(2026, 12, 28, 8, 0)
        val nextMonMillis = AlarmScheduler.computeNextTriggerMillis(1, 6, 0, now)
        val nextMon = Instant.ofEpochMilli(nextMonMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 4, 6, 0), nextMon)
    }

    @Test
    fun computeNextTriggerMillis_schedulesSameDayWhenUpcoming() {
        val now = LocalDateTime.of(2026, 12, 28, 5, 30)
        val nextMonMillis = AlarmScheduler.computeNextTriggerMillis(1, 6, 0, now)
        val nextMon = Instant.ofEpochMilli(nextMonMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        assertEquals(LocalDateTime.of(2026, 12, 28, 6, 0), nextMon)
        assertTrue(nextMonMillis > now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
    }
}
