package com.penflex.mix.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun SkinPicker(onDismiss: () -> Unit, onPick: (Skin) -> Unit) {
    val current = SkinState.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(18.dp)
        Column(
            Modifier
                .fillMaxWidth(0.94f)
                .clip(shape)
                .background(Color(0xFF0F0F13))
                .border(1.dp, Color(0xFF2A2A30), shape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("DECK SKINS", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Pad("DONE", current.deckA, Modifier.width(90.dp).height(38.dp)) { onDismiss() }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (sk in Skins.all) {
                    SkinCard(sk, sk.id == current.id, Modifier.weight(1f)) { onPick(sk) }
                }
            }
        }
    }
}

@Composable
private fun SkinCard(skin: Skin, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val click by rememberUpdatedState(onClick)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(Color(0xFF15151A))
            .border(if (selected) 2.5.dp else 1.dp, if (selected) skin.deckA else Color(0xFF34343A), shape)
            .pointerInput(skin) { detectTapGestures { click() } }
    ) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) { drawSkinPreview(skin) }
        Column(Modifier.padding(10.dp)) {
            Text(skin.name, color = skin.deckA, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(skin.tagline, color = Color(0xFFA0A0AA), fontSize = 11.sp, maxLines = 2)
        }
    }
}
