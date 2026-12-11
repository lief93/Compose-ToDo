package com.wisnu.kurniawan.composetodolist.features.profile.ui

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import app.cash.turbine.test
import com.wisnu.kurniawan.composetodolist.BaseViewModelTest
import com.wisnu.kurniawan.composetodolist.features.profile.data.ProfileEnvironment
import com.wisnu.kurniawan.composetodolist.foundation.datasource.preference.model.UserProfilePreference
import com.wisnu.kurniawan.composetodolist.foundation.datasource.preference.serializer.ProfilePreferenceSerializer
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test
import kotlin.time.ExperimentalTime

@ExperimentalTime
@ExperimentalCoroutinesApi
class ProfileViewModelTest : BaseViewModelTest() {

    private class InMemoryProfileDataStore(
        initialProto: UserProfilePreference = ProfilePreferenceSerializer.defaultValue,
    ) : DataStore<UserProfilePreference> {
        private val flow = MutableStateFlow(initialProto)

        override val data: Flow<UserProfilePreference> = flow.asStateFlow()

        override suspend fun updateData(
            transform: suspend (t: UserProfilePreference) -> UserProfilePreference,
        ): UserProfilePreference {
            val updated = transform(flow.value)
            flow.value = updated
            return updated
        }
    }

    private fun buildEnvironment(
        dataStore: DataStore<UserProfilePreference> = InMemoryProfileDataStore(),
    ): ProfileEnvironment {
        return ProfileEnvironment(
            dispatcher = UnconfinedTestDispatcher(),
            profileDataStore = dataStore,
        )
    }

