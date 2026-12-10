package com.wisnu.kurniawan.composetodolist.features.todo.search.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.input.TextFieldValue
import com.wisnu.kurniawan.composetodolist.R
import com.wisnu.kurniawan.composetodolist.features.todo.all.ui.ItemAllState
import com.wisnu.kurniawan.composetodolist.features.todo.all.ui.toItemAllState
import com.wisnu.kurniawan.composetodolist.model.ToDoList
import com.wisnu.kurniawan.composetodolist.model.ToDoStatus

enum class SearchStatusFilter(@StringRes val labelRes: Int) {
    ALL(R.string.todo_all) {
        override fun apply(lists: List<ToDoList>): List<ToDoList> = lists
    },
    IN_PROGRESS(R.string.todo_search_filter_in_progress) {
        override fun apply(lists: List<ToDoList>): List<ToDoList> = lists.filterTasksByStatus(ToDoStatus.IN_PROGRESS)
    },
    COMPLETED(R.string.todo_add_task_completed) {
        override fun apply(lists: List<ToDoList>): List<ToDoList> = lists.filterTasksByStatus(ToDoStatus.COMPLETE)
    };

    abstract fun apply(lists: List<ToDoList>): List<ToDoList>
}

private fun List<ToDoList>.filterTasksByStatus(status: ToDoStatus): List<ToDoList> {
    return map { list ->
        list.copy(tasks = list.tasks.filter { task -> task.status == status })
    }.filter { it.tasks.isNotEmpty() }
}

@Immutable
data class SearchState(
    val searchText: TextFieldValue = TextFieldValue(),
    val lists: List<ToDoList> = listOf(),
    val statusFilter: SearchStatusFilter = SearchStatusFilter.ALL,
) {
    val items: List<ItemAllState> = statusFilter.apply(lists).toItemAllState()
}
