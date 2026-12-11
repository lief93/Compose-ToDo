package com.wisnu.kurniawan.composetodolist.features.profile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wisnu.kurniawan.composetodolist.foundation.viewmodel.HandleEffect

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onClickBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    HandleEffect(viewModel) { effect ->
        when (effect) {
            ProfileEffect.NavigateBack -> onClickBack()
        }
    }

    ProfileContent(
        uiState = state,
        onFieldChange = { field, value ->
            viewModel.dispatch(ProfileAction.ChangeField(field, value))
        },
        onUpdateClick = {
            viewModel.dispatch(ProfileAction.ClickUpdate)
        },
        onBackClick = onClickBack,
    )
}
