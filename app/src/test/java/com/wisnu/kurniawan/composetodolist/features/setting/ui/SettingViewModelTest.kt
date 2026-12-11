package com.wisnu.kurniawan.composetodolist.features.setting.ui

import app.cash.turbine.test
import com.wisnu.kurniawan.composetodolist.BaseViewModelTest
import com.wisnu.kurniawan.composetodolist.R
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test
import kotlin.time.ExperimentalTime

@ExperimentalTime
@ExperimentalCoroutinesApi
class SettingViewModelTest : BaseViewModelTest() {

    @Test
    fun init() = runTest {
        val viewModel = SettingViewModel()

        viewModel.state.test {
            Assert.assertEquals(
                listOf(
                    SettingItem.Theme(R.string.setting_theme),
                    SettingItem.Language(R.string.setting_language),
                    SettingItem.Notification(R.string.setting_notification),
                ),
                awaitItem().items
            )

            cancelAndConsumeRemainingEvents()
        }
    }
}
