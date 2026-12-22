package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.ServerHealthState
import com.example.data.model.WatchProgress
import com.example.ui.components.BrandWordmark
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.GenreFilterChip
import com.example.ui.components.MediaArtworkImage
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServerStatusPill
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaOnyx
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MarqueeGold
import com.example.ui.viewmodel.ContinueWatchingItem

@Composable
fun HomeScreen(
    mediaItems: List<MediaItem>,
    continueWatching: List<ContinueWatchingItem>,
    progressList: List<WatchProgress>,
    watchlistIds: Set<String>,
    genres: List<String>,
    selectedGenre: String,
    serverHealth: ServerHealthState,
    tmdbLive: Boolean,
    isTmdbLoading: Boolean,
    onSelectGenre: (String) -> Unit,
    onOpenDetail: (String) -> Unit,
    onPlayMedia: (MediaItem, String?) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val featured = remember(mediaItems) {
        mediaItems.firstOrNull { it.isFeatured } ?: mediaItems.firstOrNull()
    }
    var trailerActive by remember { mutableStateOf(false) }

    val filtered = remember(mediaItems, selectedGenre) {
        if (selectedGenre == "All") mediaItems
        else mediaItems.filter { item -> item.genres.any { it.equals(selectedGenre, ignoreCase = true) } }
    }
    val trendingMovies = remember(filtered) {
        filtered.filter { it.type == MediaType.MOVIE }
    }
    val tvSeries = remember(filtered) {
        filtered.filter { it.type == MediaType.SERIES }
    }
    val progressByMedia = remember(progressList) {
        progressList.associateBy { it.mediaId }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaOnyx)
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Full-bleed Hero Banner
        if (featured != null) {
            item(key = "hero") {
                HeroBanner(
                    media = featured,
                    inWatchlist = watchlistIds.contains(featured.id),
                    resumeProgress = progressByMedia[featured.id],
                    serverHealth = serverHealth,
                    tmdbLive = tmdbLive,
                    isTmdbLoading = isTmdbLoading,
                    trailerActive = trailerActive,
                    onToggleTrailer = { trailerActive = !trailerActive },
                    onPlay = {
                        trailerActive = false
                        onPlayMedia(featured, progressByMedia[featured.id]?.episodeId)
                    },
                    onToggleWatchlist = { onToggleWatchlist(featured.id) },
                    onOpenDetail = {
                        trailerActive = false
                        onOpenDetail(featured.id)
                    }
                )
            }
        }

        // Genre Filter Bar
        item(key = "genres") {
            Spacer(modifier = Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(genres) { genre ->
                    GenreFilterChip(
                        label = genre,
                        selected = genre == selectedGenre,
                        onClick = { onSelectGenre(genre) }
                    )
                }
            }
        }

        // Continue Watching Row
        if (continueWatching.isNotEmpty() && selectedGenre == "All") {
            item(key = "continue") {
                Spacer(modifier = Modifier.height(24.dp))
                SectionHeader(
                    title = "Continue Watching",
                    accentLabel = "${continueWatching.size} active"
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(continueWatching, key = { it.media.id }) { cw ->
                        ContinueWatchingCard(
                            item = cw,
                            onResume = {
                                trailerActive = false
                                onPlayMedia(cw.media, cw.episode?.id)
                            }
                        )
                    }
                }
            }
        }

        // Trending Movies Carousel
        if (trendingMovies.isNotEmpty()) {
            item(key = "movies") {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeader(
                    title = "Trending Movies",
                    accentLabel = "${trendingMovies.size} titles"
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(trendingMovies, key = { "mov_${it.id}" }) { movie ->
                        MediaPosterCard(
                            media = movie,
                            progressFraction = progressByMedia[movie.id]?.fraction,
                            onClick = {
                                trailerActive = false
                                onOpenDetail(movie.id)
                            }
                        )
                    }
                }
            }
        }

        // TV Series Carousel
        if (tvSeries.isNotEmpty()) {
            item(key = "series") {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeader(
                    title = "TV Series",
                    accentLabel = "Multi-season"
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(tvSeries, key = { "ser_${it.id}" }) { show ->
                        MediaPosterCard(
                            media = show,
                            progressFraction = progressByMedia[show.id]?.fraction,
                            onClick = {
                                trailerActive = false
                                onOpenDetail(show.id)
                            }
                        )
                    }
                }
            }
        }

        // Full Library spotlight row when genre filter active or user scrolls down
        if (filtered.isNotEmpty()) {
            item(key = "library") {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeader(
                    title = if (selectedGenre == "All") "All Library" else "$selectedGenre Picks",
                    accentLabel = "${filtered.size}"
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { "lib_${it.id}" }) { item ->
                        MediaPosterCard(
                            media = item,
                            progressFraction = progressByMedia[item.id]?.fraction,
                            onClick = {
                                trailerActive = false
                                onOpenDetail(item.id)
                            }
                        )
                    }
                }
            }
        }

        if (tmdbLive) {
            item(key = "tmdb_attribution") {
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "Movie & TV posters and metadata provided by TMDB.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroBanner(
    media: MediaItem,
    inWatchlist: Boolean,
    resumeProgress: WatchProgress?,
    serverHealth: ServerHealthState,
    tmdbLive: Boolean,
    isTmdbLoading: Boolean,
    trailerActive: Boolean,
    onToggleTrailer: () -> Unit,
    onPlay: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(500.dp)
    ) {
        // Key art or inline trailer preview
        MediaArtworkImage(
            imageUrl = media.backdropUrl ?: media.posterUrl,
            fallbackRes = media.backdropDrawableRes(),
            contentDescription = media.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visible = trailerActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            InlineTrailerPreview(url = media.trailerUrl)
        }

        // Top & bottom cinema gradients
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to CinemaOnyx.copy(alpha = 0.78f),
                        0.26f to Color.Transparent,
                        0.55f to CinemaOnyx.copy(alpha = 0.35f),
                        0.82f to CinemaOnyx.copy(alpha = 0.88f),
                        1f to CinemaOnyx
                    )
                )
        )

        // Top Masthead Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandWordmark()
            val statusLabel = when {
                serverHealth.isConnected -> "SERVER LIVE"
                tmdbLive -> "TMDB LIVE"
                isTmdbLoading -> "SYNCING TMDB"
                else -> "LOCAL"
            }
            ServerStatusPill(
                isConnected = serverHealth.isConnected || tmdbLive,
                label = statusLabel
            )
        }

        // Hero Overlay Content
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CrimsonPrimary
                ) {
                    Text(
                        text = if (trailerActive) "PREVIEWING TRAILER" else "FEATURED PREMIERE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CinemaOnyx.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, CinemaBorder)
                ) {
                    Text(
                        text = media.resolutionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MarqueeGold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MarqueeGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "%.1f".format(media.rating),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = media.title,
                style = MaterialTheme.typography.displayLarge,
                color = InkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpenDetail)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${media.releaseYear} · ${media.runtimeMinutes}m · ${media.maturityRating} · ${media.genres.joinToString(" · ")}",
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = media.synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = InkPrimary.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Hero Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_play_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (resumeProgress != null && resumeProgress.fraction > 0.02f) "Resume" else "Play",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onToggleTrailer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, InkPrimary.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CinemaOnyx.copy(alpha = 0.55f),
                        contentColor = InkPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_trailer_toggle")
                ) {
                    Icon(
                        imageVector = if (trailerActive) Icons.Rounded.Stop else Icons.Rounded.Movie,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (trailerActive) "Stop" else "Trailer",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = CinemaOnyx.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, CinemaBorder)
                ) {
                    IconButton(
                        onClick = onToggleWatchlist,
                        modifier = Modifier.testTag("hero_watchlist_button")
                    ) {
                        Icon(
                            imageVector = if (inWatchlist) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = if (inWatchlist) "In My List" else "Add to My List",
                            tint = if (inWatchlist) MarqueeGold else InkPrimary
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = CinemaOnyx.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, CinemaBorder)
                ) {
                    IconButton(
                        onClick = onOpenDetail,
                        modifier = Modifier.testTag("hero_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Title details",
                            tint = InkPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineTrailerPreview(url: String) {
    val context = LocalContext.current
    val exoPlayer = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(Media3Item.fromUri(url))
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
