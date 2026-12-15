package com.zjx.gamebox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** GG Game Space — recreation of com.zjx.gamebox (colors/layout/UI extracted from the 2.1.9 APK). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GGTheme { App() } }
    }
}

// ---------------------------------------------------------------------------
// Theme colors (verbatim from res/values/colors.xml)
// ---------------------------------------------------------------------------
object C {
    val Primary = Color(0xFFF37016)
    val Primary2 = Color(0xFFF36916)
    val PrimaryDark = Color(0xFFE37030)
    val Peach = Color(0xFFFFA36D)
    val BrandBrown = Color(0xFF7B210B)
    val Brown2 = Color(0xFF971900)
    val SelectOrange = Color(0xFFBA4F0F)
    val TabBg = Color(0x85971C00)
    val Overlay = Color(0x61971900)
    val Warning = Color(0x8CCA1F24)
    val Danger = Color(0xFFF14668)
    val Success = Color(0xFF48C78E)
    val Amber = Color(0xFFFFB020)
    val Ink = Color(0xFF120D0A)
    val Panel = Color(0xFF1B130D)
    val Panel2 = Color(0xFF241A12)
    val Line = Color(0x24FFA766)
    val TextDim = Color(0x9EFFF7F1)
    val White = Color(0xFFFFFFFF)
}

private val darkScheme = darkColorScheme(
    primary = C.Primary, onPrimary = Color.White,
    secondary = C.Peach,
    background = C.Ink, surface = C.Panel,
    onBackground = Color.White, onSurface = Color.White,
)

@Composable
fun GGTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkScheme, content = content)
}

// ---------------------------------------------------------------------------
// Data
// ---------------------------------------------------------------------------
data class Game(val name: String, val emoji: String)
data class Plug(val title: String, val emoji: String)

val sampleGames = listOf(
    Game("Free Fire", "🎯"), Game("PUBG Mobile", "🪖"), Game("COD Mobile", "🔫"),
    Game("BGMI", "🛡️"), Game("Genshin Impact", "⚔️"), Game("Minecraft", "⛏️"),
)
val plugs = listOf(
    Plug("Edit keymap", "🎮"), Plug("Macro", "⏺️"), Plug("Virtual crosshair", "➕"),
    Plug("FPS Booster", "🚀"), Plug("Vision Booster", "🔍"), Plug("FF Sensitivity", "🎯"),
    Plug("Recoil control", "📉"), Plug("Device info", "📊"), Plug("CPS Statistics", "🖱️"),
    Plug("Game timer", "⏱️"), Plug("Do not disturb", "🔕"), Plug("Sound effect", "🎚️"),
    Plug("Screen stretch", "↔️"), Plug("Resolution", "🖥️"), Plug("Screen off", "🌙"),
    Plug("Memory booster", "🧹"), Plug("Process info", "📋"), Plug("Unit converter", "🔄"),
)
val accountTabs = listOf("Games", "Account", "Lottery", "More")
val accountIcons = listOf(Icons.Filled.VideogameAsset, Icons.Filled.Person, Icons.Filled.Casino, Icons.Filled.Menu)

// ---------------------------------------------------------------------------
// App shell
// ---------------------------------------------------------------------------
@Composable
fun App() {
    var tab by remember { mutableStateOf(0) }
    var games by remember { mutableStateOf(sampleGames) }
    var selected by remember { mutableStateOf(-1) }
    var points by remember { mutableStateOf(120) }
    var checkedIn by remember { mutableStateOf(false) }
    var loggedIn by remember { mutableStateOf(false) }
    var drawer by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(C.Ink)) {
        // radial orange glow background
        Box(Modifier.fillMaxSize().background(
            Brush.radialGradient(
                listOf(Color(0x8CF37016), Color.Transparent),
                center = Offset(1200f, 0f), radius = 1400f,
            )
        ))
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(C.Panel, C.Ink))
        ))

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> GamesScreen(games, selected, onSelect = { selected = it },
                        onAdd = { games = games + Game("New Game", "🕹️") })
                    1 -> AccountScreen(loggedIn, points, checkedIn,
                        onLogin = { loggedIn = !loggedIn }, onCheckIn = {
                            if (!checkedIn) { checkedIn = true; points += 15 } })
                    2 -> LotteryScreen(points, onSpend = { points = (points - 20).coerceAtLeast(0) })
                    3 -> MoreScreen(onOpenDrawer = { drawer = true })
                }
            }
            BottomBar(tab) { tab = it }
        }

        if (drawer) {
            DrawerMenu(plugs, onClose = { drawer = false })
        }
    }
}

