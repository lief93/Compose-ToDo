package com.wisnu.kurniawan.composetodolist.features.todo.step.ui

import androidx.lifecycle.SavedStateHandle
import com.wisnu.kurniawan.composetodolist.BaseViewModelTest
import com.wisnu.kurniawan.composetodolist.DateFactory
import com.wisnu.kurniawan.composetodolist.features.todo.step.data.IStepEnvironment
import com.wisnu.kurniawan.composetodolist.foundation.extension.DueDateSnoozeOption
import com.wisnu.kurniawan.composetodolist.foundation.extension.DueDateSnoozePreset
import com.wisnu.kurniawan.composetodolist.foundation.extension.StepBulkStatusAction
import com.wisnu.kurniawan.composetodolist.foundation.extension.StepChecklistProgress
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
import java.time.LocalDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test

@ExperimentalCoroutinesApi
class StepViewModelTest : BaseViewModelTest() {

    @Test
    fun checklistProgressReflectsZeroPartialAndFullCompletion() = runTest {
        val env = FakeStepEnvironment(
            initialTask = buildTask(steps = emptyList())
        )
        val viewModel = buildViewModel(env)

        Assert.assertNull(viewModel.state.value.checklistProgress)

        env.emitTask(
            buildTask(
                steps = listOf(
                    buildStep("s1", ToDoStatus.IN_PROGRESS),
                    buildStep("s2", ToDoStatus.IN_PROGRESS),
                )
            )
        )
        Assert.assertEquals(
            StepChecklistProgress(0, 2, StepBulkStatusAction.COMPLETE_ALL),
            viewModel.state.value.checklistProgress
        )

        env.emitTask(
            buildTask(
                steps = listOf(
                    buildStep("s1", ToDoStatus.COMPLETE),
                    buildStep("s2", ToDoStatus.IN_PROGRESS),
                    buildStep("s3", ToDoStatus.COMPLETE),
                )
            )
        )
        Assert.assertEquals(
            StepChecklistProgress(2, 3, StepBulkStatusAction.COMPLETE_ALL),
            viewModel.state.value.checklistProgress
        )

        env.emitTask(
            buildTask(
                steps = listOf(
                    buildStep("s1", ToDoStatus.COMPLETE),
                    buildStep("s2", ToDoStatus.COMPLETE),
                )
            )
        )
        Assert.assertEquals(
            StepChecklistProgress(2, 2, StepBulkStatusAction.RESET_ALL),
            viewModel.state.value.checklistProgress
        )
    }

    @Test
    fun applyBulkStatusUpdatesOnlyStepsNeedingTransitionAndSkipsEmpty() = runTest {
        val env = FakeStepEnvironment(initialTask = buildTask(steps = emptyList()))
        val viewModel = buildViewModel(env)

        viewModel.dispatch(StepAction.StepItemAction.ApplyBulkStatus)
        Assert.assertTrue(env.recordedBulkStepCalls.isEmpty())

        env.emitTask(
            buildTask(
                steps = listOf(
                    buildStep("s1", ToDoStatus.COMPLETE),
                    buildStep("s2", ToDoStatus.IN_PROGRESS),
                    buildStep("s3", ToDoStatus.IN_PROGRESS),
                )
            )
        )
        viewModel.dispatch(StepAction.StepItemAction.ApplyBulkStatus)

        Assert.assertEquals(
            listOf(BulkStepCall(listOf("s2", "s3"), ToDoStatus.COMPLETE)),
            env.recordedBulkStepCalls
        )

        env.emitTask(
            buildTask(
                steps = listOf(
                    buildStep("s1", ToDoStatus.COMPLETE),
                    buildStep("s2", ToDoStatus.COMPLETE),
                    buildStep("s3", ToDoStatus.COMPLETE),
                )
            )
        )
        viewModel.dispatch(StepAction.StepItemAction.ApplyBulkStatus)

        Assert.assertEquals(
            listOf(
                BulkStepCall(listOf("s2", "s3"), ToDoStatus.COMPLETE),
                BulkStepCall(listOf("s1", "s2", "s3"), ToDoStatus.IN_PROGRESS),
            ),
            env.recordedBulkStepCalls
        )
    }

