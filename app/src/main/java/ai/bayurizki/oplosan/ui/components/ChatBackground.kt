package ai.bayurizki.oplosan.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import ai.bayurizki.oplosan.data.ChatBackgrounds
import ai.bayurizki.oplosan.ui.theme.DarkOplosanPalette
import ai.bayurizki.oplosan.ui.theme.LocalOplosanPalette
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueAccent
import java.io.File

/**
 * Renders the chat wallpaper behind the message list. A custom image (if present) overrides the
 * built-in preset. All core surfaces (top bar, input bar, bubbles) stay opaque for readability.
 */
@Composable
fun ChatBackgroundSurface(
    presetId: String,
    customImagePath: String?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalOplosanPalette.current
    val customFile = remember(customImagePath) {
        customImagePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    Box(modifier = modifier) {
        if (customFile != null) {
            FileImage(
                path = customFile.absolutePath,
                modifier = Modifier.matchParentSize(),
                contentDescription = "Latar belakang chat kustom",
                contentScale = ContentScale.Crop
            )
            val scrimAlpha = if (palette == DarkOplosanPalette) 0.56f else 0.50f
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.background.copy(alpha = scrimAlpha))
            )
        } else {
            PresetBackgroundLayer(presetId = presetId, modifier = Modifier.matchParentSize())
        }
        content()
    }
}

/** Small preview used in the wallpaper picker tiles. */
@Composable
fun ChatBackgroundPreview(presetId: String, modifier: Modifier = Modifier) {
    PresetBackgroundLayer(presetId = presetId, modifier = modifier)
}

@Composable
private fun PresetBackgroundLayer(presetId: String, modifier: Modifier) {
    val palette = LocalOplosanPalette.current
    when (presetId) {
        ChatBackgrounds.BLUE_ID -> Box(
            modifier = modifier.background(
                Brush.verticalGradient(listOf(palette.blueSoft, palette.background, palette.background))
            )
        )

        ChatBackgrounds.RED_ID -> Box(
            modifier = modifier.background(
                Brush.verticalGradient(listOf(palette.redSoft, palette.background, palette.background))
            )
        )

        ChatBackgrounds.AMBER_ID -> Box(
            modifier = modifier.background(
                Brush.verticalGradient(listOf(palette.amberSoft, palette.background, palette.background))
            )
        )

        ChatBackgrounds.DOTS_ID -> {
            Box(modifier = modifier.background(palette.background))
            Canvas(modifier = modifier) {
                val step = 26.dp.toPx()
                val radius = 1.45.dp.toPx()
                val dotColor = if (palette == DarkOplosanPalette) {
                    OplosanBlueAccent.copy(alpha = 0.34f)
                } else {
                    OplosanBlue.copy(alpha = 0.16f)
                }
                val rowStep = step * 0.87f
                var row = 0
                var y = step / 2f
                while (y < size.height + step) {
                    var x = step / 2f + if (row % 2 == 0) 0f else step / 2f
                    while (x < size.width + step) {
                        drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                        x += step
                    }
                    y += rowStep
                    row += 1
                }
            }
        }

        else -> Box(modifier = modifier.background(palette.background))
    }
}