// ---------------------------------------------------------------------------
// Bottom navigation (matches the 42dp TabLayout)
// ---------------------------------------------------------------------------
@Composable
fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(58.dp).background(C.TabBg)
            .border(1.dp, Color(0x14FFFFFF)),
    ) {
        accountTabs.forEachIndexed { i, label ->
            val isSel = i == selected
            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .then(if (isSel) Modifier.background(C.TabBg).border(1.dp, C.White, RoundedCornerShape(10.dp)).padding(vertical = 2.dp)
                           else Modifier)
                    .clickable { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(accountIcons[i], null, tint = C.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(2.dp))
                Text(label, color = C.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shared components
// ---------------------------------------------------------------------------
@Composable
fun ScreenTitle(text: String) {
    Text(text, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = C.White)
}

@Composable
fun WarnPill(icon: String, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(100.dp)).background(C.Warning)
            .border(1.dp, Color(0x80FFFFFF), RoundedCornerShape(100.dp))
            .clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(16.dp).clip(CircleShape).background(C.White), contentAlignment = Alignment.Center) {
            Text(icon, fontSize = 11.sp, fontWeight = FontWeight.Black, color = C.Danger)
        }
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 12.sp, color = C.White, modifier = Modifier.weight(1f))
        Text("›", fontSize = 16.sp, color = Color(0xDDFFFFFF))
    }
}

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
fun StartButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = C.Primary),
        modifier = Modifier.height(38.dp),
    ) { Text("Start Game", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = C.White) }
}

// ---------------------------------------------------------------------------
// Games screen
// ---------------------------------------------------------------------------
@Composable
fun GamesScreen(games: List<Game>, selected: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp)) {
        ScreenTitle("Games")
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            WarnPill("!", "RUN_IN_BACKGROUND permission") {}
            WarnPill("ℹ", "Not activated. Activate to use all features") {}
        }
        Spacer(Modifier.height(16.dp))
        LazyVerticalGrid(GridCells.Fixed(3), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false) {
            items(games.indices.toList()) { i ->
                GameCard(games[i], selected == i) { onSelect(i) }
            }
            item {
                Column(
                    Modifier.aspectRatio(150f / 202f).clip(RoundedCornerShape(16.dp))
                        .background(C.Primary.copy(alpha = 0.08f))
                        .border(1.dp, C.Line, RoundedCornerShape(16.dp))
                        .clickable { onAdd() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("＋", fontSize = 30.sp, color = C.TextDim)
                    Spacer(Modifier.height(8.dp))
                    Text("Add Game", fontSize = 12.sp, color = C.TextDim)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {}, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = C.White),
                modifier = Modifier.height(32.dp)) { Text("+  Add Game", fontSize = 12.sp) }
            Spacer(Modifier.width(12.dp))
            StartButton(enabled = selected >= 0) {}
        }
    }
}

@Composable
fun GameCard(game: Game, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.aspectRatio(150f / 202f).clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(C.Peach.copy(alpha = 0.16f), C.Brown2.copy(alpha = 0.14f))))
            .then(if (selected) Modifier.border(1.dp, C.Primary, RoundedCornerShape(16.dp)) else Modifier.border(1.dp, C.Line, RoundedCornerShape(16.dp)))
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(C.Panel.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
            Text(game.emoji, fontSize = 30.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(game.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.White,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp))
    }
}

