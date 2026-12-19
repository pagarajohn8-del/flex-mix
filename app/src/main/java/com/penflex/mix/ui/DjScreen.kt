package com.penflex.mix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penflex.mix.audio.MixerEngine
import com.penflex.mix.audio.SampleBank

@Composable
fun DjScreen(engine: MixerEngine, decks: Array<DeckUi>, onLoad: (Int) -> Unit, onSkin: (Skin) -> Unit) {
    var showSkins by remember { androidx.compose.runtime.mutableStateOf(false) }
    val frame = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            androidx.compose.runtime.withFrameNanos { t ->
                frame.longValue = t
                for (d in decks) d.playing = d.deck.playing
            }
        }
    }
    var xf by remember { mutableFloatStateOf(0.5f) }
    var master by remember { mutableFloatStateOf(0.9f) }

    Column(
        Modifier.fillMaxSize().skinBackground().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // ---- waveform strip ----
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            for (d in decks) {
                ZoomWave(d, frame, Modifier.fillMaxWidth().height(46.dp))
            }
            for (d in decks) {
                OverviewWave(d, frame, Modifier.fillMaxWidth().height(18.dp))
            }
        }

        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeckPanel(engine, decks[0], frame, onLoad = { onLoad(0) }, modifier = Modifier.weight(1f).fillMaxHeight())

            // ---- mixer ----
            Column(
                Modifier.width(340.dp).fillMaxHeight().skinPanel().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("PENFLEX MIX", color = TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Pad("SKINS", DeckA, Modifier.width(84.dp).fillMaxHeight()) { showSkins = true }
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                    Strip(decks[0], frame, mirrored = false, modifier = Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.width(26.dp).fillMaxHeight().padding(horizontal = 4.dp)) {
                        Meter(frame, { engine.masterLevel }, Modifier.weight(1f).fillMaxWidth())
                    }
                    Strip(decks[1], frame, mirrored = true, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("FILTER", color = DeckA, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        HFader(decks[0].filter, { decks[0].applyFilter(it) }, DeckA, Modifier.fillMaxWidth().height(28.dp), detent = 0.5f)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("FILTER", color = DeckB, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        HFader(decks[1].filter, { decks[1].applyFilter(it) }, DeckB, Modifier.fillMaxWidth().height(28.dp), detent = 0.5f)
                    }
                }
                Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("VOL", color = TextDim, fontSize = 10.sp, modifier = Modifier.width(30.dp))
                    HFader(master, { master = it; engine.masterVolume = it }, Ink, Modifier.weight(1f).height(28.dp))
                }
                Text("SAMPLER", color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                val sk = SkinState.current
                val padColors = listOf(sk.deckA, sk.deckA, sk.deckA, sk.deckB, sk.deckB, sk.accents[0], sk.accents[1], sk.accents[2])
                for (row in 0 until 2) {
                    Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until 4) {
                            val i = row * 4 + col
                            Pad(SampleBank.names[i].uppercase(), padColors[i], Modifier.weight(1f).fillMaxHeight(), active = false, fireOnPress = true) {
                                engine.triggerSample(i)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("A", color = DeckA, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp))
                    HFader(xf, { xf = it; engine.crossfader = it }, Ink, Modifier.weight(1f).height(44.dp), detent = 0.5f)
                    Text("B", color = DeckB, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp))
                }
            }

            DeckPanel(engine, decks[1], frame, onLoad = { onLoad(1) }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        if (showSkins) {
            SkinPicker(onDismiss = { showSkins = false }, onPick = onSkin)
        }
    }
}

