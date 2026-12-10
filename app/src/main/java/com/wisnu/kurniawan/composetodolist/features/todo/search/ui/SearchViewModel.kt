package com.wisnu.kurniawan.composetodolist.features.todo.search.ui

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.viewModelScope
import com.wisnu.foundation.coreviewmodel.StatefulViewModel
import com.wisnu.kurniawan.composetodolist.features.todo.search.data.ISearchEnvironment
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    searchEnvironment: ISearchEnvironment,
) :
    StatefulViewModel<SearchState, Unit, SearchAction, ISearchEnvironment>(SearchState(), searchEnvironment) {

    private var searchJob: Job? = null
    private var activeTrimmedQuery: String = ""

    override fun dispatch(action: SearchAction) {
        when (action) {
            is SearchAction.ChangeSearchText -> handleChangeSearchText(action.text)
            SearchAction.ClearSearchText -> clearSearch(TextFieldValue())
            is SearchAction.SelectStatusFilter -> {
                setState { copy(statusFilter = action.filter) }
            }
            is SearchAction.TaskAction.Delete -> {
                viewModelScope.launch {
                    environment.deleteTask(action.task)
                }
            }
            is SearchAction.TaskAction.OnToggleStatus -> {
                viewModelScope.launch {
                    environment.toggleTaskStatus(action.task)
                }
            }
        }
    }

    private fun handleChangeSearchText(text: TextFieldValue) {
        if (text.text.isBlank()) {
            clearSearch(text)
            return
        }

        setState { copy(searchText = text) }

        val trimmedQuery = text.text.trim()
        if (trimmedQuery == activeTrimmedQuery) {
            return
        }

        activeTrimmedQuery = trimmedQuery
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(250)
            environment.searchList(trimmedQuery)
                .collect {
                    setState { copy(lists = it) }
                }
        }
    }

    private fun clearSearch(searchText: TextFieldValue) {
        searchJob?.cancel()
        searchJob = null
        activeTrimmedQuery = ""
        setState {
            copy(
                searchText = searchText,
                lists = emptyList(),
                statusFilter = SearchStatusFilter.ALL,
            )
        }
    }

}
