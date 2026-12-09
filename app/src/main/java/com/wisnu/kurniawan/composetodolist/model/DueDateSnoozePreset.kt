package com.wisnu.kurniawan.composetodolist.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

private const val LATER_TODAY_SNOOZE_HOURS: Long = 3L
private val DEFAULT_SNOOZE_TIME: LocalTime = LocalTime.of(9, 0)

enum class DueDateSnoozePreset {
    LATER_TODAY {
        override fun isAvailableAt(now: LocalDateTime): Boolean {
            return now.plusHours(LATER_TODAY_SNOOZE_HOURS).toLocalDate() == now.toLocalDate()
        }

        override fun resolveTargetDateTime(now: LocalDateTime, preservedTime: LocalTime?): LocalDateTime {
            return now.plusHours(LATER_TODAY_SNOOZE_HOURS)
                .withSecond(0)
                .withNano(0)
        }
    },
    TOMORROW {
        override fun isAvailableAt(now: LocalDateTime): Boolean = true

        override fun resolveTargetDateTime(now: LocalDateTime, preservedTime: LocalTime?): LocalDateTime {
            return LocalDateTime.of(
                now.toLocalDate().plusDays(1),
                preservedTime ?: DEFAULT_SNOOZE_TIME
            )
        }
    },
    NEXT_MONDAY {
        override fun isAvailableAt(now: LocalDateTime): Boolean = true

        override fun resolveTargetDateTime(now: LocalDateTime, preservedTime: LocalTime?): LocalDateTime {
            return LocalDateTime.of(
                now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)),
                preservedTime ?: DEFAULT_SNOOZE_TIME
            )
        }
    };

    abstract fun isAvailableAt(now: LocalDateTime): Boolean

    abstract fun resolveTargetDateTime(now: LocalDateTime, preservedTime: LocalTime?): LocalDateTime
}
