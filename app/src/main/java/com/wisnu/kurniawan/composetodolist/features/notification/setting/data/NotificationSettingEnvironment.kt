package com.wisnu.kurniawan.composetodolist.features.notification.setting.data

import com.wisnu.kurniawan.composetodolist.features.notification.setting.ui.NotificationOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationSettingEnvironment @Inject constructor() : INotificationSettingEnvironment {

    private val enabledOptions = MutableStateFlow(NotificationOption.defaultEnabledSet)

    override fun getEnabledOptions(): Flow<Set<NotificationOption>> {
        return enabledOptions.asStateFlow()
    }

    override suspend fun toggleOption(option: NotificationOption) {
        enabledOptions.update { current ->
            if (option in current) {
                current - option
            } else {
                current + option
            }
        }
    }
}
