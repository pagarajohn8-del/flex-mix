package com.penflex.mix.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.content.Context
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.round

/** Procedural sample pads so the app is useful with zero files. Mono shorts at 44.1 kHz. */
object SampleBank {
    const val RATE = 44100
    val names = listOf("Kick", "Snare", "Clap", "Hat", "Open Hat", "Air Horn", "Laser", "Riser")
    val data: List<FloatArray> by lazy { names.indices.map { make(it) } }

    private fun make(i: Int): FloatArray {
        val r = java.util.Random(i * 7919L)
        fun n(sec: Double) = FloatArray((sec * RATE).toInt())
        return when (i) {
            0 -> n(0.45).also { b ->
                var ph = 0.0
                for (k in b.indices) {
                    val t = k.toDouble() / RATE
                    val f = 50 + 110 * Math.exp(-t * 28)
                    ph += 2 * PI * f / RATE
                    b[k] = (Math.sin(ph) * Math.exp(-t * 7)).toFloat()
                }
            }
            1 -> n(0.3).also { b ->
                var ph = 0.0
                for (k in b.indices) {
                    val t = k.toDouble() / RATE
                    ph += 2 * PI * 190 / RATE
                    b[k] = ((Math.sin(ph) * 0.5 + (r.nextFloat() * 2 - 1) * 0.7) * Math.exp(-t * 16)).toFloat()
                }
            }
            2 -> n(0.3).also { b ->
                for (k in b.indices) {
                    val t = k.toDouble() / RATE
                    val burst = if ((t % 0.012) < 0.006 && t < 0.036) 1.0 else 0.35
                    b[k] = ((r.nextFloat() * 2 - 1) * burst * Math.exp(-t * 18)).toFloat()
                }
            }
            3 -> n(0.12).also { b ->
                var prev = 0f
                for (k in b.indices) {
                    val t = k.toDouble() / RATE
                    val x = r.nextFloat() * 2 - 1
                    val hp = x - prev; prev = x
                    b[k] = (hp * Math.exp(-t * 45)).toFloat() * 0.8f
                }
            }
            4 -> n(0.5).also { b ->
                var prev = 0f
                for (k in b.indices) {
                    val t = k.toDouble() / RATE
                    val x = r.nextFloat() * 2 - 1
                    val hp = x - prev; prev = x
                    b[k] = (hp * Math.exp(-t * 9)).toFloat() * 0.6f
                }
            }
            5 -> n(1.0).also { b ->
                for (k in b.indices) {
                    val t = k.toDouble() / RATE
                    val env = (minOf(1.0, t * 40) * Math.exp(-max(0.0, t - 0.6) * 6)).toFloat()
                    val f = 460 + 25 * Math.sin(2 * PI * 6 * t)
                    var s = 0.0
                    for (h in 1..5) s += Math.sin(2 * PI * f * h * t) / h
                    b[k] = (s * 0.4 * env).toFloat()
                }
            }
            6 -> n(0.5).also { b ->
                var ph = 0.0
                for (k in b.indices) {
                    val t = k.toDouble() / RATE
                    ph += 2 * PI * (2600 * Math.exp(-t * 6) + 250) / RATE
                    b[k] = (Math.sin(ph) * Math.exp(-t * 4)).toFloat() * 0.7f
                }
            }
            else -> n(2.0).also { b ->
                var ph = 0.0
                for (k in b.indices) {
                    val t = k.toDouble() / RATE
                    ph += 2 * PI * (150 + 1600 * t * t / 2) / RATE
                    val env = (t / 2.0).coerceAtMost(1.0) * (if (t > 1.9) (2.0 - t) * 10 else 1.0)
                    b[k] = ((Math.sin(ph) * 0.5 + (r.nextFloat() * 2 - 1) * 0.15) * env).toFloat()
                }
            }
        }
    }
}

class MixerEngine(ctx: Context) {
    val sampleRate: Int
    val deckA: Deck
    val deckB: Deck

    @Volatile var crossfader = 0.5f          // 0 = A, 1 = B
    @Volatile var masterVolume = 0.9f
    @Volatile var masterLevel = 0f
    @Volatile var samplerVolume = 0.9f

    private val samplerVoices = arrayOfNulls<FloatArray>(4)
    private val samplerPos = IntArray(4)
    private var voiceNext = 0
    private val lock = Any()

    private val audioTrack: AudioTrack
    private val framesPerBuffer: Int
    @Volatile private var running = false
    private var thread: Thread? = null

