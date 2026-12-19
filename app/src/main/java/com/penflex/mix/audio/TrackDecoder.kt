package com.penflex.mix.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

object TrackDecoder {

    fun displayName(ctx: Context, uri: Uri): String {
        try {
            ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && c.moveToFirst()) return c.getString(i).substringBeforeLast('.')
            }
        } catch (_: Exception) {
        }
        return uri.lastPathSegment ?: "Track"
    }

    fun decode(ctx: Context, uri: Uri, onProgress: (Float) -> Unit = {}): Track {
        val ex = MediaExtractor()
        ex.setDataSource(ctx, uri, null)
        var idx = -1
        var fmt: MediaFormat? = null
        for (i in 0 until ex.trackCount) {
            val f = ex.getTrackFormat(i)
            if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) { idx = i; fmt = f; break }
        }
        require(idx >= 0 && fmt != null) { "No audio track found" }
        ex.selectTrack(idx)
        val mime = fmt.getString(MediaFormat.KEY_MIME)!!
        var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val durUs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else 0L

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(fmt, null, null, 0)
        codec.start()

        var pcm = ShortArray(max(1, ((durUs / 1_000_000.0 + 2) * rate * 2).toInt()))
        var count = 0 // shorts written (stereo interleaved)
        val info = MediaCodec.BufferInfo()
        var inDone = false
        var outDone = false
        while (!outDone) {
            if (!inDone) {
                val ib = codec.dequeueInputBuffer(5000)
                if (ib >= 0) {
                    val buf = codec.getInputBuffer(ib)!!
                    val sz = ex.readSampleData(buf, 0)
                    if (sz < 0) {
                        codec.queueInputBuffer(ib, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inDone = true
                    } else {
                        codec.queueInputBuffer(ib, 0, sz, ex.sampleTime, 0)
                        if (durUs > 0) onProgress((ex.sampleTime.toFloat() / durUs).coerceIn(0f, 1f))
                        ex.advance()
                    }
                }
            }
            val ob = codec.dequeueOutputBuffer(info, 5000)
            if (ob >= 0) {
                if (info.size > 0) {
                    val ob2 = codec.getOutputBuffer(ob)!!
                    ob2.position(info.offset)
                    ob2.limit(info.offset + info.size)
                    val sb = ob2.order(java.nio.ByteOrder.nativeOrder()).asShortBuffer()
                    val total = sb.remaining()
                    val frames = total / ch
                    if ((count + frames * 2) > pcm.size) {
                        pcm = pcm.copyOf(max(pcm.size * 3 / 2, count + frames * 2 + 8192))
                    }
                    val tmp = ShortArray(total)
                    sb.get(tmp)
                    if (ch == 1) {
                        for (f in 0 until frames) { val s = tmp[f]; pcm[count++] = s; pcm[count++] = s }
                    } else {
                        for (f in 0 until frames) { pcm[count++] = tmp[f * ch]; pcm[count++] = tmp[f * ch + 1] }
                    }
                }
                codec.releaseOutputBuffer(ob, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
            } else if (ob == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val nf = codec.outputFormat
                rate = nf.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                ch = nf.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            }
        }
        codec.stop(); codec.release(); ex.release()

        val frames = count / 2
        require(frames > rate) { "Track too short" }
        // pad so interpolation can read 3 frames past the end
        val padded = if (pcm.size >= count + 8) pcm else pcm.copyOf(count + 8)

        val hop = max(1, rate / 100)
        val nPeaks = frames / hop
        val peaks = FloatArray(nPeaks)
        for (p in 0 until nPeaks) {
            var m = 0
            val base = p * hop * 2
            var j = 0
            while (j < hop * 2) {
                val a = abs(padded[base + j].toInt())
                if (a > m) m = a
                j += 2
            }
            peaks[p] = m / 32768f
        }
        val bins = 1200
        val overview = FloatArray(bins)
        for (b in 0 until bins) {
            val s = (b.toLong() * nPeaks / bins).toInt()
            val e = max(s + 1, ((b + 1).toLong() * nPeaks / bins).toInt())
            var m = 0f
            for (k in s until e.coerceAtMost(nPeaks)) if (peaks[k] > m) m = peaks[k]
            overview[b] = m
        }
        val (bpm, offset) = detectBpm(padded, frames, rate)
        return Track(displayName(ctx, uri), padded, frames, rate, bpm, offset, peaks, hop, overview)
    }

    /** Energy-flux onset envelope + autocorrelation. Returns bpm and first-beat offset in frames. */
    private fun detectBpm(pcm: ShortArray, frames: Int, rate: Int): Pair<Float, Double> {
        val win = 512
        val n = frames / win
        if (n < 200) return Pair(120f, 0.0)
        val env = FloatArray(n)
        var lp = 0f
        for (w in 0 until n) {
            var e = 0f
            val base = w * win * 2
            var j = 0
            while (j < win * 2) {
                val x = (pcm[base + j] + pcm[base + j + 1]) * (0.5f / 32768f)
                lp += (x - lp) * 0.08f          // bass emphasis
                e += lp * lp
                j += 2
            }
            env[w] = sqrt(e / win)
        }
        val flux = FloatArray(n)
        for (i in 1 until n) flux[i] = max(0f, env[i] - env[i - 1])
        val envRate = rate.toDouble() / win
        val minLag = (envRate * 60.0 / 180.0).toInt()
        val maxLag = (envRate * 60.0 / 70.0).toInt()
        var best = minLag
        var bestV = -1f
        for (lag in minLag..maxLag) {
            var s = 0f
            for (i in lag until n) s += flux[i] * flux[i - lag]
            // gentle prior toward 90..150 bpm
            val bpmL = 60.0 * envRate / lag
            val prior = if (bpmL in 90.0..150.0) 1.0f else 0.8f
            s *= prior
            if (s > bestV) { bestV = s; best = lag }
        }
        var bpm = (60.0 * envRate / best).toFloat()
        while (bpm < 80f) bpm *= 2
        while (bpm > 170f) bpm /= 2
        bpm = Math.round(bpm * 10f) / 10f
        // first strong onset in the first 12 s as beat grid origin
        val limit = minOf(n, (envRate * 12).toInt())
        var mx = 0f
        for (i in 0 until limit) mx = max(mx, flux[i])
        var first = 0
        for (i in 0 until limit) if (flux[i] > mx * 0.5f) { first = i; break }
        return Pair(bpm, first.toDouble() * win)
    }
}
