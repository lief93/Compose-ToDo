package com.wisnu.kurniawan.composetodolist.foundation.extension

import com.wisnu.kurniawan.composetodolist.DateFactory
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.mapper.toTaskDb
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.model.ToDoTaskDb
import com.wisnu.kurniawan.composetodolist.model.ToDoRepeat
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import java.time.LocalDateTime
import org.junit.Assert
import org.junit.Test

class ToDoTaskExtTest {

    @Test
    fun toTaskDb() {
        Assert.assertEquals(
            listOf(
                ToDoTaskDb(
                    id = "id",
                    name = "name",
                    status = ToDoStatus.IN_PROGRESS,
                    dueDate = null,
                    repeat = ToDoRepeat.NEVER,
                    listId = "listId",
                    createdAt = DateFactory.constantDate,
                    updatedAt = DateFactory.constantDate,
                )
            ),
            listOf(
                ToDoTask(
                    id = "id",
                    name = "name",
                    status = ToDoStatus.IN_PROGRESS,
                    dueDate = null,
                    repeat = ToDoRepeat.NEVER,
                    steps = listOf(),
                    createdAt = DateFactory.constantDate,
                    updatedAt = DateFactory.constantDate,
                )
            ).toTaskDb("listId")
        )
    }

    @Test
    fun dueDateSnoozeOptionsHiddenWhenNoDueDateOrCompleted() {
        val now = LocalDateTime.of(2026, 4, 8, 10, 0)
        val withoutDueDate = buildTask(dueDate = null, status = ToDoStatus.IN_PROGRESS)
        val completedTask = buildTask(
            dueDate = LocalDateTime.of(2026, 4, 8, 23, 59),
            status = ToDoStatus.COMPLETE,
        )

        Assert.assertEquals(emptyList<DueDateSnoozeOption>(), withoutDueDate.dueDateSnoozeOptions(now))
        Assert.assertEquals(emptyList<DueDateSnoozeOption>(), completedTask.dueDateSnoozeOptions(now))
        Assert.assertNull(DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(withoutDueDate, now))
        Assert.assertNull(DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(completedTask, now))
    }

    @Test
    fun dueDateSnoozeOptionsVisibleWithLaterTodayCutoffAt2100() {
        val task = buildTask(dueDate = LocalDateTime.of(2026, 4, 8, 23, 59))
        val beforeCutoff = LocalDateTime.of(2026, 4, 8, 20, 59, 59, 999_000_000)
        val atCutoff = LocalDateTime.of(2026, 4, 8, 21, 0, 0)

        Assert.assertEquals(
            listOf(
                DueDateSnoozeOption(DueDateSnoozePreset.LATER_TODAY, enabled = true),
                DueDateSnoozeOption(DueDateSnoozePreset.TOMORROW, enabled = true),
                DueDateSnoozeOption(DueDateSnoozePreset.NEXT_MONDAY, enabled = true),
            ),
            task.dueDateSnoozeOptions(beforeCutoff)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 8, 23, 59, 0, 0),
            DueDateSnoozePreset.LATER_TODAY.resolveTargetDateTime(task, beforeCutoff)
        )

