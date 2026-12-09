package com.wisnu.kurniawan.composetodolist.features.todo.step.ui

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wisnu.kurniawan.composetodolist.BaseViewModelTest
import com.wisnu.kurniawan.composetodolist.R
import com.wisnu.kurniawan.composetodolist.features.todo.step.data.StepEnvironment
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.ToDoDatabase
import com.wisnu.kurniawan.composetodolist.foundation.extension.displayable
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.model.ToDoGroupDb
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.model.ToDoListDb
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.model.ToDoStepDb
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.model.ToDoTaskDb
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.provider.ToDoListProvider
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.provider.ToDoStepProvider
import com.wisnu.kurniawan.composetodolist.foundation.datasource.local.provider.ToDoTaskProvider
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.DateTimeProvider
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.IdProvider
import com.wisnu.kurniawan.composetodolist.model.DueDateSnoozePreset
import com.wisnu.kurniawan.composetodolist.model.ToDoColor
import com.wisnu.kurniawan.composetodolist.model.ToDoRepeat
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.runtime.navigation.ARG_LIST_ID
import com.wisnu.kurniawan.composetodolist.runtime.navigation.ARG_TASK_ID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class StepViewModelTest : BaseViewModelTest() {

    private lateinit var db: ToDoDatabase
    private lateinit var clock: FakeDateTimeProvider

    private class FakeDateTimeProvider(
        var current: LocalDateTime
    ) : DateTimeProvider {
        override fun now(): LocalDateTime = current
    }

    private class SequentialIdProvider : IdProvider {
        private var next = 1
        override fun generate(): String = "generated-${next++}"
    }

    @Before
    fun setUp() {
        clock = FakeDateTimeProvider(LocalDateTime.of(2026, 5, 6, 10, 0, 0))
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ToDoDatabase::class.java
        )
            .allowMainThreadQueries()
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seedTask(
        taskId: String = "task-1",
        listId: String = "list-1",
        status: ToDoStatus = ToDoStatus.IN_PROGRESS,
        dueDate: LocalDateTime? = null,
        isDueDateTimeSet: Boolean = false,
        repeat: ToDoRepeat = ToDoRepeat.NEVER,
        createdAt: LocalDateTime = LocalDateTime.of(2026, 5, 1, 9, 0, 0),
        steps: List<ToDoStepDb> = emptyList(),
    ) {
        db.toDoGroupWriteDao().insertGroup(
            listOf(
                ToDoGroupDb(
                    id = "group-1",
                    name = "Work",
                    createdAt = createdAt,
                    updatedAt = createdAt,
                )
            )
        )
        db.toDoListWriteDao().insertList(
            listOf(
                ToDoListDb(
                    id = listId,
                    name = "Sprint",
                    color = ToDoColor.BLUE,
                    groupId = "group-1",
                    createdAt = createdAt,
                    updatedAt = createdAt,
                )
            )
        )
        db.toDoTaskWriteDao().insertTask(
            listOf(
                ToDoTaskDb(
                    id = taskId,
                    name = "Ship TODO-408",
                    listId = listId,
                    status = status,
                    dueDate = dueDate,
                    isDueDateTimeSet = isDueDateTimeSet,
                    repeat = repeat,
                    createdAt = createdAt,
                    updatedAt = createdAt,
                )
            )
        )
        if (steps.isNotEmpty()) {
            db.toDoStepWriteDao().insertStep(steps)
        }
    }

    private fun createViewModel(
        taskId: String = "task-1",
        listId: String = "list-1",
    ): StepViewModel {
        val dispatcher = UnconfinedTestDispatcher()
        val environment = StepEnvironment(
            toDoListProvider = ToDoListProvider(dispatcher, db.toDoListWriteDao(), db.toDoListReadDao()),
            toDoTaskProvider = ToDoTaskProvider(dispatcher, db.toDoTaskWriteDao(), db.toDoTaskReadDao()),
            toDoStepProvider = ToDoStepProvider(dispatcher, db.toDoStepWriteDao()),
            idProvider = SequentialIdProvider(),
            dateTimeProvider = clock,
        )
        val savedStateHandle = SavedStateHandle(
            mapOf(
                ARG_TASK_ID to taskId,
                ARG_LIST_ID to listId,
            )
        )
        return StepViewModel(savedStateHandle, environment)
    }

    @Test
    fun `checklist summary is absent when task has no steps and shows ratio and progress when steps exist`() = runTest {
        val createdAt = LocalDateTime.of(2026, 5, 1, 9, 0, 0)
        seedTask(steps = emptyList(), createdAt = createdAt)

        val emptyVm = createViewModel()
        assertNull(emptyVm.state.value.checklistSummary)

        db.toDoStepWriteDao().insertStep(
            listOf(
                ToDoStepDb(id = "step-1", name = "Write spec", taskId = "task-1", status = ToDoStatus.COMPLETE, createdAt = createdAt, updatedAt = createdAt),
                ToDoStepDb(id = "step-2", name = "Write test", taskId = "task-1", status = ToDoStatus.IN_PROGRESS, createdAt = createdAt, updatedAt = createdAt),
                ToDoStepDb(id = "step-3", name = "Ship feature", taskId = "task-1", status = ToDoStatus.IN_PROGRESS, createdAt = createdAt, updatedAt = createdAt),
            )
        )

        val partialSummary = emptyVm.state.value.checklistSummary
        assertNotNull(partialSummary)
        assertEquals(1, partialSummary!!.completedCount)
        assertEquals(3, partialSummary.totalCount)
        assertEquals("1/3", partialSummary.progressText)
        assertEquals(1f / 3f, partialSummary.progress, 0.0001f)
        assertFalse(partialSummary.isAllCompleted)

        db.toDoStepWriteDao().updateStepStatus("step-2", ToDoStatus.COMPLETE, clock.current)
        db.toDoStepWriteDao().updateStepStatus("step-3", ToDoStatus.COMPLETE, clock.current)

        val completedSummary = emptyVm.state.value.checklistSummary
        assertNotNull(completedSummary)
        assertEquals("3/3", completedSummary!!.progressText)
        assertEquals(1.0f, completedSummary.progress, 0.0001f)
        assertTrue(completedSummary.isAllCompleted)
    }

    @Test
    fun `complete all marks only in-progress steps complete without touching already-complete steps`() = runTest {
        val t0 = LocalDateTime.of(2026, 5, 1, 9, 0, 0)
        val t1 = LocalDateTime.of(2026, 5, 6, 14, 30, 0)
        seedTask(
            createdAt = t0,
            steps = listOf(
                ToDoStepDb(id = "step-1", name = "Already done", taskId = "task-1", status = ToDoStatus.COMPLETE, createdAt = t0, updatedAt = t0),
                ToDoStepDb(id = "step-2", name = "Remaining A", taskId = "task-1", status = ToDoStatus.IN_PROGRESS, createdAt = t0, updatedAt = t0),
                ToDoStepDb(id = "step-3", name = "Remaining B", taskId = "task-1", status = ToDoStatus.IN_PROGRESS, createdAt = t0, updatedAt = t0),
            )
        )

        val vm = createViewModel()
        clock.current = t1

        vm.dispatch(StepAction.StepItemAction.Edit.ToggleAllStatus)

        val stepsById = vm.state.value.task.steps.associateBy { it.id }
        assertEquals(ToDoStatus.COMPLETE, stepsById.getValue("step-1").status)
        assertEquals(t0, stepsById.getValue("step-1").updatedAt)
        assertEquals(ToDoStatus.COMPLETE, stepsById.getValue("step-2").status)
        assertEquals(t1, stepsById.getValue("step-2").updatedAt)
        assertEquals(ToDoStatus.COMPLETE, stepsById.getValue("step-3").status)
        assertEquals(t1, stepsById.getValue("step-3").updatedAt)
        assertEquals("3/3", vm.state.value.checklistSummary?.progressText)
        assertTrue(vm.state.value.checklistSummary?.isAllCompleted == true)
    }

    @Test
    fun `reset all marks all complete steps back to in-progress when checklist is fully complete and ignores empty checklist`() = runTest {
        val t0 = LocalDateTime.of(2026, 5, 1, 9, 0, 0)
        val t1 = LocalDateTime.of(2026, 5, 6, 15, 0, 0)
        seedTask(
            createdAt = t0,
            steps = listOf(
                ToDoStepDb(id = "step-1", name = "First", taskId = "task-1", status = ToDoStatus.COMPLETE, createdAt = t0, updatedAt = t0),
                ToDoStepDb(id = "step-2", name = "Second", taskId = "task-1", status = ToDoStatus.COMPLETE, createdAt = t0, updatedAt = t0),
            )
        )

        val vm = createViewModel()
        assertTrue(vm.state.value.checklistSummary?.isAllCompleted == true)

        clock.current = t1
        vm.dispatch(StepAction.StepItemAction.Edit.ToggleAllStatus)

        val steps = vm.state.value.task.steps
        assertEquals(2, steps.size)
        assertTrue(steps.all { it.status == ToDoStatus.IN_PROGRESS && it.updatedAt == t1 })
        assertEquals("0/2", vm.state.value.checklistSummary?.progressText)
        assertFalse(vm.state.value.checklistSummary?.isAllCompleted ?: true)

        // Also verify empty checklist safely no-ops
        db.toDoStepWriteDao().deleteStepById("step-1")
        db.toDoStepWriteDao().deleteStepById("step-2")
        assertNull(vm.state.value.checklistSummary)
        vm.dispatch(StepAction.StepItemAction.Edit.ToggleAllStatus)
        assertNull(vm.state.value.checklistSummary)
    }

    @Test
    fun `snooze presets are hidden when task has no due date or is complete`() = runTest {
        seedTask(taskId = "task-no-due", dueDate = null, status = ToDoStatus.IN_PROGRESS)
        val noDueVm = createViewModel(taskId = "task-no-due")
        assertTrue(noDueVm.state.value.snoozeItems.isEmpty())
        noDueVm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))
        assertNull(noDueVm.state.value.task.dueDate)

        val existingDue = LocalDateTime.of(2026, 5, 6, 12, 0, 0)
        db.toDoTaskWriteDao().insertTask(
            listOf(
                ToDoTaskDb(
                    id = "task-done",
                    name = "Finished task",
                    listId = "list-1",
                    status = ToDoStatus.COMPLETE,
                    dueDate = existingDue,
                    isDueDateTimeSet = true,
                    repeat = ToDoRepeat.NEVER,
                    createdAt = existingDue,
                    updatedAt = existingDue,
                )
            )
        )
        val completedVm = createViewModel(taskId = "task-done")
        assertTrue(completedVm.state.value.snoozeItems.isEmpty())
        completedVm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))
        assertEquals(existingDue, completedVm.state.value.task.dueDate)
    }

    @Test
    fun `later today snooze adds 3 hours truncated to minute before 21_00 and is disabled at or after 21_00`() = runTest {
        val initialDue = LocalDateTime.of(2026, 5, 6, 23, 59, 0)
        clock.current = LocalDateTime.of(2026, 5, 6, 20, 59, 45, 123_456_789)
        seedTask(dueDate = initialDue, isDueDateTimeSet = false, status = ToDoStatus.IN_PROGRESS)

        val vm = createViewModel()
        val before21LaterToday = vm.state.value.snoozeItems.first { it.preset == DueDateSnoozePreset.LATER_TODAY }
        assertTrue(before21LaterToday.enabled)

        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))

        val expectedDue = LocalDateTime.of(2026, 5, 6, 23, 59, 0, 0)
        assertEquals(expectedDue, vm.state.value.task.dueDate)
        assertTrue(vm.state.value.task.isDueDateTimeSet)

        // Advance clock to exactly 21:00:00 (so +3h crosses midnight into 2026-05-07) without DB emission
        clock.current = LocalDateTime.of(2026, 5, 6, 21, 0, 0)
        vm.dispatch(StepAction.TaskAction.RefreshSnoozeAvailability)
        val refreshedLaterToday = vm.state.value.snoozeItems.first { it.preset == DueDateSnoozePreset.LATER_TODAY }
        assertFalse(refreshedLaterToday.enabled)

        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))
        assertEquals(expectedDue, vm.state.value.task.dueDate)
    }

    @Test
    fun `tomorrow snooze uses 09_00 when due time is not set and preserves existing due time when set`() = runTest {
        // Wednesday 2026-05-06 at 22:15 (even after 21:00, Tomorrow is enabled)
        clock.current = LocalDateTime.of(2026, 5, 6, 22, 15, 0)
        seedTask(
            dueDate = LocalDateTime.of(2026, 5, 1, 23, 59, 0),
            isDueDateTimeSet = false,
            status = ToDoStatus.IN_PROGRESS,
        )

        val vm = createViewModel()
        val tomorrowChip = vm.state.value.snoozeItems.first { it.preset == DueDateSnoozePreset.TOMORROW }
        assertTrue(tomorrowChip.enabled)

        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))
        assertEquals(LocalDateTime.of(2026, 5, 7, 9, 0, 0), vm.state.value.task.dueDate)
        assertTrue(vm.state.value.task.isDueDateTimeSet)

        // Now set custom due time 16:45 and snooze Tomorrow on Thursday 2026-05-07 -> Friday 2026-05-08 at 16:45
        clock.current = LocalDateTime.of(2026, 5, 7, 11, 20, 0)
        vm.dispatch(StepAction.TaskAction.SelectDueTime(java.time.LocalTime.of(16, 45)))
        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))

        assertEquals(LocalDateTime.of(2026, 5, 8, 16, 45, 0), vm.state.value.task.dueDate)
        assertTrue(vm.state.value.task.isDueDateTimeSet)
    }

    @Test
    fun `next monday snooze targets strictly upcoming monday including plus 7 days on monday and preserves set time`() = runTest {
        // Wednesday 2026-05-06 -> Next Monday is 2026-05-11 at 09:00 (isDueDateTimeSet = false)
        clock.current = LocalDateTime.of(2026, 5, 6, 14, 0, 0)
        seedTask(
            dueDate = LocalDateTime.of(2026, 5, 6, 23, 59, 0),
            isDueDateTimeSet = false,
            status = ToDoStatus.IN_PROGRESS,
        )

        val vm = createViewModel()
        val nextMondayChip = vm.state.value.snoozeItems.first { it.preset == DueDateSnoozePreset.NEXT_MONDAY }
        assertTrue(nextMondayChip.enabled)

        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.NEXT_MONDAY))
        assertEquals(LocalDateTime.of(2026, 5, 11, 9, 0, 0), vm.state.value.task.dueDate)
        assertTrue(vm.state.value.task.isDueDateTimeSet)

        // Monday 2026-05-11 with custom time 15:20 -> Next Monday must be +7 days (2026-05-18 at 15:20)
        clock.current = LocalDateTime.of(2026, 5, 11, 8, 30, 0)
        vm.dispatch(StepAction.TaskAction.SelectDueTime(java.time.LocalTime.of(15, 20)))
        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.NEXT_MONDAY))

        assertEquals(LocalDateTime.of(2026, 5, 18, 15, 20, 0), vm.state.value.task.dueDate)
        assertTrue(vm.state.value.task.isDueDateTimeSet)
    }

    @Test
    fun `weekdays repeat rolls weekend snooze targets forward to monday while non-weekdays repeat stays on weekend`() = runTest {
        // Friday 2026-05-08: Tomorrow is Saturday 2026-05-09 -> rolls to Monday 2026-05-11 at 09:00
        clock.current = LocalDateTime.of(2026, 5, 8, 14, 0, 0)
        seedTask(
            dueDate = LocalDateTime.of(2026, 5, 8, 23, 59, 0),
            isDueDateTimeSet = false,
            repeat = ToDoRepeat.WEEKDAYS,
            status = ToDoStatus.IN_PROGRESS,
        )

        val vm = createViewModel()
        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))
        assertEquals(LocalDateTime.of(2026, 5, 11, 9, 0, 0), vm.state.value.task.dueDate)
        assertTrue(vm.state.value.task.isDueDateTimeSet)

        // Saturday 2026-05-09 with explicit time 17:30: Tomorrow is Sunday 2026-05-10 -> rolls to Monday 2026-05-11 at 17:30
        clock.current = LocalDateTime.of(2026, 5, 9, 10, 15, 42)
        vm.dispatch(StepAction.TaskAction.SelectDueTime(java.time.LocalTime.of(17, 30)))
        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))
        assertEquals(LocalDateTime.of(2026, 5, 11, 17, 30, 0), vm.state.value.task.dueDate)

        // Saturday 2026-05-09 at 10:15:42: Later Today (+3h) lands on Saturday 13:15 -> rolls to Monday 2026-05-11 at 13:15
        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))
        assertEquals(LocalDateTime.of(2026, 5, 11, 13, 15, 0), vm.state.value.task.dueDate)

        // Non-WEEKDAYS repeat (e.g. DAILY) on Friday 2026-05-08 -> Tomorrow stays on Saturday 2026-05-09
        clock.current = LocalDateTime.of(2026, 5, 8, 14, 0, 0)
        vm.dispatch(StepAction.TaskAction.SelectRepeat(ToDoRepeatItem(ToDoRepeat.DAILY, false)))
        vm.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))
        assertEquals(LocalDateTime.of(2026, 5, 9, 13, 15, 0), vm.state.value.task.dueDate)
    }

    @Test
    fun `summary bulk action and snooze preset labels map to expected string resources`() = runTest {
        val createdAt = LocalDateTime.of(2026, 5, 1, 9, 0, 0)
        seedTask(
            dueDate = LocalDateTime.of(2026, 5, 6, 12, 0, 0),
            createdAt = createdAt,
            steps = listOf(
                ToDoStepDb(id = "step-1", name = "One", taskId = "task-1", status = ToDoStatus.IN_PROGRESS, createdAt = createdAt, updatedAt = createdAt)
            )
        )

        val vm = createViewModel()
        assertEquals(R.string.todo_step_complete_all, vm.state.value.checklistSummary!!.actionLabelRes)

        vm.dispatch(StepAction.StepItemAction.Edit.ToggleAllStatus)
        assertEquals(R.string.todo_step_reset_all, vm.state.value.checklistSummary!!.actionLabelRes)

        val snoozeLabelResIds = vm.state.value.snoozeItems.map { it.preset.displayable() }
        assertEquals(
            listOf(
                R.string.todo_due_date_snooze_later_today,
                R.string.todo_due_date_snooze_tomorrow,
                R.string.todo_due_date_snooze_next_monday,
            ),
            snoozeLabelResIds
        )
    }
}
