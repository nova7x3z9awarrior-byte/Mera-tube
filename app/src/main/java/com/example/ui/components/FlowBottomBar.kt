package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.account.AuthAccountUi
import com.example.ui.state.BottomTab
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette

@Composable
fun FlowBottomBar(
    currentTab: BottomTab,
    activeDownloadCount: Int,
    activeAccount: AuthAccountUi?,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.headerBackground)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(palette.divider)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val tint = if (selected) palette.textPrimary else palette.textSecondary
                val interaction = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clickable(
                            interactionSource = interaction,
                            indication = null
                        ) { onSelectTab(tab) }
                        .testTag("bottom_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            when (tab) {
                                BottomTab.HOME -> Icon(
                                    imageVector = if (selected) Icons.Filled.Home else Icons.Outlined.Home,
                                    contentDescription = "Home",
                                    tint = tint,
                                    modifier = Modifier.size(24.dp)
                                )
                                BottomTab.SHORTS -> Icon(
                                    imageVector = if (selected) Icons.Filled.PlayCircle else Icons.Outlined.PlayCircle,
                                    contentDescription = "Shorts",
                                    tint = if (selected) FlowColors.ShortsRed else tint,
                                    modifier = Modifier.size(24.dp)
                                )
                                BottomTab.DOWNLOADS -> Icon(
                                    imageVector = if (selected) Icons.Rounded.DownloadForOffline else Icons.Outlined.DownloadForOffline,
                                    contentDescription = "Downloads",
                                    tint = tint,
                                    modifier = Modifier.size(24.dp)
                                )
                                BottomTab.PROFILE -> {
                                    Box(
                                        modifier = Modifier
                                            .size(25.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (selected) 1.8.dp else 1.dp,
                                                color = if (selected) palette.textPrimary else palette.textSecondary.copy(alpha = 0.6f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!activeAccount?.photoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = activeAccount?.photoUrl,
                                                contentDescription = "Profile",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(23.dp)
                                                    .clip(CircleShape)
                                            )
                                        } else {
                                            val initial = activeAccount?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                                            Box(
                                                modifier = Modifier
                                                    .size(23.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF3F3F46)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = initial,
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (tab == BottomTab.DOWNLOADS && activeDownloadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .background(FlowColors.BlueAccent, CircleShape)
                                        .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                ) {
                                    Text(
                                        text = activeDownloadCount.toString(),
                                        color = Color.Black,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
