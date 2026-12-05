package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.brand.SuiiHeaderWordmark
import com.example.ui.state.HomeCategoryTab
import com.example.ui.theme.FlowColors
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalAppPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private data class ChipBounds(val leftPx: Float, val widthPx: Float)

/**
 * Header matching FLOW Mobile Home UI:
 * - Warm crimson radial aura gliding horizontally with the active category chip
 * - SUII TUBE brand logo + wordmark on the left
 * - Active Cast pill (when casting), Bell notification badge, Search toggle + collapsible bar
 * - Liquid-glass pill indicator continuously interpolated across Home / Subs / Music / Live
 */
@Composable
fun SuiiHomeHeader(
    categories: List<HomeCategoryTab>,
    pagerProgress: Float,
    unreadNoticeCount: Int,
    isCasting: Boolean,
    onSelectCategory: (Int) -> Unit,
    onNotificationsClick: () -> Unit,
    onOpenFullSearch: (String) -> Unit,
    onOpenCastSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val density = LocalDensity.current
    var searchExpanded by remember { mutableStateOf(false) }
    var inlineQuery by remember { mutableStateOf("") }
    var headerWidthPx by remember { mutableStateOf(1080f) }
    val chipBounds = remember { mutableStateMapOf<Int, ChipBounds>() }

    val clampedProgress = pagerProgress.coerceIn(0f, (categories.size - 1).coerceAtLeast(0).toFloat())
    val i0 = floor(clampedProgress).toInt().coerceIn(0, categories.lastIndex)
    val i1 = ceil(clampedProgress).toInt().coerceIn(0, categories.lastIndex)
    val frac = clampedProgress - i0
    val midStretch = sin(frac * PI).toFloat()

    val b0 = chipBounds[i0]
    val b1 = chipBounds[i1]
    val indicatorLeftPx = if (b0 != null && b1 != null) {
        b0.leftPx + (b1.leftPx - b0.leftPx) * frac - (midStretch * with(density) { 8.dp.toPx() }) / 2f
    } else 0f
    val indicatorWidthPx = if (b0 != null && b1 != null) {
        b0.widthPx + (b1.widthPx - b0.widthPx) * frac + (midStretch * with(density) { 8.dp.toPx() })
    } else 0f

    val glowCenterX = if (indicatorWidthPx > 0f) {
        (indicatorLeftPx + indicatorWidthPx / 2f + with(density) { 16.dp.toPx() })
            .coerceIn(headerWidthPx * 0.12f, headerWidthPx * 0.86f)
    } else {
        headerWidthPx * 0.18f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { headerWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
            .drawBehind {
                drawRect(color = palette.headerBackground)
                if (palette.isDark) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                FlowColors.CrimsonGlow.copy(alpha = 0.44f),
                                FlowColors.CrimsonGlowMid.copy(alpha = 0.30f),
                                Color.Transparent
                            ),
                            center = Offset(glowCenterX, size.height * 0.85f),
                            radius = size.width * 0.72f
                        )
                    )
                }
            }
            .statusBarsPadding()
    ) {
        // Top Brand Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SuiiHeaderWordmark(modifier = Modifier.testTag("suii_brand_header"))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCasting) {
                    Surface(
                        onClick = onOpenCastSheet,
                        color = FlowColors.BlueAccent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("active_cast_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CastConnected,
                                contentDescription = "Casting",
                                tint = FlowColors.BlueAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Casting",
                                color = FlowColors.BlueAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (unreadNoticeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 5.dp)
                                .background(FlowColors.ShortsRed, CircleShape)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadNoticeCount > 9) "9+" else unreadNoticeCount.toString(),
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 11.sp
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { searchExpanded = !searchExpanded },
                    modifier = Modifier.testTag("search_toggle_button")
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search Suii Tube",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Collapsible FLOW search field + tap to open full search results
        AnimatedVisibility(
            visible = searchExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (palette.isDark) Color(0xFF1F1F1F) else palette.surfaceElevated)
                        .border(1.dp, Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.08f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (inlineQuery.isEmpty()) {
                            Text(
                                text = "Search Suii Tube...",
                                color = palette.textSecondary,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = inlineQuery,
                            onValueChange = { inlineQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.textPrimary,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(FlowColors.BlueAccent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    searchExpanded = false
                                    onOpenFullSearch(inlineQuery)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("header_search_input")
                        )
                    }
                    if (inlineQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { inlineQuery = "" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = {
                        searchExpanded = false
                        onOpenFullSearch(inlineQuery)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = palette.surfaceElevated,
                    modifier = Modifier.testTag("header_search_submit")
                ) {
                    Text(
                        text = if (inlineQuery.isBlank()) "Explore" else "Go",
                        color = palette.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

        // Category Chips Row + Sliding Liquid-Glass Pill Indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp)
        ) {
            if (indicatorWidthPx > 0f) {
                val widthDp = with(density) { indicatorWidthPx.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorLeftPx.roundToInt(), 0) }
                        .width(widthDp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            brush = if (palette.isDark) {
                                Brush.linearGradient(
                                    colors = listOf(
                                        FlowColors.PillTopLeft,
                                        FlowColors.PillMid,
                                        FlowColors.PillBottomRight
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    colors = listOf(
                                        FlowColors.BrandCrimson.copy(alpha = 0.22f),
                                        FlowColors.BrandCrimsonDark.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (palette.isDark) {
                                    listOf(
                                        FlowColors.PillBorderLight,
                                        FlowColors.PillBorderRose,
                                        FlowColors.PillBorderSoft
                                    )
                                } else {
                                    listOf(
                                        FlowColors.BrandCrimson.copy(alpha = 0.45f),
                                        FlowColors.BrandCrimson.copy(alpha = 0.20f)
                                    )
                                }
                            ),
                            shape = RoundedCornerShape(999.dp)
                        )
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                categories.forEachIndexed { idx, category ->
                    val dist = abs(clampedProgress - idx)
                    val activeAlpha = if (dist < 1f) 1f - dist * 0.22f else 0.78f
                    val selected = dist < 0.5f
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                chipBounds[idx] = ChipBounds(
                                    leftPx = coords.positionInParent().x,
                                    widthPx = coords.size.width.toFloat()
                                )
                            }
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { onSelectCategory(idx) }
                            .padding(horizontal = 16.dp)
                            .testTag("category_chip_${category.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category.label,
                            fontFamily = InterFontFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 14.sp,
                            color = palette.textPrimary.copy(alpha = activeAlpha)
                        )
                    }
                }
            }
        }
    }
}
