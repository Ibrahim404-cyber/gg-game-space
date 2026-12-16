package com.zjx.gamebox.ui

import android.app.Activity
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjx.gamebox.account.AccountStore
import com.zjx.gamebox.core.DeviceInfo
import com.zjx.gamebox.core.GameManager
import com.zjx.gamebox.core.Injector
import com.zjx.gamebox.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class Plugin(val title: String, val emoji: String)

val PLUGINS = listOf(
    Plugin("Edit keymap", "🎮"), Plugin("Macro", "⏺️"), Plugin("Virtual crosshair", "➕"),
    Plugin("FPS Booster", "🚀"), Plugin("Vision Booster", "🔆"), Plugin("FF Sensitivity", "🎯"),
    Plugin("Recoil control", "📉"), Plugin("Device info", "📊"), Plugin("CPS Statistics", "🖱️"),
    Plugin("Game timer", "⏱️"), Plugin("Do not disturb", "🔕"), Plugin("Sound effect", "🎚️"),
    Plugin("Screen stretch", "↔️"), Plugin("Resolution", "🖥️"), Plugin("Screen off", "🌙"),
    Plugin("Memory booster", "🧹"), Plugin("Process info", "📋"), Plugin("Unit converter", "🔄"),
)

// ============================================================================
// GAMES
// ============================================================================
@Composable
fun GamesScreen(activated: Boolean, onActivate: () -> Unit) {
    val context = LocalContext.current
    val games = remember { GameManager.loadGames(context) }
    var selected by remember { mutableStateOf<com.zjx.gamebox.core.InstalledGame?>(null) }
    var launching by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Games", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Surface(color = if (activated) C.Success.copy(alpha = 0.16f) else C.Warning, shape = RoundedCornerShape(100.dp)) {
                        Row(Modifier.clickable { onActivate() }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(if (activated) C.Success else C.White))
                            Spacer(Modifier.width(6.dp))
                            Text(if (activated) "Activated" else "Not activated", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    WarnPill("!", "RUN_IN_BACKGROUND permission") { onActivate() }
                    WarnPill("ℹ", if (activated) "Injection engine ready" else "Not activated. Activate to inject touches") { onActivate() }
                }
            }
        }

        items(games) { g ->
            GameCard(g, selected?.packageName == g.packageName) { selected = g }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).clickable { showAdd = true }, contentAlignment = Alignment.Center) {
                    ResImage(R.drawable.add_game_button_bg, Modifier.fillMaxSize(), ContentScale.FillBounds)
                    Text("+  Add Game", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier.height(36.dp).widthIn(min = 120.dp).clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = selected != null && !launching) {
                            selected?.let { g ->
                                launching = true
                                GameManager.launch(context, g)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ResImage(R.drawable.start_game_button_bg, Modifier.fillMaxSize(), ContentScale.FillBounds)
                    if (launching) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    else Text("Start Game", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }

    if (showAdd) AddGameSheet(onDismiss = { showAdd = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGameSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val apps = remember { GameManager.loadAllApps(context) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.Panel) {
        Column(Modifier.padding(20.dp)) {
            Text("Add Game", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("Tap an app to launch it", color = C.TextDim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            LazyColumn(Modifier.height(360.dp)) {
                lazyItems(apps) { g ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Panel2.copy(alpha = 0.7f))
                            .clickable { GameManager.launch(context, g); onDismiss() }.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(C.Primary.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Text((g.label.firstOrNull() ?: '?').uppercaseChar().toString(), color = C.Primary, fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(g.label, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCard(game: com.zjx.gamebox.core.InstalledGame, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.aspectRatio(150f / 202f)
            .clip(RoundedCornerShape(16.dp))
            .then(if (selected) Modifier.border(2.dp, C.Primary, RoundedCornerShape(16.dp)) else Modifier)
            .clickable { onClick() },
    ) {
        ResImage(R.drawable.start_game_item_bg, Modifier.fillMaxSize(), ContentScale.Crop)
        Column(
            Modifier.fillMaxSize().padding(vertical = 24.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val icon = remember(game.packageName) { game.icon?.toImageBitmapOrNull() }
            if (icon != null) {
                Image(icon, game.label, Modifier.size(84.dp))
            } else {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(C.Panel.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
                    Text((game.label.firstOrNull() ?: '?').uppercaseChar().toString(), fontSize = 28.sp, fontWeight = FontWeight.Black, color = C.Primary)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(game.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun WarnPill(icon: String, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(100.dp)).background(C.Warning)
            .border(1.dp, Color(0x80FFFFFF), RoundedCornerShape(100.dp))
            .clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Text(icon, fontSize = 11.sp, fontWeight = FontWeight.Black, color = C.Danger)
        }
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1f))
        Text("›", fontSize = 16.sp, color = Color(0xDDFFFFFF))
    }
}

// ============================================================================
// ACCOUNT
// ============================================================================
@Composable
fun AccountScreen(store: AccountStore) {
    var showLogin by remember { mutableStateOf(false) }
    var showTasks by remember { mutableStateOf(false) }
    var showMall by remember { mutableStateOf(false) }
    var showRedeem by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Account", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(C.Primary, C.SelectOrange))), contentAlignment = Alignment.Center) {
                    Text(store.nickname.firstOrNull()?.uppercaseChar()?.toString() ?: "G", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (store.loggedIn) store.nickname else "Please login your account", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White)
                    Text("Level ${store.level} · " + when (store.level) { 1 -> "Bronze" 2 -> "Silver" 3 -> "Gold" 4 -> "Platinum" 5 -> "Diamond" else -> "Master" }, fontSize = 12.sp, color = C.TextDim)
                }
                OutlinedButton(onClick = { showLogin = true }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = C.Peach)) {
                    Text(if (store.loggedIn) "Logout" else "Login")
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = C.Line)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Bronze", "Silver", "Gold", "Platinum", "Diamond", "Master").forEachIndexed { i, lv ->
                    val have = i < store.level
                    Box(
                        Modifier.clip(RoundedCornerShape(100.dp))
                            .then(if (have) Modifier.background(Brush.linearGradient(listOf(C.Primary, C.SelectOrange))) else Modifier.background(C.Peach.copy(alpha = 0.12f)))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(lv, fontSize = 10.sp, color = if (have) Color.White else C.Peach, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        GlassCard(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(C.Brown2, C.BrandBrown)))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (store.vip) "VIP · Active" else "VIP Plan", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                    Text(if (store.vip) "Premium features unlocked" else "Unlock premium keymap features", fontSize = 12.sp, color = C.TextDim)
                }
                Surface(color = C.Primary, shape = RoundedCornerShape(10.dp)) {
                    Text(if (store.vip) "✓" else "→", color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(Modifier.weight(1f).clickable { store.checkIn(); refresh++ }) {
                Text("Daily Check-in", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                Text(if (store.checkedInToday) "Completed ✓" else "Tap to claim +10", fontSize = 12.sp, color = C.TextDim)
            }
            GlassCard(Modifier.weight(1f)) {
                Text("${store.points}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                Text("Points", fontSize = 12.sp, color = C.TextDim)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("🎯" to "Task & reward" to { showTasks = true }, "🛒" to "Points Mall" to { showMall = true },
                "🎟" to "Redeem Code" to { showRedeem = true }, "🧾" to "History" to {}).forEach { (pair, onClick) ->
                GlassCard(Modifier.weight(1f).clickable { onClick() }) {
                    Text(pair.first, fontSize = 24.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(pair.second, fontSize = 12.sp, color = C.TextDim)
                }
            }
        }
        refresh
    }

    if (showLogin) LoginSheet(store, onDismiss = { showLogin = false })
    if (showTasks) TasksSheet(store, onDismiss = { showTasks = false })
    if (showMall) MallSheet(store, onDismiss = { showMall = false })
    if (showRedeem) RedeemSheet(store, onDismiss = { showRedeem = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoginSheet(store: AccountStore, onDismiss: () -> Unit) {
    var email by remember { mutableStateOf(store.email ?: "") }
    var code by remember { mutableStateOf("") }
    var invite by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.Panel) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (store.loggedIn) "Account" else "Login", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            if (store.loggedIn) {
                Text("Signed in as ${store.email}", color = C.TextDim, fontSize = 14.sp)
                Button(onClick = { store.logout(); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = C.Danger)) { Text("Logout") }
            } else {
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Verification code") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = C.Panel2)) { Text("Send") }
                }
                OutlinedTextField(invite, { invite = it }, label = { Text("Invitation code (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Button(onClick = {
                    if (email.contains("@") && code.length >= 4) {
                        store.email = email; store.nickname = email.substringBefore("@"); onDismiss()
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = C.Primary), modifier = Modifier.fillMaxWidth()) { Text("Login", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TasksSheet(store: AccountStore, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.Panel) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Task & Reward", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            AccountStore.TASKS.forEach { t ->
                val claimed = store.isTaskClaimed(t.id)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Panel2.copy(alpha = 0.7f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.title, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(t.kind, fontSize = 11.sp, color = C.TextDim)
                    }
                    Button(onClick = { store.claimTask(t.id) }, enabled = !claimed, colors = ButtonDefaults.buttonColors(containerColor = if (claimed) C.Panel2 else C.Primary, contentColor = Color.White)) {
                        Text(if (claimed) "Claimed" else "+${t.reward}")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MallSheet(store: AccountStore, onDismiss: () -> Unit) {
    val items = listOf("VIP Week" to 1500, "VIP Month" to 5000, "Custom Crosshair" to 800, "Macro Slot +5" to 1200, "Diamond chest" to 3000)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.Panel) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Points Mall", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("Your points: ${store.points}", color = C.Peach, fontSize = 13.sp)
            items.forEach { (name, cost) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Panel2.copy(alpha = 0.7f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🎁", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Color.White)
                    Button(onClick = { if (store.spend(cost)) store.vip = name.startsWith("VIP") }, enabled = store.points >= cost, colors = ButtonDefaults.buttonColors(containerColor = C.Primary, contentColor = Color.White)) {
                        Text("$cost")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RedeemSheet(store: AccountStore, onDismiss: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.Panel) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Redeem Code", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            OutlinedTextField(code, { code = it }, label = { Text("Enter code") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            result?.let { Text(it, color = if (it.startsWith("+")) C.Success else C.Danger, fontSize = 13.sp) }
            Button(onClick = {
                result = when (val g = store.redeem(code)) {
                    -1 -> "Code too short"
                    -2 -> "Code already redeemed"
                    else -> "+$g points added"
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = C.Primary), modifier = Modifier.fillMaxWidth()) { Text("Redeem", fontWeight = FontWeight.Bold) }
        }
    }
}

// ============================================================================
// LOTTERY
// ============================================================================
@Composable
fun LotteryScreen(store: AccountStore) {
    var rot by remember { mutableStateOf(0f) }
    var result by remember { mutableStateOf("—") }
    Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Lottery", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(270.dp)) {
            androidx.compose.foundation.Canvas(Modifier.size(270.dp).graphicsLayer { rotationZ = rot }) {
                val colors = listOf(C.Primary, Color(0xFFF7A35C), C.Brown2, C.SelectOrange, C.Peach, C.BrandBrown)
                val sweep = 360f / colors.size
                colors.forEachIndexed { i, c -> drawArc(c, startAngle = i * sweep - 90f, sweepAngle = sweep, useCenter = true) }
                drawCircle(Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f), radius = size.minDimension / 2 - 2f)
            }
            Text("▼", color = Color.White, fontSize = 24.sp, modifier = Modifier.align(Alignment.TopCenter))
            Box(Modifier.align(Alignment.Center).size(80.dp).clip(CircleShape).background(Color.White).border(4.dp, C.Primary, CircleShape), contentAlignment = Alignment.Center) {
                Text("SPIN", fontWeight = FontWeight.Black, color = C.Ink)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Points: ${store.points}", color = C.Peach, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Button(onClick = {
            if (!store.spend(20)) { result = "Need 20 points"; return@Button }
            rot += (1800 + (0..1080).random()).toFloat()
            val prizes = listOf(100, 50, 20, 0, 1, 500)
            val win = prizes.random()
            result = if (win > 0) { store.addPoints(win); "+$win points!" } else "Try again"
        }, colors = ButtonDefaults.buttonColors(containerColor = C.Primary), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)) {
            Text("Spin (cost 20 pts)", fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(10.dp))
        Text(result, color = if (result.startsWith("+")) C.Success else C.TextDim, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

// ============================================================================
// MORE
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    onOpenKeymap: () -> Unit,
    onOpenMacro: () -> Unit,
    onStartOverlay: () -> Unit,
    onScreenOff: () -> Unit,
    onActivate: () -> Unit,
) {
    val context = LocalContext.current
    var activeSheet by remember { mutableStateOf<Plugin?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Text("More", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Spacer(Modifier.height(16.dp))
        PLUGINS.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { p ->
                    Column(
                        Modifier.weight(1f).clickable {
                            when (p.title) {
                                "Edit keymap" -> onOpenKeymap()
                                "Macro" -> onOpenMacro()
                                "Virtual crosshair" -> onStartOverlay()
                                "Screen off" -> onScreenOff()
                                else -> activeSheet = p
                            }
                        }.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(C.Panel.copy(alpha = 0.8f)).border(1.dp, C.Line, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                            Text(p.emoji, fontSize = 24.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(p.title, fontSize = 10.sp, color = Color.White, lineHeight = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("ACTIVATION", fontSize = 12.sp, color = C.TextDim, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        listOf("👑" to "Root activation", "📶" to "Wireless activation", "🔌" to "Wired / Computer", "🛡️" to "Superuser check").forEach { (e, t) ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.clickable { onActivate() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(e, fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(t, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                    Text("›", fontSize = 18.sp, color = C.TextDim)
                }
            }
        }
    }

    activeSheet?.let { p -> PluginSheet(p, onDismiss = { activeSheet = null }) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PluginSheet(p: Plugin, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.Panel) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${p.emoji} ${p.title}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            when (p.title) {
                "FPS Booster" -> FpsMonitorView()
                "Vision Booster" -> BrightnessControl()
                "FF Sensitivity" -> SensitivityControl("ff")
                "Recoil control" -> RecoilControl()
                "Device info" -> DeviceInfoView()
                "CPS Statistics" -> CpsCounter()
                "Game timer" -> StopwatchView()
                "Do not disturb" -> DndControl()
                "Sound effect" -> VolumeControl()
                "Screen stretch", "Resolution" -> DisplayInfoCard()
                "Memory booster" -> MemoryBooster()
                "Process info" -> ProcessList()
                "Unit converter" -> Converter()
                else -> Text("Coming soon", color = C.TextDim)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Real plugin implementations
// ---------------------------------------------------------------------------
@Composable
private fun FpsMonitorView() {
    val context = LocalContext.current
    val info = remember { DeviceInfo(context) }
    var fps by remember { mutableStateOf(0) }
    var cpu by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        var frames = 0; var start = SystemClock.uptimeMillis()
        while (true) {
            androidx.compose.runtime.withFrameNanos { frames++ }
            if (SystemClock.uptimeMillis() - start >= 1000) {
                fps = frames; frames = 0; start = SystemClock.uptimeMillis()
                cpu = info.snapshot().cpuPercent
            }
        }
    }
    CardRow("FPS", "$fps")
    CardRow("CPU", "$cpu%")
}

@Composable
private fun BrightnessControl() {
    val context = LocalContext.current
    var v by remember { mutableStateOf(1f) }
    Text("Screen brightness", color = C.TextDim, fontSize = 13.sp)
    Slider(value = v, onValueChange = {
        v = it
        (context as? Activity)?.window?.attributes?.let { a -> a.screenBrightness = it; context.window.attributes = a }
    }, valueRange = 0.05f..1f)
}

@Composable
private fun SensitivityControl(tag: String) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("gg_settings", Context.MODE_PRIVATE)
    var v by remember { mutableStateOf(prefs.getFloat("${tag}_sens", 50f)) }
    Text("Sensitivity", color = C.TextDim, fontSize = 13.sp)
    Slider(value = v, onValueChange = { v = it; prefs.edit().putFloat("${tag}_sens", it).apply() }, valueRange = 1f..100f)
    Text("${v.toInt()} / 100", color = C.Peach, fontSize = 13.sp)
}

@Composable
private fun RecoilControl() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("gg_settings", Context.MODE_PRIVATE)
    var strength by remember { mutableStateOf(prefs.getFloat("recoil", 10f)) }
    Text("Pull-down strength", color = C.TextDim, fontSize = 13.sp)
    Slider(value = strength, onValueChange = { strength = it; prefs.edit().putFloat("recoil", it).apply() }, valueRange = 0f..50f)
    Button(onClick = {
        val dm = context.resources.displayMetrics
        Injector.swipe(dm.widthPixels / 2, dm.heightPixels / 2, dm.widthPixels / 2, dm.heightPixels / 2 + (strength * 2).toInt(), 80)
    }, colors = ButtonDefaults.buttonColors(containerColor = C.Primary), modifier = Modifier.fillMaxWidth()) { Text("Test pull-down") }
}

@Composable
private fun DeviceInfoView() {
    val context = LocalContext.current
    val info = remember { DeviceInfo(context) }
    var s by remember { mutableStateOf(info.snapshot()) }
    LaunchedEffect(Unit) { while (true) { s = info.snapshot(); delay(1000) } }
    MetricCard("CPU", "${s.cpuPercent}%")
    MetricCard("RAM", "${s.usedRamMb} / ${s.totalRamMb} MB")
    MetricCard("Battery", "${s.batteryPercent}%")
    MetricCard("Temperature", "${s.temperatureC}°C")
    MetricCard("Down / Up", "${s.downKbps} / ${s.upKbps} KB/s")
}

@Composable
private fun CpsCounter() {
    var taps by remember { mutableStateOf(0) }
    var cps by remember { mutableStateOf(0) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        if (running) {
            taps = 0
            var start = SystemClock.uptimeMillis()
            while (SystemClock.uptimeMillis() - start < 5000) { delay(20) }
            cps = (taps / 5.0).toInt()
            running = false
        }
    }
    Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(18.dp)).background(C.Panel2.copy(alpha = 0.7f)).clickable { if (running) taps++ }, contentAlignment = Alignment.Center) {
        Text(if (running) "$taps taps" else "Tap to start 5s test", color = Color.White, fontWeight = FontWeight.Bold)
    }
    Text("CPS: $cps", color = C.Peach, fontSize = 20.sp, fontWeight = FontWeight.Black)
}

@Composable
private fun StopwatchView() {
    var running by remember { mutableStateOf(false) }
    var millis by remember { mutableStateOf(0L) }
    LaunchedEffect(running) {
        var last = SystemClock.uptimeMillis()
        while (running) { delay(40); val now = SystemClock.uptimeMillis(); millis += now - last; last = now }
    }
    val t = millis
    val mm = t / 60000; val ss = (t / 1000) % 60; val cs = (t / 10) % 100
    Text("$mm:%02d.$cs".format(ss), color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = C.Primary), modifier = Modifier.weight(1f)) { Text(if (running) "Pause" else "Start") }
        Button(onClick = { millis = 0; running = false }, colors = ButtonDefaults.buttonColors(containerColor = C.Panel2), modifier = Modifier.weight(1f)) { Text("Reset") }
    }
}

@Composable
private fun DndControl() {
    val context = LocalContext.current
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    var granted by remember { mutableStateOf(nm.isNotificationPolicyAccessGranted) }
    val on = nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE
    if (!granted) {
        Text("Grant notification policy access to enable Do Not Disturb.", color = C.Danger, fontSize = 13.sp)
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }, colors = ButtonDefaults.buttonColors(containerColor = C.Primary), modifier = Modifier.fillMaxWidth()) { Text("Open settings") }
    } else {
        Button(onClick = {
            nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_NONE)
        }, colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Panel2 else C.Primary), modifier = Modifier.fillMaxWidth()) { Text(if (on) "Turn off DND" else "Turn on DND") }
    }
}

@Composable
private fun VolumeControl() {
    val context = LocalContext.current
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    var v by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    Text("Media volume", color = C.TextDim, fontSize = 13.sp)
    Slider(value = v.toFloat(), onValueChange = { v = it.toInt(); am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0) }, valueRange = 0f..max.toFloat())
}

@Composable
private fun DisplayInfoCard() {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    MetricCard("Resolution", "${dm.widthPixels} × ${dm.heightPixels}")
    MetricCard("Density", "${dm.densityDpi} dpi (x${dm.density})")
}

@Composable
private fun MemoryBooster() {
    val context = LocalContext.current
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    var result by remember { mutableStateOf<String?>(null) }
    Button(onClick = {
        var killed = 0
        try {
            am.runningAppProcesses?.forEach { p ->
                if (p.processName != context.packageName && p.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE) {
                    am.killBackgroundProcesses(p.processName); killed++
                }
            }
        } catch (t: Throwable) {}
        result = "Cleared $killed process(es)"
    }, colors = ButtonDefaults.buttonColors(containerColor = C.Success, contentColor = Color(0xFF04280F)), modifier = Modifier.fillMaxWidth()) { Text("Boost now") }
    result?.let { Text(it, color = C.TextDim, fontSize = 13.sp) }
}

@Composable
private fun ProcessList() {
    val context = LocalContext.current
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val procs = remember { try { am.runningAppProcesses ?: emptyList() } catch (t: Throwable) { emptyList() } }
    LazyColumn(Modifier.height(240.dp)) {
        lazyItems(procs) { p -> MetricCard(p.processName, "importance ${p.importance}") }
    }
}

@Composable
private fun Converter() {
    var input by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf(0) }
    val units = listOf("m → km", "km → mi", "mi → km", "cm → in", "in → cm")
    val value = input.toDoubleOrNull() ?: 0.0
    val out = when (unit) {
        0 -> value / 1000; 1 -> value * 0.621371; 2 -> value * 1.60934; 3 -> value / 2.54; else -> value * 2.54
    }
    Text("Length converter", color = C.TextDim, fontSize = 13.sp)
    OutlinedTextField(input, { input = it }, label = { Text("Value") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
    units.forEachIndexed { i, u ->
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (unit == i) C.Primary.copy(alpha = 0.2f) else C.Panel2.copy(alpha = 0.6f)).clickable { unit = i }.padding(12.dp)) { Text(u, color = Color.White) }
    }
    Text("Result: %.4f".format(out), color = C.Peach, fontSize = 20.sp, fontWeight = FontWeight.Black)
}

// ---------------------------------------------------------------------------
// small bits
// ---------------------------------------------------------------------------
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(C.Panel.copy(alpha = 0.72f))
            .border(1.dp, C.Line, RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) { content() }
}

@Composable
private fun CardRow(k: String, v: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Panel2.copy(alpha = 0.7f)).padding(14.dp)) {
        Text(k, Modifier.weight(1f), color = C.TextDim, fontSize = 13.sp)
        Text(v, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MetricCard(k: String, v: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Panel2.copy(alpha = 0.7f)).padding(14.dp)) {
        Text(k, Modifier.weight(1f), color = C.TextDim, fontSize = 13.sp)
        Text(v, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}
