package com.astrava.explorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.astrava.explorer.core.storage.AstravaPrefsState
import com.astrava.explorer.core.storage.UserPreferences
import com.astrava.explorer.ui.navigation.AstravaNavGraph
import com.astrava.explorer.ui.theme.AstravaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferences: UserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by userPreferences.state.collectAsState(initial = AstravaPrefsState())
            AstravaTheme(nightVision = prefs.nightVisionEnabled) {
                AstravaNavGraph()
            }
        }
    }
}
