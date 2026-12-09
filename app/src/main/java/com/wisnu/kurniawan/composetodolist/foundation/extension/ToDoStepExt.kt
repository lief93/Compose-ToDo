package com.wisnu.kurniawan.composetodolist.foundation.extension

import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoStep

enum class StepBulkStatusAction(val targetStatus: ToDoStatus) {
    COMPLETE_ALL(ToDoStatus.COMPLETE),
    RESET_ALL(ToDoStatus.IN_PROGRESS),
}

data class StepChecklistProgress(
    val completedCount: Int,
    val totalCount: Int,
    val bulkAction: StepBulkStatusAction,
) {
    val countLabel: String = "$completedCount/$totalCount"
    val progress: Float = completedCount.toFloat() / totalCount
}

fun List<ToDoStep>.toChecklistProgress(): StepChecklistProgress? {
    if (isEmpty()) return null
    val completed = count { it.status == ToDoStatus.COMPLETE }
    val bulkAction = if (completed == size) {
        StepBulkStatusAction.RESET_ALL
    } else {
        StepBulkStatusAction.COMPLETE_ALL
    }
    return StepChecklistProgress(
        completedCount = completed,
        totalCount = size,
        bulkAction = bulkAction,
    )
}

fun List<ToDoStep>.stepIdsRequiringStatus(targetStatus: ToDoStatus): List<String> {
    return filter { it.status != targetStatus }.map { it.id }
}
