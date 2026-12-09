package com.wisnu.kurniawan.composetodolist.foundation.extension

import com.wisnu.kurniawan.composetodolist.R
import com.wisnu.kurniawan.composetodolist.model.DueDateSnoozePreset

fun DueDateSnoozePreset.displayable(): Int {
    return when (this) {
        DueDateSnoozePreset.LATER_TODAY -> R.string.todo_due_date_snooze_later_today
        DueDateSnoozePreset.TOMORROW -> R.string.todo_due_date_snooze_tomorrow
        DueDateSnoozePreset.NEXT_MONDAY -> R.string.todo_due_date_snooze_next_monday
    }
}
