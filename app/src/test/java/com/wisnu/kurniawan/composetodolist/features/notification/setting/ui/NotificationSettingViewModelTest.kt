package com.wisnu.kurniawan.composetodolist.features.notification.setting.ui

import app.cash.turbine.test
import com.wisnu.kurniawan.composetodolist.BaseViewModelTest
import com.wisnu.kurniawan.composetodolist.features.notification.setting.data.NotificationSettingEnvironment
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Test
import kotlin.time.ExperimentalTime

@ExperimentalTime
@ExperimentalCoroutinesApi
class NotificationSettingViewModelTest : BaseViewModelTest() {

    private val expectedInitialItems = listOf(
        NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, true),
        NotificationSettingItem(NotificationOption.SOUND, true),
        NotificationSettingItem(NotificationOption.SOUND_CALL, true),
        NotificationSettingItem(NotificationOption.VIBRATE, false),
        NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, false),
        NotificationSettingItem(NotificationOption.PAYMENTS, false),
        NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, false),
        NotificationSettingItem(NotificationOption.CASHBACK, false),
    )

    @Test
    fun init() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleGeneralNotificationFlipsAndRestoresState() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.GENERAL_NOTIFICATION))
            Assert.assertEquals(
                listOf(
                    NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, false),
                    NotificationSettingItem(NotificationOption.SOUND, true),
                    NotificationSettingItem(NotificationOption.SOUND_CALL, true),
                    NotificationSettingItem(NotificationOption.VIBRATE, false),
                    NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, false),
                    NotificationSettingItem(NotificationOption.PAYMENTS, false),
                    NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, false),
                    NotificationSettingItem(NotificationOption.CASHBACK, false),
                ),
                awaitItem().items
            )

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.GENERAL_NOTIFICATION))
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleSoundFlipsAndRestoresState() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.SOUND))
            Assert.assertEquals(
                listOf(
                    NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, true),
                    NotificationSettingItem(NotificationOption.SOUND, false),
                    NotificationSettingItem(NotificationOption.SOUND_CALL, true),
                    NotificationSettingItem(NotificationOption.VIBRATE, false),
                    NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, false),
                    NotificationSettingItem(NotificationOption.PAYMENTS, false),
                    NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, false),
                    NotificationSettingItem(NotificationOption.CASHBACK, false),
                ),
                awaitItem().items
            )

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.SOUND))
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleSoundCallFlipsAndRestoresState() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.SOUND_CALL))
            Assert.assertEquals(
                listOf(
                    NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, true),
                    NotificationSettingItem(NotificationOption.SOUND, true),
                    NotificationSettingItem(NotificationOption.SOUND_CALL, false),
                    NotificationSettingItem(NotificationOption.VIBRATE, false),
                    NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, false),
                    NotificationSettingItem(NotificationOption.PAYMENTS, false),
                    NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, false),
                    NotificationSettingItem(NotificationOption.CASHBACK, false),
                ),
                awaitItem().items
            )

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.SOUND_CALL))
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleVibrateFlipsAndRestoresState() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.VIBRATE))
            Assert.assertEquals(
                listOf(
                    NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, true),
                    NotificationSettingItem(NotificationOption.SOUND, true),
                    NotificationSettingItem(NotificationOption.SOUND_CALL, true),
                    NotificationSettingItem(NotificationOption.VIBRATE, true),
                    NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, false),
                    NotificationSettingItem(NotificationOption.PAYMENTS, false),
                    NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, false),
                    NotificationSettingItem(NotificationOption.CASHBACK, false),
                ),
                awaitItem().items
            )

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.VIBRATE))
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleSpecialOffersFlipsAndRestoresState() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.SPECIAL_OFFERS))
            Assert.assertEquals(
                listOf(
                    NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, true),
                    NotificationSettingItem(NotificationOption.SOUND, true),
                    NotificationSettingItem(NotificationOption.SOUND_CALL, true),
                    NotificationSettingItem(NotificationOption.VIBRATE, false),
                    NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, true),
                    NotificationSettingItem(NotificationOption.PAYMENTS, false),
                    NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, false),
                    NotificationSettingItem(NotificationOption.CASHBACK, false),
                ),
                awaitItem().items
            )

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.SPECIAL_OFFERS))
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun togglePaymentsFlipsAndRestoresState() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.PAYMENTS))
            Assert.assertEquals(
                listOf(
                    NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, true),
                    NotificationSettingItem(NotificationOption.SOUND, true),
                    NotificationSettingItem(NotificationOption.SOUND_CALL, true),
                    NotificationSettingItem(NotificationOption.VIBRATE, false),
                    NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, false),
                    NotificationSettingItem(NotificationOption.PAYMENTS, true),
                    NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, false),
                    NotificationSettingItem(NotificationOption.CASHBACK, false),
                ),
                awaitItem().items
            )

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.PAYMENTS))
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun togglePromoAndDiscountFlipsAndRestoresState() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.PROMO_AND_DISCOUNT))
            Assert.assertEquals(
                listOf(
                    NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, true),
                    NotificationSettingItem(NotificationOption.SOUND, true),
                    NotificationSettingItem(NotificationOption.SOUND_CALL, true),
                    NotificationSettingItem(NotificationOption.VIBRATE, false),
                    NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, false),
                    NotificationSettingItem(NotificationOption.PAYMENTS, false),
                    NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, true),
                    NotificationSettingItem(NotificationOption.CASHBACK, false),
                ),
                awaitItem().items
            )

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.PROMO_AND_DISCOUNT))
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun toggleCashbackFlipsAndRestoresState() = runTest {
        val environment = NotificationSettingEnvironment()
        val viewModel = NotificationSettingViewModel(environment)

        viewModel.state.test {
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.CASHBACK))
            Assert.assertEquals(
                listOf(
                    NotificationSettingItem(NotificationOption.GENERAL_NOTIFICATION, true),
                    NotificationSettingItem(NotificationOption.SOUND, true),
                    NotificationSettingItem(NotificationOption.SOUND_CALL, true),
                    NotificationSettingItem(NotificationOption.VIBRATE, false),
                    NotificationSettingItem(NotificationOption.SPECIAL_OFFERS, false),
                    NotificationSettingItem(NotificationOption.PAYMENTS, false),
                    NotificationSettingItem(NotificationOption.PROMO_AND_DISCOUNT, false),
                    NotificationSettingItem(NotificationOption.CASHBACK, true),
                ),
                awaitItem().items
            )

            viewModel.dispatch(NotificationSettingAction.ToggleOption(NotificationOption.CASHBACK))
            Assert.assertEquals(expectedInitialItems, awaitItem().items)

            cancelAndConsumeRemainingEvents()
        }
    }
}
