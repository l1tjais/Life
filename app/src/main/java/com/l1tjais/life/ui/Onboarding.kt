package com.l1tjais.life.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l1tjais.life.data.LifeArea
import com.l1tjais.life.data.LifeState

val ScreenFreeOptions = listOf("First hour after waking", "After 22:30", "During meals", "With friends or family")

/** First open: Welcome -> pick life areas -> your why and your limit. */
@Composable
fun Onboarding(onFinish: (LifeState) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var areas by remember { mutableStateOf(setOf(LifeArea.FOCUS, LifeArea.HEALTH, LifeArea.MONEY, LifeArea.PLANS)) }
    var name by rememberSaveable { mutableStateOf("") }
    var why by rememberSaveable { mutableStateOf("") }
    var limit by rememberSaveable { mutableIntStateOf(180) }
    var screenFree by remember { mutableStateOf(setOf(ScreenFreeOptions[0], ScreenFreeOptions[1])) }

    BackHandler(enabled = step > 0) { step-- }

    AnimatedContent(
        targetState = step,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (slideInHorizontally(tween(380)) { it / 4 * dir } + fadeIn(tween(380))) togetherWith
                (slideOutHorizontally(tween(300)) { -it / 4 * dir } + fadeOut(tween(250)))
        },
        modifier = Modifier.fillMaxSize().background(Palette.Ground),
        label = "onboarding",
    ) { s ->
        when (s) {
            0 -> Welcome { step = 1 }
            1 -> PickAreas(areas, onToggle = { a -> areas = if (a in areas) areas - a else areas + a }) { step = 2 }
            else -> WhyAndLimit(
                name = name, onName = { name = it },
                why = why, onWhy = { why = it },
                limit = limit, onLimit = { limit = it },
                screenFree = screenFree,
                onScreenFree = { o -> screenFree = if (o in screenFree) screenFree - o else screenFree + o },
            ) {
                onFinish(
                    LifeState(
                        onboarded = true,
                        name = name.trim(),
                        why = why.trim().ifEmpty { "I want to feel proud of my days, not hide from them." },
                        areas = areas,
                        screenLimitMinutes = limit,
                        screenFree = screenFree,
                    )
                )
            }
        }
    }
}

