package com.lyricsflow.player.ui.pages

import android.os.Build
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import com.lyricsflow.player.code.MediaController
import com.lyricsflow.player.code.utils.others.Vibrator
import com.lyricsflow.player.code.utils.player.FadeExo.fadePause
import com.lyricsflow.player.code.utils.player.FadeExo.fadePlay
import com.lyricsflow.player.data.libraries.LyricsflowMediaItem
import com.lyricsflow.player.data.libraries.SettingsLibrary
import com.lyricsflow.player.data.libraries.artistsName
import com.lyricsflow.player.data.libraries.defaultArtistsName
import com.lyricsflow.player.data.libraries.defaultTitle
import com.lyricsflow.player.data.models.MainViewModel
import com.lyricsflow.player.data.models.MediaViewModel
import com.lyricsflow.player.data.objects.MediaViewModelObject
import com.lyricsflow.player.ui.theme.LocalAdaptiveWindowInfo
import com.lyricsflow.player.ui.theme.SFProDisplay
import com.lyricsflow.player.ui.widgets.basic.AnimatedAlbumCoverOverlay
import com.lyricsflow.player.ui.widgets.basic.ImageQuality
import com.lyricsflow.player.ui.widgets.basic.ShadowImageWithCache
import com.lyricsflow.player.ui.widgets.basic.rememberOnlineAnimatedVideoState
import com.lyricsflow.player.ui.widgets.solarium.solariumLiquidGlass
import kotlinx.coroutines.launch

/**
 * 2-Column Split NowPlaying Layout for iPadOS and macOS views ported from yourLyrics
 * Left column: Album art + animated video + title + artist + progress scrubber + transport controls + volume slider
 * Right column: Solarium/AML Word-by-word karaoke and static lyrics + bottom-right liquid glass lyrics/translate pill
 */
@OptIn(UnstableApi::class)
@Composable
fun TabletTwoColumnNowPlaying(
    mainViewModel: MainViewModel,
    mediaViewModel: MediaViewModel,
    navController: NavController,
    onMinimizeNowPlaying: suspend () -> Unit,
    isPlayingStatusLambda: () -> Boolean,
    isPlayingOnChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val thisMusic = MediaController.musicPlaying.value
    val isPlaying = isPlayingStatusLambda()

    val lrcEntries = MediaViewModelObject.lrcEntries.value
    val lyricLineEndTimes = MediaViewModelObject.lyricLineEndTimes
    val lyricLineTransliterations = MediaViewModelObject.lyricLineTransliterations
    val lyricLineSubtitles = MediaViewModelObject.lyricLineSubtitles
    val isTtmlLyrics = MediaViewModelObject.isTtmlLyrics.value

    var showLyrics by remember { mutableStateOf(true) }
    var showTranslation by remember { mutableStateOf(SettingsLibrary.LyricShowTranslation) }

    val animatedCoverState = rememberOnlineAnimatedVideoState(
        cacheKey = "np_${thisMusic?.mediaId ?: thisMusic?.title}",
        artistName = thisMusic?.artistsName ?: "",
        albumName = thisMusic?.album ?: "",
        directOrHlsUrl = null,
        active = true
    )

    Row(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 36.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(36.dp)
    ) {
        // Left Column: Artwork, Metadata & Playback Transport (~42% width)
        Column(
            modifier = Modifier
                .weight(if (showLyrics) 0.44f else 0.85f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // High-res Cover Art with Animated Video
            Box(
                modifier = Modifier
                    .size(310.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                ShadowImageWithCache(
                    dataLambda = { thisMusic?.thumb },
                    contentDescription = thisMusic?.title,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 16.dp,
                    shadowAlpha = 0.25f,
                    imageQuality = ImageQuality.RAW
                )
                AnimatedAlbumCoverOverlay(state = animatedCoverState)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Metadata: Title & Artist
            Row(
                modifier = Modifier.width(310.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = thisMusic?.title ?: defaultTitle,
                        fontFamily = SFProDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = thisMusic?.artistsName ?: defaultArtistsName,
                        fontFamily = SFProDisplay,
                        fontSize = 15.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "More",
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Scrubber Bar & Transport Controls
            Row(
                modifier = Modifier.width(280.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        MediaController.mediaControl?.seekToPreviousMediaItem()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastRewind,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        val mc = MediaController.mediaControl
                        if (mc != null) {
                            if (isPlaying) mc.fadePause() else mc.fadePlay()
                            isPlayingOnChanged(!isPlaying)
                        }
                    },
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Vibrator.click(context)
                        MediaController.mediaControl?.seekToNextMediaItem()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // Right Column: Lyrics View + Bottom-Right Liquid Glass Pill (Quote + Translate)
        if (showLyrics) {
            Box(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight()
            ) {
                Lyric(
                    lrcEntries = { lrcEntries },
                    lineEndTimes = { lyricLineEndTimes },
                    lineTransliterations = { lyricLineTransliterations },
                    lineSubtitles = { lyricLineSubtitles },
                    isTtmlLyrics = { isTtmlLyrics },
                    weightLambda = { true },
                    translationLambda = { showTranslation },
                    onBackClick = {},
                    mainViewModel = mainViewModel,
                    mediaViewModel = mediaViewModel
                )

                // yourLyrics iPadOS/macOS Solarium Liquid Glass Floating Capsule at bottom-right
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 12.dp, end = 12.dp)
                        .solariumLiquidGlass(
                            cornerRadius = 20.dp,
                            surfaceTint = Color.White.copy(alpha = 0.18f),
                            elevation = 6.dp
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            Vibrator.click(context)
                            showTranslation = !showTranslation
                            SettingsLibrary.LyricShowTranslation = showTranslation
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = "Translate",
                            tint = if (showTranslation) Color(0xFFFA233B) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            Vibrator.click(context)
                            showLyrics = false
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = "Lyrics Toggle",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
