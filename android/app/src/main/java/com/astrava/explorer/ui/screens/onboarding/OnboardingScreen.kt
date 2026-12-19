package com.astrava.explorer.ui.screens.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrava.explorer.R
import com.astrava.explorer.ui.components.AstravaPrimaryButton
import com.astrava.explorer.ui.theme.AstravaMonoStyle
import com.astrava.explorer.ui.theme.AstravaOutlineVariant
import com.astrava.explorer.ui.theme.AstravaPrimary
import com.astrava.explorer.ui.theme.AstravaSurfaceHighest
import com.astrava.explorer.ui.theme.AstravaSurfaceLow
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val imageRes: Int,
    val title: String,
    val description: String,
    val stepLabel: String,
)

private val slides = listOf(
    OnboardingSlide(
        imageRes = R.drawable.astrava_orion_nebula,
        title = "Discover the Universe.",
        description = "Uncover constellations, distant galaxies, and real-time celestial events from your backyard.",
        stepLabel = "01 / 03",
    ),
    OnboardingSlide(
        imageRes = R.drawable.astrava_ar_sky_bg,
        title = "Point Your Camera Towards the Sky.",
        description = "Use live Augmented Reality with GPS and compass fusion to identify planets and stars overhead.",
        stepLabel = "02 / 03",
    ),
    OnboardingSlide(
        imageRes = R.drawable.astrava_planet_saturn,
        title = "Explore Planets, Stars and Galaxies.",
        description = "Inspect 3D planetary orbits, chat with the AI Space Assistant, and save your favorite sights.",
        stepLabel = "03 / 03",
    ),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "ASTRAVA",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.sp),
                color = AstravaPrimary,
            )
            TextButton(onClick = onFinish) {
                Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { index ->
            val slide = slides[index]
            Column(
                modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, AstravaOutlineVariant),
                    color = AstravaSurfaceLow,
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = slide.imageRes),
                            contentDescription = slide.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                        )
                        Surface(
                            modifier = Modifier.padding(12.dp).align(Alignment.TopStart),
                            shape = CircleShape,
                            color = AstravaSurfaceLow.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, AstravaOutlineVariant),
                        ) {
                            Text(
                                text = slide.stepLabel,
                                style = AstravaMonoStyle,
                                color = AstravaPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 28.dp, start = 8.dp, end = 8.dp),
                )
                Text(
                    text = slide.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp, start = 12.dp, end = 12.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(slides.size) { i ->
                    val selected = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(if (selected) 24.dp else 8.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(if (selected) AstravaPrimary else AstravaSurfaceHighest),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (pagerState.currentPage > 0) {
                    OutlinedButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, AstravaOutlineVariant),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Text("Back", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                val isLast = pagerState.currentPage == slides.lastIndex
                AstravaPrimaryButton(
                    text = if (isLast) "Get Started" else "Next",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (isLast) onFinish()
                        else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                )
            }
        }
    }
}
