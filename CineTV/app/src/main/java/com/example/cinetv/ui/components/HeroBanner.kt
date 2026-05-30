package com.example.cinetv.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.cinetv.domain.model.Movie
import com.example.cinetv.theme.DarkBackground
import com.example.cinetv.theme.FocusBorder
import com.example.cinetv.theme.NetflixRed
import com.example.cinetv.theme.StarGold
import com.example.cinetv.theme.TextPrimary
import com.example.cinetv.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun HeroBanner(
    movies: List<Movie>,
    onPlayClick: (Int) -> Unit,
    onInfoClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (movies.isEmpty()) return

    var currentIndex by remember { mutableIntStateOf(0) }
    val count = movies.size

    // Auto-advance every 5 seconds
    LaunchedEffect(count) {
        while (true) {
            delay(5_000L)
            currentIndex = (currentIndex + 1) % count
        }
    }

    AnimatedContent(
        targetState = currentIndex,
        transitionSpec = {
            fadeIn(animationSpec = tween(800)) togetherWith
                    fadeOut(animationSpec = tween(600))
        },
        label = "hero_banner"
    ) { index ->
        val movie = movies[index]
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(400.dp)
        ) {
            // Full-bleed backdrop
            AsyncImage(
                model              = movie.backdropUrl,
                contentDescription = movie.title,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            )

            // Left-to-right gradient (darkens left side for text legibility)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors  = listOf(Color(0xE0000000), Color(0x55000000), Color.Transparent),
                            startX  = 0f,
                            endX    = 1300f
                        )
                    )
            )
            // Bottom vignette blending into background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, DarkBackground)
                        )
                    )
            )

            // Content overlay (bottom-left)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 48.dp, vertical = 32.dp)
                    .fillMaxWidth(0.5f)
            ) {
                // Year + Rating row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(NetflixRed, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text       = "★ ${String.format("%.1f", movie.rating)}",
                            color      = TextPrimary,
                            fontSize   = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text     = movie.releaseYear,
                        color    = StarGold,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Movie title
                Text(
                    text       = movie.title,
                    color      = TextPrimary,
                    fontSize   = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines   = 2,
                    overflow   = TextOverflow.Ellipsis,
                    lineHeight = 38.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Overview snippet
                Text(
                    text     = movie.overview,
                    color    = TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Action buttons
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Play button
                    var playFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = { onPlayClick(movie.id) },
                        colors  = ButtonDefaults.buttonColors(
                            containerColor = if (playFocused) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                            contentColor   = Color.Black
                        ),
                        shape    = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .border(
                                width = if (playFocused) 3.dp else 0.dp,
                                color = if (playFocused) FocusBorder else Color.Transparent,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .onFocusChanged { playFocused = it.isFocused }
                            .focusable()
                    ) {
                        Icon(
                            imageVector    = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            modifier       = Modifier.padding(end = 4.dp)
                        )
                        Text("Play", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    // Info button
                    var infoFocused by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = { onInfoClick(movie.id) },
                        colors  = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (infoFocused) Color.Black else TextPrimary,
                            containerColor = if (infoFocused) FocusBorder else Color.Transparent
                        ),
                        border  = androidx.compose.foundation.BorderStroke(
                            width = if (infoFocused) 3.dp else 1.5.dp,
                            color = if (infoFocused) FocusBorder else TextPrimary.copy(alpha = 0.6f)
                        ),
                        shape   = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .onFocusChanged { infoFocused = it.isFocused }
                            .focusable()
                    ) {
                        Icon(
                            imageVector    = Icons.Default.Info,
                            contentDescription = "More Info",
                            modifier       = Modifier.padding(end = 4.dp)
                        )
                        Text("More Info", fontSize = 15.sp)
                    }
                }
            }

            // Slide indicator dots (bottom-right)
            Row(
                modifier              = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                repeat(count) { i ->
                    Box(
                        modifier = Modifier
                            .width(if (i == currentIndex) 24.dp else 7.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (i == currentIndex) NetflixRed
                                else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }
    }
}
