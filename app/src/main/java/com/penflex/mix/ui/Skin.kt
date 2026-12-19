package com.penflex.mix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class PadStyle { FLAT, NEON, BEVEL, GLASS, BRUTAL }
enum class KnobStyle { CAP, RIDGED, DOT, NEON, BLOCK }
enum class PlatterStyle { NEON, STROBE, MINIMAL, GLASS, SPLAT }
enum class BgStyle { SYNTH, METAL, PLAIN, AURORA, SPLATTER }

class Skin(
    val id: String,
    val name: String,
    val tagline: String,
    val bg: Color,
    val panel: Color,
    val panelHi: Color,
    val padBg: Color,
    val edge: Color,
    val textDim: Color,
    val text: Color,
    val deckA: Color,
    val deckB: Color,
    val onAccent: Color,
    val track: Color,
    val waveBg: Color,
    val accents: List<Color>,      // 0,1 = sampler extras, 2 = hot cue colour
    val meters: List<Color>,       // low, mid, hot
    val padStyle: PadStyle,
    val knob: KnobStyle,
    val platter: PlatterStyle,
    val bgStyle: BgStyle,
    val radius: Dp,
    val padRadius: Dp,
    val waveStep: Float,
    val waveWidth: Float,
    val bold: Boolean
)

object Skins {
    val all: List<Skin> = listOf(
        Skin(
            id = "synthwave", name = "Neon Grid", tagline = "Cyberpunk & 80s synthwave",
            bg = Color(0xFF0A0516), panel = Color(0xE6140A2B), panelHi = Color(0xFF1E1142),
            padBg = Color(0xFF1A0F38), edge = Color(0xFF5B2BB5), textDim = Color(0xFFB79CFF),
            text = Color(0xFFF3EBFF), deckA = Color(0xFFFF2E93), deckB = Color(0xFF00E5FF),
            onAccent = Color(0xFF0A0516), track = Color(0xFF05020D), waveBg = Color(0xCC0A0516),
            accents = listOf(Color(0xFFB46BFF), Color(0xFFFFD34D), Color(0xFFFFE14D)),
            meters = listOf(Color(0xFF00E5FF), Color(0xFFB46BFF), Color(0xFFFF2E93)),
            padStyle = PadStyle.NEON, knob = KnobStyle.NEON, platter = PlatterStyle.NEON, bgStyle = BgStyle.SYNTH,
            radius = 10.dp, padRadius = 4.dp, waveStep = 3f, waveWidth = 2f, bold = true
        ),
        Skin(
            id = "analog", name = "Studio 1200", tagline = "Tactile analog hardware",
            bg = Color(0xFF14110F), panel = Color(0xFF2A2623), panelHi = Color(0xFF3A352F),
            padBg = Color(0xFF3A3631), edge = Color(0xFF0D0C0B), textDim = Color(0xFFB8AE9C),
            text = Color(0xFFEDE6D6), deckA = Color(0xFFFFB020), deckB = Color(0xFF8BE04E),
            onAccent = Color(0xFF1A1208), track = Color(0xFF0B0A09), waveBg = Color(0xFF0D0B0A),
            accents = listOf(Color(0xFFE8E0CC), Color(0xFFFF5A3C), Color(0xFFFFE066)),
            meters = listOf(Color(0xFF8BE04E), Color(0xFFFFB020), Color(0xFFFF4D3C)),
            padStyle = PadStyle.BEVEL, knob = KnobStyle.RIDGED, platter = PlatterStyle.STROBE, bgStyle = BgStyle.METAL,
            radius = 6.dp, padRadius = 5.dp, waveStep = 4f, waveWidth = 2.5f, bold = true
        ),
        Skin(
            id = "oled", name = "Pure OLED", tagline = "Minimalist true-black",
            bg = Color(0xFF000000), panel = Color(0xFF080808), panelHi = Color(0xFF101010),
            padBg = Color(0xFF121212), edge = Color(0xFF1F1F1F), textDim = Color(0xFF6E6E73),
            text = Color(0xFFF2F2F7), deckA = Color(0xFFF2F2F7), deckB = Color(0xFF5AC8FA),
            onAccent = Color(0xFF000000), track = Color(0xFF1A1A1A), waveBg = Color(0xFF000000),
            accents = listOf(Color(0xFFFF9F0A), Color(0xFFBF5AF2), Color(0xFFFFD60A)),
            meters = listOf(Color(0xFF8E8E93), Color(0xFFF2F2F7), Color(0xFFFF453A)),
            padStyle = PadStyle.FLAT, knob = KnobStyle.DOT, platter = PlatterStyle.MINIMAL, bgStyle = BgStyle.PLAIN,
            radius = 16.dp, padRadius = 14.dp, waveStep = 3f, waveWidth = 1.5f, bold = false
        ),
        Skin(
            id = "glass", name = "Aurora Glass", tagline = "Holographic & iridescent glass",
            bg = Color(0xFF0A0B1E), panel = Color(0x1AFFFFFF), panelHi = Color(0x26FFFFFF),
            padBg = Color(0x1FFFFFFF), edge = Color(0x40FFFFFF), textDim = Color(0xFFB9C0E8),
            text = Color(0xFFF4F6FF), deckA = Color(0xFFFF8AE2), deckB = Color(0xFF7DF0FF),
            onAccent = Color(0xFF0B0C22), track = Color(0x33000000), waveBg = Color(0x33000000),
            accents = listOf(Color(0xFFC4FFB5), Color(0xFFB9A2FF), Color(0xFFFFF0A8)),
            meters = listOf(Color(0xFF7DF0FF), Color(0xFFB9A2FF), Color(0xFFFF8AE2)),
            padStyle = PadStyle.GLASS, knob = KnobStyle.CAP, platter = PlatterStyle.GLASS, bgStyle = BgStyle.AURORA,
            radius = 20.dp, padRadius = 12.dp, waveStep = 3f, waveWidth = 2f, bold = true
        ),
        Skin(
            id = "street", name = "Spray Paint", tagline = "Street art & splatter",
            bg = Color(0xFF121212), panel = Color(0xE81B1B1B), panelHi = Color(0xFF262626),
            padBg = Color(0xFF2A2A2A), edge = Color(0xFF000000), textDim = Color(0xFFBDBDBD),
            text = Color(0xFFFFFFFF), deckA = Color(0xFFFFE600), deckB = Color(0xFFFF2D95),
            onAccent = Color(0xFF000000), track = Color(0xFF000000), waveBg = Color(0xE0000000),
            accents = listOf(Color(0xFF00D1FF), Color(0xFF7CFF3A), Color(0xFF00D1FF)),
            meters = listOf(Color(0xFF7CFF3A), Color(0xFFFFE600), Color(0xFFFF2D95)),
            padStyle = PadStyle.BRUTAL, knob = KnobStyle.BLOCK, platter = PlatterStyle.SPLAT, bgStyle = BgStyle.SPLATTER,
            radius = 6.dp, padRadius = 3.dp, waveStep = 4f, waveWidth = 3f, bold = true
        )
    )

