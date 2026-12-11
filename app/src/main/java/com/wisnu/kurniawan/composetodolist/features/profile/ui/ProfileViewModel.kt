package com.wisnu.kurniawan.composetodolist.features.profile.ui

import androidx.lifecycle.viewModelScope
import com.wisnu.foundation.coreviewmodel.StatefulViewModel
import com.wisnu.kurniawan.composetodolist.features.profile.data.ProfileEnvironment
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    profileEnvironment: ProfileEnvironment,
) : StatefulViewModel<ProfileState, ProfileEffect, ProfileAction, ProfileEnvironment>(
    ProfileState(),
    profileEnvironment,
) {

    private val pendingEdits = mutableMapOf<ProfileField, String>()
    private var initialLoaded = false

    init {
        initProfile()
    }

    override fun dispatch(action: ProfileAction) {
        when (action) {
            is ProfileAction.ChangeField -> updateField(action.field, action.value)
            ProfileAction.ClickUpdate -> saveAndNavigateBack()
        }
    }

    private fun initProfile() {
        viewModelScope.launch {
            environment.getProfile().collect { saved ->
                val merged = if (!initialLoaded && pendingEdits.isNotEmpty()) {
                    pendingEdits.entries.fold(saved) { acc, (field, value) ->
                        acc.withField(field, value)
                    }
                } else {
                    saved
                }
                initialLoaded = true
                pendingEdits.clear()
                setState { copy(profile = merged) }
            }
        }
    }

    private fun updateField(field: ProfileField, value: String) {
        if (!initialLoaded) {
            pendingEdits[field] = value
        }
        viewModelScope.launch {
            setState { copy(profile = profile.withField(field, value)) }
        }
    }

    private fun saveAndNavigateBack() {
        viewModelScope.launch {
            pendingEdits.clear()
            environment.saveProfile(state.value.profile)
            setEffect(ProfileEffect.NavigateBack)
        }
    }

}
