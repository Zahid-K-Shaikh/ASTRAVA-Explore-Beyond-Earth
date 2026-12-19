package com.astrava.explorer.ui.screens.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astrava.explorer.core.storage.FavoriteEntity
import com.astrava.explorer.data.repository.AstronomyRepository
import com.astrava.explorer.data.repository.FavoritesRepository
import com.astrava.explorer.ui.components.GlassCard
import com.astrava.explorer.ui.theme.AstravaError
import com.astrava.explorer.ui.theme.AstravaMonoStyle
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
class FavoritesViewModel @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
    private val astronomyRepository: AstronomyRepository,
) : ViewModel() {
    val favorites: StateFlow<List<FavoriteEntity>> = favoritesRepository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sync() {
        viewModelScope.launch { favoritesRepository.syncFavoritesFromServer() }
    }

    fun remove(item: FavoriteEntity) {
        viewModelScope.launch {
            val entry = astronomyRepository.getLocalObjectById(item.objectId) ?: return@launch
            favoritesRepository.toggleFavorite(entry, currentlyFavorite = true)
        }
    }
}

@Composable
fun FavoritesScreen(
    onOpenDetails: (String) -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val favorites by viewModel.favorites.collectAsState()
    LaunchedEffect(Unit) { viewModel.sync() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("SKY COLLECTION", style = MaterialTheme.typography.labelSmall, color = AstravaPrimary)
                Text("Favorites", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            Surface(
                shape = CircleShape,
                color = AstravaSurfaceLow,
                border = BorderStroke(1.dp, AstravaOutlineVariant),
            ) {
                Text(
                    text = "${favorites.size} Saved",
                    style = AstravaMonoStyle,
                    color = AstravaPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (favorites.isEmpty()) {
                item {
                    GlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = AstravaSecondary)
                            Text("No saved celestial objects yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap the heart icon on any planet, star, or nebula to keep it accessible offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(favorites, key = { it.objectId }) { item ->
                    GlassCard(onClick = { onOpenDetails(item.objectId) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = AstravaSecondary)
                                Text(item.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${item.distanceLabel}${if (item.syncedToServer) " • Synced" else " • Local"}",
                                    style = AstravaMonoStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { viewModel.remove(item) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove favorite", tint = AstravaError)
                            }
                        }
                    }
                }
            }
        }
    }
}