// ---------------------------------------------------------------------------
// Account screen
// ---------------------------------------------------------------------------
@Composable
fun AccountScreen(loggedIn: Boolean, points: Int, checkedIn: Boolean, onLogin: () -> Unit, onCheckIn: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("Account")
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(C.Primary, C.SelectOrange))), contentAlignment = Alignment.Center) {
                    Text("G", fontSize = 22.sp, fontWeight = FontWeight.Black, color = C.White)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (loggedIn) "GG Player" else "Please login your account", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = C.White)
                    Text("Level 1 · Bronze", fontSize = 12.sp, color = C.TextDim)
                }
                OutlinedButton(onClick = onLogin, shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = C.Peach)) { Text(if (loggedIn) "Logout" else "Login") }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = C.Line)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Bronze", "Silver", "Gold", "Platinum", "Diamond", "Master").forEachIndexed { i, lv ->
                    val have = i == 0
                    Box(Modifier.clip(RoundedCornerShape(100.dp))
                        .background(if (have) Brush.linearGradient(listOf(C.Primary, C.SelectOrange)) else C.Peach.copy(alpha = 0.12f))
                        .padding(horizontal = 9.dp, vertical = 5.dp)) {
                        Text(lv, fontSize = 10.sp, color = if (have) C.White else C.Peach, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        GlassCard(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(C.Brown2, C.BrandBrown)))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("VIP Plan", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = C.White)
                    Text("Unlock premium keymap features", fontSize = 12.sp, color = C.TextDim)
                }
                Text("→", color = C.White, fontSize = 20.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(Modifier.weight(1f).clickable { onCheckIn() }) {
                Text("Daily Check-in", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = C.White)
                Text(if (checkedIn) "Completed ✓" else "Tap to claim today's reward", fontSize = 12.sp, color = C.TextDim)
            }
            GlassCard(Modifier.weight(1f)) {
                Text("$points", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = C.White)
                Text("Points", fontSize = 12.sp, color = C.TextDim)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("🎯" to "Task & reward", "🛒" to "Points Mall", "🎟" to "Redeem Code", "🧾" to "History").forEach { (e, t) ->
                GlassCard(Modifier.weight(1f)) {
                    Text(e, fontSize = 24.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(t, fontSize = 12.sp, color = C.TextDim)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Lottery screen
// ---------------------------------------------------------------------------
@Composable
fun LotteryScreen(points: Int, onSpend: () -> Unit) {
    var rot by remember { mutableStateOf(0f) }
    Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenTitle("Lottery")
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(270.dp)) {
            Canvas(Modifier.size(270.dp).rotate(rot)) {
                val colors = listOf(C.Primary, Color(0xFFF7A35C), C.Brown2, C.SelectOrange, C.Peach, C.BrandBrown)
                val n = colors.size
                val sweep = 360f / n
                repeat(n) { i ->
                    drawArc(colors[i], startAngle = i * sweep - 90f, sweepAngle = sweep, useCenter = true)
                }
                drawCircle(C.White, style = Stroke(width = 6f), radius = size.minDimension / 2 - 2f)
            }
            Box(Modifier.align(Alignment.TopCenter), contentAlignment = Alignment.Center) { Text("▼", color = C.White, fontSize = 24.sp) }
            Box(Modifier.align(Alignment.Center).size(80.dp).clip(CircleShape).background(C.White).border(4.dp, C.Primary, CircleShape), contentAlignment = Alignment.Center) {
                Text("SPIN", fontWeight = FontWeight.Black, color = C.Ink)
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(onClick = { rot += (1800 + (0..1080).random()).toFloat(); onSpend() },
            colors = ButtonDefaults.buttonColors(containerColor = C.Primary),
            shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
            Text("Spin (cost 20 pts)", fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ---------------------------------------------------------------------------
// More screen + drawer menu
// ---------------------------------------------------------------------------
@Composable
fun MoreScreen(onOpenDrawer: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        ScreenTitle("More")
        Spacer(Modifier.height(16.dp))
        PlugGrid(plugs)
        Spacer(Modifier.height(20.dp))
        Text("ACTIVATION", fontSize = 12.sp, color = C.TextDim, letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
        listOf("🛠" to "Activation Assistant", "👑" to "Root activation", "📶" to "Wireless activation", "🔌" to "Wired / Computer", "🪄" to "Shizuku").forEach { (e, t) ->
            GlassCard(Modifier.fillMaxWidth().padding(vertical = 0.dp)) {
                Row(Modifier.clickable { onOpenDrawer() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(e, fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(t, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("›", fontSize = 18.sp, color = C.TextDim)
                }
            }
        }
    }
}

@Composable
fun PlugGrid(items: List<Plug>) {
    var idx = 0
    items.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            row.forEach { p ->
                Column(Modifier.weight(1f).clickable {}.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(C.Panel.copy(alpha = 0.8f)).border(1.dp, C.Line, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                        Text(p.emoji, fontSize = 24.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(p.title, fontSize = 10.sp, color = C.White, textAlign = TextAlign.Center, lineHeight = 11.sp)
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
        idx++
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
fun DrawerMenu(items: List<Plug>, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color(0x8C000000)).clickable { onClose() })
        Column(Modifier.fillMaxHeight().width(300.dp).background(Color(0xF50C0806)).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.09f)).border(1.dp, C.Line, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Home, null, tint = C.White)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.09f)).border(1.dp, C.Line, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Settings, null, tint = C.White)
                }
            }
            Spacer(Modifier.height(22.dp))
            items.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { p ->
                        Column(Modifier.weight(1f).clickable {}.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(C.Panel.copy(alpha = 0.8f)).border(1.dp, C.Line, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                                Text(p.emoji, fontSize = 21.sp)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(p.title, fontSize = 10.sp, color = C.White, textAlign = TextAlign.Center)
                        }
                    }
                    repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
