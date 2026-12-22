package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.annotation.DrawableRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaElevated
import com.example.ui.theme.CinemaOnyx
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MarqueeGold
import com.example.ui.theme.SignalEmerald
import com.example.ui.viewmodel.ContinueWatchingItem

@Composable
fun BrandWordmark(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = CrimsonPrimary,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.size(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "BAJAD FLIX",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = "BAJAD",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 26.sp,
                letterSpacing = 2.sp
            ),
            color = InkPrimary
        )
        Text(
            text = "FLIX",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 26.sp,
                letterSpacing = 2.sp
            ),
            color = CrimsonPrimary
        )
    }
}

@Composable
fun ServerStatusPill(
    isConnected: Boolean,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = CinemaOnyx.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isConnected) SignalEmerald.copy(alpha = 0.6f) else CinemaBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) SignalEmerald else MarqueeGold)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkPrimary
            )
        }
    }
}

@Composable
fun MediaPosterCard(
    media: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progressFraction: Float? = null
) {
    Column(
        modifier = modifier
            .width(138.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("poster_card_${media.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(CinemaElevated)
        ) {
            MediaArtworkImage(
                imageUrl = media.posterUrl,
                fallbackRes = media.posterDrawableRes(),
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle bottom atmospheric scrim with tint from media accent
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.58f to Color.Transparent,
                            1f to CinemaOnyx.copy(alpha = 0.92f)
                        )
                    )
            )
            // Top badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CinemaOnyx.copy(alpha = 0.78f)
                ) {
                    Text(
                        text = media.resolutionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (media.resolutionLabel.contains("4K")) MarqueeGold else InkPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (media.type == MediaType.SERIES) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CrimsonPrimary.copy(alpha = 0.9f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = "Series",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "SERIES",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = Color.White
                            )
                        }
                    }
                }
            }
            // Bottom rating chip
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = MarqueeGold,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "%.1f".format(media.rating),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary
                )
                Text(
                    text = "· ${media.releaseYear}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
            }
            if (progressFraction != null && progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                    color = CrimsonPrimary,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = media.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = media.genres.take(2).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ContinueWatchingCard(
    item: ContinueWatchingItem,
    onResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(248.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onResume)
            .testTag("continue_card_${item.media.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CinemaElevated,
        border = BorderStroke(1.dp, CinemaBorder.copy(alpha = 0.6f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(CinemaOnyx)
            ) {
                MediaArtworkImage(
                    imageUrl = item.media.backdropUrl ?: item.media.posterUrl,
                    fallbackRes = item.media.backdropDrawableRes(),
                    contentDescription = item.media.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.5f to CinemaOnyx.copy(alpha = 0.2f),
                                1f to CinemaOnyx.copy(alpha = 0.88f)
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = CrimsonPrimary.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume ${item.media.title}",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Text(
                    text = "${item.progress.remainingMinutes}m left",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                )
                LinearProgressIndicator(
                    progress = { item.progress.fraction },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.5.dp),
                    color = CrimsonPrimary,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = item.media.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (item.episode != null) {
                    "S${item.episode.seasonNumber} E${item.episode.episodeNumber} · ${item.episode.title}"
                } else {
                    "${(item.progress.fraction * 100).toInt()}% watched · ${item.media.codecLabel}"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    accentLabel: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CrimsonPrimary)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
        }
        if (accentLabel != null) {
            Text(
                text = accentLabel,
                style = MaterialTheme.typography.labelMedium,
                color = InkMuted
            )
        }
    }
}

@Composable
fun GenreFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("genre_chip_${label.lowercase()}"),
        shape = CircleShape,
        color = if (selected) CrimsonPrimary else CinemaElevated,
        border = BorderStroke(
            1.dp,
            if (selected) CrimsonPrimary else CinemaBorder
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = if (selected) Color.White else InkSecondary
            )
        }
    }
}

@Composable
fun MediaArtworkImage(
    imageUrl: String?,
    @DrawableRes fallbackRes: Int,
    contentDescription: String?,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    if (imageUrl.isNullOrBlank()) {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        val context = LocalContext.current
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(true)
                .placeholder(fallbackRes)
                .error(fallbackRes)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

