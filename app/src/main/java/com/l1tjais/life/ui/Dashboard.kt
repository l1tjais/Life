package com.l1tjais.life.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l1tjais.life.BuildConfig
import com.l1tjais.life.data.FocusTask
import com.l1tjais.life.data.LifeArea
import com.l1tjais.life.data.LifeState
import com.l1tjais.life.data.LogEntry
import com.l1tjais.life.data.ScreenInfo
import com.l1tjais.life.update.UpdateState
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private data class Tab(val id: String, val label: String, val icon: ImageVector)

private val Tabs = listOf(
    Tab("today", "Today", Icons.Filled.Home),
    Tab("health", "Health", Icons.Filled.Favorite),
    Tab("plus", "", Icons.Filled.Add),
    Tab("money", "Money", Icons.Filled.ShoppingCart),
    Tab("life", "Life", Icons.Filled.Star),
)

/**
 * The calm shell: a quiet Today screen, each life area behind one tap,
 * and the centre + for every quick log so the home screen never fills up.
 */
@Composable
fun MainShell(
    state: LifeState,
    screen: ScreenInfo,
    update: UpdateState,
    onAllowScreen: () -> Unit,
    onChange: ((LifeState) -> LifeState) -> Unit,
    onInstall: () -> Unit,
    onSettings: () -> Unit,
    onGoLive: () -> Unit,
    onLogged: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf("today") }
    var plusOpen by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var logKind by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(Palette.Ground)) {
        Box(Modifier.weight(1f)) {
            AnimatedContent(tab, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) }, label = "tab") { t ->
                when (t) {
                    "health" -> LogListScreen("Health", "Weight", "kg", state, onAdd = { logKind = "Weight" })
                    "money" -> LogListScreen("Money", "Spent", "RON", state, onAdd = { logKind = "Spent" })
                    "life" -> LifeAreasScreen(state)
                    else -> TodayScreen(state, screen, update, onChange, onInstall, onSettings, onGoLive, onAllowScreen) { adding = true }
                }
            }
        }
        BottomBar(tab, onTab = { if (it == "plus") plusOpen = true else tab = it })
    }

    if (plusOpen) PlusSheet(
        onDismiss = { plusOpen = false },
        onPick = { k -> plusOpen = false; if (k == "Task") adding = true else logKind = k },
    )
    if (adding) AddTaskDialog(state, onDismiss = { adding = false }) { task ->
        onChange { it.copy(tasks = (it.tasks + task).take(3)) }
        adding = false
    }
    logKind?.let { kind ->
        LogDialog(kind, onDismiss = { logKind = null }) { value, note ->
            onChange {
                it.copy(logs = it.logs + LogEntry(LocalDate.now().toString(), kind, value, note))
            }
            logKind = null
            onLogged(kind)
        }
    }
}

@Composable
private fun BottomBar(current: String, onTab: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF111728)).windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tabs.forEach { t ->
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (t.id == "plus") {
                    Box(
                        Modifier.size(60.dp).clip(CircleShape).background(Palette.Text).clickable { onTab(t.id) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(t.icon, contentDescription = "Quick add", tint = Palette.Ground, modifier = Modifier.size(30.dp)) }
                } else {
                    val on = current == t.id
                    val color by animateColorAsState(if (on) Palette.Sage else Palette.Faint, label = "tabColor")
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp)).clickable { onTab(t.id) }.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(t.icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                        Text(t.label, fontSize = 12.sp, color = color)
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayScreen(
    state: LifeState,
    screen: ScreenInfo,
    update: UpdateState,
    onChange: ((LifeState) -> LifeState) -> Unit,
    onInstall: () -> Unit,
    onSettings: () -> Unit,
    onGoLive: () -> Unit,
    onAllowScreen: () -> Unit,
    onAdd: () -> Unit,
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Gap(12)
            Header(state, screen, onSettings)
            UpdateBanner(update, onInstall)
            NextThingCard(state, screen, onChange, onAdd)
            Glance(state, screen, onAllowScreen)
            ThreeThings(state, showAll, onToggleAll = { showAll = !showAll }, onChange = onChange, onAdd = onAdd)
            Gap(4)
        }
        Gap(12)
        BigButton("I'm done. Go live.", onClick = onGoLive)
        Gap(12)
    }
}

