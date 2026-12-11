package com.wisnu.kurniawan.composetodolist.features.profile.data

import androidx.datastore.core.DataStore
import com.wisnu.kurniawan.composetodolist.features.profile.ui.UserProfile
import com.wisnu.kurniawan.composetodolist.foundation.datasource.preference.model.UserProfilePreference
import com.wisnu.kurniawan.composetodolist.foundation.di.DiName
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named

class ProfileEnvironment @Inject constructor(
    @Named(DiName.DISPATCHER_IO) private val dispatcher: CoroutineDispatcher,
    private val profileDataStore: DataStore<UserProfilePreference>,
) {

    fun getProfile(): Flow<UserProfile> {
        return profileDataStore.data
            .map { pref ->
                if (!pref.initialized) {
                    UserProfile.DEFAULT
                } else {
                    UserProfile(
                        fullName = pref.fullName,
                        dateOfBirth = pref.dateOfBirth,
                        email = pref.email,
                        phoneNumber = pref.phoneNumber,
                    )
                }
            }
            .catch { emit(UserProfile.DEFAULT) }
            .flowOn(dispatcher)
    }

    suspend fun saveProfile(profile: UserProfile) {
        withContext(dispatcher) {
            profileDataStore.updateData {
                UserProfilePreference
                    .newBuilder()
                    .setFullName(profile.fullName)
                    .setDateOfBirth(profile.dateOfBirth)
                    .setEmail(profile.email)
                    .setPhoneNumber(profile.phoneNumber)
                    .setInitialized(true)
                    .build()
            }
        }
    }

}
