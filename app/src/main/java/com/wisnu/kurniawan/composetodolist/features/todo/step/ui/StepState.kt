package com.wisnu.kurniawan.composetodolist.features.todo.step.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.input.TextFieldValue
import com.wisnu.kurniawan.composetodolist.R
import com.wisnu.kurniawan.composetodolist.foundation.extension.canQuickSnooze
import com.wisnu.kurniawan.composetodolist.foundation.extension.isAvailableAt
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.DateTimeProviderImpl
import com.wisnu.kurniawan.composetodolist.model.DueDateSnoozePreset
import com.wisnu.kurniawan.composetodolist.model.ToDoColor
import com.wisnu.kurniawan.composetodolist.model.ToDoRepeat
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Immutable
data class StepState(
    val task: ToDoTask = ToDoTask(
        createdAt = DateTimeProviderImpl().now(),
        updatedAt = DateTimeProviderImpl().now()
    ),
    val color: ToDoColor = ToDoColor.BLUE,
    val editTaskName: TextFieldValue = TextFieldValue(),
    val editStepName: TextFieldValue = TextFieldValue(),
    val createStepName: TextFieldValue = TextFieldValue(),
    val repeatItems: List<ToDoRepeatItem> = initialRepeatItem(),
    val snoozeItems: List<DueDateSnoozeItem> = emptyList(),
    val editNote: TextFieldValue = TextFieldValue(),
    val dueDateInitial: LocalDate = DateTimeProviderImpl().now().toLocalDate(),
    val showDueDatePicker: Boolean = false,
    val dueTimeInitial: LocalTime = DateTimeProviderImpl().now().toLocalTime(),
    val showDueTimePicker: Boolean = false,
) {
    val validEditTaskName = editTaskName.text.isNotBlank()
    val validEditStepName = editStepName.text.isNotBlank()
    val validCreateStepName = createStepName.text.isNotBlank()
    val checklistSummary: StepChecklistSummary? = if (task.steps.isNotEmpty()) {
        StepChecklistSummary(
            completedCount = task.steps.count { it.status == ToDoStatus.COMPLETE },
            totalCount = task.steps.size
        )
    } else {
        null
    }

    companion object {
        private fun initialRepeatItem(): List<ToDoRepeatItem> {
            return listOf(
                ToDoRepeatItem(
                    ToDoRepeat.NEVER,
                    false
                ),
                ToDoRepeatItem(
                    ToDoRepeat.DAILY,
                    false
                ),
                ToDoRepeatItem(
                    ToDoRepeat.WEEKDAYS,
                    false
                ),
                ToDoRepeatItem(
                    ToDoRepeat.WEEKLY,
                    false
                ),
                ToDoRepeatItem(
                    ToDoRepeat.MONTHLY,
                    false
                ),
                ToDoRepeatItem(
                    ToDoRepeat.YEARLY,
                    false
                )
            )
        }
    }
}

@Immutable
data class StepChecklistSummary(
    val completedCount: Int,
    val totalCount: Int,
) {
    val progressText: String = "$completedCount/$totalCount"
    val progress: Float = completedCount.toFloat() / totalCount
    val isAllCompleted: Boolean = completedCount == totalCount
    val actionLabelRes: Int = if (isAllCompleted) {
        R.string.todo_step_reset_all
    } else {
        R.string.todo_step_complete_all
    }
}

data class ToDoRepeatItem(
    val repeat: ToDoRepeat,
    val applied: Boolean
)

@Immutable
data class DueDateSnoozeItem(
    val preset: DueDateSnoozePreset,
    val enabled: Boolean,
)

fun ToDoTask.buildSnoozeItems(now: LocalDateTime): List<DueDateSnoozeItem> {
    if (!canQuickSnooze()) return emptyList()
    return DueDateSnoozePreset.entries.map { preset ->
        DueDateSnoozeItem(
            preset = preset,
            enabled = preset.isAvailableAt(now)
        )
    }
}