    fun byId(id: String?): Skin = all.firstOrNull { it.id == id } ?: all[0]
}

/** Global, Compose-observable current skin. Reading it in composition or in a draw block subscribes to changes. */
object SkinState {
    var current: Skin by mutableStateOf(Skins.all[0])
}

// -------- shared looks --------

fun Modifier.skinBackground(): Modifier = this.drawBehind { drawSkinBackground(SkinState.current) }

fun Modifier.skinPanel(): Modifier {
    val s = SkinState.current
    val shape = RoundedCornerShape(s.radius)
    return this.clip(shape).then(
        when (s.padStyle) {
            PadStyle.GLASS -> Modifier
                .background(Brush.linearGradient(listOf(Color(0x30FFFFFF), Color(0x0DFFFFFF))))
                .border(1.dp, Color(0x40FFFFFF), shape)
            PadStyle.BEVEL -> Modifier
                .background(Brush.verticalGradient(listOf(s.panelHi, s.panel)))
                .border(1.dp, s.edge, shape)
            PadStyle.NEON -> Modifier
                .background(s.panel)
                .border(1.dp, s.deckA.copy(alpha = 0.45f), shape)
            PadStyle.BRUTAL -> Modifier
                .background(s.panel)
                .border(3.dp, Color.Black, shape)
            PadStyle.FLAT -> Modifier
                .background(s.panel)
                .border(1.dp, s.edge, shape)
        }
    )
}

