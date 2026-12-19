package com.astrava.explorer.ui.screens.ar

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled._3dRotation
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.drawToBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astrava.explorer.R
import com.astrava.explorer.core.astronomy.LocalAstronomyEngine
import com.astrava.explorer.core.astronomy.SkyObjectPosition
import com.astrava.explorer.core.astronomy.StarCatalogData
import com.astrava.explorer.core.sensor.CompassAccuracy
import com.astrava.explorer.core.sensor.LocationProvider
import com.astrava.explorer.core.sensor.ObserverLocation
import com.astrava.explorer.core.sensor.SkyOrientation
import com.astrava.explorer.core.sensor.SkyOrientationTracker
import com.astrava.explorer.core.storage.UserPreferences
import com.astrava.explorer.core.util.Formatters
import com.astrava.explorer.data.repository.AstronomyRepository
import com.astrava.explorer.data.repository.FavoritesRepository
import com.astrava.explorer.ui.components.AstravaCircleIconButton
import com.astrava.explorer.ui.theme.AstravaError
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaSecondary
import com.astrava.explorer.ui.theme.AstravaSecondaryContainer
import com.astrava.explorer.ui.theme.AstravaSurfaceLow
import com.astrava.explorer.ui.theme.AstravaTertiary
import com.astrava.explorer.ui.theme.NightVisionPrimary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt

data class ArSkyUiState(
    val objects: List<SkyObjectPosition> = emptyList(),
    val location: ObserverLocation = ObserverLocation(37.7749, -122.4194, "San Francisco (Default)", false),
    val selectedObject: SkyObjectPosition? = null,
    val sourceLabel: String = "Local Meeus Ephemeris",
    val isOffline: Boolean = false,
)

@HiltViewModel
class ArSkyViewModel @Inject constructor(
    private val astronomyRepository: AstronomyRepository,
    private val favoritesRepository: FavoritesRepository,
    private val locationProvider: LocationProvider,
    val orientationTracker: SkyOrientationTracker,
    private val prefs: UserPreferences,
) : ViewModel() {
    private val _state = MutableStateFlow(ArSkyUiState())
    val state: StateFlow<ArSkyUiState> = _state.asStateFlow()

    init {
        loadSky()
    }

    fun loadSky() {
        viewModelScope.launch {
            val pref = prefs.state.first()
            val loc = locationProvider.fetchBestLocation(pref.manualLat, pref.manualLon, pref.manualLocationLabel)
            val sky = astronomyRepository.loadSkyPositions(loc.latitude, loc.longitude)
            val defaultSelection = sky.objects.firstOrNull { it.category == "planet" && it.isVisible }
                ?: sky.objects.firstOrNull { it.isVisible }
            _state.update {
                it.copy(
                    objects = sky.objects,
                    location = loc,
                    selectedObject = it.selectedObject ?: defaultSelection,
                    sourceLabel = sky.sourceLabel,
                    isOffline = sky.isOffline,
                )
            }
        }
    }

    fun selectObject(obj: SkyObjectPosition) {
        _state.update { it.copy(selectedObject = obj) }
        viewModelScope.launch {
            favoritesRepository.recordExploration(obj.id, obj.name, "ar")
        }
    }
}

