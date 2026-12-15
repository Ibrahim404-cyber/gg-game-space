package com.zjx.gamebox.keymap

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjx.gamebox.core.Injector
import com.zjx.gamebox.ui.C
import com.zjx.gamebox.ui.GGTheme

/**
 * Positional keymap editor. Tap the screen to place the active key (A/B/C/D);
 * the floating gamepad then injects `input tap` at exactly that position.
 */
class KeymapEditorActivity : ComponentActivity() {

    private val keys = listOf("A", "B", "C", "D")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("gg_overlay", Context.MODE_PRIVATE)
        setContent {
            GGTheme {
                var active by remember { mutableStateOf("A") }
                var placedDirty by remember { mutableStateOf(0) }

                Column(Modifier.fillMaxSize().background(C.Ink)) {
                    // top bar
                    Column(Modifier.fillMaxWidth().background(C.Panel).padding(vertical = 12.dp, horizontal = 16.dp)) {
                        Text("Keymap Editor", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            keys.forEach { k ->
                                val sel = active == k
                                Button(
                                    onClick = { active = k },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (sel) C.Primary else C.Panel2,
                                        contentColor = Color.White,
                                    ),
                                ) { Text(if (sel) "● $k" else k, fontWeight = FontWeight.Bold) }
                            }
                        }
                        Text("Tap anywhere to set the position for key $active", color = C.TextDim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }

                    // placement surface (draws from prefs, writes on tap)
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(C.Panel2)
                            .pointerInput(active) {
                                detectTapGestures { pos ->
                                    BoxScopeSizeProvider.size?.let { sz ->
                                        prefs.edit()
                                            .putFloat("key_${active}_x", pos.x / sz.width)
                                            .putFloat("key_${active}_y", pos.y / sz.height)
                                            .apply()
                                        placedDirty++
                                    }
                                }
                            }
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            BoxScopeSizeProvider.size = this.size
                            keys.forEach { k ->
                                val mx = prefs.getFloat("key_${k}_x", 0.7f) * size.width
                                val my = prefs.getFloat("key_${k}_y", 0.72f) * size.height
                                drawCircle(color = if (k == active) C.Primary else Color(0x80FFFFFF), radius = 22f, center = Offset(mx, my))
                                drawCircle(color = Color.White, radius = 3f, center = Offset(mx, my))
                            }
                        }
                    }

                    // bottom actions
                    Row(Modifier.fillMaxWidth().background(C.Panel).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val dm = resources.displayMetrics
                                Injector.tap(
                                    (prefs.getFloat("key_${active}_x", 0.7f) * dm.widthPixels).toInt(),
                                    (prefs.getFloat("key_${active}_y", 0.72f) * dm.heightPixels).toInt(),
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = C.Success, contentColor = Color(0xFF04280F)),
                            modifier = Modifier.weight(1f),
                        ) { Text("Test $active", fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = { finish() },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = C.Primary, contentColor = Color.White),
                            modifier = Modifier.weight(1f),
                        ) { Text("Done", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

/** Simple shared box to expose the last-known surface size to the pointer handler. */
object BoxScopeSizeProvider {
    var size: androidx.compose.ui.geometry.Size? = null
}