    @Test
    fun initDefaultValuesWhenStoreUninitialized() = runTest {
        val dataStore = InMemoryProfileDataStore()
        val environment = buildEnvironment(dataStore)
        val viewModel = ProfileViewModel(environment)

        viewModel.state.test {
            val profile = awaitItem().profile
            Assert.assertEquals("John Smith", profile.fullName)
            Assert.assertEquals("09 / 10 /1991", profile.dateOfBirth)
            Assert.assertEquals("Johnsmith@example.com", profile.email)
            Assert.assertEquals("+123 567 89000", profile.phoneNumber)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun changeEachFieldUpdatesStateWithoutPrematurePersistence() = runTest {
        val dataStore = InMemoryProfileDataStore()
        val environment = buildEnvironment(dataStore)
        val viewModel = ProfileViewModel(environment)

        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.FULL_NAME, "Alice Carter"))
        Assert.assertEquals("Alice Carter", viewModel.state.value.profile.fullName)
        Assert.assertEquals("09 / 10 /1991", viewModel.state.value.profile.dateOfBirth)

        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.DATE_OF_BIRTH, "21 / 06 / 1994"))
        Assert.assertEquals("21 / 06 / 1994", viewModel.state.value.profile.dateOfBirth)

        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.EMAIL, "alice.carter@example.org"))
        Assert.assertEquals("alice.carter@example.org", viewModel.state.value.profile.email)

        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.PHONE_NUMBER, "+1 415 555 0199"))
        Assert.assertEquals("+1 415 555 0199", viewModel.state.value.profile.phoneNumber)

        val storedBeforeUpdate = dataStore.data.first()
        Assert.assertFalse(storedBeforeUpdate.initialized)
        Assert.assertEquals("", storedBeforeUpdate.fullName)
        Assert.assertEquals("", storedBeforeUpdate.dateOfBirth)
        Assert.assertEquals("", storedBeforeUpdate.email)
        Assert.assertEquals("", storedBeforeUpdate.phoneNumber)
    }

    @Test
    fun clickUpdatePersistsAllFieldsEmitsNavigateBackAndReopenLoadsSavedProfile() = runTest {
        val dataStore = InMemoryProfileDataStore()
        val environment = buildEnvironment(dataStore)
        val viewModel = ProfileViewModel(environment)

        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.FULL_NAME, "Jane Doe"))
        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.DATE_OF_BIRTH, "15 / 04 / 1995"))
        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.EMAIL, "jane.doe@example.com"))
        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.PHONE_NUMBER, "+1 555 010 9999"))

        viewModel.effect.test {
            Assert.assertEquals(null, awaitItem())

            viewModel.dispatch(ProfileAction.ClickUpdate)

            Assert.assertEquals(ProfileEffect.NavigateBack, awaitItem())
            cancelAndConsumeRemainingEvents()
        }

        val storedProto = dataStore.data.first()
        Assert.assertTrue(storedProto.initialized)
        Assert.assertEquals("Jane Doe", storedProto.fullName)
        Assert.assertEquals("15 / 04 / 1995", storedProto.dateOfBirth)
        Assert.assertEquals("jane.doe@example.com", storedProto.email)
        Assert.assertEquals("+1 555 010 9999", storedProto.phoneNumber)

        val reopenedViewModel = ProfileViewModel(environment)
        reopenedViewModel.state.test {
            val reopenedProfile = awaitItem().profile
            Assert.assertEquals("Jane Doe", reopenedProfile.fullName)
            Assert.assertEquals("15 / 04 / 1995", reopenedProfile.dateOfBirth)
            Assert.assertEquals("jane.doe@example.com", reopenedProfile.email)
            Assert.assertEquals("+1 555 010 9999", reopenedProfile.phoneNumber)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun emptyAndBoundaryFieldsPersistWithoutRevertingToDefaults() = runTest {
        val dataStore = InMemoryProfileDataStore()
        val environment = buildEnvironment(dataStore)
        val viewModel = ProfileViewModel(environment)

        val longName = "Dr. María-José O'Connor-Smith ".repeat(4).trim()
        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.FULL_NAME, longName))
        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.DATE_OF_BIRTH, ""))
        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.EMAIL, ""))
        viewModel.dispatch(ProfileAction.ChangeField(ProfileField.PHONE_NUMBER, "+0"))
        viewModel.dispatch(ProfileAction.ClickUpdate)

        val reopenedViewModel = ProfileViewModel(environment)
        reopenedViewModel.state.test {
            val reopenedProfile = awaitItem().profile
            Assert.assertEquals(longName, reopenedProfile.fullName)
            Assert.assertEquals("", reopenedProfile.dateOfBirth)
            Assert.assertEquals("", reopenedProfile.email)
            Assert.assertEquals("+0", reopenedProfile.phoneNumber)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun corruptedDataStoreStreamFallsBackToDefaultProfile() = runTest {
        val failingDataStore = object : DataStore<UserProfilePreference> {
            override val data: Flow<UserProfilePreference> = flow {
                throw CorruptionException("Corrupt store", IOException("bad header"))
            }

            override suspend fun updateData(
                transform: suspend (t: UserProfilePreference) -> UserProfilePreference,
            ): UserProfilePreference {
                throw IOException("Unwritable")
            }
        }
        val environment = buildEnvironment(failingDataStore)
        val viewModel = ProfileViewModel(environment)

        viewModel.state.test {
            val profile = awaitItem().profile
            Assert.assertEquals("John Smith", profile.fullName)
            Assert.assertEquals("09 / 10 /1991", profile.dateOfBirth)
            Assert.assertEquals("Johnsmith@example.com", profile.email)
            Assert.assertEquals("+123 567 89000", profile.phoneNumber)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun profilePreferenceSerializerRoundTripsPopulatedAndEmptyValues() = runTest {
        val original = UserProfilePreference.newBuilder()
            .setFullName("Jane Doe")
            .setDateOfBirth("15 / 04 / 1995")
            .setEmail("jane.doe@example.com")
            .setPhoneNumber("")
            .setInitialized(true)
            .build()

        val output = ByteArrayOutputStream()
        ProfilePreferenceSerializer.writeTo(original, output)

        val restored = ProfilePreferenceSerializer.readFrom(ByteArrayInputStream(output.toByteArray()))
        Assert.assertEquals(original, restored)
        Assert.assertTrue(restored.initialized)
        Assert.assertEquals("Jane Doe", restored.fullName)
        Assert.assertEquals("15 / 04 / 1995", restored.dateOfBirth)
        Assert.assertEquals("jane.doe@example.com", restored.email)
        Assert.assertEquals("", restored.phoneNumber)
    }

    @Test
    fun profilePreferenceSerializerThrowsCorruptionExceptionOnCorruptBytes() = runTest {
        // Tag 0x0F encodes field number 1 with invalid protobuf wire type 7.
        val corruptBytes = byteArrayOf(0x0F, 0xFF.toByte(), 0x7F)
        try {
            ProfilePreferenceSerializer.readFrom(ByteArrayInputStream(corruptBytes))
            Assert.fail("Expected CorruptionException for malformed protobuf bytes")
        } catch (expected: CorruptionException) {
            Assert.assertTrue(expected.cause is IOException)
        }
    }

}
