package com.astrava.explorer.ui.screens.details

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled._3dRotation
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astrava.explorer.R
import com.astrava.explorer.core.astronomy.CatalogEntry
import com.astrava.explorer.data.repository.AstronomyRepository
import com.astrava.explorer.data.repository.FavoritesRepository
import com.astrava.explorer.ui.components.AstravaCircleIconButton
import com.astrava.explorer.ui.components.AstravaPrimaryButton
import com.astrava.explorer.ui.components.GlassCard
import com.astrava.explorer.ui.theme.AstravaError
import com.astrava.explorer.ui.theme.AstravaMonoMediumStyle
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaSecondary
import com.astrava.explorer.ui.theme.AstravaSurfaceLow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ObjectDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val astronomyRepository: AstronomyRepository,
    private val favoritesRepository: FavoritesRepository,
) : ViewModel() {
    private val objectId: String = savedStateHandle["objectId"] ?: "saturn"

    private val _entry = MutableStateFlow(astronomyRepository.getLocalObjectById(objectId))
    val entry: StateFlow<CatalogEntry?> = _entry.asStateFlow()

    val isFavorite: StateFlow<Boolean> = favoritesRepository.observeIsFavorite(objectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        viewModelScope.launch {
            _entry.value?.let { favoritesRepository.recordExploration(it.id, it.name, "details") }
        }
    }

    fun toggleFavorite() {
        val current = _entry.value ?: return
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(current, isFavorite.value)
        }
    }
}

@Composable
fun ObjectDetailsScreen(
    onBack: () -> Unit,
    onExplore3D: () -> Unit,
    onAskAi: (String) -> Unit,
    viewModel: ObjectDetailsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val entry by viewModel.entry.collectAsState()
    val isFav by viewModel.isFavorite.collectAsState()

    val obj = entry ?: return Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Text("Object not found in catalog.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    LaunchedEffect(obj.id) { /* logged in ViewModel init */ }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        // Hero Image Header
        Box(modifier = Modifier.fillMaxWidth().height(290.dp)) {
            Image(
                painter = painterResource(id = obj.drawableRes ?: R.drawable.astrava_night_sky_hero),
                contentDescription = obj.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.34f)))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AstravaCircleIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AstravaCircleIconButton(
                        icon = Icons.Default.Share,
                        contentDescription = "Share object",
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${obj.name} (${obj.designation}) — ${obj.description} • Explored with ASTRAVA")
                            }
                            context.startActivity(Intent.createChooser(share, "Share ${obj.name}"))
                        },
                    )
                    AstravaCircleIconButton(
                        icon = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Save to Favorites",
                        tint = if (isFav) AstravaError else Color.White,
                        onClick = viewModel::toggleFavorite,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-24).dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Title Card
            GlassCard(cornerRadius = 20.dp, backgroundColor = AstravaSurfaceLow) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(obj.subType.uppercase(), style = MaterialTheme.typography.labelSmall, color = AstravaSecondary)
                        Text(
                            text = obj.magnitude?.let { "Mag ${"%+.2f".format(it)}" } ?: obj.category.uppercase(),
                            style = AstravaMonoStyle,
                            color = AstravaPrimary,
                        )
                    }
                    Text(obj.name, style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(obj.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Key Metrics Grid (explicit "Not Available" when missing — never fabricated!)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Distance", obj.distanceLabel, Modifier.weight(1f))
                MetricTile("Diameter", obj.diameterLabel ?: "Not Available", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Mass", obj.massLabel ?: "Not Available", Modifier.weight(1f))
                MetricTile("Temperature", obj.temperatureLabel ?: "Not Available", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Constellation", obj.constellation ?: "Not Available", Modifier.weight(1f))
                MetricTile("Orbital Period", obj.orbitalPeriodLabel ?: "Not Available", Modifier.weight(1f))
            }

            // Discovery
            GlassCard {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("DISCOVERY & CATALOG", style = MaterialTheme.typography.labelSmall, color = AstravaPrimary)
                    Text(obj.designation, style = AstravaMonoStyle, color = MaterialTheme.colorScheme.onSurface)
                    Text(obj.discoveryInfo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Facts
            if (obj.facts.isNotEmpty()) {
                GlassCard {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Astronomical Facts", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        obj.facts.forEach { fact ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("•", color = AstravaPrimary, style = MaterialTheme.typography.titleMedium)
                                Text(fact, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Primary Actions
            AstravaPrimaryButton(
                text = "Explore in 3D",
                icon = Icons.Default._3dRotation,
                onClick = onExplore3D,
            )
            OutlinedButton(
                onClick = { onAskAi(obj.id) },
                shape = CircleShape,
                border = BorderStroke(1.dp, AstravaSecondary.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AstravaSecondary),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Ask AI About ${obj.name}", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = viewModel::toggleFavorite,
                shape = CircleShape,
                border = BorderStroke(1.dp, AstravaOutlineVariant),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(
                    if (isFav) Icons.Default.Favorite else Icons.Default.BookmarkAdd,
                    contentDescription = null,
                    tint = if (isFav) AstravaError else AstravaSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    if (isFav) "  Saved to Favorites" else "  Save to Favorites",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = AstravaMonoMediumStyle, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
