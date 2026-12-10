package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.Song
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import com.music.bitchord.ui.pebble.pebble
import com.music.bitchord.ui.pebble.PebbleDim
import com.music.bitchord.ui.pebble.PebbleType
import androidx.compose.foundation.border
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.fillMaxHeight

/**
 * You: what this listener has actually done, on this device.
 *
 * Everything here is counted from data the app already holds — the listening
 * history it draws on the History page and the songs starred on this device.
 * Nothing is fetched, nothing is invented: if the history is short, the numbers
 * are small, and that is the honest reading.
 */
@Composable
fun YouScreen(
    history: List<Song>,
    favourites: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (List<Song>, Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    // Counted once per change of the two lists rather than on every frame.
    val stats = remember(history, favourites) { buildStats(history, favourites) }

    // The wash is the screen's background, not the first row's.
    //
    // Inside the list it began where the list began — below the status bar — and
    // everything above it was the window behind the page: a black band across the
    // top. Here it fills the screen, so it reaches the status bar.
    Box(modifier.fillMaxSize()) {
        currentSong?.thumbnailUrl?.let { cover ->
            coil3.compose.AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.40f)
                    .blur(48.dp)
                    .alpha(0.34f),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.40f)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, pebble.bg.copy(alpha = 0.65f), pebble.bg),
                    ),
                ),
        )
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        state = listState,
        contentPadding = contentPadding,
    ) {
        item(key = "you:header") {
            Column(Modifier.padding(horizontal = PebbleDim.gutter)) {
                Text(
                    text = "You",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pebble.ink,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Your listening, on this device",
                    style = PebbleType.eyebrow,
                    color = pebble.muted,
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("${stats.played}", "songs played", Modifier.weight(1f))
                    StatTile("${favourites.size}", "favourites", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("${stats.artists}", "artists", Modifier.weight(1f))
                    StatTile("${stats.unique}", "different songs", Modifier.weight(1f))
                }
            }
        }

        if (stats.topArtists.isNotEmpty()) {
            item(key = "you:artists:head") {
                SectionTitle("Your top artists")
            }
            items(stats.topArtists, key = { "you:artist:${it.first}" }) { (name, count, cover) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PebbleDim.gutter, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Their face: the cover of a track of theirs, round.
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(pebble.panel),
                    ) {
                        if (cover != null) {
                            coil3.compose.AsyncImage(
                                model = cover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = name,
                        style = PebbleType.row,
                        fontWeight = FontWeight.Medium,
                        color = pebble.ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$count plays",
                        style = PebbleType.caption,
                        color = pebble.muted,
                    )
                }
            }
        }

        if (stats.topSongs.isNotEmpty()) {
            item(key = "you:songs:head") {
                SectionTitle("Most played")
            }
            items(stats.topSongs, key = { "you:song:${it.first.videoId}" }) { (song, count) ->
                SongStatRow(song = song, trailing = "${count}x") {
                    onSongClick(stats.topSongs.map { it.first }, stats.topSongs.indexOfFirst {
                        it.first.videoId == song.videoId
                    })
                }
            }
        }

        if (history.isNotEmpty()) {
            item(key = "you:recent:head") {
                SectionTitle("Recently played")
            }
            items(history.take(20), key = { "you:recent:${it.videoId}" }) { song ->
                SongStatRow(
                    song = song,
                    trailing = null,
                    playing = currentSong?.videoId == song.videoId && isPlaying,
                ) {
                    onSongClick(history, history.indexOfFirst { it.videoId == song.videoId })
                }
            }
        }

        if (history.isEmpty() && favourites.isEmpty()) {
            item(key = "you:empty") {
                Text(
                    text = "Play something and this page fills in.",
                    style = PebbleType.row,
                    color = pebble.muted,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }

        item(key = "you:tail") { Spacer(Modifier.height(24.dp)) }
    }
    }
}

private data class YouStats(
    val played: Int,
    val unique: Int,
    val artists: Int,
    val topArtists: List<Triple<String, Int, String?>>,
    val topSongs: List<Pair<Song, Int>>,
)

private fun buildStats(history: List<Song>, favourites: List<Song>): YouStats {
    val byArtist = history.groupingBy { it.artist.ifBlank { "Unknown artist" } }.eachCount()
    val bySong = history.groupBy { it.videoId }.mapValues { it.value.first() to it.value.size }
    return YouStats(
        played = history.size,
        unique = history.map { it.videoId }.distinct().size,
        artists = byArtist.size,
        topArtists = byArtist.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { entry ->
                // The cover of one of their tracks, as their face.
                //
                // There is no artist image without an account, and a lettered
                // circle for a list this short is worse than the artwork they
                // are already known by here.
                val cover = history.firstOrNull { it.artist.ifBlank { "Unknown artist" } == entry.key }
                    ?.thumbnailUrl
                Triple(entry.key, entry.value, cover)
            },
        topSongs = bySong.values.sortedByDescending { it.second }.take(5),
    )
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(pebble.card)
            .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
            .padding(horizontal = PebbleDim.cardPad, vertical = 16.dp),
    ) {
        Text(
            text = value,
            style = PebbleType.title,
            fontWeight = FontWeight.SemiBold,
            color = pebble.ink,
        )
        Spacer(Modifier.height(3.dp))
        Text(text = label, style = PebbleType.caption, color = pebble.muted)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = PebbleType.row,
        fontWeight = FontWeight.SemiBold,
        color = pebble.ink,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
    )
}

@Composable
private fun SongStatRow(
    song: Song,
    trailing: String?,
    playing: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter, vertical = 7.dp)
            // Tappable. Without this the rows were drawn and nothing happened
            // when they were touched — the tab looked broken because it was.
            .clip(RoundedCornerShape(PebbleDim.panel))
            .clickable(onClick = onClick)
            .background(
                if (playing) {
                    pebble.panel
                } else {
                    Color.Transparent
                },
            )
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The cover, with the gradient behind it.
        //
        // This was the gradient alone — a placeholder that never loaded
        // anything, so every row in this tab had an empty tile where the artwork
        // belongs. The gradient stays as the backdrop for a track with no cover.
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(PebbleDim.tile))
                .background(
                    Brush.linearGradient(
                        listOf(
                            pebble.panel,
                            pebble.card,
                        ),
                    ),
                ),
        ) {
            coil3.compose.AsyncImage(
                model = song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = PebbleType.row,
                fontWeight = FontWeight.Medium,
                color = pebble.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artist,
                style = PebbleType.caption,
                color = pebble.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = trailing,
                style = PebbleType.caption,
                color = pebble.muted,
            )
        }
    }
}