@Composable
private fun Header(state: LifeState, screen: ScreenInfo, onSettings: () -> Unit) {
    val hour = LocalTime.now().hour
    val part = when (hour) { in 5..11 -> "MORNING"; in 12..17 -> "AFTERNOON"; in 18..21 -> "EVENING"; else -> "NIGHT" }
    val greet = when (hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d")).uppercase()
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text("$date \u00B7 $part", style = Type.Caps)
                if (screen.access && screen.streak > 0) Text("  \u00B7 ${screen.streak} ON GOAL", style = Type.Caps.copy(color = Palette.Amber))
            }
            Text(if (state.name.isBlank()) greet else "Hi, ${state.name}", style = Type.Title)
            Text(
                "\u201C${state.why}\u201D", fontSize = 14.sp, fontStyle = FontStyle.Italic, color = Palette.Amber,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Palette.Faint) }
    }
}

@Composable
private fun UpdateBanner(update: UpdateState, onInstall: () -> Unit) {
    AnimatedVisibility(visible = update is UpdateState.Ready || update is UpdateState.Downloading, enter = expandVertically() + fadeIn()) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.Picked)
                .border(1.dp, Palette.Sage.copy(alpha = 0.6f), RoundedCornerShape(20.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (update) {
                is UpdateState.Downloading -> {
                    Text("Getting version ${update.release.versionName}\u2026", style = Type.Label)
                    LinearProgressIndicator(progress = { update.progress }, modifier = Modifier.fillMaxWidth(), color = Palette.Sage, trackColor = Palette.Line)
                }
                is UpdateState.Ready -> {
                    Text("New version ${update.release.versionName} is ready", style = Type.Label)
                    if (update.release.notes.isNotBlank()) Text(update.release.notes.take(400), fontSize = 13.sp, lineHeight = 18.sp, color = Palette.Soft)
                    BigButton("Update now", onClick = onInstall)
                }
                else -> {}
            }
        }
    }
}

/** The one thing to do next. The whole point of the home screen. */
@Composable
private fun NextThingCard(state: LifeState, screen: ScreenInfo, onChange: ((LifeState) -> LifeState) -> Unit, onAdd: () -> Unit) {
    val next = state.tasks.indexOfFirst { !it.done }
    val over = screen.access && screen.todayMinutes > state.screenLimitMinutes
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Palette.CardHi, Palette.Card))).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            over -> {
                Text("TIME TO STOP", style = Type.Caps.copy(color = Palette.Amber))
                Text("You're past today's screen time goal", fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                Text("Put the phone down. Stand up. Go outside for 10 minutes.", style = Type.Body)
            }
            next >= 0 -> {
                val t = state.tasks[next]
                Text("NEXT UP", style = Type.Caps.copy(color = Palette.Amber))
                Text(t.text, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                if (t.area.isNotBlank()) Text(t.area, style = Type.Body)
                Gap(4)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Done", primary = true) {
                        onChange { s -> s.copy(tasks = s.tasks.mapIndexed { j, x -> if (j == next) x.copy(done = true) else x }) }
                    }
                }
            }
            state.tasks.isNotEmpty() -> {
                Text("ALL DONE", style = Type.Caps.copy(color = Palette.Green))
                Text("Everything for today is done.", fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                Text("Enjoy the quiet. Close the app and go live.", style = Type.Body)
            }
            else -> {
                Text("ONE BIG THING", style = Type.Caps.copy(color = Palette.Amber))
                Text("What matters most today?", fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                Text("Pick one thing. Small is fine.", style = Type.Body)
                Gap(4)
                PillButton("Set it", primary = true, onClick = onAdd)
            }
        }
    }
}

@Composable
private fun PillButton(label: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50))
            .background(if (primary) Palette.Amber else Palette.Line).clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (primary) Palette.Ground else Palette.Text) }
}

