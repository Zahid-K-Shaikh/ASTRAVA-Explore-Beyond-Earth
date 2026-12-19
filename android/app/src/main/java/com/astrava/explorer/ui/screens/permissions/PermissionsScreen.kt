package com.astrava.explorer.ui.screens.permissions

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.astrava.explorer.ui.components.AstravaPrimaryButton
import com.astrava.explorer.ui.components.GlassCard
import com.astrava.explorer.ui.theme.AstravaOnTertiary
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaPrimaryContainer
import com.astrava.explorer.ui.theme.AstravaSecondary
import com.astrava.explorer.ui.theme.AstravaSecondaryContainer
import com.astrava.explorer.ui.theme.AstravaTertiary

@Composable
fun PermissionsScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(SensorManager::class.java) }
    val hasMotionSensors = remember {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }

    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        locationGranted = map.values.any { it }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "CALIBRATION",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.sp),
                    color = AstravaPrimary,
                )
                Text(
                    text = "Enable Sky Sensors",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "ASTRAVA uses your device hardware to align real-time AR star maps with your exact night sky. You can still explore without granting permissions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            PermissionCard(
                icon = Icons.Default.PhotoCamera,
                iconBg = AstravaPrimaryContainer,
                iconTint = AstravaPrimary,
                title = "Camera Access",
                badge = "Required for AR View",
                description = "Displays the live night sky behind AR constellation overlays and lets you capture snapshots.",
                granted = cameraGranted,
                onAction = { cameraLauncher.launch(Manifest.permission.CAMERA) },
            )

            PermissionCard(
                icon = Icons.Default.LocationOn,
                iconBg = AstravaSecondaryContainer,
                iconTint = AstravaSecondary,
                title = "Location Access",
                badge = "Required for Sky Map",
                description = "Calculates accurate horizon coordinates, planet rise times, and visible constellations locally.",
                granted = locationGranted,
                onAction = {
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        )
                    )
                },
            )

            PermissionCard(
                icon = Icons.Default.Explore,
                iconBg = AstravaPrimaryContainer,
                iconTint = AstravaPrimary,
                title = "Compass & Motion Sensors",
                badge = if (hasMotionSensors) "Hardware Detected" else "Fallback Mode",
                description = if (hasMotionSensors) {
                    "Your device includes orientation hardware to track azimuth and altitude smoothly."
                } else {
                    "Compass or gyroscope unavailable — ASTRAVA will enable manual touch panning in AR Sky Explorer."
                },
                granted = hasMotionSensors,
                buttonLabel = if (hasMotionSensors) "Ready" else "OK",
                onAction = { },
            )

            if (!cameraGranted || !locationGranted) {
                TextButton(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        context.startActivity(intent)
                    },
                ) {
                    Text("Open App Settings (if permanently denied)", color = AstravaPrimary)
                }
            }
        }

        Column(
            modifier = Modifier.padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AstravaPrimaryButton(text = "Continue to ASTRAVA", onClick = onContinue)
            TextButton(onClick = onContinue) {
                Text("Set Up Later", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    badge: String,
    description: String,
    granted: Boolean,
    buttonLabel: String? = null,
    onAction: () -> Unit,
) {
    GlassCard(cornerRadius = 20.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(iconBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = iconTint)
                    }
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(badge, style = MaterialTheme.typography.labelSmall, color = iconTint)
                    }
                }
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (granted) AstravaTertiary else AstravaPrimary,
                        contentColor = if (granted) AstravaOnTertiary else MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(buttonLabel ?: if (granted) "Allowed" else "Allow", style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
