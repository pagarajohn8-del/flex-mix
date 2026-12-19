package com.penflex.mix.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** RBJ cookbook biquad. Double math inside for stability. */
class Biquad {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    fun process(x: Float): Float {
        val xd = x.toDouble()
        val y = b0 * xd + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = xd
        y2 = y1; y1 = y
        return y.toFloat()
    }

    private fun set(nb0: Double, nb1: Double, nb2: Double, na0: Double, na1: Double, na2: Double) {
        b0 = nb0 / na0; b1 = nb1 / na0; b2 = nb2 / na0
        a1 = na1 / na0; a2 = na2 / na0
    }

    fun lowPass(fs: Double, f: Double, q: Double) {
        val w = 2 * PI * f / fs
        val c = cos(w)
        val al = sin(w) / (2 * q)
        set((1 - c) / 2, 1 - c, (1 - c) / 2, 1 + al, -2 * c, 1 - al)
    }

    fun highPass(fs: Double, f: Double, q: Double) {
        val w = 2 * PI * f / fs
        val c = cos(w)
        val al = sin(w) / (2 * q)
        set((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + al, -2 * c, 1 - al)
    }

    fun peaking(fs: Double, f: Double, q: Double, gainDb: Double) {
        val a = 10.0.pow(gainDb / 40.0)
        val w = 2 * PI * f / fs
        val c = cos(w)
        val al = sin(w) / (2 * q)
        set(1 + al * a, -2 * c, 1 - al * a, 1 + al / a, -2 * c, 1 - al / a)
    }

    fun lowShelf(fs: Double, f: Double, gainDb: Double) {
        val a = 10.0.pow(gainDb / 40.0)
        val w = 2 * PI * f / fs
        val c = cos(w)
        val al = sin(w) / 2 * sqrt(2.0)
        val tsa = 2 * sqrt(a) * al
        set(
            a * ((a + 1) - (a - 1) * c + tsa),
            2 * a * ((a - 1) - (a + 1) * c),
            a * ((a + 1) - (a - 1) * c - tsa),
            (a + 1) + (a - 1) * c + tsa,
            -2 * ((a - 1) + (a + 1) * c),
            (a + 1) + (a - 1) * c - tsa
        )
    }

    fun highShelf(fs: Double, f: Double, gainDb: Double) {
        val a = 10.0.pow(gainDb / 40.0)
        val w = 2 * PI * f / fs
        val c = cos(w)
        val al = sin(w) / 2 * sqrt(2.0)
        val tsa = 2 * sqrt(a) * al
        set(
            a * ((a + 1) + (a - 1) * c + tsa),
            -2 * a * ((a - 1) + (a + 1) * c),
            a * ((a + 1) + (a - 1) * c - tsa),
            (a + 1) - (a - 1) * c + tsa,
            2 * ((a - 1) - (a + 1) * c),
            (a + 1) - (a - 1) * c - tsa
        )
    }
}

/** 3-band DJ style EQ (kill at minimum, +6 dB at maximum). */
class ThreeBandEq(private val fs: Double) {
    private val lowL = Biquad(); private val lowR = Biquad()
    private val midL = Biquad(); private val midR = Biquad()
    private val highL = Biquad(); private val highR = Biquad()
    private var cl = -1f
    private var cm = -1f
    private var ch = -1f

    private fun db(v: Float): Double =
        if (v < 0.02f) -50.0 else if (v < 0.5f) -40.0 + (v / 0.5) * 40.0 else (v - 0.5) / 0.5 * 6.0

    fun update(low: Float, mid: Float, high: Float) {
        if (low != cl) { cl = low; val g = db(low); lowL.lowShelf(fs, 250.0, g); lowR.lowShelf(fs, 250.0, g) }
        if (mid != cm) { cm = mid; val g = db(mid); midL.peaking(fs, 1200.0, 0.7, g); midR.peaking(fs, 1200.0, 0.7, g) }
        if (high != ch) { ch = high; val g = db(high); highL.highShelf(fs, 3500.0, g); highR.highShelf(fs, 3500.0, g) }
    }