/** A small glance: two rings, three numbers. Nothing more. */
@Composable
private fun Glance(state: LifeState, screen: ScreenInfo, onAllowScreen: () -> Unit) {
    val limit = state.screenLimitMinutes.coerceAtLeast(1)
    val screenFrac = if (screen.access) (screen.todayMinutes.toFloat() / limit).coerceIn(0f, 1f) else 0f
    val tasks = if (state.tasks.isEmpty()) 0f else state.tasks.count { it.done }.toFloat() / state.tasks.size
    val spentToday = state.logs.filter { it.kind == "Spent" && it.date == state.today }.sumOf { it.value.toDoubleOrNull() ?: 0.0 }
    val g by animateFloatAsState(screenFrac, tween(800), label = "g")
    val t by animateFloatAsState(tasks, tween(800), label = "t")
    val over = screen.access && screen.todayMinutes > state.screenLimitMinutes
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Palette.Card).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(96.dp)) {
                val w = 11.dp.toPx()
                fun ring(i: Int, frac: Float, color: Color) {
                    val inset = w / 2 + i * (w + 4.dp.toPx())
                    val sz = Size(size.width - inset * 2, size.height - inset * 2)
                    drawArc(color.copy(alpha = 0.18f), 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(w))
                    drawArc(color, -90f, 360f * frac, false, Offset(inset, inset), sz, style = Stroke(w, cap = StrokeCap.Round))
                }
                ring(0, g, if (over) Palette.Amber else Palette.Cyan)
                ring(1, t, Palette.Green)
            }
            Column(Modifier.padding(start = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlanceRow(
                    if (over) Palette.Amber else Palette.Cyan, "Screen time",
                    if (screen.access) "${formatMinutes(screen.todayMinutes)}/${formatMinutes(state.screenLimitMinutes)}" else "Off",
                )
                GlanceRow(Palette.Green, "Today's things", "${state.tasks.count { it.done }}/${state.tasks.size}")
                GlanceRow(Palette.Sage, "Spent today", "RON ${"%.0f".format(spentToday)}")
            }
        }
        if (!screen.access) {
            Gap(14)
            Text("Let the app see your screen time. It stays on your phone.", style = Type.Small)
            Gap(8)
            PillButton("Turn on screen time", primary = false, onClick = onAllowScreen)
        } else if (screen.topApps.isNotEmpty()) {
            Gap(12)
            Text(
                "Most used today: " + screen.topApps.joinToString(", ") { "${it.first} ${formatMinutes(it.second)}" },
                style = Type.Small, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GlanceRow(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 14.sp, color = Palette.Soft, modifier = Modifier.padding(start = 10.dp).weight(1f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Text)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThreeThings(
    state: LifeState, showAll: Boolean, onToggleAll: () -> Unit,
    onChange: ((LifeState) -> LifeState) -> Unit, onAdd: () -> Unit,
) {
    if (state.tasks.isEmpty()) return
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Palette.Card).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggleAll), verticalAlignment = Alignment.CenterVertically) {
            Text("Today's 3 things", style = Type.Label)
            Text("  ${state.tasks.count { it.done }} of ${state.tasks.size} done", fontSize = 14.sp, color = Palette.Faint, modifier = Modifier.weight(1f))
            Text(if (showAll) "Hide" else "See all", fontSize = 14.sp, color = Palette.Blue)
        }
        AnimatedVisibility(showAll, enter = expandVertically() + fadeIn()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.tasks.forEachIndexed { i, t ->
                    val bounce by animateFloatAsState(if (t.done) 1f else 0.9f, spring(dampingRatio = Spring.DampingRatioHighBouncy), label = "check")
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = { onChange { s -> s.copy(tasks = s.tasks.mapIndexed { j, x -> if (j == i) x.copy(done = !x.done) else x }) } },
                                onLongClick = { onChange { s -> s.copy(tasks = s.tasks.filterIndexed { j, _ -> j != i }) } },
                            ).padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(26.dp).scale(bounce).clip(CircleShape)
                                .background(if (t.done) Palette.Green else Color.Transparent)
                                .border(2.dp, if (t.done) Palette.Green else Palette.Amber, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { if (t.done) Text("\u2713", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Palette.Ground) }
                        Text(
                            t.text, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp),
                            color = if (t.done) Palette.Faint else Palette.Text,
                            textDecoration = if (t.done) TextDecoration.LineThrough else null,
                        )
                    }
                }
                if (state.tasks.size < 3) Text("+ Add another", fontSize = 15.sp, color = Palette.Blue, modifier = Modifier.clickable(onClick = onAdd).padding(vertical = 8.dp))
                Text("Tap to tick off. Hold to remove.", style = Type.Small)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlusSheet(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.Card,
        title = { Text("Quick add", style = Type.Title.copy(fontSize = 24.sp)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    "Task" to "Something that matters today",
                    "Weight" to "Today's weight",
                    "Spent" to "Money you spent",
                    "Mood" to "How you feel",
                    "Note" to "A quick thought",
                ).forEach { (k, sub) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.Ground)
                            .clickable { onPick(k) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(k, style = Type.Label)
                            Text(sub, fontSize = 13.sp, color = Palette.Faint)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Palette.Soft) } },
    )
}

