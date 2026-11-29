package com.lyricsflow.player.ui.widgets.glass

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Close

import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lyricsflow.player.ui.theme.SFProDisplay

object SfSymbolResolver {
    fun resolve(systemName: String): ImageVector? = when (systemName) {
        "arrow.backward" -> Icons.AutoMirrored.Rounded.ArrowBack
        "arrow.backward.fill" -> Icons.AutoMirrored.Rounded.ArrowBack
        "arrow.forward" -> Icons.AutoMirrored.Rounded.ArrowForward
        "chevron.left" -> Icons.Default.ChevronLeft
        "chevron.right" -> Icons.Default.ChevronRight
        "chevron.up" -> Icons.Default.KeyboardArrowUp
        "chevron.down" -> Icons.Default.KeyboardArrowDown
        "arrow.up" -> Icons.Default.ArrowUpward
        "arrow.down" -> Icons.Default.ArrowDownward
        "arrow.up.arrow.down" -> Icons.Default.SwapVert
        "progress.indicator" -> Icons.Default.Refresh
        "arrow.clockwise" -> Icons.Default.Refresh
        "magnifyingglass" -> Icons.Default.Search
        "house" -> Icons.Default.Home
        "house.fill" -> Icons.Default.Home
        "gear" -> Icons.Default.Settings
        "gearshape.fill" -> Icons.Default.Settings
        "heart" -> Icons.Default.Favorite
        "heart.fill" -> Icons.Default.Favorite
        "star" -> Icons.Default.Star
        "star.fill" -> Icons.Default.Star
        "person" -> Icons.Default.Person
        "person.fill" -> Icons.Default.Person
        "play.fill" -> Icons.Default.PlayArrow
        "play" -> Icons.Default.PlayArrow
        "pause.fill" -> Icons.Default.Pause
        "pause" -> Icons.Default.Pause
        "backward.fill" -> Icons.Default.SkipPrevious
        "backward" -> Icons.Default.SkipPrevious
        "forward.fill" -> Icons.Default.SkipNext
        "forward" -> Icons.Default.SkipNext
        "music.note.list" -> Icons.Default.QueueMusic
        "list.music.note" -> Icons.Default.QueueMusic
        "music.note" -> Icons.Default.MusicNote
        "waveform" -> Icons.Default.MusicNote
        "mic" -> Icons.Default.Mic
        "radio" -> Icons.Default.Radio
        "cloud" -> Icons.Rounded.Cloud
        "clock" -> Icons.Rounded.Schedule
        "exclamationmark" -> Icons.Default.Warning
        "ellipsis" -> Icons.Default.MoreHoriz
        "line.horizontal.3" -> Icons.Outlined.Menu
        "list." -> Icons.Outlined.Menu
        "line.3.horizontal" -> Icons.Outlined.Menu
        "trash" -> Icons.Default.Delete
        "rectangle.and.pencil" -> Icons.Default.Edit
        "square.and.arrow.up" -> Icons.Default.Share
        "plus.circle" -> Icons.Rounded.AddCircle
        "plus.circle.fill" -> Icons.Rounded.AddCircle
        "checkmark.circle" -> Icons.Rounded.CheckCircle
        "checkmark.circle.fill" -> Icons.Rounded.CheckCircle
        "xmark.circle" -> Icons.Default.Close
        "xmark.circle.fill" -> Icons.Default.Close
        "info.circle" -> Icons.Outlined.Info
        "info.circle.fill" -> Icons.Outlined.Info
        "shuffle" -> Icons.Rounded.Shuffle
        "text.quote" -> Icons.Rounded.FormatQuote
        "repeat" -> Icons.Default.Refresh
        else -> null
    }
}

@Composable
fun SfIcon(
    systemName: String,
    tint: Color = LocalContentColor.current,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    val imageVector = SfSymbolResolver.resolve(systemName)
    if (imageVector != null) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size)
        )
    } else {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = tint.copy(alpha = 0.3f),
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun SfIcon(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = LocalContentColor.current,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        tint = if (tint == Color.Unspecified) Color.Unspecified else tint,
        modifier = modifier.size(size)
    )
}
