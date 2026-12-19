package com.penflex.mix.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Scrolling waveform centred on the playhead, with beat grid and loop region. */
@Composable
fun ZoomWave(ui: DeckUi, frame: LongState, modifier: Modifier = Modifier) {
    val s = SkinState.current
    Canvas(modifier) {
        frame.longValue
        drawRect(s.waveBg)
        val t = ui.deck.track ?: return@Canvas
        val pos = ui.deck.position
        val w = size.width
        val h = size.height
        val mid = h / 2f
        val seconds = 5.0
        val fpp = t.sampleRate * seconds / w
        val hop = t.peakHop.toDouble()
        val col = ui.color

        if (ui.deck.loopOn) {
            val a = (w / 2 + (ui.deck.loopStart - pos) / fpp).toFloat().coerceIn(0f, w)
            val b = (w / 2 + (ui.deck.loopEnd - pos) / fpp).toFloat().coerceIn(0f, w)
            drawRect(col.copy(alpha = 0.2f), Offset(a, 0f), Size((b - a).coerceAtLeast(0f), h))
        }
        val beat = t.sampleRate * 60.0 / t.bpm
        val firstK = ceil((pos - w / 2 * fpp - t.beatOffset) / beat).toInt()
        val lastK = floor((pos + w / 2 * fpp - t.beatOffset) / beat).toInt()
        for (k in firstK..lastK) {
            val x = (w / 2 + (t.beatOffset + k * beat - pos) / fpp).toFloat()
            val bar = ((k % 4) + 4) % 4 == 0
            drawLine(s.text.copy(alpha = if (bar) 0.4f else 0.13f), Offset(x, 0f), Offset(x, h), if (bar) 2f else 1f)
        }
        var x = 0f
        val step = s.waveStep
        while (x < w) {
            val f = pos + (x - w / 2) * fpp
            val pi = (f / hop).toInt()
            if (f >= 0 && pi < t.peaks.size) {
                val a = (t.peaks[pi] * mid * 0.95f).coerceAtLeast(1f)
                drawLine(
                    if (x < w / 2) col.copy(alpha = 0.5f) else col,
                    Offset(x, mid - a), Offset(x, mid + a), s.waveWidth
                )
            }
            x += step
        }
        for (i in 0 until 8) {
            val c = ui.deck.hotCues[i]
            if (c < 0) continue
            val cx = (w / 2 + (c - pos) / fpp).toFloat()
            if (cx in 0f..w) drawLine(s.accents[2], Offset(cx, 0f), Offset(cx, h), 2f)
        }
        drawLine(s.text, Offset(w / 2, 0f), Offset(w / 2, h), 2f)
    }
}

/** Whole-track overview. Tap or drag to seek. */
@Composable
fun OverviewWave(ui: DeckUi, frame: LongState, modifier: Modifier = Modifier) {
    val s = SkinState.current
    Canvas(
        modifier.pointerInput(ui) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val w = size.width.toFloat()
                fun seek(x: Float) {
                    val t = ui.deck.track ?: return
                    ui.deck.seek((x / w).coerceIn(0f, 1f) * t.frames.toDouble())
                }
                seek(down.position.x)
                do {
                    val ev = awaitPointerEvent()
                    ev.changes.forEach { if (it.pressed) { seek(it.position.x); it.consume() } }
                } while (ev.changes.any { it.pressed })
            }
        }
    ) {
        frame.longValue
        drawRect(s.track)
        val t = ui.deck.track ?: return@Canvas
        val w = size.width
        val h = size.height
        val ov = t.overview
        val px = (ui.deck.position / t.frames).toFloat() * w
        val col = ui.color
        for (i in ov.indices) {
            val x = i.toFloat() / ov.size * w
            val a = ov[i] * h * 0.5f
            drawLine(if (x < px) col else col.copy(alpha = 0.35f), Offset(x, h / 2 - a), Offset(x, h / 2 + a), 1.5f)
        }
        for (i in 0 until 8) {
            val c = ui.deck.hotCues[i]
            if (c >= 0) {
                val cx = (c / t.frames).toFloat() * w
                drawLine(s.accents[2], Offset(cx, 0f), Offset(cx, h), 2f)
            }
        }
        drawLine(s.text, Offset(px, 0f), Offset(px, h), 2f)
    }
}