/** Health and Money for now: log, see your history. Full versions come next. */
@Composable
private fun LogListScreen(title: String, kind: String, unit: String, state: LifeState, onAdd: () -> Unit) {
    val entries = state.logs.filter { it.kind == kind }.reversed()
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Gap(12)
        Text(title.uppercase(), style = Type.Caps)
        Text(if (kind == "Weight") "Your weight" else "What you spent", style = Type.Title)
        Gap(16)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Palette.CardHi, Palette.Card))).padding(22.dp)) {
                if (kind == "Weight") {
                    val latest = entries.firstOrNull()?.value
                    val first = entries.lastOrNull()?.value?.toDoubleOrNull()
                    Text("Latest", style = Type.Small)
                    Text(if (latest == null) "No weigh-ins yet" else "$latest $unit", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                    val diff = if (latest != null && first != null) (latest.toDoubleOrNull() ?: first) - first else 0.0
                    if (entries.size > 1) Text("${if (diff <= 0) "Down" else "Up"} ${"%.1f".format(kotlin.math.abs(diff))} $unit since you started", color = if (diff <= 0) Palette.Green else Palette.Amber, fontSize = 14.sp)
                } else {
                    val month = LocalDate.now().toString().take(7)
                    val total = entries.filter { it.date.startsWith(month) }.sumOf { it.value.toDoubleOrNull() ?: 0.0 }
                    Text("This month", style = Type.Small)
                    Text("$unit ${"%.2f".format(total)}", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                }
                Gap(14)
                PillButton(if (kind == "Weight") "Log weight" else "Log spending", primary = true, onClick = onAdd)
            }
            Text("HISTORY", style = Type.Caps)
            if (entries.isEmpty()) Text("Nothing here yet.", style = Type.Body)
            entries.take(60).forEach { e ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.Card).padding(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(LocalDate.parse(e.date).format(DateTimeFormatter.ofPattern("EEE, d MMM")), fontSize = 14.sp, color = Palette.Soft)
                        if (e.note.isNotBlank()) Text(e.note, fontSize = 13.sp, color = Palette.Faint)
                    }
                    Text(if (kind == "Weight") "${e.value} $unit" else "$unit ${e.value}", style = Type.Label)
                }
            }
            Gap(8)
            Text("Food, calories, workouts, photos and your projected timeline are coming in the next updates.", style = Type.Small)
            Gap(12)
        }
    }
}

/** Every life area as its own mini app, switched on one at a time. */
@Composable
private fun LifeAreasScreen(state: LifeState) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
        Gap(12)
        Text("LIFE", style = Type.Caps)
        Text("Your areas", style = Type.Title)
        Gap(6)
        Text("Each area is its own little app. Turn them on one at a time, so nothing gets cluttered.", style = Type.Body)
        Gap(16)
        LifeArea.entries.forEach { a ->
            val on = a in state.areas
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(20.dp))
                    .background(if (on) Palette.Card else Palette.Ground)
                    .border(1.dp, if (on) Palette.Line else Palette.Card, RoundedCornerShape(20.dp)).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(a.title, style = Type.Label.copy(color = if (on) Palette.Text else Palette.Faint))
                    Text(a.hint, fontSize = 13.sp, color = Palette.Faint)
                }
                Text(if (on) "On" else "Soon", fontSize = 13.sp, color = if (on) Palette.Green else Palette.Faint)
            }
        }
        Gap(12)
    }
}