@Composable
private fun Strip(ui: DeckUi, frame: androidx.compose.runtime.LongState, mirrored: Boolean, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        @Composable
        fun F(label: String, v: Float, detent: Float?, set: (Float) -> Unit) {
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                VFader(v, set, ui.color, Modifier.weight(1f).fillMaxWidth(), detent)
            }
        }
        @Composable
        fun Eq() {
            F("HI", ui.eqHi, 0.5f) { ui.setEq(hi = it) }
            F("MID", ui.eqMid, 0.5f) { ui.setEq(mid = it) }
            F("LO", ui.eqLo, 0.5f) { ui.setEq(lo = it) }
        }
        @Composable
        fun Vol() {
            Column(Modifier.weight(1.3f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("VOL", color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    if (!mirrored) {
                        VFader(ui.vol, { ui.setVolume(it) }, ui.color, Modifier.weight(1f).fillMaxHeight())
                        Meter(frame, { ui.deck.level }, Modifier.width(8.dp).fillMaxHeight())
                    } else {
                        Meter(frame, { ui.deck.level }, Modifier.width(8.dp).fillMaxHeight())
                        VFader(ui.vol, { ui.setVolume(it) }, ui.color, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
        if (!mirrored) { Eq(); Vol() } else { Vol(); Eq() }
    }
}

@Composable
private fun DeckPanel(
    engine: MixerEngine,
    ui: DeckUi,
    frame: androidx.compose.runtime.LongState,
    onLoad: () -> Unit,
    modifier: Modifier
) {
    val deck = ui.deck
    Column(
        modifier.skinPanel().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(ui.title, color = ui.color, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Platter(ui, frame, Modifier.fillMaxHeight())
            Column(Modifier.width(60.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PITCH", color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                VFader(ui.pitch, { ui.setPitchSlider(it) }, ui.color, Modifier.weight(1f).fillMaxWidth(), detent = 0.5f)
                Text(String.format("%+.1f%%", (ui.tempo - 1.0) * 100), color = Ink, fontSize = 11.sp)
            }
        }
        // transport
        Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pad("CUE", ui.color, Modifier.weight(1f).fillMaxHeight(), fireOnPress = true) { cueDeckToggle(deck) }
            Pad(if (ui.playing) "PAUSE" else "PLAY", ui.color, Modifier.weight(1.4f).fillMaxHeight(), active = ui.playing) {
                if (deck.track != null) deck.playing = !deck.playing
            }
            Pad("SYNC", ui.color, Modifier.weight(1f).fillMaxHeight()) {
                engine.sync(deck)
                ui.applyTempo(deck.tempo)
            }
            Pad("LOAD", ui.color, Modifier.weight(1f).fillMaxHeight()) { onLoad() }
        }
        // loops
        Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val sizes = listOf(0.5f to "1/2", 1f to "1", 2f to "2", 4f to "4", 8f to "8")
            for ((b, label) in sizes) {
                Pad("LOOP $label", ui.color, Modifier.weight(1f).fillMaxHeight(), active = ui.loopBeats == b) {
                    if (deck.track == null) return@Pad
                    if (ui.loopBeats == b) {
                        deck.loopOn = false; ui.loopBeats = 0f
                    } else {
                        engine.autoLoop(deck, b.toDouble()); ui.loopBeats = b
                    }
                }
            }
        }
        // hot cues
        Row(Modifier.fillMaxWidth().height(42.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until 8) {
                Pad(
                    "${i + 1}", CueColor, Modifier.weight(1f).fillMaxHeight(), active = ui.cues[i], fireOnPress = false,
                    onLong = { deck.hotCues[i] = -1.0; ui.cues[i] = false }
                ) {
                    if (deck.track == null) return@Pad
                    if (deck.hotCues[i] < 0) {
                        deck.hotCues[i] = deck.position
                        ui.cues[i] = true
                    } else {
                        deck.seek(deck.hotCues[i])
                    }
                }
            }
        }
        // stems
        Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("STEMS", color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
            Pad("VOCAL", ui.color, Modifier.weight(1f).fillMaxHeight(), active = ui.vocalOn) { ui.toggleVocal() }
            Pad("BASS", ui.color, Modifier.weight(1f).fillMaxHeight(), active = ui.bassOn) { ui.toggleBass() }
            Pad("MUSIC", ui.color, Modifier.weight(1f).fillMaxHeight(), active = ui.musicOn) { ui.toggleMusic() }
        }
        // fx
        Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val fxNames = listOf("OFF", "ECHO", "FLANGE", "REVERB", "CRUSH")
            for (i in fxNames.indices) {
                Pad(fxNames[i], ui.color, Modifier.weight(1f).fillMaxHeight(), active = ui.fx == i) { ui.applyFx(i) }
            }
        }
        Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("FX", color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
            HFader(ui.fxWet, { ui.applyFxWet(it) }, ui.color, Modifier.weight(1f).height(28.dp))
        }
        ui.error?.let { Text(it, color = Color(0xFFFF6B6B), fontSize = 11.sp) }
    }
}
