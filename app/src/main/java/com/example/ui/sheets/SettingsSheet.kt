package com.example.ui.sheets

import android.os.Build
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.NumberFormatStyle
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    prefs: UserPreferences,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onFormatStyleChange: (NumberFormatStyle) -> Unit,
    onPrecisionChange: (Int) -> Unit,
    onLivePreviewChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(stringResource(R.string.action_settings), style = MaterialTheme.typography.headlineSmall)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = cs.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.badge_offline_verified),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSecondaryContainer
                    )
                }
            }

            // Theme Mode
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { m ->
                    FilterChip(
                        selected = prefs.themeMode == m,
                        onClick = { onThemeModeChange(m) },
                        label = { Text(m.label) },
                        modifier = Modifier.testTag("theme_${m.name.lowercase()}")
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsSwitchRow(
                    title = "Material You Dynamic Color",
                    subtitle = "Adapt colors to your wallpaper",
                    checked = prefs.dynamicColor,
                    onCheckedChange = onDynamicColorChange
                )
            }

            HorizontalDivider()

            // Number Formatting
            Text("Number Grouping & Decimals", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberFormatStyle.entries.forEach { style ->
                    FilterChip(
                        selected = prefs.numberFormatStyle == style,
                        onClick = { onFormatStyleChange(style) },
                        label = { Text("${style.label} (${style.example})") },
                        modifier = Modifier.testTag("format_${style.name.lowercase()}")
                    )
                }
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Max Decimal Precision", style = MaterialTheme.typography.bodyLarge)
                    Text("${prefs.decimalPrecision} digits", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                }
                Slider(
                    value = prefs.decimalPrecision.toFloat(),
                    onValueChange = { onPrecisionChange(it.toInt()) },
                    valueRange = 2f..14f,
                    steps = 11
                )
            }

            HorizontalDivider()

            SettingsSwitchRow(
                title = "Live Result Preview",
                subtitle = "Evaluate expression continuously while typing",
                checked = prefs.showLivePreview,
                onCheckedChange = onLivePreviewChange
            )
            SettingsSwitchRow(
                title = "Tactile Haptic Feedback",
                subtitle = "Subtle vibration on key taps",
                checked = prefs.hapticsEnabled,
                onCheckedChange = onHapticsChange
            )
            SettingsSwitchRow(
                title = "Key Click Sound",
                subtitle = "Quiet mechanical audio tick",
                checked = prefs.soundEnabled,
                onCheckedChange = onSoundChange
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
