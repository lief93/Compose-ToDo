package com.wisnu.kurniawan.composetodolist.features.todo.search.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.wisnu.kurniawan.composetodolist.BaseViewModelTest
import com.wisnu.kurniawan.composetodolist.DateFactory
import com.wisnu.kurniawan.composetodolist.features.todo.all.ui.ItemAllState
import com.wisnu.kurniawan.composetodolist.features.todo.search.data.ISearchEnvironment
import com.wisnu.kurniawan.composetodolist.model.ToDoList
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus
import com.wisnu.kurniawan.composetodolist.model.ToDoTask
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test

@ExperimentalCoroutinesApi
class SearchViewModelTest : BaseViewModelTest() {

    private val workInProgressTask = ToDoTask(
        id = "task-1",
        name = "Draft todo spec",
        status = ToDoStatus.IN_PROGRESS,
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private val workCompleteTask = ToDoTask(
        id = "task-2",
        name = "Review todo spec",
        status = ToDoStatus.COMPLETE,
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private val personalCompleteTask = ToDoTask(
        id = "task-3",
        name = "Archive todo notes",
        status = ToDoStatus.COMPLETE,
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private val errandsInProgressTask = ToDoTask(
        id = "task-4",
        name = "Buy todo notebook",
        status = ToDoStatus.IN_PROGRESS,
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private val sampleList = ToDoList(
        id = "list-1",
        name = "Work",
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private val mixedWorkList = ToDoList(
        id = "list-1",
        name = "Work",
        tasks = listOf(workInProgressTask, workCompleteTask),
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private val completedOnlyPersonalList = ToDoList(
        id = "list-2",
        name = "Personal",
        tasks = listOf(personalCompleteTask),
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private val inProgressOnlyErrandsList = ToDoList(
        id = "list-3",
        name = "Errands",
        tasks = listOf(errandsInProgressTask),
        createdAt = DateFactory.constantDate,
        updatedAt = DateFactory.constantDate,
    )

    private val mixedSearchLists = listOf(
        mixedWorkList,
        completedOnlyPersonalList,
        inProgressOnlyErrandsList,
    )

    private class RecordingSearchEnvironment(
        private val result: List<ToDoList>
    ) : ISearchEnvironment {
        val recordedQueries = mutableListOf<String>()
        val toggledTasks = mutableListOf<ToDoTask>()
        val deletedTasks = mutableListOf<ToDoTask>()

        override fun searchList(query: String): Flow<List<ToDoList>> {
            recordedQueries.add(query)
            return flowOf(result)
        }

        override suspend fun toggleTaskStatus(toDoTask: ToDoTask) {
            toggledTasks.add(toDoTask)
        }

        override suspend fun deleteTask(task: ToDoTask) {
            deletedTasks.add(task)
        }
    }

    @Test
    fun cursorMoveWithSameTrimmedQueryDoesNotRetriggerSearch() = runTest {
        val environment = RecordingSearchEnvironment(listOf(sampleList))
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()
        Assert.assertEquals(1, environment.recordedQueries.size)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(2))))
        Assert.assertEquals(TextRange(2), viewModel.state.value.searchText.selection)
        advanceTimeBy(250)
        runCurrent()

        Assert.assertEquals(1, environment.recordedQueries.size)
    }

    @Test
    fun blankQueryClearsListsImmediatelyAtZeroDelay() = runTest {
        val environment = RecordingSearchEnvironment(listOf(sampleList))
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()
        Assert.assertEquals(listOf(sampleList), viewModel.state.value.lists)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("")))

        Assert.assertEquals(emptyList<ToDoList>(), viewModel.state.value.lists)
    }

    @Test
    fun blankQueryDoesNotInvokeSearchListAfterDebounce() = runTest {
        val environment = RecordingSearchEnvironment(listOf(sampleList))
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("   ")))
        advanceTimeBy(250)
        runCurrent()

        Assert.assertEquals(emptyList<String>(), environment.recordedQueries)
    }