        Assert.assertEquals(
            listOf(
                DueDateSnoozeOption(DueDateSnoozePreset.LATER_TODAY, enabled = false),
                DueDateSnoozeOption(DueDateSnoozePreset.TOMORROW, enabled = true),
                DueDateSnoozeOption(DueDateSnoozePreset.NEXT_MONDAY, enabled = true),
            ),
            task.dueDateSnoozeOptions(atCutoff)
        )
        Assert.assertNull(DueDateSnoozePreset.LATER_TODAY.resolveTargetDateTime(task, atCutoff))
    }

    @Test
    fun tomorrowAndNextMondayPreserveExplicitTimeOrDefaultToNineAm() {
        val wednesdayNow = LocalDateTime.of(2026, 4, 8, 14, 25)
        val taskWithoutTime = buildTask(
            dueDate = LocalDateTime.of(2026, 4, 8, 23, 59),
            isDueDateTimeSet = false,
        )
        val taskWithExplicitTime = buildTask(
            dueDate = LocalDateTime.of(2026, 4, 8, 16, 45),
            isDueDateTimeSet = true,
        )

        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 9, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(taskWithoutTime, wednesdayNow)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 13, 9, 0),
            DueDateSnoozePreset.NEXT_MONDAY.resolveTargetDateTime(taskWithoutTime, wednesdayNow)
        )

        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 9, 16, 45),
            DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(taskWithExplicitTime, wednesdayNow)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 13, 16, 45),
            DueDateSnoozePreset.NEXT_MONDAY.resolveTargetDateTime(taskWithExplicitTime, wednesdayNow)
        )
    }

    @Test
    fun nextMondayAdvancesStrictlyPastCurrentDayAcrossWeekBoundaries() {
        val task = buildTask(
            dueDate = LocalDateTime.of(2026, 4, 6, 23, 59),
            isDueDateTimeSet = false,
        )
        val onMonday = LocalDateTime.of(2026, 4, 6, 8, 30)
        val onSunday = LocalDateTime.of(2026, 4, 12, 19, 0)

        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 13, 9, 0),
            DueDateSnoozePreset.NEXT_MONDAY.resolveTargetDateTime(task, onMonday)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 13, 9, 0),
            DueDateSnoozePreset.NEXT_MONDAY.resolveTargetDateTime(task, onSunday)
        )
    }

    @Test
    fun weekdaysRepeatRollsWeekendTargetsForwardToMondayPreservingTime() {
        val weekdaysTaskDefaultTime = buildTask(
            dueDate = LocalDateTime.of(2026, 4, 10, 23, 59),
            isDueDateTimeSet = false,
            repeat = ToDoRepeat.WEEKDAYS,
        )
        val weekdaysTaskCustomTime = buildTask(
            dueDate = LocalDateTime.of(2026, 4, 10, 15, 30),
            isDueDateTimeSet = true,
            repeat = ToDoRepeat.WEEKDAYS,
        )

        val thursdayNow = LocalDateTime.of(2026, 4, 9, 11, 0)
        val fridayNow = LocalDateTime.of(2026, 4, 10, 11, 0)
        val saturdayNow = LocalDateTime.of(2026, 4, 11, 10, 20, 45)
        val sundayNow = LocalDateTime.of(2026, 4, 12, 18, 0)

        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 10, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(weekdaysTaskDefaultTime, thursdayNow)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 13, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(weekdaysTaskDefaultTime, fridayNow)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 13, 15, 30),
            DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(weekdaysTaskCustomTime, saturdayNow)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 13, 13, 20),
            DueDateSnoozePreset.LATER_TODAY.resolveTargetDateTime(weekdaysTaskDefaultTime, saturdayNow)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 13, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(weekdaysTaskDefaultTime, sundayNow)
        )
    }

    @Test
    fun nonWeekdaysRepeatDoesNotRollOverWeekendTargets() {
        val fridayNow = LocalDateTime.of(2026, 4, 10, 11, 0)
        val dailyTask = buildTask(
            dueDate = LocalDateTime.of(2026, 4, 10, 23, 59),
            repeat = ToDoRepeat.DAILY,
        )
        val neverTask = buildTask(
            dueDate = LocalDateTime.of(2026, 4, 10, 23, 59),
            repeat = ToDoRepeat.NEVER,
        )

        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 11, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(dailyTask, fridayNow)
        )
        Assert.assertEquals(
            LocalDateTime.of(2026, 4, 11, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveTargetDateTime(neverTask, fridayNow)
        )
    }

    private fun buildTask(
        dueDate: LocalDateTime?,
        isDueDateTimeSet: Boolean = false,
        status: ToDoStatus = ToDoStatus.IN_PROGRESS,
        repeat: ToDoRepeat = ToDoRepeat.NEVER,
    ) = ToDoTask(
        id = "task-1",
        name = "Task",
        status = status,
        dueDate = dueDate,
        isDueDateTimeSet = isDueDateTimeSet,
        repeat = repeat,
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )
}
