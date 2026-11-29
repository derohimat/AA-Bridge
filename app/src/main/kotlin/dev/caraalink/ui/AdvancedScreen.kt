package dev.caraalink.ui

import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.caraalink.R
import dev.caraalink.aa.AaReconnectBus
import dev.caraalink.aa.AaServiceDiscovery
import dev.caraalink.debug.DebugMenu
import dev.caraalink.settings.AppSettings
import dev.caraalink.ui.theme.Dash

/**
 * Android Auto has no mid-session resolution or density change, so a changed video setting only reaches
 * a running session through a full reconnect, which [AaReconnectBus] performs.
 */
internal val VIDEO_SETTING_KEYS = setOf(
    "car_orientation", "video_resolution_mode", "video_resolution_custom_width",
    "video_resolution_custom_height", "video_frame_rate", "video_dpi_auto", "video_dpi_manual",
    "aa_auto_crop", "video_downscale_720p",
)

/** Video, Android Auto and troubleshooting settings. The Debug section exists only in debug builds. */
@Composable
fun AdvancedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { AppSettings.prefs(context) }
    // Bumped on every write, so rows re-read their values and the density summary updates.
    var version by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            version++
            if (key in VIDEO_SETTING_KEYS) {
                AaReconnectBus.onVideoSettingsChanged?.let { reconnect ->
                    Toast.makeText(context, R.string.adv_reconnecting, Toast.LENGTH_SHORT).show()
                    reconnect()
                }
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val density = remember(version) { runCatching { AaServiceDiscovery.configFromSettings(context).density }.getOrNull() }
    val densityNote = density?.let { stringResource(R.string.adv_dpi_current, it) }

    // Reading through these in this scope ties every row to [version], so each write redraws the screen.
    fun bool(key: String, default: Boolean) = version.let { prefs.getBoolean(key, default) }
    fun str(key: String, default: String?) = version.let { prefs.getString(key, default) }
    fun setBool(key: String) = { value: Boolean -> prefs.edit().putBoolean(key, value).apply() }
    fun setStr(key: String) = { value: String? -> prefs.edit().apply { if (value.isNullOrEmpty()) remove(key) else putString(key, value) }.apply() }

    @Composable
    fun Choice(key: String, default: String, title: Int, entries: Int, values: Int) =
        ChoiceRow(stringResource(title), stringArrayResource(entries), stringArrayResource(values), str(key, default) ?: default, setStr(key))

    @Composable
    fun Number(key: String, default: String?, title: Int, summary: String? = null) =
        NumberRow(stringResource(title), str(key, default), summary, setStr(key))

    @Composable
    fun Toggle(key: String, default: Boolean, title: Int, summary: String?) =
        SwitchRow(stringResource(title), summary, bool(key, default), setBool(key))

    SubScreen(stringResource(R.string.settings_advanced), onBack) {
        DashGroup(stringResource(R.string.adv_section_video)) {
            Choice("car_orientation", "auto", R.string.adv_orientation, R.array.car_orientation_entries, R.array.car_orientation_values)
            Choice("video_resolution_mode", "auto", R.string.adv_resolution, R.array.resolution_mode_entries, R.array.resolution_mode_values)
            if (str("video_resolution_mode", "auto") == "custom") {
                Number("video_resolution_custom_width", null, R.string.adv_custom_width)
                Number("video_resolution_custom_height", null, R.string.adv_custom_height)
            }
            Toggle("video_downscale_720p", true, R.string.adv_downscale, stringResource(R.string.adv_downscale_summary))
            Choice("video_frame_rate", "30", R.string.adv_frame_rate, R.array.frame_rate_entries, R.array.frame_rate_values)
            Number("video_bitrate_kbps", "6000", R.string.adv_bitrate, stringResource(R.string.adv_bitrate_summary))
            Toggle("video_dpi_auto", true, R.string.adv_dpi_auto, densityNote)
            if (!bool("video_dpi_auto", true)) Number("video_dpi_manual", "160", R.string.adv_dpi_manual, densityNote)
        }
        DashGroup(stringResource(R.string.adv_section_aa)) {
            Choice("aa_fill_mode", "fit", R.string.adv_fill, R.array.aa_fill_mode_entries, R.array.aa_fill_mode_values)
            Toggle("aa_auto_crop", true, R.string.adv_auto_crop, stringResource(R.string.adv_auto_crop_summary))
            Choice("aa_audio_route", "phone_direct", R.string.adv_audio_route, R.array.aa_audio_route_entries, R.array.aa_audio_route_values)
        }
        DashGroup(stringResource(R.string.adv_section_troubleshooting)) {
            Toggle("auto_save_crash_log", true, R.string.adv_crash_log, stringResource(R.string.adv_crash_log_summary))
        }
        if (DebugMenu.available) {
            // Debug builds only, so English is fine here.
            DashGroup("Debug") {
                SwitchRow("Protocol sniffer", "Log every CarbitLink and Android Auto control message with a hex preview (noisy).",
                    bool("debug_verbose_logging", false), setBool("debug_verbose_logging"))
                SwitchRow("Debug overlay", "Show fps, bitrate and drops over Android Auto on the car screen and in Car Preview.",
                    bool("debug_overlay", false), setBool("debug_overlay"))
                SettingRow("Developer tools", "Logs and Car Preview") { DebugMenu.openDeveloperTools(context) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingRow(title: String, summary: String?, modifier: Modifier, trailing: (@Composable () -> Unit)? = null) {
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge) },
        supportingContent = summary?.let { { Text(it, color = Dash.Muted) } },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier,
    )
}

@Composable
private fun SettingRow(title: String, summary: String?, onClick: () -> Unit) =
    SettingRow(title, summary, Modifier.clickable(role = Role.Button, onClick = onClick))

@Composable
private fun SwitchRow(title: String, summary: String?, checked: Boolean, onChange: (Boolean) -> Unit) = SettingRow(
    title,
    summary,
    Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
    trailing = { Switch(checked = checked, onCheckedChange = null) },
)

/** A single-choice setting; the current choice is the supporting text, the list opens in a dialog. */
@Composable
private fun ChoiceRow(title: String, entries: Array<String>, values: Array<String>, current: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingRow(title, entries.getOrNull(values.indexOf(current)) ?: current) { open = true }
    if (!open) return
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup()) {
                values.forEachIndexed { i, value ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = value == current, role = Role.RadioButton) {
                                onPick(value)
                                open = false
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == current, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(entries.getOrElse(i) { value }, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

/** A whole-number setting, stored as a string as the old preference screen did. Empty clears it. */
@Composable
private fun NumberRow(title: String, current: String?, summary: String?, onSave: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val shown = listOfNotNull(current?.takeIf { it.isNotBlank() } ?: stringResource(R.string.adv_not_set), summary).joinToString("\n")
    SettingRow(title, shown) { open = true }
    if (!open) return
    var text by remember { mutableStateOf(current.orEmpty()) }
    val valid = text.isEmpty() || (text.toIntOrNull() ?: 0) > 0
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit).take(6) },
                singleLine = true,
                isError = !valid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(text)
                open = false
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
