package com.example.ui.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FlowColors
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalAppPalette

/**
 * Original SUII TUBE kinetic diamond-prism vector mark.
 * Works cleanly on both dark and light surfaces and at launcher/header sizes.
 */
@Composable
fun SuiiBrandEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        val diamondSide = w * 0.66f
        val corner = w * 0.14f

        rotate(degrees = 45f, pivot = Offset(cx, cy)) {
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(FlowColors.BrandCrimson, Color(0xFFFF1744), FlowColors.BrandCrimsonDark),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                topLeft = Offset(cx - diamondSide / 2f, cy - diamondSide / 2f),
                size = Size(diamondSide, diamondSide),
                cornerRadius = CornerRadius(corner, corner)
            )
        }

        // Crisp white play triangle
        val playPath = Path().apply {
            moveTo(cx - w * 0.11f, cy - h * 0.17f)
            lineTo(cx + w * 0.19f, cy)
            lineTo(cx - w * 0.11f, cy + h * 0.17f)
            close()
        }
        drawPath(path = playPath, color = Color.White)

        // Kinetic Suii wave ribbon across lower diamond
        val wavePath = Path().apply {
            moveTo(cx - w * 0.24f, cy + h * 0.20f)
            cubicTo(
                cx - w * 0.08f, cy + h * 0.30f,
                cx + w * 0.06f, cy + h * 0.10f,
                cx + w * 0.24f, cy + h * 0.18f
            )
        }
        drawPath(
            path = wavePath,
            color = Color.White.copy(alpha = 0.94f),
            style = Stroke(width = (w * 0.065f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        )
    }
}

/**
 * Header wordmark matching FLOW header proportions while branded as SUII TUBE.
 */
@Composable
fun SuiiHeaderWordmark(
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SuiiBrandEmblem(size = 24.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "SUII TUBE",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            letterSpacing = (-0.4).sp,
            color = palette.textPrimary
        )
    }
}

/**
 * Splash / About Hero Branding for Suii Tube.
 */
@Composable
fun SuiiSplashLogo(
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SuiiBrandEmblem(size = 84.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "SUII TUBE",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            letterSpacing = 1.2.sp,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Suii Tube • Stream, Shorts & Offline",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = palette.textSecondary
        )
    }
}
