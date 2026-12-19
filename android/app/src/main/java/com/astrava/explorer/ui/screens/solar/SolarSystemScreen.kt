package com.astrava.explorer.ui.screens.solar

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.astrava.explorer.core.astronomy.PlanetData
import com.astrava.explorer.core.astronomy.PlanetInfo
import com.astrava.explorer.ui.components.AstravaTopBar
import com.astrava.explorer.ui.components.GlassCard
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaPrimaryContainer
import com.astrava.explorer.ui.theme.AstravaSecondary
import com.astrava.explorer.ui.theme.AstravaSurfaceLow

@Composable
fun SolarSystemScreen(
    onBack: () -> Unit,
    onOpen3D: () -> Unit,
    onOpenPlanet: (String) -> Unit,
) {
    val planets = remember { PlanetData.all }
    var showCompare by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        AstravaTopBar(
            title = "Solar System",
            onBack = onBack,
            trailing = {
                Surface(
                    shape = CircleShape,
                    color = AstravaPrimaryContainer,
                    modifier = Modifier.clickable(onClick = onOpen3D),
                ) {
                    Text(
                        text = "3D View",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Orbital Strip Visualization
            item {
                GlassCard(cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("SUN & 8 PLANETS", style = MaterialTheme.typography.labelSmall, color = AstravaPrimary)
                            Text("0.39 – 30.05 AU (not to scale)", style = AstravaMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(Color(0xFFFDB813)))
                            planets.forEach { p ->
                                val size = when (p.id) {
                                    "jupiter" -> 18.dp
                                    "saturn" -> 16.dp
                                    "uranus", "neptune" -> 12.dp
                                    "earth", "venus" -> 10.dp
                                    else -> 8.dp
                                }
                                Box(
                                    modifier = Modifier
                                        .size(size)
                                        .clip(CircleShape)
                                        .background(p.color)
                                        .clickable { onOpenPlanet(p.id) },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = { showCompare = true }) {
                                Text("Compare Planets →", color = AstravaSecondary)
                            }
                        }
                    }
                }
            }

            items(planets, key = { it.id }) { planet ->
                GlassCard(onClick = { onOpenPlanet(planet.id) }) {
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
                            if (planet.drawableRes != null) {
                                Image(
                                    painter = painterResource(id = planet.drawableRes),
                                    contentDescription = planet.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(54.dp).clip(CircleShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(planet.color.copy(alpha = 0.85f)),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(planet.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${"%.1f".format(planet.distanceFromSunKm / 1_000_000.0)}M km • ${planet.confirmedMoons} moons",
                                    style = AstravaMonoStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(planet.type, style = MaterialTheme.typography.labelSmall, color = AstravaPrimary)
                            }
                        }
                        Button(
                            onClick = { onOpenPlanet(planet.id) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = AstravaPrimary),
                        ) {
                            Text("Explore", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showCompare) {
        ComparePlanetsDialog(planets = planets, onDismiss = { showCompare = false })
    }
}

@Composable
private fun ComparePlanetsDialog(planets: List<PlanetInfo>, onDismiss: () -> Unit) {
    var left by remember { mutableStateOf(planets.first { it.id == "earth" }) }
    var right by remember { mutableStateOf(planets.first { it.id == "mars" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AstravaSurfaceLow,
        title = { Text("Compare Planets") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    planets.forEach { p ->
                        Surface(
                            shape = CircleShape,
                            color = if (left.id == p.id) AstravaPrimary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.clickable { left = p },
                        ) {
                            Text(
                                p.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (left.id == p.id) MaterialTheme.colorScheme.onPrimary else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    planets.forEach { p ->
                        Surface(
                            shape = CircleShape,
                            color = if (right.id == p.id) AstravaSecondary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.clickable { right = p },
                        ) {
                            Text(
                                p.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                HorizontalDivider(color = AstravaOutlineVariant)
                CompareRow("Metric", left.name, right.name)
                CompareRow("Diameter", "${"%,.0f".format(left.diameterKm)} km", "${"%,.0f".format(right.diameterKm)} km")
                CompareRow("Gravity", "${left.gravityMs2} m/s²", "${right.gravityMs2} m/s²")
                CompareRow("Orbit", "${"%.0f".format(left.orbitalPeriodDays)} d", "${"%.0f".format(right.orbitalPeriodDays)} d")
                CompareRow("Mean Temp", "${left.meanTempC.toInt()}°C", "${right.meanTempC.toInt()}°C")
                CompareRow("Moons", "${left.confirmedMoons}", "${right.confirmedMoons}")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = AstravaPrimary) }
        },
    )
}

@Composable
private fun CompareRow(label: String, a: String, b: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.9f))
        Text(a, style = AstravaMonoStyle, color = AstravaPrimary, modifier = Modifier.weight(1f))
        Text(b, style = AstravaMonoStyle, color = AstravaSecondary, modifier = Modifier.weight(1f))
    }
}
