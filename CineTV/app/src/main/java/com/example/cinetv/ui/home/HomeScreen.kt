package com.example.cinetv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.cinetv.theme.CardSurface
import com.example.cinetv.theme.DarkBackground
import com.example.cinetv.theme.FocusBorder
import com.example.cinetv.theme.NetflixRed
import com.example.cinetv.theme.TextPrimary
import com.example.cinetv.theme.TextSecondary
import com.example.cinetv.ui.components.HeroBanner
import com.example.cinetv.ui.components.MovieRow

@Composable
fun HomeScreen(
    onMovieClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        when {
            state.isLoading -> {
                CircularProgressIndicator(
                    color    = NetflixRed,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            state.error != null -> {
                Column(
                    modifier            = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text       = "Couldn't load content",
                        color      = TextPrimary,
                        fontSize   = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = state.error!!, color = TextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = viewModel::loadContent,
                        colors  = ButtonDefaults.buttonColors(containerColor = NetflixRed)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry")
                    }
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // ── Top bar ──────────────────────────────────────────
                    item {
                        HomeTopBar(onSearchClick = onSearchClick)
                    }

                    // ── Hero Banner ───────────────────────────────────────
                    item {
                        HeroBanner(
                            movies      = state.trending.take(5),
                            onPlayClick = onMovieClick,
                            onInfoClick = onMovieClick
                        )
                    }

                    item { Spacer(modifier = Modifier.height(28.dp)) }

                    // ── Movie Rows ────────────────────────────────────────
                    item {
                        MovieRow(
                            title       = "🔥 Trending Today",
                            movies      = state.trending,
                            onMovieClick = onMovieClick
                        )
                    }
                    item {
                        MovieRow(
                            title       = "🎬 Popular Right Now",
                            movies      = state.popular,
                            onMovieClick = onMovieClick
                        )
                    }
                    item {
                        MovieRow(
                            title       = "⭐ Top Rated",
                            movies      = state.topRated,
                            onMovieClick = onMovieClick
                        )
                    }

                    item { Spacer(modifier = Modifier.height(48.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(onSearchClick: () -> Unit) {
    var searchFocused by remember { mutableStateOf(false) }

    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Brand logo
        Text(
            text         = "CINE",
            color        = NetflixRed,
            fontSize     = 28.sp,
            fontWeight   = FontWeight.ExtraBold,
            letterSpacing = 3.sp
        )
        Text(
            text         = "TV",
            color        = TextPrimary,
            fontSize     = 28.sp,
            fontWeight   = FontWeight.ExtraBold,
            letterSpacing = 3.sp
        )

        Spacer(modifier = Modifier.weight(1f))

        // Search pill button — D-pad focusable
        Row(
            modifier          = Modifier
                .background(
                    color = if (searchFocused) Color(0xFF2A2A2A) else CardSurface.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(24.dp)
                )
                .border(
                    width  = if (searchFocused) 3.dp else 1.dp,
                    color  = if (searchFocused) FocusBorder else CardSurface,
                    shape  = RoundedCornerShape(24.dp)
                )
                .clickable(onClick = onSearchClick)
                .onFocusChanged { searchFocused = it.isFocused }
                .focusable()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector        = Icons.Default.Search,
                contentDescription = "Search",
                tint               = if (searchFocused) TextPrimary else TextSecondary,
                modifier           = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text       = "Search movies...",
                color      = if (searchFocused) TextPrimary else TextSecondary,
                fontSize   = 14.sp,
                fontWeight = if (searchFocused) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
            )
        }
    }
}