@Composable
private fun Welcome(onNext: () -> Unit) {
    // The sun rises once when you open the app, then the rays breathe slowly.
    var risen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { risen = true }
    val rise by animateFloatAsState(if (risen) 1f else 0f, tween(1600, easing = FastOutSlowInEasing), label = "rise")
    val pulse = rememberInfiniteTransition(label = "breathe")
    val glow by pulse.animateFloat(
        initialValue = 0.35f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2A3766), Color(0xFF1B2342), Palette.Ground)))
            .safeDrawingPadding().padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(width = 220.dp, height = 140.dp)) {
                    val cx = size.width / 2
                    val horizon = size.height * 0.72f
                    val r = size.width * 0.15f
                    val sunY = horizon + r * 1.2f - (r * 1.2f) * rise
                    val rayAlpha = glow * rise
                    for (i in 0..4) {
                        val a = Math.toRadians((-150 + i * 30).toDouble())
                        val inner = r * 1.35f
                        val outer = r * 2.1f
                        drawLine(
                            Palette.Soft.copy(alpha = rayAlpha),
                            Offset(cx + inner * cos(a).toFloat(), sunY + inner * sin(a).toFloat()),
                            Offset(cx + outer * cos(a).toFloat(), sunY + outer * sin(a).toFloat()),
                            strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round,
                        )
                    }
                    clipRect(bottom = horizon) {
                        drawCircle(
                            Brush.radialGradient(listOf(Color(0xFFFBE3C2), Palette.SunDeep), Offset(cx, sunY - r * 0.3f), r * 1.2f),
                            r, Offset(cx, sunY),
                        )
                    }
                    drawLine(Palette.Sage, Offset(cx - size.width * 0.42f, horizon), Offset(cx + size.width * 0.42f, horizon), 4.dp.toPx(), StrokeCap.Round)
                    drawLine(Palette.Faint, Offset(cx - size.width * 0.3f, horizon + 14.dp.toPx()), Offset(cx + size.width * 0.3f, horizon + 14.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                    drawLine(Palette.Faint.copy(alpha = 0.6f), Offset(cx - size.width * 0.16f, horizon + 26.dp.toPx()), Offset(cx + size.width * 0.16f, horizon + 26.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                }
                Gap(36)
                Text("Welcome to\nLife Reimagined", style = Type.Hero, textAlign = TextAlign.Center)
                Gap(16)
                Text(
                    "Less screen. More life.\nYour money, health, plans and people in one place. Open it, check in, put it down.",
                    style = Type.Body, textAlign = TextAlign.Center,
                )
            }
        }
        BigButton("Begin setup", onClick = onNext)
        Gap(14)
        Text("Takes about 2 minutes. Everything stays on your phone.", style = Type.Small, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Progress(step: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i ->
            Box(
                Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                    .background(if (i < step) Palette.Sage else Palette.Line)
            )
        }
    }
}

@Composable
private fun PickAreas(picked: Set<LifeArea>, onToggle: (LifeArea) -> Unit, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
        Progress(1)
        Gap(24)
        Text("What do you want to take care of?", style = Type.Title)
        Gap(8)
        Text("Pick what matters now. You can add the rest later, one at a time.", style = Type.Body)
        Gap(20)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(LifeArea.entries) { a ->
                val on = a in picked
                Column(
                    Modifier.heightIn(min = 92.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (on) Palette.Picked else Palette.Card)
                        .border(BorderStroke(2.dp, if (on) Palette.Sage else Palette.Line), RoundedCornerShape(16.dp))
                        .clickable { onToggle(a) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(a.title, style = Type.Label)
                    Text(a.hint, fontSize = 12.sp, lineHeight = 16.sp, color = Palette.Soft)
                }
            }
        }
        Gap(16)
        val n = picked.size
        BigButton(if (n == 0) "Pick at least one" else "Continue with $n ${if (n == 1) "area" else "areas"}", enabled = n > 0, onClick = onNext)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhyAndLimit(
    name: String, onName: (String) -> Unit,
    why: String, onWhy: (String) -> Unit,
    limit: Int, onLimit: (Int) -> Unit,
    screenFree: Set<String>, onScreenFree: (String) -> Unit,
    onDone: () -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(24.dp)) {
        Progress(2)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Gap(24)
            Text("What should I call you?", style = Type.Label)
            Gap(8)
            LifeField(name, onName, "Your name", singleLine = true)
            Gap(24)
            Text("Why are you doing this?", style = Type.Title)
            Gap(8)
            Text("The app shows you this line whenever you feel like escaping.", style = Type.Body)
            Gap(12)
            LifeField(why, onWhy, "I want to feel proud of my days, not hide from them.", singleLine = false)
            Gap(20)
            Card {
                Text("Daily phone screen time goal", style = Type.Label)
                Gap(4)
                Text("Start honest. We lower it slowly together. The app reminds you when you go over.", style = Type.Small)
                Gap(12)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    StepButton("−") { onLimit((limit - 15).coerceAtLeast(15)) }
                    Text(formatMinutes(limit), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
                    StepButton("+") { onLimit((limit + 15).coerceAtMost(720)) }
                }
            }
            Gap(12)
            Card {
                Text("Screen-free time", style = Type.Label)
                Gap(12)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScreenFreeOptions.forEach { o -> Chip(o, o in screenFree) { onScreenFree(o) } }
                }
            }
            Gap(16)
        }
        BigButton("Finish setup", onClick = onDone)
    }
}

@Composable
fun LifeField(value: String, onChange: (String) -> Unit, placeholder: String, singleLine: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, color = Palette.Faint) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Palette.Sage,
            unfocusedBorderColor = Palette.Line,
            focusedContainerColor = Palette.Card,
            unfocusedContainerColor = Palette.Card,
            focusedTextColor = Palette.Text,
            unfocusedTextColor = Palette.Text,
            cursorColor = Palette.Sage,
        ),
    )
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.Card).padding(18.dp)
    ) { content() }
}

@Composable
fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Palette.Line).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 24.sp, color = Palette.Text) }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (on) Palette.Picked else Palette.Ground)
            .border(1.dp, if (on) Palette.Sage else Palette.Line, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) { Text(label, fontSize = 13.sp, color = if (on) Palette.Text else Palette.Soft) }
}

fun formatMinutes(m: Int): String = if (m < 60) "${m}m" else "${m / 60}h ${"%02d".format(m % 60)}m"
