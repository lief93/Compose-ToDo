package com.wisnu.kurniawan.composetodolist.features.profile.ui

sealed class ProfileAction {
    data class ChangeField(val field: ProfileField, val value: String) : ProfileAction()
    object ClickUpdate : ProfileAction()
}
