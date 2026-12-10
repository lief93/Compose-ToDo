package com.wisnu.kurniawan.composetodolist.features.todo.step.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wisnu.kurniawan.composetodolist.R
import com.wisnu.kurniawan.composetodolist.foundation.extension.displayable
import com.wisnu.kurniawan.composetodolist.foundation.extension.isExpired
import com.wisnu.kurniawan.composetodolist.foundation.theme.AlphaDisabled
import com.wisnu.kurniawan.composetodolist.foundation.theme.AlphaMedium
import com.wisnu.kurniawan.composetodolist.foundation.theme.CommonGrey
import com.wisnu.kurniawan.composetodolist.foundation.theme.ListBlue
import com.wisnu.kurniawan.composetodolist.foundation.theme.ListRed
import com.wisnu.kurniawan.composetodolist.foundation.theme.MediumRadius
import com.wisnu.kurniawan.composetodolist.foundation.uicomponent.PgIcon
import com.wisnu.kurniawan.composetodolist.foundation.uicomponent.dueDateDisplayable
import com.wisnu.kurniawan.composetodolist.foundation.uicomponent.noteUpdatedAtDisplayable
import com.wisnu.kurniawan.composetodolist.foundation.uicomponent.timeDisplayable
import com.wisnu.kurniawan.composetodolist.model.ToDoTask

@Composable
internal fun StepChecklistSummaryBar(
    progressState: ChecklistProgressState,
    color: Color,
    onClickBulkAction: () -> Unit,
) {
    if (progressState !is ChecklistProgressState.Visible) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = progressState.countText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = AlphaMedium)
            )
            TextButton(onClick = onClickBulkAction) {
                Text(
                    text = progressState.bulkAction.label,
                    color = color
                )
            }
        }
        LinearProgressIndicator(
            progress = { progressState.progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(MediumRadius)),
            color = color
        )
    }
}

@Composable
internal fun StepDueDateSnoozeRow(
    snoozeState: DueDateSnoozeState,
    onSelectPreset: (DueDateSnoozePreset) -> Unit,
) {
    if (snoozeState !is DueDateSnoozeState.Visible) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        snoozeState.options.forEach { option ->
            AssistChip(
                onClick = { onSelectPreset(option.preset) },
                label = {
                    Text(
                        text = option.preset.label,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                enabled = option.enabled
            )
        }
    }
}

@Composable
internal fun StepScheduleSection(
    task: ToDoTask,
    snoozeState: DueDateSnoozeState,
    onClickDueDateItem: () -> Unit,
    onCheckDueDateItemChange: (Boolean) -> Unit,
    onClickDueTimeItem: () -> Unit,
    onCheckDueTimeItemChange: (Boolean) -> Unit,
    onSelectSnoozePreset: (DueDateSnoozePreset) -> Unit,
    onClickRepeatItem: () -> Unit,
) {
    val resources = LocalContext.current.resources
    StepDueDateTimeCells(
        task = task,
        dueDateTitle = task.dueDateDisplayable(resources) ?: stringResource(R.string.todo_add_due_date_task),
        dueDateTimeTitle = task.timeDisplayable() ?: stringResource(R.string.todo_add_due_date_time_task),
        onClickDueDateItem = onClickDueDateItem,
        onCheckDueDateItemChange = onCheckDueDateItemChange,
        onClickDueTimeItem = onClickDueTimeItem,
        onCheckDueTimeItemChange = onCheckDueTimeItemChange
    )
    StepDueDateSnoozeRow(
        snoozeState = snoozeState,
        onSelectPreset = onSelectSnoozePreset
    )
    Spacer(Modifier.height(16.dp))
    StepRepeatCell(
        task = task,
        onClickRepeatItem = onClickRepeatItem
    )
}

@Composable
private fun StepDueDateTimeCells(
    task: ToDoTask,
    dueDateTitle: String,
    dueDateTimeTitle: String,
    onClickDueDateItem: () -> Unit,
    onCheckDueDateItemChange: (Boolean) -> Unit,
    onClickDueTimeItem: () -> Unit,
    onCheckDueTimeItemChange: (Boolean) -> Unit,
) {
    ActionCell(
        title = dueDateTitle,
        shape = RoundedCornerShape(
            topStart = MediumRadius,
            topEnd = MediumRadius
        ),
        iconBgColor = ListRed,
        leftIcon = Icons.Rounded.Event,
        showDivider = true,
        onClick = if (task.isDueDateSet()) onClickDueDateItem else null,
        trailing = {
            Switch(
                checked = task.isDueDateSet(),
                onCheckedChange = onCheckDueDateItemChange,
            )
        },
        titleColor = if (task.isExpired()) MaterialTheme.colorScheme.error else Color.Unspecified
    )
    ActionCell(
        title = dueDateTimeTitle,
        shape = RoundedCornerShape(
            bottomStart = MediumRadius,
            bottomEnd = MediumRadius
        ),
        iconBgColor = ListBlue,
        leftIcon = Icons.Rounded.Schedule,
        showDivider = false,
        onClick = if (task.isDueDateTimeSet) onClickDueTimeItem else null,
        trailing = {
            Switch(
                checked = task.isDueDateTimeSet,
                onCheckedChange = onCheckDueTimeItemChange,
            )
        },
        titleColor = if (task.isExpired() && task.isDueDateTimeSet) {
            MaterialTheme.colorScheme.error
        } else {
            Color.Unspecified
        }
    )
}

@Composable
private fun StepRepeatCell(
    task: ToDoTask,
    onClickRepeatItem: () -> Unit,
) {
    if (task.isDueDateSet()) {
        ActionCell(
            title = stringResource(R.string.todo_add_due_date_repeat_task),
            shape = RoundedCornerShape(size = MediumRadius),
            iconBgColor = CommonGrey,
            leftIcon = Icons.Rounded.Repeat,
            showDivider = false,
            onClick = onClickRepeatItem,
            trailing = {
                Row {
                    Text(
                        text = stringResource(task.repeat.displayable()),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = AlphaDisabled)
                    )
                    Spacer(Modifier.width(8.dp))
                    PgIcon(
                        imageVector = Icons.Rounded.ChevronRight,
                        tint = LocalContentColor.current.copy(alpha = AlphaDisabled)
                    )
                }
            }
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun StepNoteSection(
    task: ToDoTask,
    onClickUpdateNote: () -> Unit,
) {
    val note = task.note
    val noteUpdatedAtTitle = task.noteUpdatedAtDisplayable()
    val shape = RoundedCornerShape(size = MediumRadius)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .clickable(onClick = onClickUpdateNote),
        shape = shape,
        color = MaterialTheme.colorScheme.secondary
    ) {
        Column(
            modifier = Modifier.padding(all = 16.dp)
        ) {
            if (note.isBlank()) {
                Text(
                    text = stringResource(R.string.todo_add_note),
                    style = MaterialTheme.typography.titleSmall,
                )
            } else {
                Text(
                    text = note,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.size(8.dp))

                Text(
                    text = stringResource(R.string.todo_note) + "・" + noteUpdatedAtTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = AlphaMedium)
                )
            }
        }
    }
}
