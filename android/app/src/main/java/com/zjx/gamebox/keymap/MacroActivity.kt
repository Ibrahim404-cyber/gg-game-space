package com.zjx.gamebox.keymap

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjx.gamebox.core.Injector
import com.zjx.gamebox.ui.C
import com.zjx.gamebox.ui.GGTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tap recorder / player: record screen taps with timing, then replay them as
 * real `input tap` injections (root/Shizuku).
 */
class MacroActivity : ComponentActivity() {

    private data class Step(val x: Int, val y: Int, val delayMs: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dm = resources.displayMetrics
        setContent {
            GGTheme {
                var recording by remember { mutableStateOf(false) }
                var playing by remember { mutableStateOf(false) }
                var steps by remember { mutableStateOf(listOf<Step>()) }
                var lastTap by remember { mutableStateOf(0L) }
                val scope = rememberCoroutineScope()

                Column(Modifier.fillMaxSize().background(C.Ink)) {
                    Column(Modifier.fillMaxWidth().background(C.Panel).padding(14.dp)) {
                        Text("Macro Recorder", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(
                            if (recording) "● Recording — tap the gray area below in sequence" else "${steps.size} step(s) recorded",
                            color = if (recording) C.Danger else C.TextDim, fontSize = 12.sp,
                        )
                    }

                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(C.Panel2)
                            .pointerInput(recording) {
                                detectTapGestures {
                                    if (recording) {
                                        val now = SystemClock.uptimeMillis()
                                        val d = if (lastTap == 0L) 500 else (now - lastTap).toInt().coerceAtMost(5000)
                                        lastTap = now
                                        steps = steps + Step(it.x.toInt(), it.y.toInt(), d)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (steps.isEmpty()) Text("Tap here while recording", color = C.TextDim)
                        else Text("${steps.size} steps", color = C.TextDim, fontSize = 13.sp)
                    }

                    Row(Modifier.fillMaxWidth().background(C.Panel).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (recording) { recording = false } else { recording = true; steps = listOf(); lastTap = 0L }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (recording) C.Danger else C.Primary, contentColor = Color.White),
                            modifier = Modifier.weight(1f),
                        ) { Text(if (recording) "Stop" else "Record", fontWeight = FontWeight.Bold) }

                        Button(
                            onClick = {
                                if (steps.isEmpty() || playing) return@Button
                                playing = true
                                scope.launch {
                                    steps.forEach { s ->
                                        val ratio = dm.widthPixels / 1080f.coerceAtLeast(1f)
                                        // store raw; the editor and overlay share screen space here
                                        Injector.tap(s.x, s.y)
                                        delay(s.delayMs.toLong())
                                    }
                                    playing = false
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = C.Success, contentColor = Color(0xFF04280F)),
                            modifier = Modifier.weight(1f),
                            enabled = steps.isNotEmpty() && !playing,
                        ) { Text(if (playing) "Playing…" else "Play", fontWeight = FontWeight.Bold) }
                    }

                    Button(
                        onClick = { steps = listOf() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = C.Panel2, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                        enabled = steps.isNotEmpty(),
                    ) { Text("Clear", fontSize = 13.sp) }
                }
            }
        }
    }
}
