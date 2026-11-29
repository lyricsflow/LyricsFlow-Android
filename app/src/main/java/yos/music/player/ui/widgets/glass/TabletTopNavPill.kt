package com.lyricsflow.player.ui.widgets.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyricsflow.player.code.utils.others.Vibrator
import com.lyricsflow.player.ui.theme.SFProDisplay
import com.lyricsflow.player.ui.theme.isLyricsFlowInDarkMode
import com.lyricsflow.player.ui.theme.withNight
import com.lyricsflow.player.ui.widgets.solarium.solariumLiquidGlass

data class TabletTabItem(
    val index: Int,
    val title: String
)

val DefaultTabletTabs = listOf(
    TabletTabItem(0, "Home"),
    TabletTabItem(1, "New"),
    TabletTabItem(2, "Stats"),
    TabletTabItem(3, "Library")
)

@Composable
fun TabletTopNavPill(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onMenuClick: () -> Unit = {},
    onSearchClick: () -> Unit = { onTabSelected(4) }
) {
    val context = LocalContext.current
    val isDark = isLyricsFlowInDarkMode()
    val contentColor = Color.Black withNight Color.White
    val secondaryColor = contentColor.copy(alpha = 0.58f)

    Box(
        modifier = modifier
            .height(44.dp)
            .solariumLiquidGlass(
                cornerRadius = 22.dp,
                elevation = 8.dp
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = {
                    Vibrator.click(context)
                    onMenuClick()
                },
                modifier = Modifier.size(36.dp)
            ) {
                SfIcon(
                    systemName = "line.horizontal.3",
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            DefaultTabletTabs.forEach { tab ->
                val isSelected = selectedIndex == tab.index
                val pillAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tabSelection"
                )

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .then(
                            if (pillAlpha > 0.01f) {
                                Modifier.solariumLiquidGlass(
                                    cornerRadius = 17.dp,
                                    surfaceTint = if (isDark) Color.White.copy(alpha = 0.16f * pillAlpha) else Color.Black.copy(alpha = 0.08f * pillAlpha),
                                    elevation = 0.dp
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable {
                            Vibrator.click(context)
                            onTabSelected(tab.index)
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        fontFamily = SFProDisplay,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 14.sp,
                        color = if (isSelected) contentColor else secondaryColor
                    )
                }
            }

            IconButton(
                onClick = {
                    Vibrator.click(context)
                    onSearchClick()
                },
                modifier = Modifier.size(36.dp)
            ) {
                SfIcon(
                    systemName = "magnifyingglass",
                    tint = if (selectedIndex == 4) Color(0xFFFA233B) else contentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
