package com.wisnu.kurniawan.composetodolist.features.notification.setting.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun NotificationSettingScreen(
    viewModel: NotificationSettingViewModel = hiltViewModel(),
    onClickBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    NotificationSettingContent(
        state = state,
        onToggleOption = {
            viewModel.dispatch(NotificationSettingAction.ToggleOption(it))
        },
        onClickBack = onClickBack
    )
}