    fun left(x: Float): Float = highL.process(midL.process(lowL.process(x)))
    fun right(x: Float): Float = highR.process(midR.process(lowR.process(x)))
}

private class Comb(size: Int, private val fb: Float, private val damp: Float) {
    private val buf = FloatArray(size)
    private var idx = 0
    private var store = 0f
    fun process(x: Float): Float {
        val out = buf[idx]
        store = out * (1f - damp) + store * damp
        buf[idx] = x + store * fb
        idx++
        if (idx >= buf.size) idx = 0
        return out
    }
}

private class Allpass(size: Int) {
    private val buf = FloatArray(size)
    private var idx = 0
    fun process(x: Float): Float {
        val b = buf[idx]
        val out = -x + b
        buf[idx] = x + b * 0.5f
        idx++
        if (idx >= buf.size) idx = 0
        return out
    }
}

private class Reverb(sr: Int, spread: Int) {
    private val k = sr / 44100.0
    private val combs = intArrayOf(1116, 1188, 1277, 1356).map {
        Comb(((it + spread) * k).toInt(), 0.84f, 0.25f)
    }
    private val allpass = intArrayOf(556, 441).map { Allpass(((it + spread) * k).toInt()) }
    fun process(x: Float): Float {
        var s = 0f
        for (c in combs) s += c.process(x * 0.25f)
        for (a in allpass) s = a.process(s)
        return s
    }
}

/** Per deck effect unit. type: 0 off, 1 echo, 2 flanger, 3 reverb, 4 crush. */
class DeckFx(private val sr: Int) {
    private val echoBuf = FloatArray(sr * 2 * 2)
    private var echoPos = 0
    private val flBuf = FloatArray(4096 * 2)
    private var flPos = 0
    private var lfo = 0.0
    private val revL = Reverb(sr, 0)
    private val revR = Reverb(sr, 23)
    private var holdL = 0f
    private var holdR = 0f
    private var holdCount = 0
    private var lastType = 0

    fun process(buf: FloatArray, n: Int, type: Int, wet: Float, bpm: Float) {
        if (type != lastType) {
            echoBuf.fill(0f); flBuf.fill(0f)
            lastType = type
        }
        if (type == 0 || wet < 0.01f) return
        when (type) {
            1 -> echo(buf, n, wet, bpm)
            2 -> flanger(buf, n, wet)
            3 -> reverb(buf, n, wet)
            4 -> crush(buf, n, wet)
        }
    }

    private fun echo(buf: FloatArray, n: Int, wet: Float, bpm: Float) {
        val len = echoBuf.size / 2
        val delay = (if (bpm > 40f) 60.0 / bpm * 0.75 else 0.375) * sr
        val d = delay.toInt().coerceIn(sr / 8, len - 1)
        for (i in 0 until n) {
            val l = buf[2 * i]
            val r = buf[2 * i + 1]
            var rp = echoPos - d
            if (rp < 0) rp += len
            val dl = echoBuf[2 * rp]
            val dr = echoBuf[2 * rp + 1]
            echoBuf[2 * echoPos] = l + dl * 0.55f
            echoBuf[2 * echoPos + 1] = r + dr * 0.55f
            buf[2 * i] = l + dl * wet
            buf[2 * i + 1] = r + dr * wet
            echoPos++
            if (echoPos >= len) echoPos = 0
        }
    }

    private fun flanger(buf: FloatArray, n: Int, wet: Float) {
        val len = 4096
        val inc = 2 * PI * 0.3 / sr
        for (i in 0 until n) {
            val l = buf[2 * i]
            val r = buf[2 * i + 1]
            lfo += inc
            val delayFrames = (2.5 + 2.0 * sin(lfo)) * sr / 1000.0
            var rp = flPos - delayFrames
            if (rp < 0) rp += len
            val i0 = floor(rp).toInt() % len
            val i1 = (i0 + 1) % len
            val fr = (rp - floor(rp)).toFloat()
            val dl = flBuf[2 * i0] * (1 - fr) + flBuf[2 * i1] * fr
            val dr = flBuf[2 * i0 + 1] * (1 - fr) + flBuf[2 * i1 + 1] * fr
            flBuf[2 * flPos] = l + dl * 0.5f
            flBuf[2 * flPos + 1] = r + dr * 0.5f
            buf[2 * i] = l + dl * wet
            buf[2 * i + 1] = r + dr * wet
            flPos++
            if (flPos >= len) flPos = 0
        }
    }

    private fun reverb(buf: FloatArray, n: Int, wet: Float) {
        for (i in 0 until n) {
            val l = buf[2 * i]
            val r = buf[2 * i + 1]
            val m = (l + r) * 0.5f
            buf[2 * i] = l + revL.process(m) * wet * 1.2f
            buf[2 * i + 1] = r + revR.process(m) * wet * 1.2f
        }
    }

    private fun crush(buf: FloatArray, n: Int, wet: Float) {
        val hold = 1 + (wet * 10).toInt()
        val levels = 2.0.pow(10.0 - wet * 6.0).toFloat()
        for (i in 0 until n) {
            if (holdCount <= 0) {
                holdL = Math.round(buf[2 * i] * levels) / levels
                holdR = Math.round(buf[2 * i + 1] * levels) / levels
                holdCount = hold
            }
            holdCount--
            buf[2 * i] = buf[2 * i] * 0.2f + holdL * 0.8f
            buf[2 * i + 1] = buf[2 * i + 1] * 0.2f + holdR * 0.8f
        }
    }
}

fun softClip(x: Float): Float {
    val a = abs(x)
    if (a <= 0.8f) return x
    val y = 0.8f + 0.2f * kotlin.math.tanh((a - 0.8f) / 0.2f)
    return if (x < 0) -y else y
}
