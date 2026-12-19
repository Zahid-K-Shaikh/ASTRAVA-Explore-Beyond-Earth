package com.astrava.explorer.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled._3dRotation
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astrava.explorer.R
import com.astrava.explorer.core.network.AstronomyEventDto
import com.astrava.explorer.core.sensor.LocationProvider
import com.astrava.explorer.core.storage.ExplorationLogEntity
import com.astrava.explorer.core.storage.UserPreferences
import com.astrava.explorer.data.repository.AstronomyRepository
import com.astrava.explorer.data.repository.FavoritesRepository
import com.astrava.explorer.ui.components.AstravaCircleIconButton
import com.astrava.explorer.ui.components.AstravaPrimaryButton
import com.astrava.explorer.ui.components.GlassCard
import com.astrava.explorer.ui.components.OfflineBanner
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaPrimaryContainer
import com.astrava.explorer.ui.theme.AstravaSecondary
import com.astrava.explorer.ui.theme.AstravaSecondaryContainer
import com.astrava.explorer.ui.theme.AstravaSurfaceLow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val userName: String = "Explorer",
    val visiblePlanetsSummary: String = "Calculating tonight's sky…",
    val visibleCount: Int = 0,
    val isOffline: Boolean = false,
    val events: List<AstronomyEventDto> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val astronomyRepository: AstronomyRepository,
    private val favoritesRepository: FavoritesRepository,
    private val locationProvider: LocationProvider,
    private val prefs: UserPreferences,
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    val recentHistory: StateFlow<List<ExplorationLogEntity>> =
        favoritesRepository.observeExplorationLog()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val pref = prefs.state.first()
            val loc = locationProvider.fetchBestLocation(pref.manualLat, pref.manualLon, pref.manualLocationLabel)
            val sky = astronomyRepository.loadSkyPositions(loc.latitude, loc.longitude)
            val visiblePlanets = sky.objects.filter { it.category == "planet" && it.isVisible }
            val summary = if (visiblePlanets.isNotEmpty()) {
                "${visiblePlanets.take(3).joinToString(", ") { it.name }} & ${sky.objects.count { it.isVisible }} objects visible overhead"
            } else {
                "${sky.objects.count { it.isVisible }} bright stars & deep-sky objects overhead"
            }
            val events = astronomyRepository.loadUpcomingEvents()
            _state.update {
                it.copy(
                    userName = pref.userName,
                    visiblePlanetsSummary = summary,
                    visibleCount = sky.objects.count { o -> o.isVisible },
                    isOffline = sky.isOffline,
                    events = events,
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    onOpenAr: () -> Unit,
    onOpen3D: () -> Unit,
    onOpenSolarSystem: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDetails: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val recent by viewModel.recentHistory.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GOOD EVENING, ${state.userName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AstravaPrimary,
                    )
                    Text(
                        text = "Explore the Universe",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.astrava_avatar_default),
                    contentDescription = "Open profile",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile),
                )
            }
        }

        if (state.isOffline) {
            item { OfflineBanner() }
        }

        // Hero Explore Sky Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, AstravaOutlineVariant),
                color = AstravaSurfaceLow,
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(216.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.astrava_night_sky_hero),
                        contentDescription = "Night sky horizon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.52f)))
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AstravaSurfaceLow.copy(alpha = 0.82f),
                                border = BorderStroke(1.dp, AstravaOutlineVariant),
                            ) {
                                Text(
                                    text = "${state.visibleCount} Visible Overhead",
                                    style = AstravaMonoStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                            AstravaCircleIconButton(
                                icon = Icons.Default.AutoAwesome,
                                contentDescription = "Open AI Space Assistant",
                                onClick = onOpenAi,
                                backgroundColor = AstravaSecondaryContainer.copy(alpha = 0.92f),
                                borderColor = AstravaSecondary.copy(alpha = 0.5f),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = state.visiblePlanetsSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            )
                            AstravaPrimaryButton(
                                text = "Explore Sky",
                                icon = Icons.Default.ViewInAr,
                                onClick = onOpenAr,
                            )
                        }
                    }
                }
            }
        }

        // Quick Access 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quick Access", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickCard(
                        icon = Icons.Default.ViewInAr,
                        tint = AstravaPrimary,
                        title = "AR Sky Explorer",
                        subtitle = "Live camera sky",
                        onClick = onOpenAr,
                        modifier = Modifier.weight(1f),
                    )
                    QuickCard(
                        icon = Icons.Default._3dRotation,
                        tint = AstravaSecondary,
                        title = "3D Space Explorer",
                        subtitle = "Interactive orbits",
                        onClick = onOpen3D,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickCard(
                        icon = Icons.Default.Public,
                        tint = AstravaPrimary,
                        title = "Solar System",
                        subtitle = "Sun & 8 planets",
                        onClick = onOpenSolarSystem,
                        modifier = Modifier.weight(1f),
                    )
                    QuickCard(
                        icon = Icons.Default.NightsStay,
                        tint = AstravaSecondary,
                        title = "Tonight's Sky",
                        subtitle = "Best views now",
                        onClick = onOpenDiscover,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Featured Object of the Day
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Object of the Day", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "Details",
                        style = MaterialTheme.typography.labelSmall,
                        color = AstravaPrimary,
                        modifier = Modifier.clickable { onOpenDetails("saturn") },
                    )
                }
                GlassCard(onClick = { onOpenDetails("saturn") }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.astrava_planet_saturn),
                            contentDescription = "Saturn and its rings",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(86.dp).clip(RoundedCornerShape(12.dp)),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("GAS GIANT", style = MaterialTheme.typography.labelSmall, color = AstravaSecondary)
                            Text("Saturn", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text("1.43B km • 146 Moons", style = AstravaMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Upcoming Astronomical Events
        if (state.events.isNotEmpty()) {
            item {
                Text("Upcoming Events", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            items(state.events.take(3)) { ev ->
                GlassCard(
                    onClick = { ev.relatedObjectId?.let(onOpenDetails) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(AstravaPrimaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Flare, contentDescription = null, tint = AstravaPrimary, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(ev.peakMetric ?: ev.visibilityNotes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            text = ev.eventDate.take(10),
                            style = AstravaMonoStyle,
                            color = AstravaPrimary,
                        )
                    }
                }
            }
        }

        // Recently Explored
        if (recent.isNotEmpty()) {
            item {
                Text("Recently Explored", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            items(recent.take(3)) { item ->
                GlassCard(onClick = { onOpenDetails(item.objectId) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(item.objectName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Viewed in ${item.sourceMode.uppercase()}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Inspect →", style = MaterialTheme.typography.labelSmall, color = AstravaPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
