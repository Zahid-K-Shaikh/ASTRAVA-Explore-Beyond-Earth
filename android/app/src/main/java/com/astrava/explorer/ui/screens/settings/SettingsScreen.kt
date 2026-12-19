package com.astrava.explorer.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astrava.explorer.core.storage.AstravaPrefsState
import com.astrava.explorer.core.storage.UserPreferences
import com.astrava.explorer.ui.components.AstravaTopBar
import com.astrava.explorer.ui.components.GlassCard
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutline
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaSecondary
import com.astrava.explorer.ui.theme.AstravaSurfaceLow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: UserPreferences,
) : ViewModel() {
    val state: StateFlow<AstravaPrefsState> = prefs.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AstravaPrefsState())

    fun toggleNightVision(v: Boolean) = viewModelScope.launch { prefs.setNightVision(v) }
    fun toggleEventAlerts(v: Boolean) = viewModelScope.launch { prefs.setEventAlerts(v) }
    fun cycleUnits() = viewModelScope.launch {
        val next = if (state.value.measurementUnits.startsWith("Metric")) "Imperial (mi / AU)" else "Metric (km / AU)"
        prefs.setUnits(next)
    }
    fun setManualLocation(lat: Double, lon: Double, label: String) = viewModelScope.launch {
        prefs.setManualLocation(lat, lon, label)
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var showLocationDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        AstravaTopBar(title = "Settings", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SectionTitle("PREFERENCES")
            GlassCard(cornerRadius = 20.dp) {
                Column {
                    SwitchSettingRow(Icons.Default.DarkMode, "Night Vision Red Theme", state.nightVisionEnabled, viewModel::toggleNightVision)
                    HorizontalDivider(color = AstravaOutlineVariant)
                    SwitchSettingRow(Icons.Default.Notifications, "Celestial Event Alerts", state.eventAlertsEnabled, viewModel::toggleEventAlerts)
                    HorizontalDivider(color = AstravaOutlineVariant)
                    InfoSettingRow(Icons.Default.Straighten, "Measurement Units", state.measurementUnits, onClick = viewModel::cycleUnits)
                    HorizontalDivider(color = AstravaOutlineVariant)
                    InfoSettingRow(Icons.Default.Language, "Language", state.language, onClick = {})
                }
            }

            SectionTitle("SENSORS & HARDWARE")
            GlassCard(cornerRadius = 20.dp) {
                Column {
                    NavSettingRow(Icons.Default.LocationOn, "Manual / GPS Location", onClick = { showLocationDialog = true })
                    HorizontalDivider(color = AstravaOutlineVariant)
                    NavSettingRow(Icons.Default.PhotoCamera, "Camera & AR Permissions", onClick = onOpenPermissions)
                }
            }

            SectionTitle("ABOUT")
            GlassCard(cornerRadius = 20.dp) {
                Column {
                    InfoSettingRow(null, "Privacy Policy", "Local-first", onClick = {})
                    HorizontalDivider(color = AstravaOutlineVariant)
                    InfoSettingRow(null, "About ASTRAVA", "v2.4.0", onClick = {})
                }
            }
        }
    }

    if (showLocationDialog) {
        var latStr by remember { mutableStateOf(state.manualLat?.toString() ?: "37.7749") }
        var lonStr by remember { mutableStateOf(state.manualLon?.toString() ?: "-122.4194") }
        var labelStr by remember { mutableStateOf(state.manualLocationLabel ?: "Custom Observatory") }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            containerColor = AstravaSurfaceLow,
            title = { Text("Set Manual Location") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = labelStr, onValueChange = { labelStr = it }, label = { Text("Location Name") }, singleLine = true)
                    OutlinedTextField(value = latStr, onValueChange = { latStr = it }, label = { Text("Latitude (-90 to 90)") }, singleLine = true)
                    OutlinedTextField(value = lonStr, onValueChange = { lonStr = it }, label = { Text("Longitude (-180 to 180)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val lat = latStr.toDoubleOrNull()?.coerceIn(-90.0, 90.0) ?: 37.7749
                        val lon = lonStr.toDoubleOrNull()?.coerceIn(-180.0, 180.0) ?: -122.4194
                        viewModel.setManualLocation(lat, lon, labelStr.ifBlank { "Custom" })
                        showLocationDialog = false
                    },
                ) { Text("Save", color = AstravaPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = AstravaPrimary)
}

@Composable
private fun SwitchSettingRow(icon: ImageVector, label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (label.contains("Event")) AstravaSecondary else AstravaPrimary)
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = AstravaPrimary),
        )
    }
}

@Composable
private fun InfoSettingRow(icon: ImageVector?, label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) Icon(icon, contentDescription = null, tint = AstravaPrimary)
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(value, style = AstravaMonoStyle, color = AstravaPrimary)
    }
}

@Composable
private fun NavSettingRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = AstravaPrimary)
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AstravaOutline)
    }
}