    @Test
    fun cursorMoveDuringActiveDebounceUpdatesSelectionWithoutResettingDebounceWindow() = runTest {
        val environment = RecordingSearchEnvironment(listOf(sampleList))
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(100)
        runCurrent()
        Assert.assertEquals(emptyList<String>(), environment.recordedQueries)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(1))))
        Assert.assertEquals(TextRange(1), viewModel.state.value.searchText.selection)

        advanceTimeBy(149)
        runCurrent()
        Assert.assertEquals(emptyList<String>(), environment.recordedQueries)

        advanceTimeBy(1)
        runCurrent()
        Assert.assertEquals(listOf("todo"), environment.recordedQueries)
        Assert.assertEquals(listOf(sampleList), viewModel.state.value.lists)

        advanceTimeBy(250)
        runCurrent()
        Assert.assertEquals(1, environment.recordedQueries.size)
    }

    @Test
    fun retypingSameQueryAfterBlankClearTriggersNewSearch() = runTest {
        val environment = RecordingSearchEnvironment(listOf(sampleList))
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()
        Assert.assertEquals(listOf("todo"), environment.recordedQueries)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("")))
        Assert.assertEquals(emptyList<ToDoList>(), viewModel.state.value.lists)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()

        Assert.assertEquals(listOf("todo", "todo"), environment.recordedQueries)
        Assert.assertEquals(listOf(sampleList), viewModel.state.value.lists)
    }

    @Test
    fun retypingSameQueryAfterClearSearchTextTriggersNewSearch() = runTest {
        val environment = RecordingSearchEnvironment(listOf(sampleList))
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()
        Assert.assertEquals(listOf("todo"), environment.recordedQueries)

        viewModel.dispatch(SearchAction.ClearSearchText)
        Assert.assertEquals(emptyList<ToDoList>(), viewModel.state.value.lists)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()

        Assert.assertEquals(listOf("todo", "todo"), environment.recordedQueries)
        Assert.assertEquals(listOf(sampleList), viewModel.state.value.lists)
    }

    @Test
    fun clearSearchTextCancelsInFlightSearchAndResetsStateAtZeroDelay() = runTest {
        val environment = RecordingSearchEnvironment(mixedSearchLists)
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()
        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.COMPLETED))

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("work", TextRange(4))))
        advanceTimeBy(100)
        runCurrent()

        viewModel.dispatch(SearchAction.ClearSearchText)

        Assert.assertEquals(TextFieldValue(), viewModel.state.value.searchText)
        Assert.assertEquals(emptyList<ToDoList>(), viewModel.state.value.lists)
        Assert.assertEquals(emptyList<ItemAllState>(), viewModel.state.value.items)
        Assert.assertEquals(SearchStatusFilter.ALL, viewModel.state.value.statusFilter)

        advanceTimeBy(300)
        runCurrent()

        Assert.assertEquals(listOf("todo"), environment.recordedQueries)
        Assert.assertEquals(emptyList<ToDoList>(), viewModel.state.value.lists)
    }

    @Test
    fun clearSearchTextDuringFirstPendingSearchNeverInvokesSearchList() = runTest {
        val environment = RecordingSearchEnvironment(listOf(sampleList))
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(100)
        runCurrent()

        viewModel.dispatch(SearchAction.ClearSearchText)
        Assert.assertEquals(TextFieldValue(), viewModel.state.value.searchText)
        Assert.assertEquals(emptyList<ToDoList>(), viewModel.state.value.lists)
        Assert.assertEquals(SearchStatusFilter.ALL, viewModel.state.value.statusFilter)

        advanceTimeBy(300)
        runCurrent()

        Assert.assertEquals(emptyList<String>(), environment.recordedQueries)
    }

    @Test
    fun defaultStatusFilterIsAllAndIncludesAllListHeadersAndTasks() = runTest {
        val environment = RecordingSearchEnvironment(mixedSearchLists)
        val viewModel = SearchViewModel(environment)

        Assert.assertEquals(SearchStatusFilter.ALL, viewModel.state.value.statusFilter)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()

        Assert.assertEquals(
            listOf(
                ItemAllState.List(mixedWorkList),
                ItemAllState.Task.InProgress(workInProgressTask, mixedWorkList),
                ItemAllState.Task.Complete(workCompleteTask, mixedWorkList),
                ItemAllState.List(completedOnlyPersonalList),
                ItemAllState.Task.Complete(personalCompleteTask, completedOnlyPersonalList),
                ItemAllState.List(inProgressOnlyErrandsList),
                ItemAllState.Task.InProgress(errandsInProgressTask, inProgressOnlyErrandsList),
            ),
            viewModel.state.value.items
        )
    }

    @Test
    fun selectInProgressFilterKeepsOnlyInProgressTasksAndOmitsEmptySections() = runTest {
        val environment = RecordingSearchEnvironment(mixedSearchLists)
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()

        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.IN_PROGRESS))

        val expectedWorkList = ToDoList(
            id = "list-1",
            name = "Work",
            tasks = listOf(workInProgressTask),
            createdAt = DateFactory.constantDate,
            updatedAt = DateFactory.constantDate,
        )
        Assert.assertEquals(SearchStatusFilter.IN_PROGRESS, viewModel.state.value.statusFilter)
        Assert.assertEquals(
            listOf(
                ItemAllState.List(expectedWorkList),
                ItemAllState.Task.InProgress(workInProgressTask, expectedWorkList),
                ItemAllState.List(inProgressOnlyErrandsList),
                ItemAllState.Task.InProgress(errandsInProgressTask, inProgressOnlyErrandsList),
            ),
            viewModel.state.value.items
        )
    }

    @Test
    fun selectCompletedFilterKeepsOnlyCompletedTasksAndOmitsEmptySections() = runTest {
        val environment = RecordingSearchEnvironment(mixedSearchLists)
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()

        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.COMPLETED))

        val expectedWorkList = ToDoList(
            id = "list-1",
            name = "Work",
            tasks = listOf(workCompleteTask),
            createdAt = DateFactory.constantDate,
            updatedAt = DateFactory.constantDate,
        )
        Assert.assertEquals(SearchStatusFilter.COMPLETED, viewModel.state.value.statusFilter)
        Assert.assertEquals(
            listOf(
                ItemAllState.List(expectedWorkList),
                ItemAllState.Task.Complete(workCompleteTask, expectedWorkList),
                ItemAllState.List(completedOnlyPersonalList),
                ItemAllState.Task.Complete(personalCompleteTask, completedOnlyPersonalList),
            ),
            viewModel.state.value.items
        )
    }

    @Test
    fun switchingStatusFiltersUpdatesItemsImmediatelyWithoutCallingSearchListAgain() = runTest {
        val environment = RecordingSearchEnvironment(mixedSearchLists)
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("todo", TextRange(4))))
        advanceTimeBy(250)
        runCurrent()
        Assert.assertEquals(1, environment.recordedQueries.size)

        val workInProgressList = ToDoList(
            id = "list-1",
            name = "Work",
            tasks = listOf(workInProgressTask),
            createdAt = DateFactory.constantDate,
            updatedAt = DateFactory.constantDate,
        )
        val workCompletedList = ToDoList(
            id = "list-1",
            name = "Work",
            tasks = listOf(workCompleteTask),
            createdAt = DateFactory.constantDate,
            updatedAt = DateFactory.constantDate,
        )

        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.IN_PROGRESS))
        Assert.assertEquals(
            listOf(
                ItemAllState.List(workInProgressList),
                ItemAllState.Task.InProgress(workInProgressTask, workInProgressList),
                ItemAllState.List(inProgressOnlyErrandsList),
                ItemAllState.Task.InProgress(errandsInProgressTask, inProgressOnlyErrandsList),
            ),
            viewModel.state.value.items
        )

        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.COMPLETED))
        Assert.assertEquals(
            listOf(
                ItemAllState.List(workCompletedList),
                ItemAllState.Task.Complete(workCompleteTask, workCompletedList),
                ItemAllState.List(completedOnlyPersonalList),
                ItemAllState.Task.Complete(personalCompleteTask, completedOnlyPersonalList),
            ),
            viewModel.state.value.items
        )

        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.ALL))
        Assert.assertEquals(
            listOf(
                ItemAllState.List(mixedWorkList),
                ItemAllState.Task.InProgress(workInProgressTask, mixedWorkList),
                ItemAllState.Task.Complete(workCompleteTask, mixedWorkList),
                ItemAllState.List(completedOnlyPersonalList),
                ItemAllState.Task.Complete(personalCompleteTask, completedOnlyPersonalList),
                ItemAllState.List(inProgressOnlyErrandsList),
                ItemAllState.Task.InProgress(errandsInProgressTask, inProgressOnlyErrandsList),
            ),
            viewModel.state.value.items
        )

        advanceTimeBy(300)
        runCurrent()
        Assert.assertEquals(1, environment.recordedQueries.size)
    }

    @Test
    fun clearingViaEmptyBlankOrClearActionResetsStatusFilterToAll() = runTest {
        val environment = RecordingSearchEnvironment(mixedSearchLists)
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.IN_PROGRESS))
        Assert.assertEquals(SearchStatusFilter.IN_PROGRESS, viewModel.state.value.statusFilter)
        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("")))
        Assert.assertEquals(SearchStatusFilter.ALL, viewModel.state.value.statusFilter)

        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.COMPLETED))
        Assert.assertEquals(SearchStatusFilter.COMPLETED, viewModel.state.value.statusFilter)
        viewModel.dispatch(SearchAction.ChangeSearchText(TextFieldValue("   ")))
        Assert.assertEquals(SearchStatusFilter.ALL, viewModel.state.value.statusFilter)

        viewModel.dispatch(SearchAction.SelectStatusFilter(SearchStatusFilter.IN_PROGRESS))
        Assert.assertEquals(SearchStatusFilter.IN_PROGRESS, viewModel.state.value.statusFilter)
        viewModel.dispatch(SearchAction.ClearSearchText)
        Assert.assertEquals(SearchStatusFilter.ALL, viewModel.state.value.statusFilter)
    }

    @Test
    fun taskActionsDelegateDeleteAndToggleStatusToEnvironment() = runTest {
        val environment = RecordingSearchEnvironment(mixedSearchLists)
        val viewModel = SearchViewModel(environment)

        viewModel.dispatch(SearchAction.TaskAction.Delete(workInProgressTask))
        viewModel.dispatch(SearchAction.TaskAction.OnToggleStatus(workCompleteTask))
        runCurrent()

        Assert.assertEquals(listOf(workInProgressTask), environment.deletedTasks)
        Assert.assertEquals(listOf(workCompleteTask), environment.toggledTasks)
    }
}
