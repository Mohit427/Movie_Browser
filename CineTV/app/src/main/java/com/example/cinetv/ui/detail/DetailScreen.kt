package com.example.cinetv.ui.detail

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.cinetv.domain.model.CastMember
import com.example.cinetv.domain.model.Movie
import com.example.cinetv.theme.CardSurface
import com.example.cinetv.theme.DarkBackground
import com.example.cinetv.theme.NetflixRed
import com.example.cinetv.theme.StarGold
import com.example.cinetv.theme.TextPrimary
import com.example.cinetv.theme.TextSecondary
import com.example.cinetv.ui.components.MovieCard
import com.example.cinetv.ui.playback.PlaybackActivity

@Composable
fun DetailScreen(
    movieId: Int,
    onBack: () -> Unit,
    onSimilarMovieClick: (Int) -> Unit = {},
    viewModel: DetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(movieId) {
        viewModel.loadMovie(movieId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        when (val s = state) {
            is DetailUiState.Loading -> {
                CircularProgressIndicator(
                    color    = NetflixRed,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is DetailUiState.Error -> {
                Column(
                    modifier            = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Failed to load movie", color = TextPrimary, fontSize = 18.sp)
                    Text(s.message, color = TextSecondary, fontSize = 13.sp)
                }
            }

            is DetailUiState.Success -> {
                val movie = s.movie

                LazyColumn(modifier = Modifier.fillMaxSize()) {

                    // ── Backdrop hero ──────────────────────────────────
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                        ) {
                            AsyncImage(
                                model              = movie.backdropUrl,
                                contentDescription = movie.title,
                                contentScale       = ContentScale.Crop,
                                modifier           = Modifier.fillMaxSize()
                            )
                            // Bottom fade into DarkBackground
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors  = listOf(Color.Transparent, DarkBackground),
                                            startY  = 120f
                                        )
                                    )
                            )
                            // Back button
                            IconButton(
                                onClick  = onBack,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            ) {
                                Icon(
                                    imageVector        = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint               = TextPrimary
                                )
                            }
                        }
                    }

                    // ── Poster + Info side by side ─────────────────────
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                        ) {
                            // Poster thumbnail
                            AsyncImage(
                                model              = movie.posterUrl,
                                contentDescription = null,
                                contentScale       = ContentScale.Crop,
                                modifier           = Modifier
                                    .width(120.dp)
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CardSurface)
                            )

                            Spacer(modifier = Modifier.width(20.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                // Title
                                Text(
                                    text       = movie.title,
                                    color      = TextPrimary,
                                    fontSize   = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 30.sp
                                )

                                // Tagline
                                if (movie.tagline.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text       = "\"${movie.tagline}\"",
                                        color      = TextSecondary,
                                        fontSize   = 13.sp,
                                        fontStyle  = FontStyle.Italic
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Rating row
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, null, tint = StarGold, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text       = String.format("%.1f", movie.rating),
                                        color      = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize   = 15.sp
                                    )
                                    Text("/10  •  ", color = TextSecondary, fontSize = 13.sp)
                                    Text(movie.releaseYear, color = TextSecondary, fontSize = 13.sp)
                                    Text("  •  ", color = TextSecondary, fontSize = 13.sp)
                                    Text(movie.runtime, color = TextSecondary, fontSize = 13.sp)
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Genre chips
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    movie.genres.take(4).forEach { genre ->
                                        Box(
                                            modifier = Modifier
                                                .background(CardSurface, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text(genre, color = TextSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // ▶ Play button
                                Button(
                                    onClick = {
                                        if (movie.playUrl.isNotEmpty()) {
                                            context.startActivity(
                                                Intent(context, PlaybackActivity::class.java).apply {
                                                    putExtra(PlaybackActivity.EXTRA_URL, movie.playUrl)
                                                    putExtra(PlaybackActivity.EXTRA_TITLE, movie.title)
                                                }
                                            )
                                        }
                                    },
                                    enabled = movie.playUrl.isNotEmpty(),
                                    colors  = ButtonDefaults.buttonColors(
                                        containerColor         = NetflixRed,
                                        disabledContainerColor = CardSurface
                                    ),
                                    shape    = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text       = if (movie.playUrl.isNotEmpty()) "▶  Play Now" else "Stream Unavailable",
                                        fontWeight = FontWeight.Bold,
                                        fontSize   = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    // ── Overview ───────────────────────────────────────
                    item {
                        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                            Text("Overview", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(movie.overview, color = TextSecondary, fontSize = 14.sp, lineHeight = 22.sp)
                        }
                    }

                    // ── Cast ───────────────────────────────────────────
                    if (movie.cast.isNotEmpty()) {
                        item {
                            Text(
                                text     = "Cast",
                                color    = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                            )
                            LazyRow(
                                contentPadding        = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(movie.cast) { member ->
                                    CastCard(member)
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    // ── Similar movies ─────────────────────────────────
                    if (movie.similarMovies.isNotEmpty()) {
                        item {
                            Text(
                                text     = "More Like This",
                                color    = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                            )
                            LazyRow(
                                contentPadding        = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(movie.similarMovies, key = { it.id }) { similar ->
                                    MovieCard(
                                        movie   = similar,
                                        onClick = { onSimilarMovieClick(similar.id) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(48.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CastCard(member: CastMember) {
    Column(
        modifier            = Modifier.width(80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model              = member.profileUrl ?: "",
            contentDescription = member.name,
            contentScale       = ContentScale.Crop,
            modifier           = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(CardSurface)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text      = member.name,
            color     = TextPrimary,
            fontSize  = 11.sp,
            maxLines  = 2,
            overflow  = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text      = member.character,
            color     = TextSecondary,
            fontSize  = 10.sp,
            maxLines  = 1,
            overflow  = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
