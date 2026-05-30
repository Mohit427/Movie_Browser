package com.example.cinetv.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CineTVColorScheme = darkColorScheme(
    primary            = NetflixRed,
    onPrimary          = TextPrimary,
    primaryContainer   = NetflixRedDark,
    onPrimaryContainer = TextPrimary,
    secondary          = NetflixRedDark,
    onSecondary        = TextPrimary,
    secondaryContainer = CardSurface,
    onSecondaryContainer = TextPrimary,
    background         = DarkBackground,
    onBackground       = TextPrimary,
    surface            = DarkSurface,
    onSurface          = TextPrimary,
    surfaceVariant     = CardSurface,
    onSurfaceVariant   = TextSecondary,
    outline            = CardBorder,
    error              = NetflixRed,
    onError            = TextPrimary
)

@Composable
fun CineTVTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CineTVColorScheme,
        typography  = CineTVTypography,
        content     = content
    )
}
