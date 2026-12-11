package com.wisnu.kurniawan.composetodolist.features.notification.setting.ui

sealed class NotificationSettingAction {
    data class ToggleOption(val option: NotificationOption) : NotificationSettingAction()
}
