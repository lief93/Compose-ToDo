package com.wisnu.kurniawan.composetodolist.features.notification.setting.ui

import androidx.lifecycle.viewModelScope
import com.wisnu.foundation.coreviewmodel.StatefulViewModel
import com.wisnu.kurniawan.composetodolist.features.notification.setting.data.INotificationSettingEnvironment
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationSettingViewModel @Inject constructor(
    notificationSettingEnvironment: INotificationSettingEnvironment
) : StatefulViewModel<NotificationSettingState, Unit, NotificationSettingAction, INotificationSettingEnvironment>(
    NotificationSettingState(),
    notificationSettingEnvironment
) {

    init {
        initNotificationSettings()
    }

    override fun dispatch(action: NotificationSettingAction) {
        when (action) {
            is NotificationSettingAction.ToggleOption -> {
                viewModelScope.launch {
                    environment.toggleOption(action.option)
                }
            }
        }
    }

    private fun initNotificationSettings() {
        viewModelScope.launch {
            environment.getEnabledOptions()
                .collect {
                    setState { copy(items = items.applyEnabled(it)) }
                }
        }
    }
}
