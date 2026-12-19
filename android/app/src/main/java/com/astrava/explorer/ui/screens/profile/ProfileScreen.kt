package com.astrava.explorer.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astrava.explorer.R
import com.astrava.explorer.core.storage.AstravaPrefsState
import com.astrava.explorer.core.storage.UserPreferences
import com.astrava.explorer.data.repository.AuthRepository
import com.astrava.explorer.data.repository.FavoritesRepository
import com.astrava.explorer.ui.components.AstravaCircleIconButton
import com.astrava.explorer.ui.components.GlassCard
import com.astrava.explorer.ui.theme.AstravaError
import com.astrava.explorer.ui.theme.AstravaOutline
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaSecondary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    prefs: UserPreferences,
    favoritesRepository: FavoritesRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    val prefsState: StateFlow<AstravaPrefsState> = prefs.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AstravaPrefsState())
    val favoritesCount: StateFlow<Int> = favoritesRepository.observeFavoriteCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val exploredCount: StateFlow<Int> = favoritesRepository.observeExploredCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }
}

@Composable
fun ProfileScreen(
    onOpenSettings: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenAi: () -> Unit,
    onSignOutOrSignIn: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val prefs by viewModel.prefsState.collectAsState()
    val favCount by viewModel.favoritesCount.collectAsState()
    val expCount by viewModel.exploredCount.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Profile", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
            AstravaCircleIconButton(Icons.Default.Settings, "Settings", onOpenSettings)
        }

        GlassCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.astrava_avatar_default),
                    contentDescription = "Profile avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(CircleShape),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(prefs.userName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (prefs.isGuestMode) "Guest Session (Offline-Ready)" else prefs.userEmail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (prefs.isGuestMode) "Stargazer • Local" else "Amateur Astronomer • Synced",
                        style = MaterialTheme.typography.labelSmall,
                        color = AstravaSecondary,
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("$expCount", style = MaterialTheme.typography.displayLarge, color = AstravaPrimary)
                    Text("Objects Explored", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("$favCount", style = MaterialTheme.typography.displayLarge, color = AstravaSecondary)
                    Text("Saved Objects", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        GlassCard(cornerRadius = 20.dp) {
            Column {
                ProfileRow(Icons.Default.Favorite, AstravaPrimary, "Saved Sky Collection", onOpenFavorites)
                HorizontalDivider(color = AstravaOutlineVariant)
                ProfileRow(Icons.Default.AutoAwesome, AstravaSecondary, "AI Assistant History", onOpenAi)
                HorizontalDivider(color = AstravaOutlineVariant)
                ProfileRow(Icons.Default.Settings, AstravaPrimary, "App Settings", onOpenSettings)
            }
        }

        OutlinedButton(
            onClick = { viewModel.logout(onSignOutOrSignIn) },
            shape = CircleShape,
            border = BorderStroke(1.dp, AstravaError.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Text(
                text = if (prefs.isGuestMode) "Sign In / Create Account" else "Log Out",
                color = AstravaError,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun ProfileRow(icon: ImageVector, tint: androidx.compose.ui.graphics.Color, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint)
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AstravaOutline)
    }
}
