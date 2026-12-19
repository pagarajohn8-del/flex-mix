package com.penflex.mix

import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.penflex.mix.audio.MixerEngine
import com.penflex.mix.audio.TrackDecoder
import com.penflex.mix.ui.Bg
import com.penflex.mix.ui.DeckUi
import com.penflex.mix.ui.DjScreen
import com.penflex.mix.ui.SkinState
import com.penflex.mix.ui.Skins

class MainActivity : ComponentActivity() {
    private lateinit var engine: MixerEngine
    private lateinit var decks: Array<DeckUi>
    private var pendingDeck = 0

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) load(pendingDeck, uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        engine = MixerEngine(this)
        decks = arrayOf(DeckUi(engine.deckA, false), DeckUi(engine.deckB, true))
        val prefs = getSharedPreferences("penflex", MODE_PRIVATE)
        SkinState.current = Skins.byId(prefs.getString("skin", null))
        engine.start()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Bg)) {
                DjScreen(
                    engine, decks,
                    onLoad = { d ->
                        pendingDeck = d
                        picker.launch(arrayOf("audio/*"))
                    },
                    onSkin = { sk ->
                        SkinState.current = sk
                        prefs.edit().putString("skin", sk.id).apply()
                    }
                )
            }
        }
    }

    private fun load(index: Int, uri: Uri) {
        val ui = decks[index]
        ui.loading = true
        ui.progress = 0f
        ui.error = null
        ui.deck.playing = false
        Thread({
            try {
                val t = TrackDecoder.decode(applicationContext, uri) { p -> ui.progress = p }
                ui.setTrack(t)
            } catch (e: Throwable) {
                ui.loading = false
                ui.error = "Could not load: ${e.message ?: "unsupported file"}"
            }
        }, "decode-$index").start()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) engine.stop()
    }
}
