package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.AppSettings
import com.example.core.PreferenceStore
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import com.example.ui.brand.SuiiSplashLogo
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppSettings,
    preferenceStore: PreferenceStore,
    onBack: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onMessage: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }

    fun updateSettings(block: (AppSettings) -> AppSettings) {
        scope.launch { preferenceStore.update(block) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("settings_screen")
    ) {
        SubPageTopBar(title = "Suii Tube Settings", onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "set_brand") {
                Surface(color = palette.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    SuiiSplashLogo(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp))
                }
            }

            // Appearance
            item(key = "set_appearance") {
                SettingsGroupCard(title = "Appearance") {
                    Text("Theme Mode", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            Surface(
                                onClick = { updateSettings { it.copy(themeMode = mode) } },
                                color = if (selected) Color.White else palette.surfaceElevated,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                    color = if (selected) Color.Black else palette.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsToggleRow(
                        title = "Haptic feedback",
                        subtitle = "Tactile feedback on gestures and likes",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(hapticsEnabled = c) } }
                    )
                }
            }

            // Playback
            item(key = "set_playback") {
                SettingsGroupCard(title = "Playback & Player") {
                    Text("Preferred Stream Quality", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(2160, 1440, 1080, 720, 480, 360)) { h ->
                            val active = settings.preferredQualityHeight == h
                            Surface(
                                onClick = { updateSettings { it.copy(preferredQualityHeight = h) } },
                                color = if (active) Color.White else palette.surfaceElevated,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${h}p",
                                    color = if (active) Color.Black else palette.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Autoplay next video",
                        subtitle = "Automatically play related/queue item when video ends",
                        checked = settings.autoplayEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(autoplayEnabled = c) } }
                    )
                    SettingsToggleRow(
                        title = "Background audio playback",
                        subtitle = "Keep audio playing when Suii Tube goes to background",
                        checked = settings.backgroundPlaybackEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(backgroundPlaybackEnabled = c) } }
                    )
                    SettingsToggleRow(
                        title = "Auto-enter Picture-in-Picture",
                        subtitle = "Enter system PiP when pressing Home while watching",
                        checked = settings.autoPipEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(autoPipEnabled = c) } }
                    )
                    SettingsToggleRow(
                        title = "Remember playback position",
                        subtitle = "Save and resume watch progress automatically",
                        checked = settings.rememberPlaybackPosition,
                        onCheckedChange = { c -> updateSettings { it.copy(rememberPlaybackPosition = c) } }
                    )
                    SettingsToggleRow(
                        title = "Remember playback speed",
                        subtitle = "Apply selected playback speed to new videos",
                        checked = settings.rememberPlaybackSpeed,
                        onCheckedChange = { c -> updateSettings { it.copy(rememberPlaybackSpeed = c) } }
                    )
                }
            }

            // Gestures
            item(key = "set_gestures") {
                SettingsGroupCard(title = "Gestures") {
                    Text("Double-tap seek step: ${settings.gesturesDoubleTapSeekSec}s", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20).forEach { sec ->
                            val active = settings.gesturesDoubleTapSeekSec == sec
                            Surface(
                                onClick = { updateSettings { it.copy(gesturesDoubleTapSeekSec = sec) } },
                                color = if (active) Color.White else palette.surfaceElevated,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${sec}s",
                                    color = if (active) Color.Black else palette.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsToggleRow(
                        title = "Swipe-to-seek & double-tap seek",
                        checked = settings.gesturesSeekEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(gesturesSeekEnabled = c) } }
                    )
                    SettingsToggleRow(
                        title = "Landscape brightness & volume drags",
                        checked = settings.gesturesBrightnessVolumeEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(gesturesBrightnessVolumeEnabled = c) } }
                    )
                    SettingsToggleRow(
                        title = "Pinch-to-zoom video canvas",
                        checked = settings.gesturesPinchZoomEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(gesturesPinchZoomEnabled = c) } }
                    )
                }
            }

            // SponsorBlock & DeArrow
            item(key = "set_sb") {
                SettingsGroupCard(title = "SponsorBlock & DeArrow") {
                    SettingsToggleRow(
                        title = "SponsorBlock auto-skip",
                        subtitle = "Skip sponsor reads, intros, and outros automatically",
                        checked = settings.sponsorBlockEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(sponsorBlockEnabled = c) } }
                    )
                    SettingsToggleRow(
                        title = "DeArrow anti-clickbait titles",
                        subtitle = "Replace sensational titles when crowdsourced entries exist",
                        checked = settings.deArrowEnabled,
                        onCheckedChange = { c -> updateSettings { it.copy(deArrowEnabled = c, deArrowTitles = c) } }
                    )
                }
            }

            // Downloads & Privacy
            item(key = "set_priv") {
                SettingsGroupCard(title = "Downloads & Privacy") {
                    SettingsToggleRow(
                        title = "Download over Wi-Fi only",
                        subtitle = "Pause WorkManager downloads on metered mobile networks",
                        checked = settings.downloadWifiOnly,
                        onCheckedChange = { c -> updateSettings { it.copy(downloadWifiOnly = c) } }
                    )
                    SettingsToggleRow(
                        title = "Private browsing (Incognito)",
                        subtitle = "Pause watch & search history and isolate account session",
                        checked = settings.privateBrowsing,
                        onCheckedChange = { c -> updateSettings { it.copy(privateBrowsing = c) } }
                    )
                    SettingsToggleRow(
                        title = "Hide Shorts from Home feed",
                        subtitle = "Hide Shorts shelves inside the Home and Subscriptions feeds",
                        checked = settings.hideShorts,
                        onCheckedChange = { c -> updateSettings { it.copy(hideShorts = c) } }
                    )
                }
            }

            // Backup & Diagnostics
            item(key = "set_sys") {
                SettingsGroupCard(title = "Backup, Diagnostics & About") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val jsonStr = preferenceStore.exportJson()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Suii Tube Settings JSON", jsonStr))
                                    onMessage("Settings JSON copied to clipboard")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated, contentColor = palette.textPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Export JSON", fontSize = 13.sp) }

                        Button(
                            onClick = { showImportDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated, contentColor = palette.textPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Import JSON", fontSize = 13.sp) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenDiagnostics,
                        colors = ButtonDefaults.buttonColors(containerColor = FlowColors.BlueAccent, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Playback Telemetry & Diagnostics", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Suii Tube v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(48.dp)) }
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = FlowColors.SheetBackground,
            title = { Text("Restore Settings JSON", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    placeholder = { Text("Paste exported JSON here", color = FlowColors.TextSecondary) },
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        preferenceStore.importJson(jsonInput)
                            .onSuccess {
                                showImportDialog = false
                                onMessage("Settings restored")
                            }
                            .onFailure { onMessage("Invalid JSON format") }
                    }
                }) { Text("Import", color = FlowColors.BlueAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel", color = FlowColors.TextSecondary) }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalAppPalette.current
    Surface(color = palette.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = palette.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = palette.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = palette.textSecondary, fontSize = 12.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = FlowColors.BlueAccent
            )
        )
    }
}

@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    val events by DiagnosticRecorder.events.collectAsState()
    val telemetry by DiagnosticRecorder.playbackTelemetry.collectAsState()
    val failures by DiagnosticRecorder.failures.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("diagnostics_screen")
    ) {
        SubPageTopBar(
            title = "Diagnostics & Telemetry",
            onBack = onBack,
            trailing = {
                Row {
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Suii Diagnostics", DiagnosticRecorder.exportArchiveJson()))
                        onMessage("Logs copied")
                    }) { Text("Copy", color = palette.accentBlue) }
                    TextButton(onClick = { DiagnosticRecorder.clear() }) {
                        Text("Clear", color = Color(0xFFFCA5A5))
                    }
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "diag_telemetry") {
                Surface(color = palette.surface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Live Playback Telemetry", color = palette.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (telemetry.videoId.isBlank()) "Idle — start any video to inspect live Media3 metrics"
                            else "Video: ${telemetry.title}\nClient: ${telemetry.activeClient} • ${telemetry.streamType}\nResolution: ${telemetry.videoResolution}\nCodecs: ${telemetry.videoCodec} / ${telemetry.audioCodec}\nBuffered: ${telemetry.bufferedMs} ms",
                            color = palette.textPrimary,
                            fontSize = 12.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            if (failures.isNotEmpty()) {
                item(key = "diag_fail_hdr") {
                    Text("Playback Failures (${failures.size})", color = Color(0xFFFCA5A5), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                items(failures) { f ->
                    Surface(color = palette.surface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("${f.videoId} (${f.client ?: "unknown"})", color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(f.reason, color = Color(0xFFFCA5A5), fontSize = 12.sp)
                        }
                    }
                }
            }

            item(key = "diag_events_hdr") {
                Text("Recent Events (${events.size})", color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            items(events) { ev ->
                val levelCol = when (ev.level) {
                    DiagnosticEvent.Level.ERROR -> Color(0xFFFCA5A5)
                    DiagnosticEvent.Level.WARN -> Color(0xFFFDE047)
                    DiagnosticEvent.Level.INFO -> palette.accentBlue
                    DiagnosticEvent.Level.DEBUG -> palette.textSecondary
                }
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text("[${ev.level}] ${ev.area}", color = levelCol, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(ev.message, color = palette.textPrimary, fontSize = 12.5.sp)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
