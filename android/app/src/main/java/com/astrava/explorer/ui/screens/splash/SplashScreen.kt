package com.astrava.explorer.ui.screens.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrava.explorer.R
import com.astrava.explorer.ui.components.AstravaPrimaryButton
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaSecondary
import com.astrava.explorer.ui.theme.AstravaSurfaceHigh
import com.astrava.explorer.ui.theme.AstravaSurfaceLow

@Composable
fun SplashScreen(onBegin: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "splashAlpha",
    )
    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.85f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "logoScale",
    )
    val progress by animateFloatAsState(
        targetValue = if (visible) 0.72f else 0.1f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "progress",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.astrava_splash_galaxy),
            contentDescription = "Deep space spiral galaxy background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Surface(
                    shape = CircleShape,
                    color = AstravaSurfaceLow.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, AstravaOutlineVariant),
                ) {
                    Text(
                        text = "v2.4 AR",
                        style = AstravaMonoStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.scale(logoScale),
            ) {
                Surface(
                    modifier = Modifier.size(84.dp),
                    shape = CircleShape,
                    color = AstravaSurfaceLow.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, AstravaPrimary.copy(alpha = 0.65f)),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(
                            color = AstravaPrimary,
                            radius = size.minDimension * 0.2f,
                            center = center,
                            style = Stroke(width = 4.5f),
                        )
                        rotate(degrees = -28f, pivot = center) {
                            drawOval(
                                color = AstravaPrimary,
                                topLeft = Offset(0f, size.height * 0.28f),
                                size = Size(size.width, size.height * 0.44f),
                                style = Stroke(width = 4f),
                            )
                        }
                        drawCircle(
                            color = AstravaSecondary,
                            radius = 6f,
                            center = Offset(size.width * 0.82f, size.height * 0.24f),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "ASTRAVA",
                        style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 5.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Explore Beyond Earth.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 160.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(AstravaSurfaceHigh),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(AstravaPrimary),
                    )
                }
                AstravaPrimaryButton(
                    text = "Begin Journey",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = onBegin,
                )
            }
        }
    }
}
