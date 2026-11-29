package com.lyricsflow.player.ui.widgets.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyricsflow.player.R
import com.lyricsflow.player.code.MediaController
import com.lyricsflow.player.code.utils.others.Vibrator
import com.lyricsflow.player.code.utils.player.FadeExo.fadePause
import com.lyricsflow.player.code.utils.player.FadeExo.fadePlay
import com.lyricsflow.player.data.libraries.LyricsflowMediaItem
import com.lyricsflow.player.data.objects.MediaViewModelObject
import com.lyricsflow.player.ui.theme.SFProDisplay
import com.lyricsflow.player.ui.theme.isLyricsFlowInDarkMode
import com.lyricsflow.player.ui.theme.withNight
import com.lyricsflow.player.ui.widgets.basic.ImageQuality
import com.lyricsflow.player.ui.widgets.basic.ShadowImageWithCache
import com.lyricsflow.player.ui.widgets.solarium.solariumLiquidGlass

@Composable
fun TabletCenteredMiniPlayer(
    modifier: Modifier = Modifier,
    track: LyricsflowMediaItem? = MediaController.musicPlaying.value,
    isPlaying: Boolean = MediaViewModelObject.isPlaying.value,
    onExpandClick: () -> Unit = {},
    onLyricsClick: () -> Unit = onExpandClick,
    onQueueClick: () -> Unit = onExpandClick
) {
    val context = LocalContext.current
    val isDark = isLyricsFlowInDarkMode()
    val contentColor = Color.Black withNight Color.White
    val secondaryColor = contentColor.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .width(620.dp)
            .height(58.dp)
            .solariumLiquidGlass(
                cornerRadius = 29.dp,
                elevation = 12.dp
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        val mc = MediaController.mediaControl
                        if (mc != null) {
                            mc.shuffleModeEnabled = !mc.shuffleModeEnabled
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    SfIcon(
                        systemName = "shuffle",
                        tint = if (MediaController.mediaControl?.shuffleModeEnabled == true) Color(0xFFFA233B) else secondaryColor,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        MediaController.mediaControl?.seekToPreviousMediaItem()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    SfIcon(
                        systemName = "backward.fill",
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        val mc = MediaController.mediaControl
                        if (mc != null) {
                            if (isPlaying) mc.fadePause() else mc.fadePlay()
                        }
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    SfIcon(
                        systemName = if (isPlaying) "pause.fill" else "play.fill",
                        tint = contentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        MediaController.mediaControl?.seekToNextMediaItem()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    SfIcon(
                        systemName = "forward.fill",
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    SfIcon(
                        systemName = "repeat",
                        tint = secondaryColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        Vibrator.click(context)
                        onExpandClick()
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                ShadowImageWithCache(
                    dataLambda = { track?.thumb },
                    contentDescription = track?.title,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.08f)),
                    cornerRadius = 8.dp,
                    shadowAlpha = 0f,
                    imageQuality = ImageQuality.LOW
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.widthIn(max = 160.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = track?.title ?: com.lyricsflow.player.data.libraries.defaultTitle,
                        fontFamily = SFProDisplay,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track?.artists ?: "",
                        fontFamily = SFProDisplay,
                        fontSize = 11.5.sp,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        Vibrator.click(context)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    SfIcon(
                        systemName = "ellipsis.circle",
                        tint = secondaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        onLyricsClick()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    SfIcon(
                        systemName = "text.quote",
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        onQueueClick()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    SfIcon(
                        systemName = "music.note.list",
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
