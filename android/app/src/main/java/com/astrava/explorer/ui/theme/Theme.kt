package com.astrava.explorer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AstravaDarkScheme = darkColorScheme(
    primary = AstravaPrimary,
    onPrimary = AstravaOnPrimary,
    primaryContainer = AstravaPrimaryContainer,
    onPrimaryContainer = AstravaOnPrimaryContainer,
    secondary = AstravaSecondary,
    onSecondary = AstravaOnSecondary,
    secondaryContainer = AstravaSecondaryContainer,
    onSecondaryContainer = AstravaOnSecondaryContainer,
    tertiary = AstravaTertiary,
    onTertiary = AstravaOnTertiary,
    error = AstravaError,
    onError = AstravaOnError,
    background = AstravaBackground,
    onBackground = AstravaOnSurface,
    surface = AstravaBackground,
    onSurface = AstravaOnSurface,
    surfaceVariant = AstravaSurfaceLow,
    onSurfaceVariant = AstravaOnSurfaceVariant,
    surfaceContainerLowest = AstravaSurfaceDim,
    surfaceContainerLow = AstravaSurfaceLow,
    surfaceContainer = AstravaSurface,
    surfaceContainerHigh = AstravaSurfaceHigh,
    surfaceContainerHighest = AstravaSurfaceHighest,
    outline = AstravaOutline,
    outlineVariant = AstravaOutlineVariant,
    scrim = AstravaScrim,
)

private val AstravaNightVisionScheme = AstravaDarkScheme.copy(
    primary = NightVisionPrimary,
    primaryContainer = NightVisionSurface,
    onPrimaryContainer = NightVisionText,
    secondary = NightVisionPrimary,
    background = NightVisionBg,
    surface = NightVisionBg,
    surfaceContainerLow = NightVisionSurface,
    onSurface = NightVisionText,
    onSurfaceVariant = NightVisionPrimary.copy(alpha = 0.78f),
)

@Composable
fun AstravaTheme(
    nightVision: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (nightVision) AstravaNightVisionScheme else AstravaDarkScheme,
        typography = AstravaTypography,
        content = content,
    )
}