    @Test
    fun dueDateSnoozeOptionsVisibilityAndLaterTodayCutoff() = runTest {
        val env = FakeStepEnvironment(
            currentNow = LocalDateTime.of(2026, 4, 8, 20, 30),
            initialTask = buildTask(dueDate = null),
        )
        val viewModel = buildViewModel(env)

        Assert.assertEquals(emptyList<DueDateSnoozeOption>(), viewModel.state.value.dueDateSnoozeOptions)

        env.emitTask(
            buildTask(
                dueDate = LocalDateTime.of(2026, 4, 8, 23, 59),
                status = ToDoStatus.COMPLETE,
            )
        )
        Assert.assertEquals(emptyList<DueDateSnoozeOption>(), viewModel.state.value.dueDateSnoozeOptions)

        env.emitTask(
            buildTask(
                dueDate = LocalDateTime.of(2026, 4, 8, 23, 59),
                status = ToDoStatus.IN_PROGRESS,
            )
        )
        Assert.assertEquals(
            listOf(
                DueDateSnoozeOption(DueDateSnoozePreset.LATER_TODAY, enabled = true),
                DueDateSnoozeOption(DueDateSnoozePreset.TOMORROW, enabled = true),
                DueDateSnoozeOption(DueDateSnoozePreset.NEXT_MONDAY, enabled = true),
            ),
            viewModel.state.value.dueDateSnoozeOptions
        )

        env.currentNow = LocalDateTime.of(2026, 4, 8, 21, 0)
        val afterCutoffViewModel = buildViewModel(env)
        Assert.assertEquals(
            listOf(
                DueDateSnoozeOption(DueDateSnoozePreset.LATER_TODAY, enabled = false),
                DueDateSnoozeOption(DueDateSnoozePreset.TOMORROW, enabled = true),
                DueDateSnoozeOption(DueDateSnoozePreset.NEXT_MONDAY, enabled = true),
            ),
            afterCutoffViewModel.state.value.dueDateSnoozeOptions
        )
    }

