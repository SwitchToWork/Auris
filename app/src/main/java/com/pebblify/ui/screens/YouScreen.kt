package com.pebblify.ui.screens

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
import com.pebblify.data.model.Song
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import com.pebblify.ui.pebble.pebble
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebbleType
import androidx.compose.foundation.border
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import com.pebblify.ui.pebble.PebblifyIcons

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
    /** Plays per day, oldest first — the last seven drive the week chart, the rest the grid. */
    dailyPlays: List<Int> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    // Which card was tapped, if any. Each one is a question — "81 songs" is not
    // useful on its own; the answer is which songs.
    var detail by remember { mutableStateOf<StatDetail?>(null) }

    // Counted once per change of the two lists rather than on every frame.
    val stats = remember(history, favourites) { buildStats(history, favourites) }

    // A card opens a page, not a pop-up.
    //
    // Checked before the list, not after it. Returning at the end of the function
    // left the tab's own list already emitted, so the detail page was drawn over
    // the You tab instead of in place of it — two screens at once, which is the
    // glitching that was visible during the transition.
    val open = detail
    if (open != null) {
        StatPage(
            detail = open,
            stats = stats,
            history = history,
            favourites = favourites,
            onBack = { detail = null },
        )
        return
    }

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
                    StatTile(
                        value = "${stats.played}",
                        label = "songs played",
                        modifier = Modifier.weight(1f),
                        onClick = { detail = StatDetail.Played },
                    )
                    StatTile(
                        value = "${favourites.size}",
                        label = "favourites",
                        modifier = Modifier.weight(1f),
                        onClick = { detail = StatDetail.Favourites },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(
                        value = "${stats.artists}",
                        label = "artists",
                        modifier = Modifier.weight(1f),
                        onClick = { detail = StatDetail.Artists },
                    )
                    StatTile(
                        value = "${stats.unique}",
                        label = "different songs",
                        modifier = Modifier.weight(1f),
                        onClick = { detail = StatDetail.Unique },
                    )
                }
            }
        }

        // The week, as bars.
        if (dailyPlays.any { it > 0 }) {
            item(key = "you:week") {
                WeekChart(dailyPlays.takeLast(7)) { detail = StatDetail.Unique }
            }
        }

        // A year of listening, as a grid of days.
        if (dailyPlays.any { it > 0 }) {
            item(key = "you:grid") {
                ActivityGrid(dailyPlays) { detail = StatDetail.Unique }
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

/** The four cards, as the questions they stand for. */
private enum class StatDetail(val title: String) {
    Played("Songs played"),
    Favourites("Favourites"),
    Artists("Artists"),
    Unique("Different songs"),
}

/**
 * The last seven days, as bars.
 *
 * Height is relative to the busiest day rather than to a fixed scale: a week of
 * two plays and a week of two hundred both want to show their shape, and an
 * absolute axis would draw the first as a flat line.
 */
@Composable
private fun WeekChart(plays: List<Int>, onTap: () -> Unit) {
    val peak = plays.maxOrNull()?.coerceAtLeast(1) ?: 1
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    Column(
        Modifier
            .padding(horizontal = PebbleDim.gutter, vertical = 8.dp)
            .clip(RoundedCornerShape(PebbleDim.card))
            .clickable(onClick = onTap)
            .padding(PebbleDim.cardPad),
    ) {
        Text("This week", style = PebbleType.section, color = pebble.ink)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(96.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            plays.forEachIndexed { index, count ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height((72 * (count.toFloat() / peak)).dp.coerceAtLeast(3.dp))
                            .clip(RoundedCornerShape(PebbleDim.tile))
                            .background(if (count > 0) pebble.accent else pebble.panel),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        days[index % days.size],
                        style = PebbleType.caption,
                        color = pebble.muted,
                    )
                }
            }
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
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(PebbleDim.panel))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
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
            // The app's own card, not a bare row.
            //
            // Every list in this app draws a song as a card — card fill, one hairline,
            // panel radius. These were transparent, so the page read as a different
            // list from every other one in the app even though the data was the same.
            .background(if (playing) pebble.panel else pebble.card)
            .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.panel))
            .padding(horizontal = 10.dp, vertical = 8.dp),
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

