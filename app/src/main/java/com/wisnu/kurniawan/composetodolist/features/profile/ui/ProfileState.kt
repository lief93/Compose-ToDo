package com.wisnu.kurniawan.composetodolist.features.profile.ui

import androidx.compose.runtime.Immutable

enum class ProfileField {
    FULL_NAME,
    DATE_OF_BIRTH,
    EMAIL,
    PHONE_NUMBER,
}

@Immutable
data class UserProfile(
    val fullName: String = "John Smith",
    val dateOfBirth: String = "09 / 10 /1991",
    val email: String = "Johnsmith@example.com",
    val phoneNumber: String = "+123 567 89000",
) {
    fun withField(field: ProfileField, value: String): UserProfile {
        return when (field) {
            ProfileField.FULL_NAME -> copy(fullName = value)
            ProfileField.DATE_OF_BIRTH -> copy(dateOfBirth = value)
            ProfileField.EMAIL -> copy(email = value)
            ProfileField.PHONE_NUMBER -> copy(phoneNumber = value)
        }
    }

    fun fieldValue(field: ProfileField): String {
        return when (field) {
            ProfileField.FULL_NAME -> fullName
            ProfileField.DATE_OF_BIRTH -> dateOfBirth
            ProfileField.EMAIL -> email
            ProfileField.PHONE_NUMBER -> phoneNumber
        }
    }

    companion object {
        val DEFAULT = UserProfile()
    }
}

@Immutable
data class ProfileState(
    val profile: UserProfile = UserProfile.DEFAULT,
)
