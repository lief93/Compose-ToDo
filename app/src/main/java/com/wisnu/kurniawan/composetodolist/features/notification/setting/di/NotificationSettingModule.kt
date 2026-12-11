package com.wisnu.kurniawan.composetodolist.features.notification.setting.di

import com.wisnu.kurniawan.composetodolist.features.notification.setting.data.INotificationSettingEnvironment
import com.wisnu.kurniawan.composetodolist.features.notification.setting.data.NotificationSettingEnvironment
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
abstract class NotificationSettingModule {

    @Binds
    abstract fun provideEnvironment(
        environment: NotificationSettingEnvironment
    ): INotificationSettingEnvironment

}