    init {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val rateProp = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 48000
        sampleRate = rateProp
        val fpb = am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 256
        framesPerBuffer = max(fpb, 256)
        val minBuf = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
        val bufBytes = max(minBuf, framesPerBuffer * 2 * 4 * 2)
        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setBufferSizeInBytes(bufBytes)
            .build()
        deckA = Deck("A", sampleRate)
        deckB = Deck("B", sampleRate)
    }

    fun start() {
        if (running) return
        running = true
        audioTrack.play()
        thread = Thread({
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
            val n = framesPerBuffer
            val a = FloatArray(n * 2)
            val b = FloatArray(n * 2)
            val mix = FloatArray(n * 2)
            while (running) {
                deckA.render(a, n)
                deckB.render(b, n)
                val x = crossfader
                // equal power curve
                val ga = cos(x * PI / 2).toFloat() * deckA.volume
                val gb = cos((1f - x) * PI / 2).toFloat() * deckB.volume
                val mv = masterVolume
                var peak = 0f
                for (i in 0 until n * 2) mix[i] = a[i] * ga + b[i] * gb
                synchronized(lock) {
                    for (v in 0 until 4) {
                        val s = samplerVoices[v] ?: continue
                        var p = samplerPos[v]
                        for (f in 0 until n) {
                            if (p >= s.size) break
                            val w = s[p++] * samplerVolume * 0.8f
                            mix[2 * f] += w; mix[2 * f + 1] += w
                        }
                        samplerPos[v] = p
                        if (p >= s.size) samplerVoices[v] = null
                    }
                }
                for (i in 0 until n * 2) {
                    val y = softClip(mix[i] * mv)
                    mix[i] = y
                    val ay = if (y < 0) -y else y
                    if (ay > peak) peak = ay
                }
                masterLevel = max(peak, masterLevel * 0.85f)
                audioTrack.write(mix, 0, n * 2, AudioTrack.WRITE_BLOCKING)
            }
        }, "penflex-audio").also { it.start() }
    }

    fun stop() {
        running = false
        thread?.join(500)
        try { audioTrack.stop() } catch (_: Exception) {}
        audioTrack.release()
    }

    fun triggerSample(index: Int) {
        // source is 44.1 kHz; resample by nearest/linear to output rate once per trigger
        val src = SampleBank.data[index]
        val ratio = sampleRate.toDouble() / SampleBank.RATE
        val out = FloatArray((src.size * ratio).toInt())
        for (i in out.indices) {
            val p = i / ratio
            val i0 = p.toInt()
            val f = (p - i0).toFloat()
            val s0 = src[i0.coerceAtMost(src.size - 1)]
            val s1 = src[(i0 + 1).coerceAtMost(src.size - 1)]
            out[i] = s0 + (s1 - s0) * f
        }
        synchronized(lock) {
            samplerVoices[voiceNext] = out
            samplerPos[voiceNext] = 0
            voiceNext = (voiceNext + 1) % 4
        }
    }

    fun other(d: Deck) = if (d === deckA) deckB else deckA

    /** Match d's tempo to the other deck and snap phase to its nearest beat. */
    fun sync(d: Deck) {
        val o = other(d)
        val t = d.track ?: return
        val ot = o.track ?: return
        val targetBpm = ot.bpm * o.tempo
        d.tempo = (targetBpm / t.bpm).coerceIn(0.5, 1.5)
        // phase align
        val beatD = t.sampleRate * 60.0 / t.bpm
        val beatO = ot.sampleRate * 60.0 / ot.bpm
        val phaseO = (((o.position - ot.beatOffset) / beatO) % 1.0 + 1.0) % 1.0
        val phaseD = (((d.position - t.beatOffset) / beatD) % 1.0 + 1.0) % 1.0
        var diff = phaseO - phaseD
        if (diff > 0.5) diff -= 1.0
        if (diff < -0.5) diff += 1.0
        if (o.playing && d.playing) d.seek(d.position + diff * beatD)
    }

    fun snapToBeat(d: Deck, frame: Double): Double {
        val t = d.track ?: return frame
        val beat = t.sampleRate * 60.0 / t.bpm
        return t.beatOffset + round((frame - t.beatOffset) / beat) * beat
    }

    fun autoLoop(d: Deck, beats: Double) {
        val t = d.track ?: return
        val beat = t.sampleRate * 60.0 / t.bpm
        val start = snapToBeat(d, d.position)
        d.loopStart = start
        d.loopEnd = (start + beat * beats).coerceAtMost(t.frames - 4.0)
        d.loopOn = true
    }
}
