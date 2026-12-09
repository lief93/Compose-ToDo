package com.wisnu.kurniawan.composetodolist.features.todo.step.ui

import com.wisnu.kurniawan.composetodolist.DateFactory
import com.wisnu.kurniawan.composetodolist.model.ToDoRepeat
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoStep
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class StepTaskEnhancementsTest {

    @Test
    fun checklistPolicyReturnsHiddenAndNoTransitionsWhenStepsEmpty() {
        val progress = StepChecklistPolicy.evaluate(emptyList())
        val transitions = StepChecklistPolicy.stepsToBulkTransition(emptyList())

        assertEquals(ChecklistProgressState.Hidden, progress)
        assertEquals(emptyList<ToDoStep>(), transitions)
    }

    @Test
    fun checklistPolicyEvaluatesAllInProgressStepsForCompleteAll() {
        val step1 = buildStep(id = "step-1", status = ToDoStatus.IN_PROGRESS)
        val step2 = buildStep(id = "step-2", status = ToDoStatus.IN_PROGRESS)
        val steps = listOf(step1, step2)

        val progress = StepChecklistPolicy.evaluate(steps) as ChecklistProgressState.Visible
        val transitions = StepChecklistPolicy.stepsToBulkTransition(steps)

        assertEquals(0, progress.completedCount)
        assertEquals(2, progress.totalCount)
        assertEquals("0/2", progress.countText)
        assertEquals(0f, progress.progressFraction, 0.0001f)
        assertEquals(ChecklistBulkAction.COMPLETE_ALL, progress.bulkAction)
        assertEquals("Complete all", progress.bulkAction.label)
        assertEquals(listOf(step1, step2), transitions)
    }

    @Test
    fun checklistPolicyEvaluatesPartialCompletionAndTransitionsOnlyInProgressSteps() {
        val step1 = buildStep(id = "step-1", status = ToDoStatus.COMPLETE)
        val step2 = buildStep(id = "step-2", status = ToDoStatus.IN_PROGRESS)
        val step3 = buildStep(id = "step-3", status = ToDoStatus.IN_PROGRESS)
        val steps = listOf(step1, step2, step3)

        val progress = StepChecklistPolicy.evaluate(steps) as ChecklistProgressState.Visible
        val transitions = StepChecklistPolicy.stepsToBulkTransition(steps)

        assertEquals(1, progress.completedCount)
        assertEquals(3, progress.totalCount)
        assertEquals("1/3", progress.countText)
        assertEquals(1f / 3f, progress.progressFraction, 0.0001f)
        assertEquals(ChecklistBulkAction.COMPLETE_ALL, progress.bulkAction)
        assertEquals("Complete all", progress.bulkAction.label)
        assertEquals(listOf(step2, step3), transitions)
    }

    @Test
    fun checklistPolicyEvaluatesAllCompleteStepsForResetAll() {
        val step1 = buildStep(id = "step-1", status = ToDoStatus.COMPLETE)
        val step2 = buildStep(id = "step-2", status = ToDoStatus.COMPLETE)
        val step3 = buildStep(id = "step-3", status = ToDoStatus.COMPLETE)
        val steps = listOf(step1, step2, step3)

        val progress = StepChecklistPolicy.evaluate(steps) as ChecklistProgressState.Visible
        val transitions = StepChecklistPolicy.stepsToBulkTransition(steps)

        assertEquals(3, progress.completedCount)
        assertEquals(3, progress.totalCount)
        assertEquals("3/3", progress.countText)
        assertEquals(1.0f, progress.progressFraction, 0.0001f)
        assertEquals(ChecklistBulkAction.RESET_ALL, progress.bulkAction)
        assertEquals("Reset all", progress.bulkAction.label)
        assertEquals(listOf(step1, step2, step3), transitions)
    }

    @Test
    fun snoozePolicyReturnsHiddenWhenTaskHasNoDueDateOrIsComplete() {
        val now = LocalDateTime.of(2026, 5, 6, 10, 0)
        val withoutDueDate = buildTask(dueDate = null, status = ToDoStatus.IN_PROGRESS)
        val completedTask = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 6, 9, 0),
            status = ToDoStatus.COMPLETE
        )

        assertEquals(DueDateSnoozeState.Hidden, DueDateSnoozePolicy.evaluate(withoutDueDate, now))
        assertEquals(DueDateSnoozeState.Hidden, DueDateSnoozePolicy.evaluate(completedTask, now))
        assertNull(DueDateSnoozePreset.TOMORROW.resolveDueDateTime(withoutDueDate, now))
        assertNull(DueDateSnoozePreset.TOMORROW.resolveDueDateTime(completedTask, now))
    }

    @Test
    fun snoozePolicyExposesOrderedPresetLabelsAndBefore21Availability() {
        val now = LocalDateTime.of(2026, 5, 6, 20, 59, 42, 987_000_000)
        val task = buildTask(dueDate = LocalDateTime.of(2026, 5, 6, 9, 0))

        val state = DueDateSnoozePolicy.evaluate(task, now) as DueDateSnoozeState.Visible

        assertEquals(
            listOf("Later Today (+3h)", "Tomorrow (09:00)", "Next Monday (09:00)"),
            state.options.map { it.preset.label }
        )
        assertEquals(listOf(true, true, true), state.options.map { it.enabled })
        assertEquals(
            LocalDateTime.of(2026, 5, 6, 23, 59, 0, 0),
            DueDateSnoozePreset.LATER_TODAY.resolveDueDateTime(task, now)
        )
    }

    @Test
    fun laterTodayIsDisabledAt2100BoundaryAndLateEvening() {
        val at2100 = LocalDateTime.of(2026, 5, 6, 21, 0, 0)
        val at2215 = LocalDateTime.of(2026, 5, 6, 22, 15, 0)
        val task = buildTask(dueDate = LocalDateTime.of(2026, 5, 6, 12, 0))

        val stateAt2100 = DueDateSnoozePolicy.evaluate(task, at2100) as DueDateSnoozeState.Visible
        val stateAt2215 = DueDateSnoozePolicy.evaluate(task, at2215) as DueDateSnoozeState.Visible

        assertFalse(DueDateSnoozePreset.LATER_TODAY.isAvailable(at2100))
        assertFalse(DueDateSnoozePreset.LATER_TODAY.isAvailable(at2215))
        assertEquals(listOf(false, true, true), stateAt2100.options.map { it.enabled })
        assertEquals(listOf(false, true, true), stateAt2215.options.map { it.enabled })
        assertNull(DueDateSnoozePreset.LATER_TODAY.resolveDueDateTime(task, at2100))
        assertNull(DueDateSnoozePreset.LATER_TODAY.resolveDueDateTime(task, at2215))
        assertTrue(DueDateSnoozePreset.TOMORROW.isAvailable(at2215))
        assertTrue(DueDateSnoozePreset.NEXT_MONDAY.isAvailable(at2215))
    }

    @Test
    fun tomorrowUses0900WhenTimeNotSetAndPreservesExistingTimeWhenSet() {
        val now = LocalDateTime.of(2026, 5, 6, 22, 15, 0)
        val dateOnlyTask = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 1, 0, 0),
            isDueDateTimeSet = false
        )
        val timedTask = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 1, 15, 40),
            isDueDateTimeSet = true
        )

        assertEquals(
            LocalDateTime.of(2026, 5, 7, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveDueDateTime(dateOnlyTask, now)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 7, 15, 40),
            DueDateSnoozePreset.TOMORROW.resolveDueDateTime(timedTask, now)
        )
    }

    @Test
    fun nextMondayResolvesUpcomingMondayAcrossWednesdayMondayAndSunday() {
        val wednesday = LocalDateTime.of(2026, 5, 6, 10, 30)
        val monday = LocalDateTime.of(2026, 5, 4, 8, 0)
        val sunday = LocalDateTime.of(2026, 5, 10, 19, 0)

        val dateOnlyTask = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 2, 0, 0),
            isDueDateTimeSet = false
        )
        val timedTask = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 2, 16, 45),
            isDueDateTimeSet = true
        )

        assertEquals(
            LocalDateTime.of(2026, 5, 11, 9, 0),
            DueDateSnoozePreset.NEXT_MONDAY.resolveDueDateTime(dateOnlyTask, wednesday)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 11, 16, 45),
            DueDateSnoozePreset.NEXT_MONDAY.resolveDueDateTime(timedTask, wednesday)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 11, 9, 0),
            DueDateSnoozePreset.NEXT_MONDAY.resolveDueDateTime(dateOnlyTask, monday)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 11, 9, 0),
            DueDateSnoozePreset.NEXT_MONDAY.resolveDueDateTime(dateOnlyTask, sunday)
        )
    }

    @Test
    fun weekdaysRepeatRollsWeekendSnoozeTargetsForwardToMondayOnlyForWeekdaysRepeat() {
        val friday = LocalDateTime.of(2026, 5, 8, 13, 0)
        val saturdayMorning = LocalDateTime.of(2026, 5, 9, 11, 30, 45)

        val weekdaysDateOnly = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 8, 0, 0),
            isDueDateTimeSet = false,
            repeat = ToDoRepeat.WEEKDAYS
        )
        val weekdaysTimed = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 8, 14, 20),
            isDueDateTimeSet = true,
            repeat = ToDoRepeat.WEEKDAYS
        )
        val neverRepeat = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 8, 0, 0),
            isDueDateTimeSet = false,
            repeat = ToDoRepeat.NEVER
        )
        val dailyRepeat = buildTask(
            dueDate = LocalDateTime.of(2026, 5, 8, 0, 0),
            isDueDateTimeSet = false,
            repeat = ToDoRepeat.DAILY
        )

        assertEquals(
            LocalDateTime.of(2026, 5, 11, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveDueDateTime(weekdaysDateOnly, friday)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 11, 14, 20),
            DueDateSnoozePreset.TOMORROW.resolveDueDateTime(weekdaysTimed, friday)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 11, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveDueDateTime(weekdaysDateOnly, saturdayMorning)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 11, 14, 30, 0),
            DueDateSnoozePreset.LATER_TODAY.resolveDueDateTime(weekdaysDateOnly, saturdayMorning)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 9, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveDueDateTime(neverRepeat, friday)
        )
        assertEquals(
            LocalDateTime.of(2026, 5, 9, 9, 0),
            DueDateSnoozePreset.TOMORROW.resolveDueDateTime(dailyRepeat, friday)
        )
    }

    private fun buildStep(
        id: String,
        status: ToDoStatus,
    ): ToDoStep {
        return ToDoStep(
            id = id,
            name = "Name $id",
            status = status,
            createdAt = DateFactory.constantDate,
            updatedAt = DateFactory.constantDate,
        )
    }

    private fun buildTask(
        id: String = "task-1",
        status: ToDoStatus = ToDoStatus.IN_PROGRESS,
        dueDate: LocalDateTime? = LocalDateTime.of(2026, 5, 6, 9, 0),
        isDueDateTimeSet: Boolean = false,
        repeat: ToDoRepeat = ToDoRepeat.NEVER,
        steps: List<ToDoStep> = emptyList(),
    ): ToDoTask {
        return ToDoTask(
            id = id,
            name = "Task $id",
            status = status,
            steps = steps,
            dueDate = dueDate,
            isDueDateTimeSet = isDueDateTimeSet,
            repeat = repeat,
            createdAt = DateFactory.constantDate,
            updatedAt = DateFactory.constantDate,
        )
    }
}
