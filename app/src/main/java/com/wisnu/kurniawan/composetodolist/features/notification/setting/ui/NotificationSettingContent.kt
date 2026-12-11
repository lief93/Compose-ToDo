package com.wisnu.kurniawan.composetodolist.features.notification.setting.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisnu.kurniawan.composetodolist.R

private val NotificationViewportYellow = Color(0xFFF5CB58)
private val NotificationHeaderTitleColor = Color(0xFFF8F8F8)
private val NotificationOptionLabelColor = Color(0xFF391713)
private val NotificationSwitchOnTrackColor = Color(0xFFE95322)
private val NotificationSwitchOffTrackColor = Color(0xFFFFDECF)
private val NotificationSwitchThumbColor = Color(0xFFFFFFFF)

private val NotificationLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private val NotificationHeaderTextStyle = TextStyle(
    color = NotificationHeaderTitleColor,
    fontSize = 28.sp,
    lineHeight = 25.76.sp,
    fontWeight = FontWeight.Bold,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = NotificationLineHeightStyle
)

private val NotificationOptionTextStyle = TextStyle(
    color = NotificationOptionLabelColor,
    fontSize = 20.sp,
    lineHeight = 18.4.sp,
    fontWeight = FontWeight.Medium,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = NotificationLineHeightStyle
)

@Composable
fun NotificationSettingContent(
    state: NotificationSettingState = NotificationSettingState(),
    onToggleOption: (NotificationOption) -> Unit = {},
    onClickBack: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(NotificationViewportYellow)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_notification_setting_page),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
        Column(modifier = Modifier.fillMaxSize()) {
            NotificationSettingHeader(onClickBack = onClickBack)
            NotificationSettingOptionList(
                items = state.items,
                onToggleOption = onToggleOption
            )
        }
        Image(
            painter = painterResource(id = R.drawable.bg_notification_setting_footer),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(61.dp),
            contentScale = ContentScale.FillBounds
        )
    }
}

@Composable
private fun NotificationSettingHeader(
    onClickBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 69.dp, start = 27.dp, end = 24.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(width = 24.dp, height = 29.dp)
                .clickable(onClick = onClickBack),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_notification_setting_back),
                contentDescription = stringResource(id = R.string.notification_setting_back),
                modifier = Modifier.size(width = 8.dp, height = 13.dp),
                contentScale = ContentScale.FillBounds
            )
        }
        Spacer(modifier = Modifier.width(25.dp))
        Text(
            text = stringResource(id = R.string.notification_setting_title),
            style = NotificationHeaderTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NotificationSettingOptionList(
    items: List<NotificationSettingItem>,
    onToggleOption: (NotificationOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 88.dp, start = 35.dp, end = 34.dp),
        verticalArrangement = Arrangement.spacedBy(25.dp)
    ) {
        items.forEach { item ->
            NotificationSettingRow(
                item = item,
                onToggle = { onToggleOption(item.option) }
            )
        }
    }
}

@Composable
private fun NotificationSettingRow(
    item: NotificationSettingItem,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(29.dp)
            .toggleable(
                value = item.enabled,
                role = Role.Switch,
                onValueChange = { onToggle() }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(id = item.option.titleRes),
            style = NotificationOptionTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(top = 3.5.dp, end = 12.dp)
        )
        NotificationSwitchPill(enabled = item.enabled)
    }
}

@Composable
private fun NotificationSwitchPill(
    enabled: Boolean
) {
    Box(
        modifier = Modifier
            .size(width = 31.dp, height = 15.dp)
            .clip(RoundedCornerShape(7.5.dp))
            .background(if (enabled) NotificationSwitchOnTrackColor else NotificationSwitchOffTrackColor)
            .padding(horizontal = 2.dp),
        contentAlignment = if (enabled) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color = NotificationSwitchThumbColor, shape = CircleShape)
        )
    }
}
