@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.ui.InternalComposeUiApi::class)

package com.lagradost.cloudstream3.desktop.player

import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import com.lagradost.cloudstream3.desktop.ui.screens.player.TvPlaybackState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import java.awt.event.MouseEvent
import kotlin.math.roundToInt

// SwingPanel embeds a heavyweight native child. A normal Compose sibling would be
// behind it. Render controls into a transparent surface and let mpv composite it.
internal class MpvOverlay {
    var size by mutableStateOf(IntSize.Zero)
    private var scene: ImageComposeScene? = null
    private var surface = IntSize.Zero

    fun pointer(e: MouseEvent, type: PointerEventType) {
        val target = scene ?: return
        val canvas = e.component
        if (canvas.width <= 0 || canvas.height <= 0) return
        val offset = Offset(e.x.toFloat() * surface.width / canvas.width, e.y.toFloat() * surface.height / canvas.height)
        val button = if (type == PointerEventType.Press || type == PointerEventType.Release) PointerButton.Primary else null
        target.sendPointerEvent(eventType = type, position = offset, button = button)
    }

    @Composable
    fun Render(controls: TvPlaybackState, submit: (String) -> Unit, content: @Composable () -> Unit) {
        val current by rememberUpdatedState(content)
        val send by rememberUpdatedState(submit)
        val output = size
        val visible = controls.visible
        LaunchedEffect(controls.interaction, visible, controls.paused, controls.menu, controls.dragging) {
            if (visible && !controls.paused && !controls.menu && !controls.dragging) {
                delay(5000)
                controls.visible = false
            }
        }
        LaunchedEffect(output, visible) {
            if (output.width <= 0 || output.height <= 0) return@LaunchedEffect
            if (!visible) {
                withContext(Dispatchers.IO) { send("overlay-remove 62") }
                return@LaunchedEffect
            }
            // Keep the transfer bounded on high-DPI displays. mpv scales to its own OSD dimensions.
            val scale = maxOf(1f, output.width / 1920f, output.height / 1200f)
            val width = (output.width / scale).roundToInt().coerceAtLeast(1)
            val height = (output.height / scale).roundToInt().coerceAtLeast(1)
            surface = IntSize(width, height)
            val density = minOf(1f, width / 600f, height / 320f)
            val layer = ImageComposeScene(width, height, density = Density(density)) { current() }
            scene = layer
            try {
                var first = true
                while (isActive) {
                    if (first || layer.hasInvalidations()) {
                        first = false
                        layer.render(System.nanoTime()).use { frame ->
                            withContext(Dispatchers.IO) { submitFrame(frame, output, send) }
                        }
                    }
                    delay(24)
                }
            } finally {
                if (scene === layer) scene = null
                layer.close()
            }
        }
    }

    // overlay-add copies BGRA pixels synchronously. Keep both Skia objects alive
    // until the command returns. Never queue a command containing this address.
    private fun submitFrame(frame: Image, output: IntSize, submit: (String) -> Unit) {
        frame.peekPixels()?.use { pixels ->
            check(pixels.info.colorType == ColorType.BGRA_8888 && pixels.info.colorAlphaType == ColorAlphaType.PREMUL)
            check(pixels.addr != 0L)
            val dimensions = if (frame.width == output.width && frame.height == output.height) "" else " ${output.width} ${output.height}"
            submit("overlay-add 62 0 0 &${pixels.addr} 0 bgra ${frame.width} ${frame.height} ${pixels.rowBytes}$dimensions")
        }
    }
}
