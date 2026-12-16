package com.zjx.gamebox

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjx.gamebox.account.AccountStore
import com.zjx.gamebox.core.Injector
import com.zjx.gamebox.keymap.KeymapEditorActivity
import com.zjx.gamebox.keymap.MacroActivity
import com.zjx.gamebox.keymap.ScreenOffActivity
import com.zjx.gamebox.service.FloatingService
import com.zjx.gamebox.ui.*

class MainActivity : ComponentActivity() {

    private val accountStore by lazy { AccountStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Injector.refresh()

        setContent {
            GGTheme { App() }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun App() {
        var tab by remember { mutableStateOf(0) }
        var activated by remember { mutableStateOf(Injector.isActive()) }
        var showActivation by remember { mutableStateOf(false) }

        val tabs = listOf("Games", "Account", "Lottery", "More")
        val icons = listOf(Icons.Filled.PlayArrow, Icons.Filled.Person, Icons.Filled.Star, Icons.Filled.Menu)

        Box(Modifier.fillMaxSize().background(C.Ink)) {
            Box(Modifier.fillMaxSize().background(
                Brush.radialGradient(listOf(Color(0x8CF37016), Color.Transparent), center = androidx.compose.ui.geometry.Offset(1400f, -100f), radius = 1500f)
            ))
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        0 -> GamesScreen(activated = activated, onActivate = { showActivation = true })
                        1 -> AccountScreen(accountStore)
                        2 -> LotteryScreen(accountStore)
                        3 -> MoreScreen(
                            onOpenKeymap = { startActivity(Intent(this@MainActivity, KeymapEditorActivity::class.java)) },
                            onOpenMacro = { startActivity(Intent(this@MainActivity, MacroActivity::class.java)) },
                            onStartOverlay = { startOverlay() },
                            onScreenOff = { startActivity(Intent(this@MainActivity, ScreenOffActivity::class.java)) },
                            onActivate = { showActivation = true },
                        )
                    }
                }
                BottomBar(tab) { tab = it }
            }
            if (showActivation) ActivationSheet(onDismiss = { showActivation = false }, onActivated = { activated = true })
        }
    }

    @Composable
    private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
        val tabs = listOf("Games", "Account", "Lottery", "More")
        val icons = listOf(Icons.Filled.PlayArrow, Icons.Filled.Person, Icons.Filled.Star, Icons.Filled.Menu)
        Row(Modifier.fillMaxWidth().height(58.dp).background(C.TabBg).border(1.dp, Color(0x14FFFFFF))) {
            tabs.forEachIndexed { i, label ->
                val sel = i == selected
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .then(if (sel) Modifier.background(C.TabBg).border(1.dp, Color.White, RoundedCornerShape(10.dp)).padding(vertical = 2.dp) else Modifier)
                        .clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(icons[i], null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ActivationSheet(onDismiss: () -> Unit, onActivated: () -> Unit) {
        var root by remember { mutableStateOf(Injector.isActive()) }
        var checking by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { Injector.checkRoot { r -> root = r; checking = false } }

        ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.Panel) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Activation", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("GG Game Space injects touches as root (uid 0). Pick a method:", color = C.TextDim, fontSize = 13.sp)

                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Panel2.copy(alpha = 0.7f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("👑", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Root activation", fontWeight = FontWeight.Bold, color = Color.White)
                        Text(if (root) "Root detected — ready" else "No root / su not found", fontSize = 12.sp, color = if (root) C.Success else C.TextDim)
                    }
                    Button(onClick = {
                        checking = true
                        Injector.checkRoot { r ->
                            root = r; checking = false
                            if (r) { onActivated(); onDismiss() }
                        }
                    }, colors = ButtonDefaults.buttonColors(containerColor = if (root) C.Success else C.Panel2)) {
                        Text(if (checking) "Checking…" else if (root) "Activate" else "Re-check")
                    }
                }

                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Panel2.copy(alpha = 0.7f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("📶", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Wireless debugging", fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Open developer options to pair (ADB)", fontSize = 12.sp, color = C.TextDim)
                    }
                    Button(onClick = { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } }, colors = ButtonDefaults.buttonColors(containerColor = C.Panel2)) { Text("Open") }
                }

                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Panel2.copy(alpha = 0.7f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🔌", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Wired / Computer", fontWeight = FontWeight.Bold, color = Color.White)
                        Text("adb over USB from a PC", fontSize = 12.sp, color = C.TextDim)
                    }
                    Button(onClick = { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } }, colors = ButtonDefaults.buttonColors(containerColor = C.Panel2)) { Text("Open") }
                }
            }
        }
    }

    private fun startOverlay() {
        if (!FloatingService.canDrawOverlays(this)) {
            Toast.makeText(this, "Allow display over other apps to use the gamepad", Toast.LENGTH_LONG).show()
            runCatching {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
            return
        }
        FloatingService.start(this)
    }
}
