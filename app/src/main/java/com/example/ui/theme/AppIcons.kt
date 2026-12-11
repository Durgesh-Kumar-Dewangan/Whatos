package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.twotone.ArrowBack
import androidx.compose.material.icons.automirrored.twotone.Assignment
import androidx.compose.material.icons.automirrored.twotone.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.twotone.Add
import androidx.compose.material.icons.twotone.Alarm
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.twotone.CalendarMonth
import androidx.compose.material.icons.twotone.ChatBubble
import androidx.compose.material.icons.twotone.CheckCircle
import androidx.compose.material.icons.twotone.Description
import androidx.compose.material.icons.twotone.Folder
import androidx.compose.material.icons.twotone.GridView
import androidx.compose.material.icons.twotone.Groups
import androidx.compose.material.icons.twotone.Home
import androidx.compose.material.icons.twotone.Menu
import androidx.compose.material.icons.twotone.Mic
import androidx.compose.material.icons.twotone.MoreHoriz
import androidx.compose.material.icons.twotone.Notifications
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Search
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.Star
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.Verified
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

object AppIcons {
    private val currentStyle: AppIconStyle
        @Composable get() = LocalAppDesignStyle.current.iconStyle

    fun pick(
        style: AppIconStyle,
        rounded: ImageVector,
        outlined: ImageVector,
        filled: ImageVector,
        twoTone: ImageVector
    ): ImageVector = when (style) {
        AppIconStyle.ROUNDED -> rounded
        AppIconStyle.OUTLINED -> outlined
        AppIconStyle.FILLED -> filled
        AppIconStyle.TWO_TONE -> twoTone
    }

    @Composable
    fun home(selected: Boolean = true, style: AppIconStyle = currentStyle): ImageVector =
        if (!selected && style != AppIconStyle.TWO_TONE) Icons.Outlined.Home
        else pick(style, Icons.Rounded.Home, Icons.Outlined.Home, Icons.Filled.Home, Icons.TwoTone.Home)

    @Composable
    fun chats(selected: Boolean = true, style: AppIconStyle = currentStyle): ImageVector =
        if (!selected && style != AppIconStyle.TWO_TONE) Icons.Outlined.ChatBubbleOutline
        else pick(style, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, Icons.Filled.ChatBubble, Icons.TwoTone.ChatBubble)

    @Composable
    fun tasks(selected: Boolean = true, style: AppIconStyle = currentStyle): ImageVector =
        if (!selected && style != AppIconStyle.TWO_TONE) Icons.Outlined.CheckCircle
        else pick(style, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, Icons.Filled.CheckCircle, Icons.TwoTone.CheckCircle)

    @Composable
    fun taskBoard(style: AppIconStyle = currentStyle): ImageVector = pick(
        style,
        Icons.AutoMirrored.Rounded.Assignment,
        Icons.AutoMirrored.Outlined.Assignment,
        Icons.AutoMirrored.Filled.Assignment,
        Icons.AutoMirrored.TwoTone.Assignment
    )

    @Composable
    fun files(selected: Boolean = true, style: AppIconStyle = currentStyle): ImageVector =
        if (!selected && style != AppIconStyle.TWO_TONE) Icons.Outlined.Folder
        else pick(style, Icons.Rounded.Folder, Icons.Outlined.Folder, Icons.Filled.Folder, Icons.TwoTone.Folder)

    @Composable
    fun more(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz, Icons.TwoTone.MoreHoriz)

    @Composable
    fun menu(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Menu, Icons.Outlined.Menu, Icons.Filled.Menu, Icons.TwoTone.Menu)

    @Composable
    fun notifications(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Notifications, Icons.Outlined.Notifications, Icons.Filled.Notifications, Icons.TwoTone.Notifications)

    @Composable
    fun search(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Search, Icons.Outlined.Search, Icons.Filled.Search, Icons.TwoTone.Search)

    @Composable
    fun settings(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Settings, Icons.Outlined.Settings, Icons.Filled.Settings, Icons.TwoTone.Settings)

    @Composable
    fun palette(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Palette, Icons.Outlined.Palette, Icons.Filled.Palette, Icons.TwoTone.Palette)

    @Composable
    fun groups(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Groups, Icons.Outlined.Groups, Icons.Filled.Groups, Icons.TwoTone.Groups)

    @Composable
    fun summary(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Description, Icons.Outlined.Description, Icons.Filled.Description, Icons.TwoTone.Description)

    @Composable
    fun askAi(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome, Icons.TwoTone.AutoAwesome)

    @Composable
    fun voice(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Mic, Icons.Outlined.Mic, Icons.Filled.Mic, Icons.TwoTone.Mic)

    @Composable
    fun add(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Add, Icons.Outlined.Add, Icons.Filled.Add, Icons.TwoTone.Add)

    @Composable
    fun tune(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Tune, Icons.Outlined.Tune, Icons.Filled.Tune, Icons.TwoTone.Tune)

    @Composable
    fun grid(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.GridView, Icons.Outlined.GridView, Icons.Filled.GridView, Icons.TwoTone.GridView)

    @Composable
    fun checkCircle(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, Icons.Filled.CheckCircle, Icons.TwoTone.CheckCircle)

    @Composable
    fun warning(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Warning, Icons.Outlined.WarningAmber, Icons.Filled.Warning, Icons.TwoTone.Warning)

    @Composable
    fun verified(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Verified, Icons.Outlined.Verified, Icons.Filled.Verified, Icons.TwoTone.Verified)

    @Composable
    fun calendar(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth, Icons.TwoTone.CalendarMonth)

    @Composable
    fun alarm(style: AppIconStyle = currentStyle): ImageVector =
        pick(style, Icons.Rounded.Alarm, Icons.Outlined.Alarm, Icons.Filled.Alarm, Icons.TwoTone.Alarm)

    @Composable
    fun star(filled: Boolean, style: AppIconStyle = currentStyle): ImageVector =
        if (!filled) {
            if (style == AppIconStyle.ROUNDED) Icons.Rounded.StarOutline else Icons.Filled.StarBorder
        } else {
            pick(style, Icons.Rounded.Star, Icons.Filled.Star, Icons.Filled.Star, Icons.TwoTone.Star)
        }

    @Composable
    fun back(style: AppIconStyle = currentStyle): ImageVector = pick(
        style,
        Icons.AutoMirrored.Rounded.ArrowBack,
        Icons.AutoMirrored.Outlined.ArrowBack,
        Icons.AutoMirrored.Filled.ArrowBack,
        Icons.AutoMirrored.TwoTone.ArrowBack
    )

    @Composable
    fun chevronRight(style: AppIconStyle = currentStyle): ImageVector = pick(
        style,
        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        Icons.AutoMirrored.TwoTone.KeyboardArrowRight
    )
}
