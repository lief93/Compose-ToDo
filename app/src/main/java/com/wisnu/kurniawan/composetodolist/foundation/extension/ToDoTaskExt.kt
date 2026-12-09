package com.wisnu.kurniawan.composetodolist.foundation.extension

import com.wisnu.foundation.coredatetime.isFriday
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.DateTimeProviderImpl
import com.wisnu.kurniawan.composetodolist.model.ToDoRepeat
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

val DEFAULT_TASK_LOCAL_TIME: LocalTime = LocalTime.of(23, 59)
val DEFAULT_SNOOZE_LOCAL_TIME: LocalTime = LocalTime.of(9, 0)

enum class DueDateSnoozePreset {
    LATER_TODAY,
    TOMORROW,
    NEXT_MONDAY;

    fun isAvailable(now: LocalDateTime): Boolean {
        return when (this) {
            LATER_TODAY -> now.plusHours(3).toLocalDate() == now.toLocalDate()
            TOMORROW,
            NEXT_MONDAY -> true
        }
    }

    fun resolveTargetDateTime(task: ToDoTask, now: LocalDateTime): LocalDateTime? {
        val currentDueDate = task.dueDate ?: return null
        if (task.status != ToDoStatus.IN_PROGRESS || !isAvailable(now)) return null

        val preservedOrDefaultTime = if (task.isDueDateTimeSet) {
            currentDueDate.toLocalTime()
        } else {
            DEFAULT_SNOOZE_LOCAL_TIME
        }

        val (rawDate, targetTime) = when (this) {
            LATER_TODAY -> {
                val plusThree = now.plusHours(3).withSecond(0).withNano(0)
                plusThree.toLocalDate() to plusThree.toLocalTime()
            }
            TOMORROW -> now.toLocalDate().plusDays(1) to preservedOrDefaultTime
            NEXT_MONDAY -> now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)) to preservedOrDefaultTime
        }

        val adjustedDate = if (
            task.repeat == ToDoRepeat.WEEKDAYS &&
            (rawDate.dayOfWeek == DayOfWeek.SATURDAY || rawDate.dayOfWeek == DayOfWeek.SUNDAY)
        ) {
            rawDate.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
        } else {
            rawDate
        }

        return LocalDateTime.of(adjustedDate, targetTime)
    }
}

data class DueDateSnoozeOption(
    val preset: DueDateSnoozePreset,
    val enabled: Boolean,
)

fun ToDoTask.dueDateSnoozeOptions(now: LocalDateTime): List<DueDateSnoozeOption> {
    if (dueDate == null || status != ToDoStatus.IN_PROGRESS) return emptyList()
    return DueDateSnoozePreset.entries.map { preset ->
        DueDateSnoozeOption(
            preset = preset,
            enabled = preset.isAvailable(now),
        )
    }
}

fun ToDoTask.isExpired(currentDate: LocalDateTime = DateTimeProviderImpl().now()): Boolean {
    return dueDate?.isBefore(currentDate) ?: false
}

fun ToDoTask.getNextScheduledDueDate(currentDate: LocalDateTime): LocalDateTime {
    require(dueDate != null)

    val usedDueDate = if (isExpired(currentDate)) {
        LocalDateTime.of(currentDate.toLocalDate(), dueDate.toLocalTime())
    } else {
        dueDate
    }

    return when (repeat) {
        ToDoRepeat.NEVER -> usedDueDate
        ToDoRepeat.DAILY -> usedDueDate.plusDays(1)
        ToDoRepeat.WEEKDAYS -> {
            if (usedDueDate.isFriday()) {
                usedDueDate.plusDays(3) // Monday
            } else {
                usedDueDate.plusDays(1)
            }
        }
        ToDoRepeat.WEEKLY -> usedDueDate.plusWeeks(1)
        ToDoRepeat.MONTHLY -> usedDueDate.plusMonths(1)
        ToDoRepeat.YEARLY -> usedDueDate.plusYears(1)
    }
}

fun ToDoTask.getScheduledDueDate(currentDate: LocalDateTime): LocalDateTime {
    require(dueDate != null)

    return if (repeat != ToDoRepeat.NEVER) {
        if (isExpired(currentDate)) {
            currentDate.plusMinutes(1)
        } else {
            dueDate
        }
    } else {
        dueDate
    }
}

suspend fun ToDoTask.toggleStatusHandler(
    currentDate: LocalDateTime,
    onUpdateStatus: suspend (LocalDateTime?, ToDoStatus) -> Unit,
    onUpdateDueDate: suspend (LocalDateTime) -> Unit,
) {
    if (repeat == ToDoRepeat.NEVER) {
        val newStatus = status.toggle()
        val completedAt = when (newStatus) {
            ToDoStatus.IN_PROGRESS -> null
            ToDoStatus.COMPLETE -> currentDate
        }
        onUpdateStatus(completedAt, newStatus)
    } else {
        val nextDueDate = getNextScheduledDueDate(currentDate)
        onUpdateDueDate(nextDueDate)
    }
}
