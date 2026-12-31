package com.myfitroutine.domain.usecase

import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.domain.model.BodyWeightEntry
import com.myfitroutine.domain.model.ExerciseLog
import com.myfitroutine.domain.model.PersonalRecord
import com.myfitroutine.domain.model.ProgressSummary
import com.myfitroutine.domain.model.WorkoutSession
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

class ComputeProgressSummaryUseCase @Inject constructor() {
    operator fun invoke(
        sessions: List<WorkoutSession>,
        logs: List<ExerciseLog>,
        today: LocalDate = LocalDate.now()
    ): ProgressSummary {
        val completedSessions = sessions.filter { it.isCompleted }
        val completedDates = completedSessions.map { it.dateIso }.toSet()

        val startOfWeek = today.with(DayOfWeek.MONDAY)
        val weeklySessions = completedSessions.count { TimeUtils.isSameWeek(it.dateIso, today) }
        val monthPrefix = today.toString().take(7)
        val monthlySessions = completedSessions.count { it.dateIso.startsWith(monthPrefix) }
        val totalSets = completedSessions.sumOf { it.completedSets }
        val totalVolume = completedSessions.sumOf { it.totalVolumeKg }

        // Weekly bars: Mon..Sun sets completed
        val weeklyBars = (1..7).map { dow ->
            val date = startOfWeek.plusDays((dow - 1).toLong())
            val iso = TimeUtils.formatDateIso(date)
            val setsForDay = completedSessions.filter { it.dateIso == iso }.sumOf { it.completedSets }
            TimeUtils.dayShortName(dow) to setsForDay
        }

        // Monthly bars: last 4 weeks sessions
        val monthlyBars = (3 downTo 0).map { weeksAgo ->
            val ref = today.minusWeeks(weeksAgo.toLong())
            val count = completedSessions.count { TimeUtils.isSameWeek(it.dateIso, ref) }
            val label = if (weeksAgo == 0) "This Wk" else "W-${weeksAgo}"
            label to count
        }

        // Streaks (allow Sunday rest day gap without breaking streak)
        val currentStreak = computeCurrentStreak(completedDates, today)
        val longestStreak = computeLongestStreak(completedDates)

        // Personal records by exercise name
        val prs = logs
            .groupBy { it.exerciseName }
            .mapNotNull { (name, items) ->
                val best = items.maxWithOrNull(compareBy<ExerciseLog> { it.weightKg }.thenBy { it.repsCompleted })
                    ?: return@mapNotNull null
                PersonalRecord(
                    exerciseName = name,
                    maxWeightKg = best.weightKg,
                    bestReps = best.repsCompleted,
                    dateIso = best.dateIso
                )
            }
            .sortedByDescending { it.maxWeightKg }
            .take(12)

        return ProgressSummary(
            totalSessions = completedSessions.size,
            weeklySessions = weeklySessions,
            weeklyGoal = 6,
            monthlySessions = monthlySessions,
            totalSets = totalSets,
            totalVolumeKg = totalVolume,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            weeklyBars = weeklyBars,
            monthlyBars = monthlyBars,
            completedDates = completedDates,
            personalRecords = prs
        )
    }

    private fun computeCurrentStreak(dates: Set<String>, today: LocalDate): Int {
        if (dates.isEmpty()) return 0
        var streak = 0
        var cursor = today
        // Allow today not finished yet
        if (!dates.contains(TimeUtils.formatDateIso(cursor))) {
            cursor = cursor.minusDays(1)
        }
        while (true) {
            val iso = TimeUtils.formatDateIso(cursor)
            if (dates.contains(iso)) {
                streak++
                cursor = cursor.minusDays(1)
            } else if (cursor.dayOfWeek == DayOfWeek.SUNDAY && dates.contains(TimeUtils.formatDateIso(cursor.minusDays(1)))) {
                // Rest day preserves streak
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }
        return streak
    }

    private fun computeLongestStreak(dates: Set<String>): Int {
        if (dates.isEmpty()) return 0
        val sorted = dates.mapNotNull { runCatching { TimeUtils.parseDateIso(it) }.getOrNull() }.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val curr = sorted[i]
            val gap = java.time.temporal.ChronoUnit.DAYS.between(prev, curr)
            if (gap == 1L || (gap == 2L && prev.plusDays(1).dayOfWeek == DayOfWeek.SUNDAY)) {
                run++
                if (run > best) best = run
            } else if (gap > 1L) {
                run = 1
            }
        }
        return best
    }
}

fun BodyWeightEntry.deltaFrom(previous: BodyWeightEntry?): Double? =
    previous?.let { this.weightKg - it.weightKg }