/**
 * The page a card opens.
 *
 * A page rather than a dialog: the list behind a number is a list you read, scroll
 * and pick from, and a pop-up over the tab cannot do any of that. Cards with the
 * artwork, because a row of titles is not a library — the cover is how a track is
 * recognised at a glance.
 */
@Composable
private fun StatPage(
    detail: StatDetail,
    stats: YouStats,
    history: List<Song>,
    favourites: List<Song>,
    onBack: () -> Unit,
) {
    val rows: List<Triple<Song, Int, String?>> = when (detail) {
        StatDetail.Favourites -> favourites.map { Triple(it, 0, it.thumbnailUrl) }
        StatDetail.Artists -> stats.topArtists.map { (name, count, cover) ->
            Triple(
                Song(
                    videoId = name,
                    title = name,
                    artist = "$count plays",
                    thumbnailUrl = cover,
                    fromAutoplay = false,
                ),
                count,
                cover,
            )
        }
        StatDetail.Played, StatDetail.Unique -> {
            val counts = history.groupingBy { it.videoId }.eachCount()
            history.distinctBy { it.videoId }
                .map { Triple(it, counts[it.videoId] ?: 1, it.thumbnailUrl) }
                .sortedByDescending { it.second }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            // Clear of the status bar.
            //
            // This page replaces the tab rather than sitting inside its padded list,
            // so nothing above it reserved the inset — the title drew under the clock
            // and the two collided.
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PebbleDim.gutter, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The app's own back button: a 44dp circle with the glyph every other
            // page uses. A text arrow is why this one looked like a different app's.
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(PebblifyIcons.Back, contentDescription = null, tint = pebble.ink)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                // A page title, not a display heading. It used the tab's own title
                // style, which is far larger than any other page's.
                Text(
                    detail.title,
                    style = PebbleType.row,
                    fontWeight = FontWeight.SemiBold,
                    color = pebble.ink,
                )
                Text(
                    "${rows.size} ${if (rows.size == 1) "track" else "tracks"}",
                    style = PebbleType.caption,
                    color = pebble.muted,
                )
            }
        }
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            items(rows, key = { it.first.videoId }) { (song, count, cover) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PebbleDim.gutter, vertical = 6.dp)
                        .clip(RoundedCornerShape(PebbleDim.panel))
                        .background(pebble.card)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(PebbleDim.tile))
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
                    Column(Modifier.weight(1f)) {
                        Text(
                            song.title,
                            style = PebbleType.row,
                            color = pebble.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            song.artist,
                            style = PebbleType.caption,
                            color = pebble.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (count > 0 && detail != StatDetail.Favourites) {
                        Text(
                            "${count}x",
                            style = PebbleType.caption,
                            color = pebble.muted,
                        )
                    }
                }
            }
        }
    }
}

/**
 * A year of listening, as GitHub draws a year of commits.
 *
 * One rounded square per day, darker with more plays. Weeks run down the columns,
 * days across the rows, newest on the right. It answers a question the totals
 * cannot: whether the listening is steady or a burst, and how long the gaps are.
 */
@Composable
private fun ActivityGrid(days: List<Int>, onTap: () -> Unit) {
    val weeks = days.chunked(7).takeLast(15)
    val peak = days.maxOrNull()?.coerceAtLeast(1) ?: 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter, vertical = 10.dp)
            .clip(RoundedCornerShape(PebbleDim.card))
            .background(pebble.card)
            .clickable(onClick = onTap)
            .padding(PebbleDim.cardPad),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Listening activity", style = PebbleType.section, color = pebble.ink)
            Text("${days.count { it > 0 }} active days", style = PebbleType.caption, color = pebble.muted)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            weeks.forEach { week ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { count ->
                        val t = (count.toFloat() / peak).coerceIn(0f, 1f)
                        Box(
                            Modifier
                                .size(15.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (count == 0) pebble.panel
                                    else pebble.accent.copy(alpha = 0.30f + 0.70f * t),
                                ),
                        )
                    }
                }
            }
        }
    }
}
