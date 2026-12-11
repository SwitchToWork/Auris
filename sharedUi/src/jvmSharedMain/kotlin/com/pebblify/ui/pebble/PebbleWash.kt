package com.pebblify.ui.pebble

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

/**
 * The cover, blurred, behind a screen's header.
 *
 * First drawn on the You tab, which has no artwork of its own and read as a settings
 * page beside Home. It is a wash of the album's colour rather than a photograph:
 * blurred past recognition, at a third opacity, faded into the page so there is no
 * edge where the image stops.
 *
 * It fills the screen rather than the first row, because a wash that starts where a
 * list starts begins below the status bar and leaves a band of black above it.
 *
 * Below Android 12 [blur] does nothing, and the cover shows sharp at a third
 * opacity. That reads as a washed-out photograph rather than a colour — the
 * gradient still does its work, so it is plain rather than broken.
 */
@Composable
fun PebbleWash(
    cover: String?,
    modifier: Modifier = Modifier,
    heightFraction: Float = 0.40f,
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        if (cover != null) {
            coil3.compose.AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(heightFraction)
                    .blur(48.dp)
                    .alpha(0.34f),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(heightFraction)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, pebble.bg.copy(alpha = 0.65f), pebble.bg),
                    ),
                ),
        )
        content()
    }
}
