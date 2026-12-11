package com.wisnu.kurniawan.composetodolist.features.notification.setting.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.wisnu.kurniawan.composetodolist.R

enum class NotificationOption(
    @StringRes val titleRes: Int,
    val defaultEnabled: Boolean
) {
    GENERAL_NOTIFICATION(R.string.notification_setting_general_notification, true),
    SOUND(R.string.notification_setting_sound, true),
    SOUND_CALL(R.string.notification_setting_sound_call, true),
    VIBRATE(R.string.notification_setting_vibrate, false),
    SPECIAL_OFFERS(R.string.notification_setting_special_offers, false),
    PAYMENTS(R.string.notification_setting_payments, false),
    PROMO_AND_DISCOUNT(R.string.notification_setting_promo_and_discount, false),
    CASHBACK(R.string.notification_setting_cashback, false);

    companion object {
        val defaultEnabledSet: Set<NotificationOption> =
            values().filter { it.defaultEnabled }.toSet()
    }
}

@Immutable
data class NotificationSettingItem(
    val option: NotificationOption,
    val enabled: Boolean
)

@Immutable
data class NotificationSettingState(
    val items: List<NotificationSettingItem> = NotificationOption.values().map {
        NotificationSettingItem(option = it, enabled = it.defaultEnabled)
    }
)

fun List<NotificationSettingItem>.applyEnabled(
    enabledSet: Set<NotificationOption>
): List<NotificationSettingItem> = map {
    it.copy(enabled = it.option in enabledSet)
}
