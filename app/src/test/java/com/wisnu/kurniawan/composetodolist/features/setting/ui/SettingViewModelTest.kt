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
    fun initExposesProfileFirstAlongsideThemeAndLanguage() = runTest {
        val viewModel = SettingViewModel()

        viewModel.state.test {
            val items = awaitItem().items
            Assert.assertEquals(
                listOf(
                    SettingItem.Profile(R.string.setting_my_profile),
                    SettingItem.Theme(R.string.setting_theme),
                    SettingItem.Language(R.string.setting_language),
                ),
                items,
            )

            cancelAndConsumeRemainingEvents()
        }
    }

}
