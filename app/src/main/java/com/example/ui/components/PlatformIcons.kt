package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.MediaPlatform

@Composable
fun PlatformBrandBadge(
    platform: MediaPlatform,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val backgroundBrush = when (platform) {
        MediaPlatform.YOUTUBE -> Brush.linearGradient(
            colors = listOf(Color(0xFFFF1E1E), Color(0xFFDC2626))
        )
        MediaPlatform.TIKTOK -> Brush.linearGradient(
            colors = listOf(Color(0xFF111827), Color(0xFF1F2937))
        )
        MediaPlatform.FACEBOOK -> Brush.linearGradient(
            colors = listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
        )
        MediaPlatform.INSTAGRAM -> Brush.linearGradient(
            colors = listOf(Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF8B5CF6))
        )
        MediaPlatform.X_TWITTER -> Brush.linearGradient(
            colors = listOf(Color(0xFF0F172A), Color(0xFF334155))
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundBrush),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.52f)) {
            val w = this.size.width
            val h = this.size.height

            when (platform) {
                MediaPlatform.YOUTUBE -> {
                    val path = Path().apply {
                        moveTo(w * 0.25f, h * 0.16f)
                        lineTo(w * 0.85f, h * 0.50f)
                        lineTo(w * 0.25f, h * 0.84f)
                        close()
                    }
                    drawPath(path = path, color = Color.White)
                }

                MediaPlatform.TIKTOK -> {
                    // Stylized double-accent music note
                    val stroke = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val cyanPath = Path().apply {
                        moveTo(w * 0.54f, h * 0.16f)
                        lineTo(w * 0.54f, h * 0.68f)
                    }
                    drawPath(cyanPath, color = Color(0xFF25F4EE), style = stroke)
                    drawCircle(
                        color = Color(0xFFFE2C55),
                        radius = w * 0.18f,
                        center = Offset(w * 0.38f, h * 0.72f),
                        style = stroke
                    )
                    val whiteStem = Path().apply {
                        moveTo(w * 0.57f, h * 0.18f)
                        lineTo(w * 0.57f, h * 0.70f)
                        moveTo(w * 0.57f, h * 0.20f)
                        quadraticTo(w * 0.76f, h * 0.34f, w * 0.84f, h * 0.34f)
                    }
                    drawPath(whiteStem, color = Color.White, style = stroke)
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.16f,
                        center = Offset(w * 0.41f, h * 0.70f),
                        style = stroke
                    )
                }

                MediaPlatform.FACEBOOK -> {
                    val fPath = Path().apply {
                        moveTo(w * 0.68f, h * 0.14f)
                        lineTo(w * 0.56f, h * 0.14f)
                        quadraticTo(w * 0.44f, h * 0.14f, w * 0.44f, h * 0.30f)
                        lineTo(w * 0.44f, h * 0.88f)
                        moveTo(w * 0.30f, h * 0.46f)
                        lineTo(w * 0.66f, h * 0.46f)
                    }
                    drawPath(
                        path = fPath,
                        color = Color.White,
                        style = Stroke(width = w * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                MediaPlatform.INSTAGRAM -> {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.12f, h * 0.12f),
                        size = Size(w * 0.76f, h * 0.76f),
                        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
                        style = Stroke(width = w * 0.11f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.19f,
                        center = Offset(w * 0.50f, h * 0.50f),
                        style = Stroke(width = w * 0.10f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.06f,
                        center = Offset(w * 0.72f, h * 0.28f)
                    )
                }

                MediaPlatform.X_TWITTER -> {
                    val stroke = Stroke(width = w * 0.13f, cap = StrokeCap.Round)
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.18f, h * 0.16f),
                        end = Offset(w * 0.82f, h * 0.84f),
                        strokeWidth = w * 0.14f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF38BDF8),
                        start = Offset(w * 0.80f, h * 0.16f),
                        end = Offset(w * 0.20f, h * 0.84f),
                        strokeWidth = w * 0.11f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
