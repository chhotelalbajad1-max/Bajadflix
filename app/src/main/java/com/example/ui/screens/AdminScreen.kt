package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminDashboardStats
import com.example.data.model.LibraryScanLog
import com.example.data.model.MediaItem
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaElevated
import com.example.ui.theme.CinemaOnyx
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MarqueeGold
import com.example.ui.theme.SignalEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    stats: AdminDashboardStats,
    mediaItems: List<MediaItem>,
    scanLogs: List<LibraryScanLog>,
    isScanning: Boolean,
    onBack: () -> Unit,
    onRescanLibrary: () -> Unit,
    onToggleVisibility: (MediaItem) -> Unit,
    onUpdateMetadata: (id: String, title: String, synopsis: String, year: Int, rating: Double, genresCsv: String, featured: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var editingItem by remember { mutableStateOf<MediaItem?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaOnyx)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("admin_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = InkPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("ADMIN CONSOLE", style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                Text("Catalog curation, visibility toggles & library rescan", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stats Grid
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile("MOVIES", stats.totalMovies.toString(), InkPrimary, Modifier.weight(1f))
                    StatTile("SERIES", stats.totalSeries.toString(), MarqueeGold, Modifier.weight(1f))
                    StatTile("SUBS", stats.totalSubtitles.toString(), SignalEmerald, Modifier.weight(1f))
                    StatTile("HIDDEN", stats.hiddenCount.toString(), CrimsonPrimary, Modifier.weight(1f))
                }
            }

            // Library Rescan Action
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CinemaElevated,
                    border = BorderStroke(1.dp, CinemaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRescanLibrary,
                            enabled = !isScanning,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_rescan_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isScanning) "Scanning Library…" else "Rescan Media Library", style = MaterialTheme.typography.labelLarge)
                        }

                        if (scanLogs.isNotEmpty()) {
                            Text(
                                text = scanLogs.first().message,
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalEmerald
                            )
                        }
                    }
                }
            }

            // CLI Admin Bootstrap Note
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CinemaElevated,
                    border = BorderStroke(1.dp, MarqueeGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Terminal, null, tint = MarqueeGold, modifier = Modifier.size(20.dp))
                        Column {
                            Text("CLI-Only Server Admin Bootstrap", style = MaterialTheme.typography.titleSmall, color = MarqueeGold)
                            Text(
                                "node scripts/cli-admin.js create --email admin@local --name \"Admin\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("CATALOG ITEMS (${mediaItems.size})", style = MaterialTheme.typography.labelMedium, color = InkMuted)
            }

            items(mediaItems, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CinemaElevated,
                    border = BorderStroke(1.dp, if (item.isVisible) CinemaBorder else CrimsonPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (item.isVisible) InkPrimary else InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.isFeatured) {
                                    Text("HERO", style = MaterialTheme.typography.labelSmall, color = MarqueeGold)
                                }
                            }
                            Text(
                                text = "${item.type.name} · ${item.releaseYear} · ★ %.1f · ${item.sourceKind}".format(item.rating),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                        IconButton(
                            onClick = { onToggleVisibility(item) },
                            modifier = Modifier.testTag("admin_vis_${item.id}")
                        ) {
                            Icon(
                                imageVector = if (item.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (item.isVisible) "Hide title" else "Show title",
                                tint = if (item.isVisible) SignalEmerald else CrimsonPrimary
                            )
                        }
                        IconButton(
                            onClick = { editingItem = item },
                            modifier = Modifier.testTag("admin_edit_${item.id}")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit metadata", tint = InkPrimary)
                        }
                    }
                }
            }
        }
    }

    val target = editingItem
    if (target != null) {
        var title by remember(target) { mutableStateOf(target.title) }
        var synopsis by remember(target) { mutableStateOf(target.synopsis) }
        var yearText by remember(target) { mutableStateOf(target.releaseYear.toString()) }
        var ratingText by remember(target) { mutableStateOf(target.rating.toString()) }
        var genresCsv by remember(target) { mutableStateOf(target.genres.joinToString(", ")) }
        var featured by remember(target) { mutableStateOf(target.isFeatured) }

        ModalBottomSheet(
            onDismissRequest = { editingItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CinemaElevated,
            contentColor = InkPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("EDIT METADATA", style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = yearText, onValueChange = { yearText = it }, label = { Text("Year") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ratingText, onValueChange = { ratingText = it }, label = { Text("Rating") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = genresCsv, onValueChange = { genresCsv = it }, label = { Text("Genres (comma-separated)") }, singleLine = true, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = synopsis, onValueChange = { synopsis = it }, label = { Text("Synopsis") }, minLines = 3, maxLines = 4, colors = adminFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Featured on Home Hero", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    Switch(checked = featured, onCheckedChange = { featured = it }, colors = SwitchDefaults.colors(checkedTrackColor = MarqueeGold))
                }
                Button(
                    onClick = {
                        onUpdateMetadata(
                            target.id,
                            title,
                            synopsis,
                            yearText.toIntOrNull() ?: target.releaseYear,
                            ratingText.toDoubleOrNull() ?: target.rating,
                            genresCsv,
                            featured
                        )
                        editingItem = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Save Changes", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CinemaElevated,
        border = BorderStroke(1.dp, CinemaBorder)
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineLarge, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
        }
    }
}

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CinemaOnyx,
    unfocusedContainerColor = CinemaOnyx,
    focusedBorderColor = CrimsonPrimary,
    unfocusedBorderColor = CinemaBorder,
    focusedTextColor = InkPrimary,
    unfocusedTextColor = InkPrimary,
    cursorColor = CrimsonPrimary
)
