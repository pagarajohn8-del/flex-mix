package com.penflex.mix.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.penflex.mix.audio.Deck
import com.penflex.mix.audio.Track

/** Compose-observable mirror of one Deck. Writes go through here so UI and engine never disagree. */
class DeckUi(val deck: Deck, private val isB: Boolean) {
    /** Follows the active skin, so waveforms, platters and pads recolour instantly. */
    val color: Color get() = if (isB) SkinState.current.deckB else SkinState.current.deckA

    var title by mutableStateOf("Load a track")
    var loaded by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var error by mutableStateOf<String?>(null)
    var playing by mutableStateOf(false)

    var baseBpm by mutableFloatStateOf(0f)
    var tempo by mutableDoubleStateOf(1.0)
    var pitch by mutableFloatStateOf(0.5f)

    var eqHi by mutableFloatStateOf(0.5f)
    var eqMid by mutableFloatStateOf(0.5f)
    var eqLo by mutableFloatStateOf(0.5f)
    var vol by mutableFloatStateOf(0.85f)
    var filter by mutableFloatStateOf(0.5f)

    var loopBeats by mutableFloatStateOf(0f)
    var vocalOn by mutableStateOf(true)
    var bassOn by mutableStateOf(true)
    var musicOn by mutableStateOf(true)
    var fx by mutableIntStateOf(0)
    var fxWet by mutableFloatStateOf(0.5f)
    val cues = mutableStateListOf(false, false, false, false, false, false, false, false)

    fun setTrack(t: Track) {
        deck.playing = false
        deck.loopOn = false
        deck.hotCues.fill(-1.0)
        deck.cuePoint = 0.0
        deck.tempo = 1.0
        deck.gainVocal = 1f; deck.gainBass = 1f; deck.gainMusic = 1f
        deck.seek(0.0)
        deck.track = t
        title = t.title
        baseBpm = t.bpm
        tempo = 1.0; pitch = 0.5f
        loopBeats = 0f
        vocalOn = true; bassOn = true; musicOn = true
        for (i in 0 until 8) cues[i] = false
        loaded = true; loading = false; error = null
    }

    fun applyTempo(v: Double) {
        tempo = v
        deck.tempo = v
        pitch = ((v - 0.8) / 0.4).toFloat().coerceIn(0f, 1f)
    }

    fun setPitchSlider(p: Float) {
        pitch = p
        tempo = 0.8 + 0.4 * p
        deck.tempo = tempo
    }

    fun setEq(hi: Float = eqHi, mid: Float = eqMid, lo: Float = eqLo) {
        eqHi = hi; eqMid = mid; eqLo = lo
        deck.eqHigh = hi; deck.eqMid = mid; deck.eqLow = lo
    }

    fun setVolume(v: Float) { vol = v; deck.volume = v }

    fun applyFilter(v: Float) { filter = v; deck.filter = v * 2f - 1f }

    fun applyFx(type: Int) { fx = type; deck.fxType = type }
    fun applyFxWet(w: Float) { fxWet = w; deck.fxWet = w }

    fun toggleVocal() { vocalOn = !vocalOn; deck.gainVocal = if (vocalOn) 1f else 0f }
    fun toggleBass() { bassOn = !bassOn; deck.gainBass = if (bassOn) 1f else 0f }
    fun toggleMusic() { musicOn = !musicOn; deck.gainMusic = if (musicOn) 1f else 0f }
}
