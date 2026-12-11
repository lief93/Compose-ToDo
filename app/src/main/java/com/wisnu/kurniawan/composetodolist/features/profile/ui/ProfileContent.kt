package com.wisnu.kurniawan.composetodolist.features.profile.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisnu.kurniawan.composetodolist.R

private val ProfileHeaderBg = Color(0xFFF5CB58)
private val ProfileSheetBg = Color(0xFFF8F8F8)
private val ProfileAccentOrange = Color(0xFFE95322)
private val ProfileFieldBg = Color(0xFFF3E9B5)
private val ProfileTextDark = Color(0xFF391713)
private val ProfileTitleLight = Color(0xFFF8F8F8)

private val CenteredLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private val ProfileTitleTextStyle = TextStyle(
    fontSize = 28.sp,
    fontWeight = FontWeight.Bold,
    lineHeight = 26.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = CenteredLineHeightStyle,
)

private val ProfileLabelTextStyle = TextStyle(
    fontSize = 20.sp,
    fontWeight = FontWeight.Medium,
    lineHeight = 18.4.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = CenteredLineHeightStyle,
)

private val ProfileInputTextStyle = TextStyle(
    fontSize = 20.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 18.4.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = CenteredLineHeightStyle,
)

private val ProfileButtonTextStyle = TextStyle(
    fontSize = 17.sp,
    fontWeight = FontWeight.SemiBold,
    lineHeight = 20.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = CenteredLineHeightStyle,
)

@Immutable
private data class ProfileFieldSpec(
    val field: ProfileField,
    @StringRes val labelRes: Int,
)

private val ProfileFieldSpecs = listOf(
    ProfileFieldSpec(ProfileField.FULL_NAME, R.string.profile_full_name),
    ProfileFieldSpec(ProfileField.DATE_OF_BIRTH, R.string.profile_date_of_birth),
    ProfileFieldSpec(ProfileField.EMAIL, R.string.profile_email),
    ProfileFieldSpec(ProfileField.PHONE_NUMBER, R.string.profile_phone_number),
)

@Composable
fun ProfileContent(
    uiState: ProfileState = ProfileState(),
    onFieldChange: (ProfileField, String) -> Unit = { _, _ -> },
    onUpdateClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProfileHeaderBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ProfileHeader(onBackClick = onBackClick)
            ProfileSheetBody(
                profile = uiState.profile,
                onFieldChange = onFieldChange,
                onUpdateClick = onUpdateClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
        Image(
            painter = painterResource(R.drawable.img_profile_footer),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxWidth()
                .height(61.dp)
                .align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ProfileHeader(
    onBackClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(129.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(start = 23.dp, top = 72.dp)
                .size(width = 32.dp, height = 37.dp)
                .clickable(role = Role.Button, onClick = onBackClick),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_profile_back_arrow),
                contentDescription = "Back",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.size(width = 8.dp, height = 13.dp),
            )
        }
        Text(
            text = stringResource(R.string.setting_my_profile),
            style = ProfileTitleTextStyle,
            color = ProfileTitleLight,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 70.dp),
        )
    }
}

@Composable
private fun ProfileSheetBody(
    profile: UserProfile,
    onFieldChange: (ProfileField, String) -> Unit,
    onUpdateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(
                color = ProfileSheetBg,
                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            )
            .padding(top = 19.dp, bottom = 61.dp),
    ) {
        ProfileAvatarCard()
        Spacer(modifier = Modifier.height(34.dp))
        ProfileFieldsSection(
            profile = profile,
            onFieldChange = onFieldChange,
        )
        Spacer(modifier = Modifier.height(38.dp))
        ProfileUpdateButton(onClick = onUpdateClick)
    }
}

@Composable
private fun ProfileAvatarCard() {
    Box(
        modifier = Modifier
            .padding(start = 2.dp)
            .size(width = 135.dp, height = 133.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.img_profile_avatar),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .size(127.dp)
                .clip(RoundedCornerShape(20.dp))
                .align(Alignment.TopStart),
        )
        Box(
            contentAlignment = Alignment.TopStart,
            modifier = Modifier
                .size(26.dp)
                .background(ProfileAccentOrange, RoundedCornerShape(10.dp))
                .align(Alignment.BottomEnd),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_profile_cam),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .padding(start = 3.5.dp, top = 4.5.dp)
                    .size(width = 18.dp, height = 16.dp),
            )
        }
    }
}

@Composable
private fun ProfileFieldsSection(
    profile: UserProfile,
    onFieldChange: (ProfileField, String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(31.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 35.dp),
    ) {
        ProfileFieldSpecs.forEach { spec ->
            ProfileFieldItem(
                label = stringResource(spec.labelRes),
                value = profile.fieldValue(spec.field),
                onValueChange = { updated -> onFieldChange(spec.field, updated) },
            )
        }
    }
}

@Composable
private fun ProfileFieldItem(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.height(11.dp),
        ) {
            Text(
                text = label,
                style = ProfileLabelTextStyle,
                color = ProfileTextDark,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentHeight(
                    align = Alignment.CenterVertically,
                    unbounded = true,
                ),
            )
        }
        Spacer(modifier = Modifier.height(15.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = ProfileInputTextStyle.copy(color = ProfileTextDark),
            cursorBrush = SolidColor(ProfileAccentOrange),
            modifier = Modifier
                .fillMaxWidth()
                .height(45.dp)
                .background(ProfileFieldBg, RoundedCornerShape(15.dp)),
            decorationBox = { innerTextField ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                ) {
                    innerTextField()
                }
            },
        )
    }
}

@Composable
private fun ProfileUpdateButton(
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 142.dp, height = 36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ProfileAccentOrange)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = stringResource(R.string.profile_update_button),
            style = ProfileButtonTextStyle,
            color = Color.White,
            maxLines = 1,
        )
    }
}
