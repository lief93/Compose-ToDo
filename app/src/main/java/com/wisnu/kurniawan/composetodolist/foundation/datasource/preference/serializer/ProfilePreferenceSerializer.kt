package com.wisnu.kurniawan.composetodolist.foundation.datasource.preference.serializer

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.wisnu.kurniawan.composetodolist.foundation.datasource.preference.model.UserProfilePreference
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

object ProfilePreferenceSerializer : Serializer<UserProfilePreference> {

    override val defaultValue: UserProfilePreference = UserProfilePreference.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): UserProfilePreference {
        try {
            return UserProfilePreference.parseFrom(input)
        } catch (exception: IOException) {
            throw CorruptionException("Cannot read proto", exception)
        }
    }

    override suspend fun writeTo(t: UserProfilePreference, output: OutputStream) = t.writeTo(output)

}
