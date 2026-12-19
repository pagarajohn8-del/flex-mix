package com.penflex.mix.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penflex.mix.audio.Deck
import kotlin.math.abs

// Live colours from the active skin. Reading these subscribes the caller to skin changes.
val Bg: Color get() = SkinState.current.bg
val Panel: Color get() = SkinState.current.panel
val PanelHi: Color get() = SkinState.current.panelHi
val PadBg: Color get() = SkinState.current.padBg
val Edge: Color get() = SkinState.current.edge
val TextDim: Color get() = SkinState.current.textDim
val Ink: Color get() = SkinState.current.text
val DeckA: Color get() = SkinState.current.deckA
val DeckB: Color get() = SkinState.current.deckB
val CueColor: Color get() = SkinState.current.accents[2]

private fun Modifier.padLook(s: Skin, color: Color, active: Boolean, shape: Shape): Modifier = when (s.padStyle) {
    PadStyle.FLAT -> this.background(if (active) color else s.padBg, shape)

    PadStyle.NEON -> this
        .background(if (active) color else s.padBg, shape)
        .border(1.5.dp, color.copy(alpha = if (active) 1f else 0.55f), shape)
        .drawBehind {
            if (active) drawRect(
                Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color.Transparent), 0f, size.height * 0.6f)
            )
        }

    PadStyle.BEVEL -> this
        .background(
            Brush.verticalGradient(
                if (active) listOf(lerp(color, Color.White, 0.25f), color)
                else listOf(Color(0xFF47423B), Color(0xFF2F2B27))
            ), shape
        )
        .border(1.dp, s.edge, shape)
        .drawBehind {
            drawLine(Color(0x55FFFFFF), Offset(5f, 1.5f), Offset(size.width - 5f, 1.5f), 2f)
            drawLine(Color(0x66000000), Offset(5f, size.height - 1.5f), Offset(size.width - 5f, size.height - 1.5f), 2f)
        }

    PadStyle.GLASS -> this
        .background(
            if (active) Brush.linearGradient(listOf(Color(0xFFFF9AF0), Color(0xFF9AF0FF), Color(0xFFC4FFB5)))
            else Brush.linearGradient(listOf(Color(0x2EFFFFFF), Color(0x0FFFFFFF))),
            shape
        )
        .border(1.dp, if (active) Color(0x88FFFFFF) else s.edge, shape)

    PadStyle.BRUTAL -> this
        .background(if (active) color else s.padBg, shape)
        .border(if (active) 3.dp else 2.dp, Color.Black, shape)
}

