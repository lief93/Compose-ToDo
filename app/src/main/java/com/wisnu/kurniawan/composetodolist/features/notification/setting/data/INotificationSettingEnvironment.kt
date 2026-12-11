package com.wisnu.kurniawan.composetodolist.features.notification.setting.data

import com.wisnu.kurniawan.composetodolist.features.notification.setting.ui.NotificationOption
import kotlinx.coroutines.flow.Flow

interface INotificationSettingEnvironment {
    fun getEnabledOptions(): Flow<Set<NotificationOption>>
    suspend fun toggleOption(option: NotificationOption)
}