fun DrawScope.drawSkinBackground(s: Skin) {
    val w = size.width
    val h = size.height
    drawRect(s.bg)
    when (s.bgStyle) {
        BgStyle.PLAIN -> Unit
        BgStyle.SYNTH -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1A0A3A), s.bg, Color(0xFF12061F)), 0f, h))
            val sunC = Offset(w / 2f, h * 0.50f)
            val sunR = h * 0.26f
            drawCircle(
                Brush.verticalGradient(listOf(Color(0xFFFFD34D), Color(0xFFFF2E93)), sunC.y - sunR, sunC.y + sunR),
                sunR, sunC, alpha = 0.22f
            )
            val hy = h * 0.64f
            var y = hy
            var step = h * 0.012f
            while (y < h) {
                drawLine(Color(0x44FF2E93), Offset(0f, y), Offset(w, y), 1.5f)
                y += step; step *= 1.32f
            }
            for (i in -14..14) {
                drawLine(Color(0x44FF2E93), Offset(w / 2f + i * w * 0.015f, hy), Offset(w / 2f + i * w * 0.16f, h), 1.5f)
            }
        }
        BgStyle.METAL -> {
            var y = 0f
            var k = 0
            while (y < h) {
                drawLine(if (k % 2 == 0) Color(0x0DFFFFFF) else Color(0x08000000), Offset(0f, y), Offset(w, y), 1.5f)
                y += 2f; k++
            }
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color(0xAA000000)),
                    center = Offset(w / 2f, h / 2f), radius = maxOf(w, h) * 0.75f
                )
            )
        }
        BgStyle.AURORA -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0C26), Color(0xFF05060F))))
            fun blob(cx: Float, cy: Float, rad: Float, col: Color) {
                val c = Offset(cx, cy)
                drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.45f), Color.Transparent), c, rad), rad, c)
            }
            blob(w * 0.15f, h * 0.2f, h * 0.7f, Color(0xFFFF8AE2))
            blob(w * 0.85f, h * 0.25f, h * 0.65f, Color(0xFF7DF0FF))
            blob(w * 0.5f, h * 0.95f, h * 0.8f, Color(0xFFB9A2FF))
        }
        BgStyle.SPLATTER -> {
            val rnd = java.util.Random(42)
            val cols = listOf(Color(0xFFFFE600), Color(0xFFFF2D95), Color(0xFF00D1FF), Color(0xFF7CFF3A))
            val k = (h / 900f).coerceAtLeast(0.15f)
            repeat(26) {
                val cx = rnd.nextFloat() * w
                val cy = rnd.nextFloat() * h
                val rad = (12f + rnd.nextFloat() * 46f) * k
                val col = cols[rnd.nextInt(4)].copy(alpha = 0.55f)
                drawCircle(col, rad, Offset(cx, cy))
                repeat(7) {
                    val a = rnd.nextFloat() * 6.283f
                    val d = rad * (1.1f + rnd.nextFloat() * 1.4f)
                    drawCircle(col, rad * (0.1f + rnd.nextFloat() * 0.18f), Offset(cx + cos(a) * d, cy + sin(a) * d))
                }
                if (rnd.nextBoolean()) {
                    drawLine(col, Offset(cx, cy), Offset(cx, cy + rad * (1.5f + rnd.nextFloat() * 2.5f)), rad * 0.22f, StrokeCap.Round)
                }
            }
            drawRect(Color(0x55000000))
        }
    }
}

/** Small thumbnail used by the skin picker. */
fun DrawScope.drawSkinPreview(s: Skin) {
    drawSkinBackground(s)
    val w = size.width
    val h = size.height
    val r = h * 0.27f
    val centers = listOf(Offset(w * 0.24f, h * 0.45f), Offset(w * 0.76f, h * 0.45f))
    centers.forEachIndexed { i, c ->
        val col = if (i == 0) s.deckA else s.deckB
        drawCircle(Color.Black.copy(alpha = 0.6f), r, c)
        drawCircle(col, r, c, style = Stroke(3f))
        drawCircle(col, r * 0.35f, c)
    }
    drawRoundRect(s.panel, Offset(w * 0.42f, h * 0.12f), Size(w * 0.16f, h * 0.62f), CornerRadius(8f))
    for (i in 0..2) {
        val x = w * 0.45f + i * w * 0.045f
        drawLine(s.track, Offset(x, h * 0.2f), Offset(x, h * 0.66f), 4f)
        drawCircle(s.text, 5f, Offset(x, h * (0.3f + 0.1f * i)))
    }
    for (i in 0..7) {
        drawRoundRect(
            if (i % 3 == 0) s.deckA else s.padBg,
            Offset(w * 0.06f + i * w * 0.115f, h * 0.82f), Size(w * 0.09f, h * 0.1f),
            CornerRadius(s.padRadius.value * 0.6f)
        )
    }
}
