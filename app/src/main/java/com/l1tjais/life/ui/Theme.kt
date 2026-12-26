package com.l1tjais.life.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Deep navy night with a warm sunrise accent, based on the look jais liked. */
object Palette {
    val Ground = Color(0xFF0D1220)
    val Card = Color(0xFF1A2131)
    val CardHi = Color(0xFF243052)
    val Line = Color(0xFF2A3346)
    val Sage = Color(0xFFF2C28C)      // main accent: warm sunrise peach
    val SunDeep = Color(0xFFE5A867)
    val Moss = Color(0xFF24304A)
    val MossDeep = Color(0xFF18203A)
    val Picked = Color(0xFF22304F)
    val Amber = Color(0xFFFFB547)
    val AmberBg = Color(0xFF2E2618)
    val Blue = Color(0xFF2F8CFF)
    val Green = Color(0xFF34C759)
    val Cyan = Color(0xFF38C6F4)
    val Text = Color(0xFFF2F2F5)
    val Soft = Color(0xFFB8BCC8)
    val Faint = Color(0xFF8A90A0)
}

object Type {
    val Hero = TextStyle(fontFamily = FontFamily.Serif, fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.Normal, color = Palette.Text)
    val Title = TextStyle(fontFamily = FontFamily.Serif, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = Palette.Text)
    val Body = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, color = Palette.Soft)
    val Label = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Palette.Text)
    val Small = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, color = Palette.Faint)
    val Caps = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp, color = Palette.Faint)
}

@Composable
fun LifeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Sage,
            onPrimary = Palette.Ground,
            background = Palette.Ground,
            surface = Palette.Card,
            onSurface = Palette.Text,
            onBackground = Palette.Text,
            secondary = Palette.Amber,
        ),
        content = content,
    )
}

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Palette.Sage,
            contentColor = Palette.Ground,
            disabledContainerColor = Palette.Line,
            disabledContentColor = Palette.Faint,
        ),
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Gap(h: Int) = Box(Modifier.height(h.dp))