@Composable
fun SettingsScreen(
    state: LifeState,
    update: UpdateState,
    onChange: ((LifeState) -> LifeState) -> Unit,
    onCheck: () -> Unit,
    onInstall: () -> Unit,
    onBack: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    var why by remember { mutableStateOf(state.why) }
    Column(Modifier.fillMaxSize().background(Palette.Ground).safeDrawingPadding().padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Palette.Text) }
            Text("Settings", style = Type.Title)
        }
        Gap(16)
        Card {
            Text("App version", style = Type.Small)
            Text(BuildConfig.VERSION_NAME, style = Type.Label)
            Gap(12)
            when (update) {
                is UpdateState.Checking -> Text("Checking\u2026", style = Type.Body)
                is UpdateState.UpToDate -> Text("You have the newest version.", style = Type.Body.copy(color = Palette.Green))
                is UpdateState.Failed -> Text(update.message, style = Type.Body.copy(color = Palette.Amber))
                is UpdateState.Downloading -> Text("Downloading ${update.release.versionName}\u2026 ${(update.progress * 100).toInt()}%", style = Type.Body)
                is UpdateState.Ready -> Text("Version ${update.release.versionName} is ready to install.", style = Type.Body.copy(color = Palette.Sage))
                else -> {}
            }
            Gap(12)
            if (update is UpdateState.Ready) BigButton("Update now", onClick = onInstall)
            else BigButton("Check for updates", onClick = onCheck)
        }
        Gap(12)
        Card {
            Text("Your why", style = Type.Label)
            Gap(8)
            LifeField(why, { why = it }, "Why are you doing this?", singleLine = false)
            Gap(8)
            TextButton(enabled = why.isNotBlank() && why != state.why, onClick = { onChange { it.copy(why = why.trim()) } }) { Text("Save", color = Palette.Sage) }
        }
        Gap(12)
        Card {
            Text("Daily screen time goal", style = Type.Label)
            Gap(12)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                StepButton("\u2212") { onChange { it.copy(screenLimitMinutes = (it.screenLimitMinutes - 15).coerceAtLeast(15)) } }
                Text(formatMinutes(state.screenLimitMinutes), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                StepButton("+") { onChange { it.copy(screenLimitMinutes = (it.screenLimitMinutes + 15).coerceAtMost(720)) } }
            }
        }
        Gap(24)
    }
}

/** Shown when you tap "I'm done. Go live." Then the app closes itself. */
@Composable
fun GoLive(state: LifeState, onClose: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(900), label = "fade")
    LaunchedEffect(Unit) { shown = true; delay(2600); onClose() }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2A3766), Palette.Ground))).clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Text("See you later${if (state.name.isBlank()) "" else ", ${state.name}"}.", style = Type.Hero.copy(fontSize = 34.sp, color = Palette.Text.copy(alpha = alpha)), textAlign = TextAlign.Center)
            Gap(14)
            Text("Go do something real.", style = Type.Body.copy(color = Palette.Soft.copy(alpha = alpha)), textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTaskDialog(state: LifeState, onDismiss: () -> Unit, onAdd: (FocusTask) -> Unit) {
    var text by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.Card,
        title = { Text("What matters today?", style = Type.Label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LifeField(text, { text = it }, "e.g. 30 minute walk outside", singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.areas.forEach { a ->
                        val short = a.title.substringBefore(" and ")
                        Chip(short, area == short) { area = if (area == short) "" else short }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onAdd(FocusTask(text.trim(), area, false)) }) {
                Text("Add", color = Palette.Sage)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.Soft) } },
    )
}

@Composable
private fun LogDialog(kind: String, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var value by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val moods = listOf("Rough", "Low", "Okay", "Good", "Great")
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.Card,
        title = {
            Text(
                when (kind) { "Weight" -> "Today's weight"; "Mood" -> "How do you feel?"; "Spent" -> "What did you spend?"; else -> "A quick note" },
                style = Type.Label,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (kind) {
                    "Mood" -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        moods.forEach { m -> Box(Modifier.weight(1f)) { Chip(m, value == m) { value = m } } }
                    }
                    "Note" -> {}
                    else -> NumberField(value, { value = it }, if (kind == "Weight") "kg" else "RON")
                }
                LifeField(note, { note = it }, if (kind == "Spent") "On what?" else if (kind == "Note") "Write anything" else "Note (optional)", singleLine = kind != "Note")
            }
        },
        confirmButton = {
            val ok = if (kind == "Note") note.isNotBlank() else value.isNotBlank()
            TextButton(enabled = ok, onClick = { onSave(value.trim(), note.trim()) }) { Text("Save", color = Palette.Sage) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.Soft) } },
    )
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, suffix: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')) },
        suffix = { Text(suffix, color = Palette.Faint) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Palette.Sage, unfocusedBorderColor = Palette.Line,
            focusedTextColor = Palette.Text, unfocusedTextColor = Palette.Text, cursorColor = Palette.Sage,
        ),
    )
}
