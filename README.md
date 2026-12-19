# Penflex Mix (v0.1)

Free, ad-free, offline DJ app for the Xiaomi Pad 6 (landscape, 11-inch). Original design, no Edjing code or assets.

## Build the APK
1. Open this folder in Android Studio (Koala or newer, JDK 17). Let Gradle sync.
2. Build > Build Bundle(s) / APK(s) > Build APK(s). Pick the `release` variant for the optimized build.
3. Output: app/build/outputs/apk/release/app-release.apk. Copy to the tablet and install (allow unknown sources).
Command line: ./gradlew assembleRelease

## Features
- Two decks: scratchable platter, scrolling waveform, whole-track overview (tap to seek), BPM detection, pitch fader (+-20%), SYNC (tempo + beat phase)
- Mixer: 3-band EQ per deck, channel faders, crossfader (equal power), DJ filter, master volume, level meters
- FX per deck: Echo (beat-synced), Flanger, Reverb, Bit-crush with wet control
- 8 hot cues per deck (tap = set/jump, long-press = clear), auto loops 1/2 to 8 beats
- 8 built-in sampler pads (generated, no files needed)
- STEMS: Vocal / Bass / Music mute toggles (see note)
- Local files only (MP3, AAC, FLAC, WAV, OGG)

## Skins
Tap SKINS (top of the centre mixer) to switch. Your choice is remembered.
1. Neon Grid - cyberpunk / 80s synthwave: neon pads, sunset grid, glowing platter rings
2. Studio 1200 - tactile analog hardware: brushed metal, bevelled pads, ridged faders, strobe-dot platter, amber/green LEDs
3. Pure OLED - minimalist true black, flat pads, thin lines, saves battery on OLED screens
4. Aurora Glass - holographic / iridescent glass: translucent panels, colour-shifting pads, rainbow platter
5. Spray Paint - street art: paint splatter wall, thick black outlines, splattered platter
Skin backgrounds are drawn once and cached; only waveforms/platters redraw per frame, so skins do not affect audio or scratching.

## Stems note
These are DSP stems: bass = below 150 Hz, vocal = centre-panned 250 Hz to 4.2 kHz, music = the rest.
Fast and works live, but approximate, not AI separation. Real AI stems (Demucs-style) would be a later
pre-processing step per track.

## Xiaomi Pad 6 tuning
- Landscape locked, immersive full screen, screen kept on
- Low-latency float AudioTrack using the device's native sample rate and buffer size
- Audio on a dedicated urgent-priority thread, no allocation in the render loop
- R8 minify + resource shrinking in release

## Not included yet
Recording (you asked to skip it), streaming services, AI stems, key detection, library browser.
