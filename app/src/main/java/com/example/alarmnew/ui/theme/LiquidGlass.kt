package com.example.alarmnew.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private data class GlassColors(val fill: Brush, val edge: Brush)

private val LocalGlassColors = staticCompositionLocalOf<GlassColors?> { null }
internal val GlassPanelShape = RoundedCornerShape(28.dp)

@Composable
internal fun LiquidGlassBackdrop(enabled: Boolean, dark: Boolean, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val background = scheme.background
    val accent = scheme.primary
    val secondaryLight = lerp(scheme.tertiary, accent, 0.26f)
    val glass = if (!enabled) null else if (dark) {
        GlassColors(
            fill = Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.16f),
                0.46f to scheme.surface.copy(alpha = 0.56f),
                1f to accent.copy(alpha = 0.15f),
            ),
            edge = Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.43f),
                0.50f to Color.White.copy(alpha = 0.12f),
                1f to accent.copy(alpha = 0.35f),
            ),
        )
    } else {
        GlassColors(
            fill = Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.78f),
                0.52f to Color.White.copy(alpha = 0.39f),
                1f to scheme.primaryContainer.copy(alpha = 0.42f),
            ),
            edge = Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.98f),
                0.46f to Color.White.copy(alpha = 0.62f),
                1f to accent.copy(alpha = 0.27f),
            ),
        )
    }

    CompositionLocalProvider(LocalGlassColors provides glass) {
        Box(Modifier.fillMaxSize()) {
            if (enabled) {
                Canvas(Modifier.matchParentSize()) {
                    if (size.minDimension <= 0f) return@Canvas
                    val glow = if (dark) 0.31f else 0.30f
                    drawRect(
                        Brush.linearGradient(
                            listOf(lerp(background, accent, 0.09f), background, lerp(background, secondaryLight, 0.14f)),
                            end = Offset(size.width, size.height),
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            listOf(accent.copy(alpha = glow), accent.copy(alpha = 0f)),
                            center = Offset(size.width * 0.94f, size.height * 0.14f),
                            radius = size.maxDimension * 0.61f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            listOf(secondaryLight.copy(alpha = glow * 0.87f), secondaryLight.copy(alpha = 0f)),
                            center = Offset(size.width * 0.09f, size.height * 0.70f),
                            radius = size.maxDimension * 0.49f,
                        ),
                    )
                }
            }
            content()
        }
    }
}

@Composable
internal fun liquidGlassEnabled(): Boolean = LocalGlassColors.current != null

@Composable
internal fun alarmScreenColor(material: Color = MaterialTheme.colorScheme.background): Color =
    if (liquidGlassEnabled()) Color.Transparent else material

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun alarmTopBarColors(): TopAppBarColors = if (liquidGlassEnabled()) {
    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent)
} else {
    TopAppBarDefaults.topAppBarColors()
}

@Composable
internal fun Modifier.glassPanel(shape: Shape = GlassPanelShape): Modifier {
    val glass = LocalGlassColors.current ?: return this
    return background(glass.fill, shape)
        .border(1.dp, glass.edge, shape)
}

@Composable
internal fun Modifier.glassSection(padding: Dp = 16.dp): Modifier =
    if (liquidGlassEnabled()) glassPanel().padding(padding) else this
