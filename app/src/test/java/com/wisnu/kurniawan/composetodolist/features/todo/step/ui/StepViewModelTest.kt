package com.wisnu.kurniawan.composetodolist.features.todo.step.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.wisnu.kurniawan.composetodolist.BaseViewModelTest
import com.wisnu.kurniawan.composetodolist.DateFactory
import com.wisnu.kurniawan.composetodolist.features.todo.step.data.IStepEnvironment
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.DateTimeProvider
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.IdProvider
import com.wisnu.kurniawan.composetodolist.foundation.wrapper.IdProviderImpl
import com.wisnu.kurniawan.composetodolist.model.ToDoColor
import com.wisnu.kurniawan.composetodolist.model.ToDoRepeat
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoStep
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import com.wisnu.kurniawan.composetodolist.runtime.navigation.ARG_LIST_ID
import com.wisnu.kurniawan.composetodolist.runtime.navigation.ARG_TASK_ID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import kotlin.time.ExperimentalTime

@ExperimentalTime
@ExperimentalCoroutinesApi
class StepViewModelTest : BaseViewModelTest() {

    @Test
    fun checklistHiddenAndToggleAllStepsPerformsZeroPersistenceCallsWhenStepsEmpty() = runTest {
        val environment = FakeStepEnvironment(
            initialTask = buildTask(steps = emptyList()),
            initialNow = LocalDateTime.of(2026, 5, 6, 10, 0)
        )
        val viewModel = buildViewModel(environment)

        viewModel.state.test {
            assertEquals(ChecklistProgressState.Hidden, awaitItem().checklistProgress)
            cancelAndConsumeRemainingEvents()
        }

        viewModel.dispatch(StepAction.StepItemAction.ToggleAllSteps)

        assertEquals(emptyList<String>(), environment.toggledStepIds)
        viewModel.state.test {
            assertEquals(ChecklistProgressState.Hidden, awaitItem().checklistProgress)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleAllStepsCompletesOnlyInProgressStepsAndUpdatesProgressToResetAll() = runTest {
        val environment = FakeStepEnvironment(
            initialTask = buildTask(
                steps = listOf(
                    buildStep(id = "step-1", status = ToDoStatus.COMPLETE),
                    buildStep(id = "step-2", status = ToDoStatus.IN_PROGRESS),
                    buildStep(id = "step-3", status = ToDoStatus.IN_PROGRESS),
                )
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 10, 0)
        )
        val viewModel = buildViewModel(environment)

        viewModel.state.test {
            val initialProgress = awaitItem().checklistProgress as ChecklistProgressState.Visible
            assertEquals("1/3", initialProgress.countText)
            assertEquals(1f / 3f, initialProgress.progressFraction, 0.0001f)
            assertEquals("Complete all", initialProgress.bulkAction.label)
            cancelAndConsumeRemainingEvents()
        }

        viewModel.dispatch(StepAction.StepItemAction.ToggleAllSteps)

        assertEquals(listOf("step-2", "step-3"), environment.toggledStepIds)
        viewModel.state.test {
            val updatedProgress = awaitItem().checklistProgress as ChecklistProgressState.Visible
            assertEquals("3/3", updatedProgress.countText)
            assertEquals(1.0f, updatedProgress.progressFraction, 0.0001f)
            assertEquals("Reset all", updatedProgress.bulkAction.label)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleAllStepsCompletesAllWhenAllStepsAreInProgress() = runTest {
        val environment = FakeStepEnvironment(
            initialTask = buildTask(
                steps = listOf(
                    buildStep(id = "step-1", status = ToDoStatus.IN_PROGRESS),
                    buildStep(id = "step-2", status = ToDoStatus.IN_PROGRESS),
                )
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 10, 0)
        )
        val viewModel = buildViewModel(environment)

        viewModel.state.test {
            val initialProgress = awaitItem().checklistProgress as ChecklistProgressState.Visible
            assertEquals("0/2", initialProgress.countText)
            assertEquals(0f, initialProgress.progressFraction, 0.0001f)
            assertEquals("Complete all", initialProgress.bulkAction.label)
            cancelAndConsumeRemainingEvents()
        }

        viewModel.dispatch(StepAction.StepItemAction.ToggleAllSteps)

        assertEquals(listOf("step-1", "step-2"), environment.toggledStepIds)
        viewModel.state.test {
            val updatedProgress = awaitItem().checklistProgress as ChecklistProgressState.Visible
            assertEquals("2/2", updatedProgress.countText)
            assertEquals(1.0f, updatedProgress.progressFraction, 0.0001f)
            assertEquals("Reset all", updatedProgress.bulkAction.label)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleAllStepsResetsAllStepsToInProgressWhenAllAreComplete() = runTest {
        val environment = FakeStepEnvironment(
            initialTask = buildTask(
                steps = listOf(
                    buildStep(id = "step-1", status = ToDoStatus.COMPLETE),
                    buildStep(id = "step-2", status = ToDoStatus.COMPLETE),
                    buildStep(id = "step-3", status = ToDoStatus.COMPLETE),
                )
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 10, 0)
        )
        val viewModel = buildViewModel(environment)

        viewModel.state.test {
            val initialProgress = awaitItem().checklistProgress as ChecklistProgressState.Visible
            assertEquals("3/3", initialProgress.countText)
            assertEquals(1.0f, initialProgress.progressFraction, 0.0001f)
            assertEquals("Reset all", initialProgress.bulkAction.label)
            cancelAndConsumeRemainingEvents()
        }

        viewModel.dispatch(StepAction.StepItemAction.ToggleAllSteps)

        assertEquals(listOf("step-1", "step-2", "step-3"), environment.toggledStepIds)
        viewModel.state.test {
            val state = awaitItem()
            val updatedProgress = state.checklistProgress as ChecklistProgressState.Visible
            assertEquals("0/3", updatedProgress.countText)
            assertEquals(0f, updatedProgress.progressFraction, 0.0001f)
            assertEquals("Complete all", updatedProgress.bulkAction.label)
            assertTrue(state.task.steps.all { it.status == ToDoStatus.IN_PROGRESS })
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun snoozeHiddenWhenTaskHasNoDueDateOrTaskIsCompleted() = runTest {
        val noDueDateEnv = FakeStepEnvironment(
            initialTask = buildTask(dueDate = null, status = ToDoStatus.IN_PROGRESS),
            initialNow = LocalDateTime.of(2026, 5, 6, 10, 0)
        )
        val noDueDateVm = buildViewModel(noDueDateEnv)

        noDueDateVm.state.test {
            assertEquals(DueDateSnoozeState.Hidden, awaitItem().snoozeState)
            cancelAndConsumeRemainingEvents()
        }
        noDueDateVm.dispatch(StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW))
        assertEquals(emptyList<DueDateUpdateCall>(), noDueDateEnv.dueDateUpdates)

        val completedEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 6, 9, 0),
                status = ToDoStatus.COMPLETE
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 10, 0)
        )
        val completedVm = buildViewModel(completedEnv)

        completedVm.state.test {
            assertEquals(DueDateSnoozeState.Hidden, awaitItem().snoozeState)
            cancelAndConsumeRemainingEvents()
        }
        completedVm.dispatch(StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW))
        assertEquals(emptyList<DueDateUpdateCall>(), completedEnv.dueDateUpdates)
    }

    @Test
    fun applyLaterTodayBefore2100UpdatesDueDatePlusThreeHoursWithZeroedSecondsAndNanos() = runTest {
        val environment = FakeStepEnvironment(
            initialTask = buildTask(
                id = "task-408",
                dueDate = LocalDateTime.of(2026, 5, 6, 9, 0),
                isDueDateTimeSet = false,
                status = ToDoStatus.IN_PROGRESS
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 20, 59, 42, 987_000_000)
        )
        val viewModel = buildViewModel(environment, taskId = "task-408")

        viewModel.state.test {
            val snooze = awaitItem().snoozeState as DueDateSnoozeState.Visible
            assertEquals(
                listOf("Later Today (+3h)", "Tomorrow (09:00)", "Next Monday (09:00)"),
                snooze.options.map { it.preset.label }
            )
            assertEquals(listOf(true, true, true), snooze.options.map { it.enabled })
            cancelAndConsumeRemainingEvents()
        }

        viewModel.dispatch(StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))

        assertEquals(
            listOf(
                DueDateUpdateCall(
                    date = LocalDateTime.of(2026, 5, 6, 23, 59, 0, 0),
                    isDueDateTimeSet = true,
                    taskId = "task-408"
                )
            ),
            environment.dueDateUpdates
        )
        viewModel.state.test {
            val updatedTask = awaitItem().task
            assertEquals(LocalDateTime.of(2026, 5, 6, 23, 59, 0, 0), updatedTask.dueDate)
            assertEquals(true, updatedTask.isDueDateTimeSet)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun laterTodayDisabledAt2100And2215AndRefreshesStateWithoutUpdatingWhenClockCrosses2100() = runTest {
        val envAt2100 = FakeStepEnvironment(
            initialTask = buildTask(dueDate = LocalDateTime.of(2026, 5, 6, 9, 0)),
            initialNow = LocalDateTime.of(2026, 5, 6, 21, 0, 0)
        )
        val vmAt2100 = buildViewModel(envAt2100)

        vmAt2100.state.test {
            val snooze = awaitItem().snoozeState as DueDateSnoozeState.Visible
            assertEquals(listOf(false, true, true), snooze.options.map { it.enabled })
            cancelAndConsumeRemainingEvents()
        }
        vmAt2100.dispatch(StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))
        assertEquals(emptyList<DueDateUpdateCall>(), envAt2100.dueDateUpdates)

        val envAt2215 = FakeStepEnvironment(
            initialTask = buildTask(dueDate = LocalDateTime.of(2026, 5, 6, 9, 0)),
            initialNow = LocalDateTime.of(2026, 5, 6, 22, 15, 0)
        )
        val vmAt2215 = buildViewModel(envAt2215)

        vmAt2215.state.test {
            val snooze = awaitItem().snoozeState as DueDateSnoozeState.Visible
            assertEquals(listOf(false, true, true), snooze.options.map { it.enabled })
            cancelAndConsumeRemainingEvents()
        }
        vmAt2215.dispatch(StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))
        assertEquals(emptyList<DueDateUpdateCall>(), envAt2215.dueDateUpdates)

        val rolloverEnv = FakeStepEnvironment(
            initialTask = buildTask(dueDate = LocalDateTime.of(2026, 5, 6, 9, 0)),
            initialNow = LocalDateTime.of(2026, 5, 6, 20, 59, 0)
        )
        val rolloverVm = buildViewModel(rolloverEnv)
        rolloverEnv.currentNow = LocalDateTime.of(2026, 5, 6, 21, 0, 0)

        rolloverVm.dispatch(StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))

        assertEquals(emptyList<DueDateUpdateCall>(), rolloverEnv.dueDateUpdates)
        rolloverVm.state.test {
            val snooze = awaitItem().snoozeState as DueDateSnoozeState.Visible
            assertEquals(listOf(false, true, true), snooze.options.map { it.enabled })
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun applyTomorrowSets0900WhenTimeNotSetAndPreservesExistingTimeWhenSet() = runTest {
        val dateOnlyEnv = FakeStepEnvironment(
            initialTask = buildTask(
                id = "task-1",
                dueDate = LocalDateTime.of(2026, 5, 2, 0, 0),
                isDueDateTimeSet = false
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 22, 15, 0)
        )
        val dateOnlyVm = buildViewModel(dateOnlyEnv)

        dateOnlyVm.dispatch(StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW))

        assertEquals(
            listOf(
                DueDateUpdateCall(
                    date = LocalDateTime.of(2026, 5, 7, 9, 0),
                    isDueDateTimeSet = true,
                    taskId = "task-1"
                )
            ),
            dateOnlyEnv.dueDateUpdates
        )

        val timedEnv = FakeStepEnvironment(
            initialTask = buildTask(
                id = "task-1",
                dueDate = LocalDateTime.of(2026, 5, 2, 15, 40),
                isDueDateTimeSet = true
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 22, 15, 0)
        )
        val timedVm = buildViewModel(timedEnv)

        timedVm.dispatch(StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW))

        assertEquals(
            listOf(
                DueDateUpdateCall(
                    date = LocalDateTime.of(2026, 5, 7, 15, 40),
                    isDueDateTimeSet = true,
                    taskId = "task-1"
                )
            ),
            timedEnv.dueDateUpdates
        )
    }

    @Test
    fun applyNextMondayResolvesUpcomingMondayAcrossWednesdayMondayAndSunday() = runTest {
        val wednesdayDateOnlyEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 3, 0, 0),
                isDueDateTimeSet = false
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 10, 0)
        )
        buildViewModel(wednesdayDateOnlyEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.NEXT_MONDAY)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 11, 9, 0), true, "task-1")),
            wednesdayDateOnlyEnv.dueDateUpdates
        )

        val wednesdayTimedEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 3, 15, 40),
                isDueDateTimeSet = true
            ),
            initialNow = LocalDateTime.of(2026, 5, 6, 10, 0)
        )
        buildViewModel(wednesdayTimedEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.NEXT_MONDAY)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 11, 15, 40), true, "task-1")),
            wednesdayTimedEnv.dueDateUpdates
        )

        val mondayEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 4, 0, 0),
                isDueDateTimeSet = false
            ),
            initialNow = LocalDateTime.of(2026, 5, 4, 9, 30)
        )
        buildViewModel(mondayEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.NEXT_MONDAY)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 11, 9, 0), true, "task-1")),
            mondayEnv.dueDateUpdates
        )

        val sundayEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 9, 0, 0),
                isDueDateTimeSet = false
            ),
            initialNow = LocalDateTime.of(2026, 5, 10, 18, 0)
        )
        buildViewModel(sundayEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.NEXT_MONDAY)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 11, 9, 0), true, "task-1")),
            sundayEnv.dueDateUpdates
        )
    }

    @Test
    fun weekdaysRepeatRollsWeekendSnoozeToMondayWhileOtherRepeatsStayOnWeekend() = runTest {
        val fridayWeekdaysDateOnlyEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 8, 0, 0),
                isDueDateTimeSet = false,
                repeat = ToDoRepeat.WEEKDAYS
            ),
            initialNow = LocalDateTime.of(2026, 5, 8, 11, 0)
        )
        buildViewModel(fridayWeekdaysDateOnlyEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 11, 9, 0), true, "task-1")),
            fridayWeekdaysDateOnlyEnv.dueDateUpdates
        )

        val fridayWeekdaysTimedEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 8, 14, 20),
                isDueDateTimeSet = true,
                repeat = ToDoRepeat.WEEKDAYS
            ),
            initialNow = LocalDateTime.of(2026, 5, 8, 11, 0)
        )
        buildViewModel(fridayWeekdaysTimedEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 11, 14, 20), true, "task-1")),
            fridayWeekdaysTimedEnv.dueDateUpdates
        )

        val saturdayTomorrowWeekdaysEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 9, 0, 0),
                isDueDateTimeSet = false,
                repeat = ToDoRepeat.WEEKDAYS
            ),
            initialNow = LocalDateTime.of(2026, 5, 9, 11, 30, 45)
        )
        buildViewModel(saturdayTomorrowWeekdaysEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 11, 9, 0), true, "task-1")),
            saturdayTomorrowWeekdaysEnv.dueDateUpdates
        )

        val saturdayLaterTodayWeekdaysEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 9, 0, 0),
                isDueDateTimeSet = false,
                repeat = ToDoRepeat.WEEKDAYS
            ),
            initialNow = LocalDateTime.of(2026, 5, 9, 11, 30, 45)
        )
        buildViewModel(saturdayLaterTodayWeekdaysEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.LATER_TODAY)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 11, 14, 30, 0), true, "task-1")),
            saturdayLaterTodayWeekdaysEnv.dueDateUpdates
        )

        val fridayNeverEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 8, 0, 0),
                isDueDateTimeSet = false,
                repeat = ToDoRepeat.NEVER
            ),
            initialNow = LocalDateTime.of(2026, 5, 8, 11, 0)
        )
        buildViewModel(fridayNeverEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 9, 9, 0), true, "task-1")),
            fridayNeverEnv.dueDateUpdates
        )

        val fridayDailyEnv = FakeStepEnvironment(
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 5, 8, 0, 0),
                isDueDateTimeSet = false,
                repeat = ToDoRepeat.DAILY
            ),
            initialNow = LocalDateTime.of(2026, 5, 8, 11, 0)
        )
        buildViewModel(fridayDailyEnv).dispatch(
            StepAction.ApplyDueDateSnooze(DueDateSnoozePreset.TOMORROW)
        )
        assertEquals(
            listOf(DueDateUpdateCall(LocalDateTime.of(2026, 5, 9, 9, 0), true, "task-1")),
            fridayDailyEnv.dueDateUpdates
        )
    }

    private fun buildViewModel(
        environment: IStepEnvironment,
        taskId: String = "task-1",
        listId: String = "list-1",
    ): StepViewModel {
        val savedStateHandle = SavedStateHandle().apply {
            set(ARG_TASK_ID, taskId)
            set(ARG_LIST_ID, listId)
        }
        return StepViewModel(savedStateHandle, environment)
    }

    private fun buildStep(
        id: String,
        status: ToDoStatus,
    ): ToDoStep {
        return ToDoStep(
            id = id,
            name = "Step $id",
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

    private data class DueDateUpdateCall(
        val date: LocalDateTime,
        val isDueDateTimeSet: Boolean,
        val taskId: String,
    )

    private class FakeStepEnvironment(
        initialTask: ToDoTask,
        initialNow: LocalDateTime,
        initialColor: ToDoColor = ToDoColor.BLUE,
    ) : IStepEnvironment {
        var currentNow: LocalDateTime = initialNow
        val toggledStepIds = mutableListOf<String>()
        val dueDateUpdates = mutableListOf<DueDateUpdateCall>()

        private val taskFlow = MutableStateFlow(initialTask to initialColor)

        override val idProvider: IdProvider = IdProviderImpl()

        override val dateTimeProvider: DateTimeProvider = object : DateTimeProvider {
            override fun now(): LocalDateTime = currentNow
        }

        override fun getTask(taskId: String, listId: String): Flow<Pair<ToDoTask, ToDoColor>> {
            return taskFlow
        }

        override suspend fun deleteTask(task: ToDoTask) {}

        override suspend fun toggleTaskStatus(task: ToDoTask) {}

        override suspend fun setRepeatTask(task: ToDoTask, toDoRepeat: ToDoRepeat) {}

        override suspend fun toggleStepStatus(step: ToDoStep) {
            toggledStepIds.add(step.id)
            val (currentTask, currentColor) = taskFlow.value
            val nextSteps = currentTask.steps.map { current ->
                if (current.id == step.id) {
                    val nextStatus = when (current.status) {
                        ToDoStatus.IN_PROGRESS -> ToDoStatus.COMPLETE
                        ToDoStatus.COMPLETE -> ToDoStatus.IN_PROGRESS
                    }
                    current.copy(status = nextStatus)
                } else {
                    current
                }
            }
            taskFlow.value = currentTask.copy(steps = nextSteps) to currentColor
        }

        override suspend fun createStep(name: String, taskId: String) {}

        override suspend fun deleteStep(step: ToDoStep) {}

        override suspend fun updateTask(name: String, taskId: String) {}

        override suspend fun updateStep(name: String, stepId: String) {}

        override suspend fun updateTaskDueDate(
            date: LocalDateTime,
            isDueDateTimeSet: Boolean,
            taskId: String,
        ) {
            dueDateUpdates.add(DueDateUpdateCall(date, isDueDateTimeSet, taskId))
            val (currentTask, currentColor) = taskFlow.value
            taskFlow.value = currentTask.copy(
                dueDate = date,
                isDueDateTimeSet = isDueDateTimeSet
            ) to currentColor
        }

        override suspend fun updateTaskNote(note: String, taskId: String) {}

        override suspend fun resetTaskDueDate(taskId: String) {}

        override suspend fun resetTaskTime(date: LocalDateTime, taskId: String) {}
    }
}
