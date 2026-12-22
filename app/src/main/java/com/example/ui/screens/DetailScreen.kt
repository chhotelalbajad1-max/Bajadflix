package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Episode
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.SubtitleTrack
import com.example.data.model.WatchProgress
import com.example.ui.components.GenreFilterChip
import com.example.ui.components.MediaArtworkImage
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaElevated
import com.example.ui.theme.CinemaOnyx
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MarqueeGold

@Composable
fun DetailScreen(
    media: MediaItem,
    episodes: List<Episode>,
    subtitles: List<SubtitleTrack>,
    progress: WatchProgress?,
    inWatchlist: Boolean,
    onBack: () -> Unit,
    onPlay: (Episode?, Boolean) -> Unit,
    onToggleWatchlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val seasons = remember(episodes) {
        episodes.map { it.seasonNumber }.distinct().sorted()
    }
    var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { it.seasonNumber == selectedSeason }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaOnyx)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("detail_screen"),
        contentPadding = PaddingValues(bottom = 48.dp)
    ) {
        // Parallax Backdrop & Back button
        item(key = "backdrop") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            ) {
                MediaArtworkImage(
                    imageUrl = media.backdropUrl ?: media.posterUrl,
                    fallbackRes = media.backdropDrawableRes(),
                    contentDescription = media.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to CinemaOnyx.copy(alpha = 0.65f),
                                0.45f to Color.Transparent,
                                1f to CinemaOnyx
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = CinemaOnyx.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, CinemaBorder),
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(16.dp)
                        .align(Alignment.TopStart)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = InkPrimary
                        )
                    }
                }
            }
        }

        // Poster + Title + Metadata
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                MediaArtworkImage(
                    imageUrl = media.posterUrl,
                    fallbackRes = media.posterDrawableRes(),
                    contentDescription = media.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(104.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = InkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = MarqueeGold, modifier = Modifier.size(15.dp))
                            val voteLabel = if (media.voteCount > 0) " (${media.voteCount})" else ""
                            Text("%.1f%s".format(media.rating, voteLabel), style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                        }
                        Text("· ${media.releaseYear}", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        Text("· ${media.runtimeMinutes}m", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BadgePill(media.resolutionLabel, MarqueeGold)
                        BadgePill(media.maturityRating, InkPrimary)
                        BadgePill(media.codecLabel, InkSecondary)
                    }
                }
            }
        }

        // Progress Bar if started
        if (progress != null && progress.fraction > 0.01f) {
            item(key = "progress") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Watch Progress",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                        Text(
                            text = "${(progress.fraction * 100).toInt()}% · ${progress.remainingMinutes}m remaining",
                            style = MaterialTheme.typography.labelSmall,
                            color = MarqueeGold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress.fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = CrimsonPrimary,
                        trackColor = CinemaElevated
                    )
                }
            }
        }

        // Primary CTA Buttons
        item(key = "actions") {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val resumeEp = episodes.firstOrNull { it.id == progress?.episodeId } ?: episodes.firstOrNull()
                        onPlay(resumeEp, false)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("detail_play_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val label = if (progress != null && progress.fraction > 0.02f && progress.fraction < 0.96f) {
                        "Resume Playback"
                    } else if (media.type == MediaType.SERIES && episodes.isNotEmpty()) {
                        "Play S1 E1"
                    } else {
                        "Watch Now"
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onToggleWatchlist,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (inWatchlist) MarqueeGold else CinemaBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CinemaElevated,
                            contentColor = if (inWatchlist) MarqueeGold else InkPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_watchlist_button")
                    ) {
                        Icon(if (inWatchlist) Icons.Rounded.Check else Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (inWatchlist) "Saved" else "My List", style = MaterialTheme.typography.labelLarge)
                    }

                    if (progress != null && progress.fraction > 0.02f) {
                        OutlinedButton(
                            onClick = { onPlay(episodes.firstOrNull(), true) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CinemaBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CinemaElevated,
                                contentColor = InkPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_restart_button")
                        ) {
                            Icon(Icons.Rounded.Replay, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Over", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Synopsis & Cast
        item(key = "synopsis") {
            Spacer(modifier = Modifier.height(22.dp))
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = media.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPrimary.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(14.dp))
                MetaRow("Director", media.director)
                Spacer(modifier = Modifier.height(6.dp))
                MetaRow("Cast", media.cast.joinToString(", "))
                Spacer(modifier = Modifier.height(6.dp))
                MetaRow("Genres", media.genres.joinToString(" · "))
                if (media.filePathHint.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    MetaRow("Source", media.filePathHint, mono = true)
                }
            }
        }

        // Audio & Subtitle Tracks
        item(key = "tracks") {
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(14.dp),
                color = CinemaElevated,
                border = BorderStroke(1.dp, CinemaBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = MarqueeGold, modifier = Modifier.size(18.dp))
                        Text("Audio: ${media.audioTracks.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ClosedCaption, null, tint = CrimsonPrimary, modifier = Modifier.size(18.dp))
                        val subSummary = if (subtitles.isEmpty()) "No external tracks paired" else subtitles.joinToString(" · ") { it.label }
                        Text("Subtitles: $subSummary", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
            }
        }

        // Season / Episode Selector for TV Series
        if (media.type == MediaType.SERIES && episodes.isNotEmpty()) {
            item(key = "seasons") {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeader(title = "Episodes", accentLabel = "${episodes.size} total")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(seasons) { season ->
                        GenreFilterChip(
                            label = "Season $season",
                            selected = season == selectedSeason,
                            onClick = { selectedSeason = season }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            items(seasonEpisodes, key = { it.id }) { ep ->
                EpisodeRowCard(
                    episode = ep,
                    isResumeTarget = progress?.episodeId == ep.id,
                    onClick = { onPlay(ep, false) }
                )
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CinemaElevated,
        border = BorderStroke(1.dp, CinemaBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MetaRow(label: String, value: String, mono: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = InkMuted,
            modifier = Modifier.width(68.dp)
        )
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EpisodeRowCard(
    episode: Episode,
    isResumeTarget: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("episode_row_${episode.id}"),
        shape = RoundedCornerShape(14.dp),
        color = CinemaElevated,
        border = BorderStroke(
            1.dp,
            if (isResumeTarget) CrimsonPrimary.copy(alpha = 0.7f) else CinemaBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isResumeTarget) CrimsonPrimary else CinemaOnyx,
                border = BorderStroke(1.dp, if (isResumeTarget) CrimsonPrimary else CinemaBorder),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play episode ${episode.episodeNumber}",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "E${episode.episodeNumber} · ${episode.title}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${episode.runtimeMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MarqueeGold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = episode.synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