@Composable
fun ArSkyExplorerScreen(
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpen3D: () -> Unit,
    onOpenAi: () -> Unit,
    viewModel: ArSkyViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val view = LocalView.current
    val state by viewModel.state.collectAsState()

    val hasCameraPermission = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    var cameraEnabled by remember { mutableStateOf(hasCameraPermission) }
    var arOverlayEnabled by remember { mutableStateOf(true) }
    var nightVision by remember { mutableStateOf(false) }

    // Real astronomical FOV zoom: 1.0x = 70 deg horizontal FOV, 4.0x = 17.5 deg telescopic view
    var zoomFactor by remember { mutableFloatStateOf(1.0f) }
    val animatedZoom by animateFloatAsState(targetValue = zoomFactor, label = "arZoom")
    val horizontalFovDeg = (70.0 / animatedZoom.coerceIn(0.75f, 4.0f))

    // Sensor orientation + manual pan fallback when sensors are unavailable or user drags
    var manualPanAz by remember { mutableDoubleStateOf(180.0) }
    var manualPanAlt by remember { mutableDoubleStateOf(30.0) }
    var sensorOrientation by remember {
        mutableStateOf(
            SkyOrientation(180.0, 30.0, CompassAccuracy.UNAVAILABLE, sensorAvailable = false)
        )
    }

    LaunchedEffect(state.location.latitude, state.location.longitude) {
        viewModel.orientationTracker
            .observeOrientation(state.location.latitude, state.location.longitude)
            .collect { orient ->
                sensorOrientation = orient
            }
    }

    var clockText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = DateTimeFormatter.ofPattern("HH:mm:ss")
        while (true) {
            clockText = LocalTime.now().format(fmt)
            delay(1000)
        }
    }

    val activeAz = if (sensorOrientation.sensorAvailable) sensorOrientation.azimuthDeg else manualPanAz
    val activeAlt = if (sensorOrientation.sensorAvailable) sensorOrientation.altitudeDeg else manualPanAlt
    val compassDir = LocalAstronomyEngine.azimuthToCompass(activeAz)
    val accentColor = if (nightVision) NightVisionPrimary else AstravaPrimary
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { canvasSize = it }
            .pointerInput(sensorOrientation.sensorAvailable) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f) {
                        zoomFactor = (zoomFactor * zoom).coerceIn(0.75f, 4.0f)
                    }
                    if (!sensorOrientation.sensorAvailable) {
                        val degPerPx = (horizontalFovDeg / size.width.coerceAtLeast(1)).toFloat()
                        manualPanAz = LocalAstronomyEngine.normalizeDegrees(manualPanAz - pan.x * degPerPx)
                        manualPanAlt = (manualPanAlt + pan.y * degPerPx).coerceIn(-15.0, 88.0)
                    }
                }
            },
    ) {
        // 1. Live CameraX preview OR atmospheric night-sky backdrop when camera toggled off/denied
        if (cameraEnabled && hasCameraPermission) {
            CameraPreviewLayer()
        } else {
            Image(
                painter = painterResource(id = R.drawable.astrava_ar_sky_bg),
                contentDescription = "Simulated sky map backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Slight contrast scrim (red-tinted in Night Vision mode)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (nightVision) Color(0x66180000) else Color.Black.copy(alpha = 0.28f)),
        )

        // 2. Real Astronomical Constellation Lines & Reticle Canvas
        if (arOverlayEnabled && canvasSize.width > 0 && canvasSize.height > 0) {
            val projectedMap = remember(state.objects, activeAz, activeAlt, horizontalFovDeg, canvasSize) {
                state.objects.mapNotNull { obj ->
                    val pt = LocalAstronomyEngine.projectToScreen(
                        objAltDeg = obj.altitudeDeg,
                        objAzDeg = obj.azimuthDeg,
                        viewAltDeg = activeAlt,
                        viewAzDeg = activeAz,
                        horizontalFovDeg = horizontalFovDeg,
                        screenWidthPx = canvasSize.width.toFloat(),
                        screenHeightPx = canvasSize.height.toFloat(),
                    )
                    pt?.let { obj.id to (obj to it) }
                }.toMap()
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                // Draw genuine constellation segment connections between projected star coordinates
                StarCatalogData.constellationSegments.forEach { seg ->
                    val a = projectedMap[seg.fromStarId]?.second
                    val b = projectedMap[seg.toStarId]?.second
                    if (a != null && b != null) {
                        drawLine(
                            color = accentColor.copy(alpha = 0.58f),
                            start = Offset(a.first, a.second),
                            end = Offset(b.first, b.second),
                            strokeWidth = 2.5f,
                            pathEffect = dash,
                        )
                    }
                }
                // Draw horizon indicator circle/reticle centered
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = accentColor.copy(alpha = 0.72f),
                    radius = 74f,
                    center = c,
                    style = Stroke(width = 2.5f),
                )
                drawLine(accentColor, Offset(c.x, c.y - 98f), Offset(c.x, c.y - 68f), 3f)
                drawLine(accentColor, Offset(c.x, c.y + 68f), Offset(c.x, c.y + 98f), 3f)
                drawLine(accentColor, Offset(c.x - 98f, c.y), Offset(c.x - 68f, c.y), 3f)
                drawLine(accentColor, Offset(c.x + 68f, c.y), Offset(c.x + 98f, c.y), 3f)
            }

            // 3. Interactive Celestial Pins positioned by true Alt/Az projection
            projectedMap.values.forEach { (obj, screenPt) ->
                val isSelected = state.selectedObject?.id == obj.id
                val pinColor = when (obj.category) {
                    "planet" -> accentColor
                    "galaxy", "nebula" -> if (nightVision) NightVisionPrimary else AstravaSecondary
                    "star" -> if (obj.id == "betelgeuse" || obj.id == "antares") AstravaError else accentColor
                    else -> AstravaTertiary
                }
                Surface(
                    shape = CircleShape,
                    color = AstravaSurfaceLow.copy(alpha = if (isSelected) 0.94f else 0.78f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accentColor else AstravaOutlineVariant,
                    ),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (screenPt.first - 54f).roundToInt(),
                                y = (screenPt.second - 24f).roundToInt(),
                            )
                        }
                        .clickable { viewModel.selectObject(obj) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(pinColor))
                        Text(
                            text = if (animatedZoom >= 2.0f) "${obj.name} (${"%+.0f".format(obj.altitudeDeg)}°)" else obj.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // 4. Top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AstravaCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
                Surface(
                    shape = CircleShape,
                    color = AstravaSurfaceLow.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, AstravaOutlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Explore, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = Formatters.formatAltitudeAzimuth(activeAlt, activeAz, compassDir),
                            style = AstravaMonoStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                AstravaCircleIconButton(
                    icon = Icons.Default.Search,
                    contentDescription = "Search objects",
                    onClick = onOpenSearch,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = AstravaSurfaceLow.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, AstravaOutlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${state.location.label} • $clockText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (nightVision) NightVisionPrimary else AstravaSurfaceLow.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, AstravaOutlineVariant),
                        modifier = Modifier.clickable { nightVision = !nightVision },
                    ) {
                        Icon(
                            Icons.Default.NightsStay,
                            contentDescription = "Night vision",
                            tint = Color.White,
                            modifier = Modifier.padding(6.dp).size(16.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (arOverlayEnabled) accentColor else AstravaSurfaceLow.copy(alpha = 0.8f),
                        modifier = Modifier.clickable { arOverlayEnabled = !arOverlayEnabled },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Default.ViewInAr, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                            Text(if (arOverlayEnabled) "AR ON" else "AR OFF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            if (sensorOrientation.accuracy == CompassAccuracy.LOW) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AstravaError.copy(alpha = 0.88f),
                ) {
                    Text(
                        text = "Compass accuracy low — move phone in a figure-8 to calibrate",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            } else if (!sensorOrientation.sensorAvailable) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AstravaSurfaceLow.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = "Orientation sensors unavailable — drag to pan sky manually",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // 5. Right-side one-handed FOV zoom & controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AstravaCircleIconButton(
                icon = Icons.Default.Add,
                contentDescription = "Zoom in (narrow FOV)",
                onClick = { zoomFactor = (zoomFactor + 0.5f).coerceAtMost(4.0f) },
            )
            Surface(
                shape = CircleShape,
                color = AstravaSurfaceLow.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, AstravaOutlineVariant),
            ) {
                Text(
                    text = "${"%.1f".format(animatedZoom)}x\n${"%.0f".format(horizontalFovDeg)}°",
                    style = AstravaMonoStyle,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
            AstravaCircleIconButton(
                icon = Icons.Default.Remove,
                contentDescription = "Zoom out (widen FOV)",
                onClick = { zoomFactor = (zoomFactor - 0.5f).coerceAtLeast(0.75f) },
            )
            AstravaCircleIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Reset zoom and view",
                onClick = {
                    zoomFactor = 1.0f
                    manualPanAz = 180.0
                    manualPanAlt = 30.0
                },
            )
            if (hasCameraPermission) {
                AstravaCircleIconButton(
                    icon = if (cameraEnabled) Icons.Default.CameraAlt else Icons.Default.VideocamOff,
                    contentDescription = "Toggle camera feed",
                    onClick = { cameraEnabled = !cameraEnabled },
                )
            }
        }

        // 6. Bottom HUD: Selected object card + Capture / 3D / AI bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            state.selectedObject?.let { selected ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AstravaSurfaceLow.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${selected.subType.uppercase()}${if (selected.isVisible) " • VISIBLE" else " • BELOW HORIZON"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                            )
                            Text(
                                text = selected.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${selected.distanceLabel} • Alt ${"%+.1f".format(selected.altitudeDeg)}° Az ${"%.0f".format(selected.azimuthDeg)}°",
                                style = AstravaMonoStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { onOpenDetails(selected.id) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        ) {
                            Text("Details", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AstravaCircleIconButton(
                    icon = Icons.Default._3dRotation,
                    contentDescription = "Switch to 3D Explorer",
                    onClick = onOpen3D,
                    size = 46.dp,
                )

                // Screenshot Capture button
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(AstravaSurfaceLow.copy(alpha = 0.65f))
                        .clickable { saveSkySnapshot(context, view) }
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color.Transparent)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White))
                    }
                }

                AstravaCircleIconButton(
                    icon = Icons.Default.AutoAwesome,
                    contentDescription = "Ask AI Assistant",
                    onClick = onOpenAi,
                    size = 46.dp,
                    backgroundColor = AstravaSecondaryContainer.copy(alpha = 0.92f),
                    borderColor = AstravaSecondary.copy(alpha = 0.55f),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewLayer() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        providerFuture.addListener(
            {
                runCatching {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                    )
                }
            },
            executor,
        )
        onDispose {
            runCatching { providerFuture.get().unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize(),
    )
}

private fun saveSkySnapshot(context: Context, view: View) {
    runCatching {
        val bitmap: Bitmap = view.drawToBitmap()
        val filename = "ASTRAVA_sky_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ASTRAVA")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
            }
            Toast.makeText(context, "Saved snapshot to Pictures/ASTRAVA", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Could not save snapshot", Toast.LENGTH_SHORT).show()
        }
    }.onFailure {
        Toast.makeText(context, "Snapshot failed: storage unavailable", Toast.LENGTH_SHORT).show()
    }
}
