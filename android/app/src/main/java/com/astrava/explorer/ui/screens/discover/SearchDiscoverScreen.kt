package com.astrava.explorer.ui.screens.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astrava.explorer.R
import com.astrava.explorer.core.astronomy.CatalogEntry
import com.astrava.explorer.core.storage.RecentSearchEntity
import com.astrava.explorer.data.repository.AstronomyRepository
import com.astrava.explorer.data.repository.FavoritesRepository
import com.astrava.explorer.ui.components.GlassCard
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutline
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
class SearchDiscoverViewModel @Inject constructor(
    private val astronomyRepository: AstronomyRepository,
    private val favoritesRepository: FavoritesRepository,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _category = MutableStateFlow("All")
    val category: StateFlow<String> = _category.asStateFlow()

    private val _results = MutableStateFlow<List<CatalogEntry>>(emptyList())
    val results: StateFlow<List<CatalogEntry>> = _results.asStateFlow()

    val recentSearches: StateFlow<List<RecentSearchEntity>> =
        favoritesRepository.observeRecentSearches()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        runSearch()
    }

    fun onQueryChange(q: String) {
        _query.value = q
        runSearch()
    }

    fun onCategorySelect(cat: String) {
        _category.value = cat
        runSearch()
    }

    fun onSelectObject(entry: CatalogEntry) {
        viewModelScope.launch {
            if (_query.value.isNotBlank()) favoritesRepository.recordSearch(_query.value)
            favoritesRepository.recordExploration(entry.id, entry.name, "search")
        }
    }

    private fun runSearch() {
        viewModelScope.launch {
            _results.value = astronomyRepository.searchCatalog(_query.value, _category.value)
        }
    }
}

@Composable
fun SearchDiscoverScreen(
    onOpenDetails: (String) -> Unit,
    viewModel: SearchDiscoverViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsState()
    val category by viewModel.category.collectAsState()
    val results by viewModel.results.collectAsState()
    val recent by viewModel.recentSearches.collectAsState()

    val categories = listOf("All", "Planets", "Stars", "Galaxies", "Nebulae", "Satellites")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Search & Discover", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Search planets, stars, galaxies…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AstravaOutline) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AstravaPrimary,
                    unfocusedBorderColor = AstravaOutlineVariant,
                    focusedContainerColor = AstravaSurfaceLow,
                    unfocusedContainerColor = AstravaSurfaceLow,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    val active = category == cat
                    Surface(
                        shape = CircleShape,
                        color = if (active) AstravaPrimary else AstravaSurfaceLow,
                        border = BorderStroke(1.dp, if (active) AstravaPrimary else AstravaOutlineVariant),
                        modifier = Modifier.clickable { viewModel.onCategorySelect(cat) },
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (recent.isNotEmpty() && query.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recent Searches", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            recent.forEach { r ->
                                Surface(
                                    shape = CircleShape,
                                    color = AstravaSurfaceLow,
                                    border = BorderStroke(1.dp, AstravaOutlineVariant),
                                    modifier = Modifier.clickable { viewModel.onQueryChange(r.query) },
                                ) {
                                    Text(r.query, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (query.isEmpty()) "Popular Discoveries" else "${results.size} Results",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (results.isEmpty()) {
                item {
                    GlassCard {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No celestial objects match \"$query\". Try another name or constellation.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(results, key = { it.id }) { obj ->
                    GlassCard(
                        onClick = {
                            viewModel.onSelectObject(obj)
                            onOpenDetails(obj.id)
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(id = obj.drawableRes ?: R.drawable.astrava_night_sky_hero),
                                contentDescription = obj.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(62.dp).clip(RoundedCornerShape(10.dp)),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = obj.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (obj.category == "planet" || obj.category == "star") AstravaPrimary else AstravaSecondary,
                                )
                                Text(obj.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(obj.distanceLabel, style = AstravaMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AstravaOutline)
                        }
                    }
                }
            }
        }
    }
}