    @Test
    fun selectDueDateSnoozePersistsTargetWithDueTimeSetAcrossPresetsAndRollovers() = runTest {
        val env = FakeStepEnvironment(
            currentNow = LocalDateTime.of(2026, 4, 6, 10, 15, 48),
            initialTask = buildTask(
                dueDate = LocalDateTime.of(2026, 4, 6, 23, 59),
                isDueDateTimeSet = false,
            ),
        )
        val viewModel = buildViewModel(env)

        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))
        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))
        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.NEXT_MONDAY))

        env.emitTask(
            buildTask(
                dueDate = LocalDateTime.of(2026, 4, 6, 17, 45),
                isDueDateTimeSet = true,
            )
        )
        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))

        env.currentNow = LocalDateTime.of(2026, 4, 10, 14, 0)
        env.emitTask(
            buildTask(
                dueDate = LocalDateTime.of(2026, 4, 10, 23, 59),
                isDueDateTimeSet = false,
                repeat = ToDoRepeat.WEEKDAYS,
            )
        )
        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))

        env.currentNow = LocalDateTime.of(2026, 4, 11, 11, 10)
        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))

        Assert.assertEquals(
            listOf(
                DueDateUpdateCall(LocalDateTime.of(2026, 4, 6, 13, 15), true, "task-1"),
                DueDateUpdateCall(LocalDateTime.of(2026, 4, 7, 9, 0), true, "task-1"),
                DueDateUpdateCall(LocalDateTime.of(2026, 4, 13, 9, 0), true, "task-1"),
                DueDateUpdateCall(LocalDateTime.of(2026, 4, 7, 17, 45), true, "task-1"),
                DueDateUpdateCall(LocalDateTime.of(2026, 4, 13, 9, 0), true, "task-1"),
                DueDateUpdateCall(LocalDateTime.of(2026, 4, 13, 14, 10), true, "task-1"),
            ),
            env.recordedDueDateUpdates
        )
    }

    @Test
    fun selectDueDateSnoozeSkipsPersistenceWhenUnavailableCompletedOrMissingDueDate() = runTest {
        val env = FakeStepEnvironment(
            currentNow = LocalDateTime.of(2026, 4, 8, 21, 0),
            initialTask = buildTask(dueDate = LocalDateTime.of(2026, 4, 8, 23, 59)),
        )
        val viewModel = buildViewModel(env)

        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.LATER_TODAY))

        env.currentNow = LocalDateTime.of(2026, 4, 8, 12, 0)
        env.emitTask(
            buildTask(
                dueDate = LocalDateTime.of(2026, 4, 8, 23, 59),
                status = ToDoStatus.COMPLETE,
            )
        )
        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.TOMORROW))

        env.emitTask(buildTask(dueDate = null, status = ToDoStatus.IN_PROGRESS))
        viewModel.dispatch(StepAction.TaskAction.SelectDueDateSnooze(DueDateSnoozePreset.NEXT_MONDAY))

        Assert.assertTrue(env.recordedDueDateUpdates.isEmpty())
    }

    private fun buildViewModel(environment: IStepEnvironment): StepViewModel {
        val savedStateHandle = SavedStateHandle().apply {
            set(ARG_TASK_ID, "task-1")
            set(ARG_LIST_ID, "list-1")
        }
        return StepViewModel(savedStateHandle, environment)
    }

    private fun buildTask(
        dueDate: LocalDateTime? = LocalDateTime.of(2026, 4, 8, 23, 59),
        isDueDateTimeSet: Boolean = false,
        status: ToDoStatus = ToDoStatus.IN_PROGRESS,
        repeat: ToDoRepeat = ToDoRepeat.NEVER,
        steps: List<ToDoStep> = emptyList(),
    ) = ToDoTask(
        id = "task-1",
        name = "Task",
        status = status,
        steps = steps,
        dueDate = dueDate,
        isDueDateTimeSet = isDueDateTimeSet,
        repeat = repeat,
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private fun buildStep(id: String, status: ToDoStatus) = ToDoStep(
        id = id,
        name = id,
        status = status,
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private data class BulkStepCall(
        val stepIds: List<String>,
        val status: ToDoStatus,
    )

    private data class DueDateUpdateCall(
        val date: LocalDateTime,
        val isDueDateTimeSet: Boolean,
        val taskId: String,
    )

    private class FakeStepEnvironment(
        var currentNow: LocalDateTime = LocalDateTime.of(2026, 4, 8, 10, 0),
        initialTask: ToDoTask,
    ) : IStepEnvironment {
        private val taskFlow = MutableSharedFlow<Pair<ToDoTask, ToDoColor>>(replay = 1).apply {
            tryEmit(initialTask to ToDoColor.BLUE)
        }
        val recordedBulkStepCalls = mutableListOf<BulkStepCall>()
        val recordedDueDateUpdates = mutableListOf<DueDateUpdateCall>()

        override val idProvider: IdProvider = IdProviderImpl()
        override val dateTimeProvider: DateTimeProvider = object : DateTimeProvider {
            override fun now(): LocalDateTime = currentNow
        }

        fun emitTask(task: ToDoTask, color: ToDoColor = ToDoColor.BLUE) {
            taskFlow.tryEmit(task to color)
        }

        override fun getTask(taskId: String, listId: String): Flow<Pair<ToDoTask, ToDoColor>> = taskFlow

        override suspend fun deleteTask(task: ToDoTask) {}

        override suspend fun toggleTaskStatus(task: ToDoTask) {}

        override suspend fun setRepeatTask(task: ToDoTask, toDoRepeat: ToDoRepeat) {}

        override suspend fun toggleStepStatus(step: ToDoStep) {}

        override suspend fun setStepsStatus(stepIds: List<String>, status: ToDoStatus) {
            recordedBulkStepCalls.add(BulkStepCall(stepIds, status))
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
            recordedDueDateUpdates.add(DueDateUpdateCall(date, isDueDateTimeSet, taskId))
        }

        override suspend fun updateTaskNote(note: String, taskId: String) {}

        override suspend fun resetTaskDueDate(taskId: String) {}

        override suspend fun resetTaskTime(date: LocalDateTime, taskId: String) {}
    }
}
