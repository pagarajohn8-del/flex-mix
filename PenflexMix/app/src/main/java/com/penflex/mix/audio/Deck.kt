package com.penflex.mix.audio

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

/** Decoded track. pcm is interleaved 16-bit stereo, only the first frames*2 shorts are valid. */
class Track(
    val title: String,
    val pcm: ShortArray,
    val frames: Int,
    val sampleRate: Int,
    val bpm: Float,
    val beatOffset: Double,
    val peaks: FloatArray,
    val peakHop: Int,
    val overview: FloatArray
) {
    val durationSec: Double get() = frames.toDouble() / sampleRate
}

/**
 * One virtual turntable. All fields touched by the UI are volatile; render() runs on the audio thread.
 */
class Deck(val name: String, private val outRate: Int) {
    @Volatile var track: Track? = null
    @Volatile var playing = false
    @Volatile var position = 0.0          // source frames
    @Volatile var tempo = 1.0             // playback ratio
    @Volatile var volume = 0.85f
    @Volatile var eqLow = 0.5f
    @Volatile var eqMid = 0.5f
    @Volatile var eqHigh = 0.5f
    @Volatile var filter = 0f             // -1 low-pass .. +1 high-pass
    @Volatile var loopOn = false
    @Volatile var loopStart = 0.0
    @Volatile var loopEnd = 0.0
    @Volatile var touching = false
    @Volatile var scratchRate = 0.0
    @Volatile var scratchStamp = 0L
    @Volatile var gainVocal = 1f
    @Volatile var gainBass = 1f
    @Volatile var gainMusic = 1f
    @Volatile var fxType = 0
    @Volatile var fxWet = 0.5f
    @Volatile var level = 0f
    @Volatile var cuePoint = 0.0
    @Volatile private var seekReq = -1.0
    val hotCues = DoubleArray(8) { -1.0 }

    private var curRate = 0.0
    private val fs = outRate.toDouble()
    private val eq = ThreeBandEq(fs)
    private val fx = DeckFx(outRate)

    // stems (DSP based): vocal = centre channel band, bass = low-pass, music = remainder
    private val bassL = Biquad().apply { lowPass(fs, 150.0, 0.707) }
    private val bassR = Biquad().apply { lowPass(fs, 150.0, 0.707) }
    private val vocHp = Biquad().apply { highPass(fs, 250.0, 0.707) }
    private val vocLp = Biquad().apply { lowPass(fs, 4200.0, 0.707) }
    private var gV = 1f
    private var gB = 1f
    private var gM = 1f

    private val filtL = Biquad()
    private val filtR = Biquad()
    private var lastFilter = 2f
    private var filtOn = false

    fun seek(frame: Double) { seekReq = frame }

    private fun updateFilter() {
        val v = filter
        if (v == lastFilter) return
        lastFilter = v
        filtOn = abs(v) > 0.03f
        if (!filtOn) return
        if (v < 0) {
            val f = 20000.0 * 10.0.pow(2.7 * v)
            filtL.lowPass(fs, f, 1.2); filtR.lowPass(fs, f, 1.2)
        } else {
            val f = 20.0 * 10.0.pow(2.7 * v)
            filtL.highPass(fs, f, 1.2); filtR.highPass(fs, f, 1.2)
        }
    }

    fun render(out: FloatArray, n: Int) {
        val t = track
        if (t == null) {
            java.util.Arrays.fill(out, 0, n * 2, 0f)
            level = 0f
            return
        }
        val srcStep = t.sampleRate / fs
        val sk = seekReq
        if (sk >= 0) {
            position = sk.coerceIn(0.0, (t.frames - 3).toDouble())
            seekReq = -1.0
        }
        var pos = position
        val touch = touching
        val target = when {
            touch -> if (System.nanoTime() - scratchStamp > 60_000_000L) 0.0 else scratchRate
            playing -> tempo
            else -> 0.0
        }
        val smooth = if (touch) 0.02 else 0.0015
        val data = t.pcm
        val lStart = loopStart
        val lEnd = loopEnd
        val looping = loopOn && lEnd > lStart + 64
        val maxPos = (t.frames - 3).toDouble()
        eq.update(eqLow, eqMid, eqHigh)
        updateFilter()
        val tv = gainVocal
        val tb = gainBass
        val tm = gainMusic
        var peak = 0f

        for (i in 0 until n) {
            curRate += (target - curRate) * smooth
            if (target == 0.0 && abs(curRate) < 1e-4) curRate = 0.0
            pos += curRate * srcStep
            if (looping && curRate > 0 && pos >= lEnd) {
                pos = lStart + (pos - lStart) % (lEnd - lStart)
            }
            if (pos < 0.0) { pos = 0.0; curRate = 0.0 }
            if (pos >= maxPos) {
                pos = maxPos
                curRate = 0.0
                if (playing) playing = false
            }
            val i0 = pos.toInt()
            val fr = (pos - i0).toFloat()
            val k = i0 * 2
            val l = (data[k] + (data[k + 2] - data[k]) * fr) * (1f / 32768f)
            val r = (data[k + 1] + (data[k + 3] - data[k + 1]) * fr) * (1f / 32768f)

            gV += (tv - gV) * 0.002f
            gB += (tb - gB) * 0.002f
            gM += (tm - gM) * 0.002f
            val mid = (l + r) * 0.5f
            val voc = vocLp.process(vocHp.process(mid))
            val bl = bassL.process(l)
            val br = bassR.process(r)
            val ml = l - voc - bl
            val mr = r - voc - br
            var xl = voc * gV + bl * gB + ml * gM
            var xr = voc * gV + br * gB + mr * gM

            xl = eq.left(xl)
            xr = eq.right(xr)
            if (filtOn) {
                xl = filtL.process(xl)
                xr = filtR.process(xr)
            }
            out[2 * i] = xl
            out[2 * i + 1] = xr
            peak = max(peak, max(abs(xl), abs(xr)))
        }
        position = pos
        level = max(peak, level * 0.85f)
        fx.process(out, n, fxType, fxWet, t.bpm * tempo.toFloat())
    }
}