@Composable
fun Pad(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    fireOnPress: Boolean = false,
    onLong: (() -> Unit)? = null,
    onTap: () -> Unit
) {
    val tap by rememberUpdatedState(onTap)
    val long by rememberUpdatedState(onLong)
    val s = SkinState.current
    val shape = RoundedCornerShape(s.padRadius)
    Box(
        modifier
            .clip(shape)
            .padLook(s, color, active, shape)
            .pointerInput(fireOnPress) {
                if (fireOnPress) {
                    awaitEachGesture {
                        awaitFirstDown()
                        tap()
                        waitForUpOrCancellation()
                    }
                } else {
                    detectTapGestures(onLongPress = { long?.invoke() }, onTap = { tap() })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (active) s.onAccent else s.text,
            fontSize = 12.sp,
            fontWeight = if (s.bold) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

private fun DrawScope.drawKnob(s: Skin, c: Offset, horiz: Boolean, kw: Float, color: Color) {
    fun origin(th: Float) = if (!horiz) Offset(c.x - kw / 2, c.y - th / 2) else Offset(c.x - th / 2, c.y - kw / 2)
    fun dims(th: Float) = if (!horiz) Size(kw, th) else Size(th, kw)
    fun indicator(th: Float) {
        if (!horiz) drawLine(color, Offset(c.x - kw / 2 + 4f, c.y), Offset(c.x + kw / 2 - 4f, c.y), 3f)
        else drawLine(color, Offset(c.x, c.y - kw / 2 + 4f), Offset(c.x, c.y + kw / 2 - 4f), 3f)
    }
    when (s.knob) {
        KnobStyle.CAP -> {
            drawRoundRect(s.text, origin(14f), dims(14f), CornerRadius(5f))
            indicator(14f)
        }
        KnobStyle.RIDGED -> {
            drawRoundRect(Color(0xFFBDB6A8), origin(26f), dims(26f), CornerRadius(3f))
            drawRoundRect(Color(0xFF0D0C0B), origin(26f), dims(26f), CornerRadius(3f), style = Stroke(1.5f))
            for (d in intArrayOf(-8, -4, 4, 8)) {
                if (!horiz) drawLine(Color(0x66000000), Offset(c.x - kw / 2 + 3f, c.y + d), Offset(c.x + kw / 2 - 3f, c.y + d), 1.5f)
                else drawLine(Color(0x66000000), Offset(c.x + d, c.y - kw / 2 + 3f), Offset(c.x + d, c.y + kw / 2 - 3f), 1.5f)
            }
            indicator(26f)
        }
        KnobStyle.DOT -> {
            drawCircle(s.text, 11f, c)
            drawCircle(color, 4f, c)
        }
        KnobStyle.NEON -> {
            drawRoundRect(Color(0xFF0B0614), origin(16f), dims(16f), CornerRadius(3f))
            drawRoundRect(color, origin(16f), dims(16f), CornerRadius(3f), style = Stroke(2.5f))
            indicator(16f)
        }
        KnobStyle.BLOCK -> {
            drawRect(Color.Black, origin(18f), dims(18f))
            drawRect(color, origin(18f), dims(18f), style = Stroke(3.5f))
        }
    }
}

@Composable
fun VFader(
    value: Float,
    onChange: (Float) -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
    detent: Float? = null
) {
    val cb by rememberUpdatedState(onChange)
    val s = SkinState.current
    Canvas(
        modifier.pointerInput(detent) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                val h = size.height.toFloat()
                fun upd(y: Float) {
                    var v = 1f - (y / h).coerceIn(0f, 1f)
                    if (detent != null && abs(v - detent) < 0.04f) v = detent
                    cb(v)
                }
                upd(down.position.y)
                do {
                    val ev = awaitPointerEvent()
                    ev.changes.forEach { if (it.pressed) { upd(it.position.y); it.consume() } }
                } while (ev.changes.any { it.pressed })
            }
        }
    ) {
        val w = size.width
        val h = size.height
        val tx = w / 2f
        val tw = if (s.knob == KnobStyle.DOT) 3f else 8f
        drawLine(s.track, Offset(tx, 6f), Offset(tx, h - 6f), tw, StrokeCap.Round)
        val ky = (h - 14f) * (1f - value) + 7f
        if (detent != null) {
            val dy = (h - 14f) * (1f - detent) + 7f
            drawLine(s.edge, Offset(tx - 10f, dy), Offset(tx + 10f, dy), 2f)
        }
        drawLine(color.copy(alpha = 0.6f), Offset(tx, h - 6f), Offset(tx, ky), tw, StrokeCap.Round)
        drawKnob(s, Offset(tx, ky), false, minOf(w * 0.8f, 46f), color)
    }
}

@Composable
fun HFader(
    value: Float,
    onChange: (Float) -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
    detent: Float? = null
) {
    val cb by rememberUpdatedState(onChange)
    val s = SkinState.current
    Canvas(
        modifier.pointerInput(detent) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                val w = size.width.toFloat()
                fun upd(x: Float) {
                    var v = (x / w).coerceIn(0f, 1f)
                    if (detent != null && abs(v - detent) < 0.04f) v = detent
                    cb(v)
                }
                upd(down.position.x)
                do {
                    val ev = awaitPointerEvent()
                    ev.changes.forEach { if (it.pressed) { upd(it.position.x); it.consume() } }
                } while (ev.changes.any { it.pressed })
            }
        }
    ) {
        val w = size.width
        val h = size.height
        val ty = h / 2f
        val tw = if (s.knob == KnobStyle.DOT) 3f else 8f
        drawLine(s.track, Offset(8f, ty), Offset(w - 8f, ty), tw, StrokeCap.Round)
        val kx = (w - 16f) * value + 8f
        if (detent != null) {
            val dx = (w - 16f) * detent + 8f
            drawLine(s.edge, Offset(dx, ty - 10f), Offset(dx, ty + 10f), 2f)
        }
        drawKnob(s, Offset(kx, ty), true, minOf(h * 0.8f, 40f), color)
    }
}

/** Vertical level meter driven by a deck or the master. */
@Composable
fun Meter(frame: LongState, level: () -> Float, modifier: Modifier = Modifier) {
    val s = SkinState.current
    Canvas(modifier) {
        frame.longValue
        val l = level().coerceIn(0f, 1f)
        drawRect(s.track)
        val n = 14
        val segH = size.height / n
        for (i in 0 until n) {
            val on = (i + 1f) / n <= l
            val c = when {
                i >= n - 2 -> s.meters[2]
                i >= n - 5 -> s.meters[1]
                else -> s.meters[0]
            }
            val y = size.height - (i + 1) * segH
            drawRect(if (on) c else c.copy(alpha = 0.12f), Offset(1f, y + 1f), Size(size.width - 2f, segH - 2f))
        }
    }
}

fun cueDeckToggle(deck: Deck) {
    if (deck.track == null) return
    if (deck.playing) {
        deck.playing = false
        deck.seek(deck.cuePoint)
    } else {
        deck.cuePoint = deck.position
    }
}
