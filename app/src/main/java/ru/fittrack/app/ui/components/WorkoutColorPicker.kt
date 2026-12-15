package ru.fittrack.app.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Отчуждаемый ColorPicker: только значение и onColorChange, без доступа к экрану/VM. */
@Composable
fun WorkoutColorPicker(
    currentColor: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val hsv = remember(currentColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(currentColor.toArgb(), it) }
    }
    val hue = hsv[0]
    val saturation = hsv[1]
    val brightness = hsv[2]
    var paletteSize by remember { mutableStateOf(IntSize.Zero) }

    fun select(position: Offset) {
        if (paletteSize.width <= 0 || paletteSize.height <= 0) return
        val h = (position.x / paletteSize.width).coerceIn(0f, 1f) * 359.9f
        val s = (position.y / paletteSize.height).coerceIn(0f, 1f)
        onColorChange(Color.hsv(h, s, brightness))
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(58.dp)
                    .background(currentColor, RoundedCornerShape(14.dp))
                    .border(1.dp, Color.DarkGray, RoundedCornerShape(14.dp))
            )
            Text("Свой цвет", style = MaterialTheme.typography.titleMedium)
        }
        Text("Яркость", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = brightness,
            onValueChange = { onColorChange(Color.hsv(hue, saturation, it)) },
            valueRange = 0.05f..1f
        )
        val rainbow = listOf(
            Color.Red, Color.Yellow, Color.Green, Color.Cyan,
            Color.Blue, Color.Magenta, Color.Red
        )
        Canvas(
            modifier = Modifier.fillMaxWidth().height(270.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                .onSizeChanged { paletteSize = it }
                .pointerInput(paletteSize, brightness) {
                    detectTapGestures(onTap = ::select)
                }
                .pointerInput(paletteSize, brightness) {
                    detectDragGestures(onDragStart = ::select) { change, _ ->
                        change.consume()
                        select(change.position)
                    }
                }
        ) {
            drawRect(Brush.horizontalGradient(rainbow))
            drawRect(Brush.verticalGradient(listOf(Color.White, Color.Transparent)))
            if (brightness < 1f) drawRect(Color.Black.copy(alpha = 1f - brightness))
            val center = Offset(
                x = (hue / 359.9f).coerceIn(0f, 1f) * size.width,
                y = saturation * size.height
            )
            drawCircle(Color.White, radius = 12.dp.toPx(), center = center, style = Stroke(width = 3.dp.toPx()))
            drawCircle(currentColor, radius = 9.dp.toPx(), center = center)
            drawCircle(Color.Black, radius = 9.dp.toPx(), center = center, style = Stroke(width = 1.dp.toPx()))
        }
        Text("Нажми или проведи пальцем по палитре", style = MaterialTheme.typography.bodySmall)
    }
}
