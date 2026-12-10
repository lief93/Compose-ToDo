package com.wisnu.kurniawan.composetodolist.features.todo.step.ui

import androidx.compose.runtime.Immutable
import com.wisnu.kurniawan.composetodolist.model.ToDoRepeat
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoStep
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

enum class ChecklistBulkAction(
    val label: String,
    val targetStatus: ToDoStatus,
) {
    COMPLETE_ALL("Complete all", ToDoStatus.COMPLETE),
    RESET_ALL("Reset all", ToDoStatus.IN_PROGRESS);

    fun stepsToUpdate(steps: List<ToDoStep>): List<ToDoStep> {
        return steps.filter { it.status != targetStatus }
    }
}

@Immutable
sealed class ChecklistProgressState {
    object Hidden : ChecklistProgressState()

    data class Visible(
        val completedCount: Int,
        val totalCount: Int,
        val bulkAction: ChecklistBulkAction,
    ) : ChecklistProgressState() {
        val countText: String
            get() = "$completedCount/$totalCount"

        val progressFraction: Float
            get() = completedCount.toFloat() / totalCount
    }
}

object StepChecklistPolicy {
    fun evaluate(steps: List<ToDoStep>): ChecklistProgressState {
        if (steps.isEmpty()) return ChecklistProgressState.Hidden
        val completedCount = steps.count { it.status == ToDoStatus.COMPLETE }
        val bulkAction = if (completedCount == steps.size) {
            ChecklistBulkAction.RESET_ALL
        } else {
            ChecklistBulkAction.COMPLETE_ALL
        }
        return ChecklistProgressState.Visible(
            completedCount = completedCount,
            totalCount = steps.size,
            bulkAction = bulkAction,
        )
    }

    fun stepsToBulkTransition(steps: List<ToDoStep>): List<ToDoStep> {
        return when (val state = evaluate(steps)) {
            is ChecklistProgressState.Hidden -> emptyList()
            is ChecklistProgressState.Visible -> state.bulkAction.stepsToUpdate(steps)
        }
    }
}

enum class DueDateSnoozePreset(val label: String) {
    LATER_TODAY("Later Today (+3h)") {
        override fun isAvailable(now: LocalDateTime): Boolean {
            return now.plusHours(3).toLocalDate() == now.toLocalDate()
        }

        override fun baseDate(now: LocalDateTime): LocalDate {
            return now.plusHours(3).withSecond(0).withNano(0).toLocalDate()
        }

        override fun targetTime(task: ToDoTask, now: LocalDateTime): LocalTime {
            return now.plusHours(3).withSecond(0).withNano(0).toLocalTime()
        }
    },
    TOMORROW("Tomorrow (09:00)") {
        override fun isAvailable(now: LocalDateTime): Boolean = true

        override fun baseDate(now: LocalDateTime): LocalDate {
            return now.toLocalDate().plusDays(1)
        }

        override fun targetTime(task: ToDoTask, now: LocalDateTime): LocalTime {
            return preservedOrDefaultTime(task)
        }
    },
    NEXT_MONDAY("Next Monday (09:00)") {
        override fun isAvailable(now: LocalDateTime): Boolean = true

        override fun baseDate(now: LocalDateTime): LocalDate {
            return now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY))
        }

        override fun targetTime(task: ToDoTask, now: LocalDateTime): LocalTime {
            return preservedOrDefaultTime(task)
        }
    };

    abstract fun isAvailable(now: LocalDateTime): Boolean

    protected abstract fun baseDate(now: LocalDateTime): LocalDate

    protected abstract fun targetTime(task: ToDoTask, now: LocalDateTime): LocalTime

    fun resolveDueDateTime(task: ToDoTask, now: LocalDateTime): LocalDateTime? {
        if (!task.isDueDateSet() || task.status != ToDoStatus.IN_PROGRESS || !isAvailable(now)) {
            return null
        }
        val adjustedDate = rollForwardWeekendIfWeekdays(baseDate(now), task.repeat)
        return LocalDateTime.of(adjustedDate, targetTime(task, now))
    }

    companion object {
        private val DEFAULT_SNOOZE_TIME: LocalTime = LocalTime.of(9, 0)

        private fun preservedOrDefaultTime(task: ToDoTask): LocalTime {
            return if (task.isDueDateTimeSet) {
                task.dueDate?.toLocalTime() ?: DEFAULT_SNOOZE_TIME
            } else {
                DEFAULT_SNOOZE_TIME
            }
        }

        private fun rollForwardWeekendIfWeekdays(date: LocalDate, repeat: ToDoRepeat): LocalDate {
            val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            return if (repeat == ToDoRepeat.WEEKDAYS && isWeekend) {
                date.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
            } else {
                date
            }
        }
    }
}

@Immutable
data class DueDateSnoozeOption(
    val preset: DueDateSnoozePreset,
    val enabled: Boolean,
)

@Immutable
sealed class DueDateSnoozeState {
    object Hidden : DueDateSnoozeState()

    data class Visible(
        val options: List<DueDateSnoozeOption>,
    ) : DueDateSnoozeState()
}

object DueDateSnoozePolicy {
    fun evaluate(task: ToDoTask, now: LocalDateTime): DueDateSnoozeState {
        if (!task.isDueDateSet() || task.status != ToDoStatus.IN_PROGRESS) {
            return DueDateSnoozeState.Hidden
        }
        val options = DueDateSnoozePreset.entries.map { preset ->
            DueDateSnoozeOption(
                preset = preset,
                enabled = preset.isAvailable(now),
            )
        }
        return DueDateSnoozeState.Visible(options)
    }
}
