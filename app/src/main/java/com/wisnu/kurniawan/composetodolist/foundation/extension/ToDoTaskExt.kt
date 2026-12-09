package com.wisnu.kurniawan.composetodolist.foundation.extension

import com.wisnu.foundation.coredatetime.isFriday
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.DateTimeProviderImpl
import com.wisnu.kurniawan.composetodolist.model.DueDateSnoozePreset
import com.wisnu.kurniawan.composetodolist.model.ToDoRepeat
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoStep
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

val DEFAULT_TASK_LOCAL_TIME: LocalTime = LocalTime.of(23, 59)

data class BulkStepStatusUpdate(
    val stepIdsToUpdate: List<String>,
    val targetStatus: ToDoStatus,
)

fun List<ToDoStep>.resolveBulkStatusUpdate(): BulkStepStatusUpdate? {
    if (isEmpty()) return null
    val targetStatus = if (all { it.status == ToDoStatus.COMPLETE }) {
        ToDoStatus.IN_PROGRESS
    } else {
        ToDoStatus.COMPLETE
    }
    val idsToUpdate = filter { it.status != targetStatus }.map { it.id }
    return if (idsToUpdate.isNotEmpty()) {
        BulkStepStatusUpdate(stepIdsToUpdate = idsToUpdate, targetStatus = targetStatus)
    } else {
        null
    }
}

fun ToDoTask.canQuickSnooze(): Boolean {
    return dueDate != null && status == ToDoStatus.IN_PROGRESS
}

fun ToDoTask.calculateSnoozedDueDate(
    preset: DueDateSnoozePreset,
    now: LocalDateTime
): LocalDateTime? {
    if (!canQuickSnooze() || !preset.isAvailableAt(now)) {
        return null
    }
    val preservedTime = if (isDueDateTimeSet) dueDate?.toLocalTime() else null
    val candidate = preset.resolveTargetDateTime(now, preservedTime)

    val candidateDate = candidate.toLocalDate()
    val resolvedDate = if (
        repeat == ToDoRepeat.WEEKDAYS &&
        (candidateDate.dayOfWeek == DayOfWeek.SATURDAY || candidateDate.dayOfWeek == DayOfWeek.SUNDAY)
    ) {
        candidateDate.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
    } else {
        candidateDate
    }

    return LocalDateTime.of(resolvedDate, candidate.toLocalTime())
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
