package com.example.cinetv.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.cinetv.domain.model.Movie
import com.example.cinetv.theme.CardSurface
import com.example.cinetv.theme.FocusBorder
import com.example.cinetv.theme.GradientEnd
import com.example.cinetv.theme.GradientStart
import com.example.cinetv.theme.StarGold
import com.example.cinetv.theme.TextPrimary
import com.example.cinetv.theme.TextSecondary

/**
 * Draws a colored glow shadow behind the composable for TV focus effect.
 */
fun Modifier.coloredShadow(
    color: Color,
    borderRadius: Dp = 8.dp,
    blurRadius: Dp = 16.dp,
    offsetX: Dp = 0.dp,
    offsetY: Dp = 0.dp
) = this.drawBehind {
    drawIntoCanvas { canvas ->
        val paint = Paint()
        val frameworkPaint = paint.asFrameworkPaint()
        if (blurRadius != 0.dp) {
            frameworkPaint.maskFilter =
                android.graphics.BlurMaskFilter(
                    blurRadius.toPx(),
                    android.graphics.BlurMaskFilter.Blur.NORMAL
                )
        }
        frameworkPaint.color = color.toArgb()
        canvas.drawRoundRect(
            left   = offsetX.toPx() - blurRadius.toPx() / 2,
            top    = offsetY.toPx() - blurRadius.toPx() / 2,
            right  = size.width + blurRadius.toPx() / 2 + offsetX.toPx(),
            bottom = size.height + blurRadius.toPx() / 2 + offsetY.toPx(),
            radiusX = borderRadius.toPx(),
            radiusY = borderRadius.toPx(),
            paint  = paint
        )
    }
}

@Composable
fun MovieCard(
    movie: Movie,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue   = if (isFocused) 1.10f else 1f,
        animationSpec = tween(durationMillis = 150),
        label         = "card_scale"
    )
    val borderWidth by animateDpAsState(
        targetValue   = if (isFocused) 3.dp else 0.dp,
        animationSpec = tween(durationMillis = 150),
        label         = "border_width"
    )

    Column(modifier = modifier.width(150.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .scale(scale)
                // Bright white glow when focused
                .then(
                    if (isFocused) Modifier.coloredShadow(
                        color        = FocusBorder.copy(alpha = 0.7f),
                        borderRadius = 8.dp,
                        blurRadius   = 18.dp
                    ) else Modifier
                )
                .clip(RoundedCornerShape(8.dp))
                .background(CardSurface)
                // 3dp bright white border — unmissable on any background
                .border(
                    width = borderWidth,
                    color = if (isFocused) FocusBorder else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable(onClick = onClick)
                .onFocusChanged { isFocused = it.isFocused }
                .focusable()
        ) {
            // Poster image
            AsyncImage(
                model              = movie.posterUrl,
                contentDescription = movie.title,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            )

            // Focused overlay — semi-transparent bright tint on top of image
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.12f))
                )
            }

            // Bottom gradient for legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(GradientStart, GradientEnd)
                        )
                    )
            )

            // Rating badge (top-right)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text     = "★ ${String.format("%.1f", movie.rating)}",
                    color    = StarGold,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text       = movie.title,
            color      = if (isFocused) TextPrimary else TextSecondary,
            fontSize   = 12.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
            maxLines   = 2,
            overflow   = TextOverflow.Ellipsis,
            modifier   = Modifier.padding(horizontal = 4.dp)
        )
        if (movie.releaseYear.isNotEmpty()) {
            Text(
                text     = movie.releaseYear,
                color    = if (isFocused) StarGold else TextSecondary.copy(alpha = 0.6f),
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