private val GlassSweep = listOf(
    Color(0xFFFF8AE2), Color(0xFF7DF0FF), Color(0xFFC4FFB5), Color(0xFFB9A2FF), Color(0xFFFF8AE2)
)

@Composable
fun Platter(ui: DeckUi, frame: LongState, modifier: Modifier = Modifier) {
    val s = SkinState.current
    // angle, radius fraction, size fraction, colour index – stable per deck
    val splats = remember(ui) {
        val rnd = java.util.Random(ui.deck.name.hashCode().toLong() + 11L)
        List(16) { floatArrayOf(rnd.nextFloat() * 360f, 0.45f + rnd.nextFloat() * 0.5f, 0.03f + rnd.nextFloat() * 0.07f, rnd.nextInt(3).toFloat()) }
    }
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(ui.loaded) {
                if (!ui.loaded) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val deck = ui.deck
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    fun ang(p: Offset) = Math.toDegrees(atan2((p.y - cy).toDouble(), (p.x - cx).toDouble()))
                    deck.scratchRate = 0.0
                    deck.scratchStamp = System.nanoTime()
                    deck.touching = true
                    var last = ang(down.position)
                    var lastT = System.nanoTime()
                    down.consume()
                    do {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull() ?: break
                        if (c.pressed) {
                            val a = ang(c.position)
                            var d = a - last
                            if (d > 180) d -= 360
                            if (d < -180) d += 360
                            val now = System.nanoTime()
                            val dt = (now - lastT) / 1e9
                            if (dt > 0.003) {
                                // 200 deg/s = 33 1/3 rpm
                                deck.scratchRate = (d / 200.0 / dt).coerceIn(-10.0, 10.0)
                                deck.scratchStamp = now
                                last = a
                                lastT = now
                            }
                            c.consume()
                        }
                    } while (ev.changes.any { it.pressed })
                    deck.touching = false
                }
            }
        ) {
            frame.longValue
            val r = size.minDimension / 2f
            val c = center
            val t = ui.deck.track
            val col = ui.color
            val angle = if (t != null) ((ui.deck.position / t.sampleRate * 200.0) % 360.0).toFloat() else 0f

            when (s.platter) {
                PlatterStyle.NEON -> {
                    drawCircle(Color(0xFF07030F), r)
                    rotate(angle, c) {
                        for (i in 0..6) {
                            drawCircle(col.copy(alpha = if (i % 2 == 0) 0.4f else 0.18f), r * (0.93f - i * 0.075f), style = Stroke(1.6f))
                        }
                        drawCircle(Color(0xFF12082A), r * 0.4f)
                        drawCircle(col, r * 0.4f, style = Stroke(r * 0.02f))
                        drawLine(s.text, Offset(c.x, c.y - r * 0.6f), Offset(c.x, c.y - r * 0.92f), 5f, StrokeCap.Round)
                    }
                    drawCircle(col, r, style = Stroke(4f))
                }

                PlatterStyle.STROBE -> {
                    drawCircle(Color(0xFF9C968B), r)
                    drawCircle(Color(0xFF1C1A18), r * 0.86f)
                    rotate(angle, c) {
                        val circ = (2.0 * PI * r * 0.93).toFloat()
                        val period = circ / 120f
                        drawCircle(
                            Color(0xFF3A362F), r * 0.93f,
                            style = Stroke(r * 0.07f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(period * 0.35f, period * 0.65f)))
                        )
                        var rr = r * 0.82f
                        while (rr > r * 0.42f) {
                            drawCircle(Color(0xFF262421), rr, style = Stroke(1.2f))
                            rr -= r * 0.05f
                        }
                        drawCircle(Color(0xFF2A2724), r * 0.38f)
                        drawCircle(col, r * 0.38f, style = Stroke(r * 0.03f))
                        drawCircle(Color(0xFFBDB6A8), r * 0.03f)
                        drawLine(Color(0xFFEDE6D6), Offset(c.x, c.y - r * 0.5f), Offset(c.x, c.y - r * 0.8f), 5f, StrokeCap.Round)
                    }
                }

                PlatterStyle.MINIMAL -> {
                    drawCircle(Color(0xFF050505), r)
                    drawCircle(Color(0xFF1E1E1E), r, style = Stroke(2f))
                    drawCircle(Color(0xFF141414), r * 0.55f, style = Stroke(1.5f))
                    rotate(angle, c) {
                        drawCircle(col, r * 0.045f, Offset(c.x, c.y - r * 0.86f))
                        drawLine(Color(0xFF2A2A2A), Offset(c.x, c.y - r * 0.2f), Offset(c.x, c.y - r * 0.55f), 2f, StrokeCap.Round)
                    }
                }

                PlatterStyle.GLASS -> {
                    drawCircle(Color(0x14FFFFFF), r)
                    rotate(angle, c) {
                        drawCircle(Brush.sweepGradient(GlassSweep, c), r * 0.97f, c, alpha = 0.38f)
                        drawCircle(Color(0x1FFFFFFF), r * 0.62f)
                        drawCircle(Color(0x33FFFFFF), r * 0.38f)
                        drawCircle(col, r * 0.38f, style = Stroke(r * 0.02f))
                        drawLine(Color.White, Offset(c.x, c.y - r * 0.6f), Offset(c.x, c.y - r * 0.92f), 5f, StrokeCap.Round)
                    }
                    drawCircle(Color(0x88FFFFFF), r, style = Stroke(2f))
                }

                PlatterStyle.SPLAT -> {
                    drawCircle(Color(0xFF0C0C0C), r)
                    drawCircle(Color.Black, r, style = Stroke(6f))
                    val pal = listOf(s.deckA, s.deckB, s.accents[0])
                    rotate(angle, c) {
                        var rr = r * 0.92f
                        while (rr > r * 0.42f) {
                            drawCircle(Color(0xFF1A1A1A), rr, style = Stroke(1.5f))
                            rr -= r * 0.06f
                        }
                        for (sp in splats) {
                            val a = Math.toRadians(sp[0].toDouble())
                            val o = Offset(c.x + (cos(a) * sp[1] * r).toFloat(), c.y + (sin(a) * sp[1] * r).toFloat())
                            drawCircle(pal[sp[3].toInt()].copy(alpha = 0.8f), sp[2] * r, o)
                        }
                        drawCircle(col, r * 0.38f)
                        drawCircle(Color.Black, r * 0.38f, style = Stroke(r * 0.04f))
                        drawCircle(Color.Black, r * 0.04f)
                        drawLine(Color.White, Offset(c.x, c.y - r * 0.6f), Offset(c.x, c.y - r * 0.92f), 5f, StrokeCap.Round)
                    }
                }
            }

            if (t != null) {
                val prog = (ui.deck.position / t.frames).toFloat()
                val inset = r * 0.025f
                drawArc(
                    col, -90f, prog * 360f, false,
                    Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
                    style = Stroke(r * 0.02f, cap = StrokeCap.Round)
                )
            }
            // tonearm
            val armBase = Offset(size.width * 0.93f, size.height * 0.07f)
            drawLine(s.textDim, armBase, Offset(size.width * 0.66f, size.height * 0.36f), 6f, StrokeCap.Round)
            drawCircle(s.edge, r * 0.07f, armBase)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (ui.loading) {
                Text("Loading ${(ui.progress * 100).toInt()}%", color = s.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            } else if (ui.loaded) {
                Text(
                    String.format("%.1f", ui.baseBpm * ui.tempo),
                    color = s.text, fontSize = 34.sp, fontWeight = FontWeight.Bold
                )
                Text("BPM", color = ui.color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            } else {
                Text("LOAD", color = s.textDim, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}
