package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.data.model.ServerHealthState
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaElevated
import com.example.ui.theme.CinemaOnyx
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MarqueeGold
import com.example.ui.theme.SignalEmerald

@Composable
fun ProfileScreen(
    displayName: String,
    email: String,
    serverHealth: ServerHealthState,
    preferences: UserPreferences,
    cloudError: String?,
    onSignOut: () -> Unit,
    onConnectServer: (String) -> Unit,
    onScanLocalFolder: (Uri) -> Unit,
    onOpenAdmin: () -> Unit,
    onSetSubtitleLang: (String) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var serverInput by remember(serverHealth.serverUrl) { mutableStateOf(serverHealth.serverUrl) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onScanLocalFolder(uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaOnyx)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("profile_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("PROFILE & HUB", style = MaterialTheme.typography.displayMedium, color = InkPrimary)
            Text(
                "Google account cloud sync, self-hosted server link, local folder scanner, and playback defaults.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }

        // Signed-in Google Account Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CinemaElevated,
                border = BorderStroke(1.dp, CinemaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = CrimsonPrimary, modifier = Modifier.size(50.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName.ifBlank { "Google Viewer" },
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SignalEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, null, tint = SignalEmerald, modifier = Modifier.size(12.dp))
                                Text("SYNCED", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                            }
                        }
                    }

                    if (cloudError != null) {
                        Text(cloudError, style = MaterialTheme.typography.bodySmall, color = CrimsonPrimary)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOpenAdmin,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MarqueeGold, contentColor = CinemaOnyx),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_admin_button")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Catalog Studio", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CinemaBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Self-Hosted Server Connection Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CinemaElevated,
                border = BorderStroke(1.dp, CinemaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (serverHealth.isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (serverHealth.isConnected) SignalEmerald else MarqueeGold
                        )
                        Text("Self-Hosted Server", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    }
                    Text(
                        text = serverHealth.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (serverHealth.isConnected) SignalEmerald else InkSecondary
                    )
                    OutlinedTextField(
                        value = serverInput,
                        onValueChange = { serverInput = it },
                        placeholder = { Text("https://flix.yourdomain.com or http://192.168.1.20:4000", color = InkMuted) },
                        singleLine = true,
                        colors = profileFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onConnectServer(serverInput) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("connect_server_button")
                        ) {
                            Text("Test & Sync", style = MaterialTheme.typography.labelLarge)
                        }
                        if (serverInput.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    serverInput = ""
                                    onConnectServer("")
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CinemaBorder),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Zero-Permission SAF Local Folder Scanner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CinemaElevated,
                border = BorderStroke(1.dp, CinemaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.FolderOpen, null, tint = MarqueeGold)
                        Text("Local Media Scanner", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    }
                    Text(
                        "Pick a folder with MP4/MKV/WebM files. Sibling .srt and .vtt subtitle tracks are paired automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    OutlinedButton(
                        onClick = { folderPicker.launch(null) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MarqueeGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MarqueeGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("saf_scan_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Choose Media Folder", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Cloud-Synced Playback Preferences Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CinemaElevated,
                border = BorderStroke(1.dp, CinemaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Playback Defaults (Cloud Synced)", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Autoplay next episode", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                            Text("Queue next episode seamlessly for TV series.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        Switch(
                            checked = preferences.autoPlayNext,
                            onCheckedChange = onSetAutoPlayNext,
                            colors = SwitchDefaults.colors(checkedTrackColor = CrimsonPrimary)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Subtitle:", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                        listOf("en" to "English", "hi" to "Hindi", "off" to "Off").forEach { (code, label) ->
                            val selected = preferences.preferredSubtitleLang == code
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) CrimsonPrimary else CinemaOnyx,
                                border = BorderStroke(1.dp, if (selected) CrimsonPrimary else CinemaBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSetSubtitleLang(code) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) Color.White else InkSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = CinemaOnyx,
    unfocusedContainerColor = CinemaOnyx,
    focusedBorderColor = CrimsonPrimary,
    unfocusedBorderColor = CinemaBorder,
    focusedTextColor = InkPrimary,
    unfocusedTextColor = InkPrimary,
    cursorColor = CrimsonPrimary
)
