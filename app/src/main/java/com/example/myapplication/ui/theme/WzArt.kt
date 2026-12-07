package com.example.myapplication

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- palette (green + gold chat theme) ----------
val DmGreen = Color(0xFF0B5B34)
val DmGreenDeep = Color(0xFF06482A)
val DmCream = Color(0xFFFBF1D6)
val DmCreamLight = Color(0xFFFFFAEB)
val DmCard = Color(0xFFFFFBF0)
val DmMint = Color(0xFFDCF2C4)
val DmInk = Color(0xFF0E2A1F)
val DmTick = Color(0xFF22A745)
val DmBadgeOrange = Color(0xFFF59E0B)

// ---------- small JSON + time helpers ----------
/** Safe string read: missing or JSON null gives "". */
fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key, "")

private fun parseIso(raw: String): ZonedDateTime? {
    if (raw.isBlank()) return null
    var s = raw.trim().replace(' ', 'T')
    if (Regex("[+-]\\d\\d$").containsMatchIn(s)) s += ":00"   // Postgres "+00" offset
    return try {
        OffsetDateTime.parse(s).atZoneSameInstant(ZoneId.systemDefault())
    } catch (_: Exception) {
        null
    }
}

/** "9:41 PM" or "" when there is no timestamp. */
fun clockTime(raw: String): String =
    parseIso(raw)?.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())) ?: ""

/** "Today", "Yesterday" or "7 Dec"; null when there is no timestamp. */
fun dayLabel(raw: String): String? {
    val d = parseIso(raw)?.toLocalDate() ?: return null
    val today = java.time.LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }
}

// ---------- drawing primitives ----------
fun DrawScope.drawFeather(baseX: Float, baseY: Float, len: Float, angleDeg: Float, color: Color, vein: Color) {
    rotate(angleDeg, Offset(baseX, baseY)) {
        val p = Path().apply {
            moveTo(baseX, baseY)
            cubicTo(baseX - len * 0.38f, baseY - len * 0.30f, baseX - len * 0.28f, baseY - len * 0.80f, baseX, baseY - len)
            cubicTo(baseX + len * 0.34f, baseY - len * 0.72f, baseX + len * 0.36f, baseY - len * 0.25f, baseX, baseY)
            close()
        }
        drawPath(p, color)
        drawLine(vein, Offset(baseX, baseY + len * 0.04f), Offset(baseX, baseY - len * 0.9f), strokeWidth = maxOf(len * 0.018f, 1f))
    }
}

fun DrawScope.drawBook(cx: Float, cy: Float, s: Float) {
    // green cover
    val cover = Path().apply {
        moveTo(cx - 1.2f * s, cy + 0.02f * s)
        quadraticBezierTo(cx - 0.6f * s, cy + 0.30f * s, cx, cy + 0.34f * s)
        quadraticBezierTo(cx + 0.6f * s, cy + 0.30f * s, cx + 1.2f * s, cy + 0.02f * s)
        lineTo(cx + 1.2f * s, cy + 0.14f * s)
        quadraticBezierTo(cx + 0.6f * s, cy + 0.46f * s, cx, cy + 0.50f * s)
        quadraticBezierTo(cx - 0.6f * s, cy + 0.46f * s, cx - 1.2f * s, cy + 0.14f * s)
        close()
    }
    drawPath(cover, DmGreenDeep)
    // two cream pages with a gold edge
    for (d in listOf(-1f, 1f)) {
        val page = Path().apply {
            moveTo(cx, cy + 0.05f * s)
            cubicTo(cx + d * 0.35f * s, cy - 0.18f * s, cx + d * 0.8f * s, cy - 0.22f * s, cx + d * 1.1f * s, cy - 0.12f * s)
            lineTo(cx + d * 1.1f * s, cy + 0.12f * s)
            cubicTo(cx + d * 0.8f * s, cy + 0.02f * s, cx + d * 0.35f * s, cy + 0.02f * s, cx, cy + 0.22f * s)
            close()
        }
        drawPath(page, Color(0xFFFFF6DC))
        drawPath(page, WzGold, style = Stroke(width = maxOf(s * 0.03f, 1.5f)))
        // page stack hint
        drawLine(
            Color(0xFFE6D6A8), Offset(cx + d * 0.1f * s, cy + 0.14f * s), Offset(cx + d * 1.08f * s, cy + 0.06f * s),
            strokeWidth = maxOf(s * 0.015f, 1f)
        )
    }
}

private fun DrawScope.drawBackdrop(bottomPad: Float) {
    val w = size.width
    val h = size.height
    val goldBrush = Brush.horizontalGradient(listOf(WzGold, Color(0xFFF3D985), WzGold))

    // top wave
    val top = Path().apply {
        moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h * 0.045f)
        cubicTo(w * 0.72f, h * 0.085f, w * 0.38f, 0f, 0f, h * 0.06f)
        close()
    }
    drawPath(top, Brush.horizontalGradient(listOf(DmGreenDeep, DmGreen)))
    val goldTop = Path().apply {
        moveTo(0f, h * 0.078f)
        cubicTo(w * 0.38f, h * 0.02f, w * 0.72f, h * 0.105f, w, h * 0.055f)
    }
    drawPath(goldTop, goldBrush, style = Stroke(width = 3.dp.toPx()))

    // faint feather, top right
    drawFeather(w * 0.84f, h * 0.27f, h * 0.17f, 22f, DmGreen.copy(alpha = 0.10f), DmGreen.copy(alpha = 0.10f))

    // soft sand hill behind the book
    val hill = Path().apply {
        moveTo(w * 0.15f, h - bottomPad)
        cubicTo(w * 0.35f, h - bottomPad - h * 0.16f, w * 0.75f, h - bottomPad - h * 0.17f, w, h - bottomPad - h * 0.10f)
        lineTo(w, h); lineTo(w * 0.15f, h); close()
    }
    drawPath(hill, Color(0xFFF3E4B8).copy(alpha = 0.55f))

    // book + feather
    val base = h - bottomPad
    val s = w * 0.20f
    val cx = w * 0.30f
    val cy = base - h * 0.065f
    drawFeather(cx, cy + 0.05f * s, h * 0.17f, 14f, Color(0xFF1B7A43), Color(0xFFCDE8C8))
    drawBook(cx, cy, s)

    // front green wave + gold line
    val wave = Path().apply {
        moveTo(0f, base - h * 0.045f)
        cubicTo(w * 0.30f, base - h * 0.012f, w * 0.62f, base + h * 0.005f, w, base - h * 0.085f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(wave, Brush.horizontalGradient(listOf(DmGreenDeep, DmGreen)))
    val goldWave = Path().apply {
        moveTo(0f, base - h * 0.058f)
        cubicTo(w * 0.30f, base - h * 0.025f, w * 0.62f, base - h * 0.008f, w, base - h * 0.10f)
    }
    drawPath(goldWave, goldBrush, style = Stroke(width = 3.dp.toPx()))
}

/**
 * Cream page with the green top wave, gold lines, faint feather and the book at the bottom.
 * [bottomPad] is how far above the bottom edge the art should sit (use it to clear the input bar).
 */
@Composable
fun WhizziesBackdrop(
    modifier: Modifier = Modifier,
    bottomPad: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DmCreamLight, DmCream)))) {
        Canvas(Modifier.fillMaxSize()) { drawBackdrop(bottomPad.toPx()) }
        content()
    }
}

// ---------- small composables ----------
@Composable
fun WzLogo() {
    Column {
        Canvas(Modifier.size(width = 64.dp, height = 46.dp)) {
            val s = size.width * 0.30f
            val cx = size.width * 0.5f
            val cy = size.height * 0.78f
            drawFeather(cx, cy, size.height * 0.85f, 16f, Color(0xFF1B7A43), Color(0xFFCDE8C8))
            drawBook(cx, cy, s)
        }
        Text(
            "Whizzies", color = DmGreen, fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.ExtraBold, fontSize = 30.sp
        )
    }
}

@Composable
fun PeopleGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color, w * 0.16f, Offset(w * 0.5f, h * 0.27f))
        drawCircle(color, w * 0.11f, Offset(w * 0.14f, h * 0.42f))
        drawCircle(color, w * 0.11f, Offset(w * 0.86f, h * 0.42f))
        drawArc(color, 180f, 180f, true, Offset(w * 0.18f, h * 0.52f), Size(w * 0.64f, h * 0.9f))
        drawArc(color, 180f, 180f, true, Offset(-w * 0.04f, h * 0.62f), Size(w * 0.36f, h * 0.6f))
        drawArc(color, 180f, 180f, true, Offset(w * 0.68f, h * 0.62f), Size(w * 0.36f, h * 0.6f))
    }
}

@Composable
fun VideoGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(color, Offset(w * 0.08f, h * 0.27f), Size(w * 0.56f, h * 0.46f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f))
        val p = Path().apply {
            moveTo(w * 0.68f, h * 0.46f); lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.92f, h * 0.70f); lineTo(w * 0.68f, h * 0.54f); close()
        }
        drawPath(p, color)
    }
}

@Composable
fun SendGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.10f, h * 0.12f); lineTo(w * 0.94f, h * 0.50f)
            lineTo(w * 0.10f, h * 0.88f); lineTo(w * 0.30f, h * 0.50f); close()
        }
        drawPath(p, color)
    }
}

/** Green circle with a gold ring. Group chats get the people icon, people get their first letter. */
@Composable
fun RingAvatar(name: String, size: Dp, group: Boolean = false, online: Boolean = false) {
    Box(Modifier.size(size)) {
        Box(
            Modifier.fillMaxSize().border(2.dp, WzGold, CircleShape).padding(3.dp)
                .clip(CircleShape).background(DmGreen),
            Alignment.Center
        ) {
            if (group) PeopleGlyph(Color.White, Modifier.size(size * 0.5f))
            else Text(
                name.trim().take(1).uppercase().ifBlank { "W" }, color = Color.White,
                fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp
            )
        }
        if (online) Box(
            Modifier.align(Alignment.BottomEnd).size(size * 0.24f)
                .background(Color(0xFF22C55E), CircleShape).border(2.dp, DmCream, CircleShape)
        )
    }
}

/** "Group" pill + envelope button. Put it in any screen's header (Home too). */
@Composable
fun WzTopActions(onGroups: () -> Unit, onEnvelope: () -> Unit, unread: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.shadow(6.dp, CircleShape).clip(CircleShape).background(DmCard)
                .clickable(onClick = onGroups).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PeopleGlyph(DmGreen, Modifier.size(24.dp))
            Spacer(Modifier.width(6.dp))
            Text("Group", color = DmGreen, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        }
        Spacer(Modifier.width(10.dp))
        Box {
            Box(
                Modifier.size(52.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(DmGreen)
                    .clickable(onClick = onEnvelope),
                Alignment.Center
            ) { EnvelopeIcon(Color.White, Modifier.size(26.dp)) }
            if (unread) Box(Modifier.align(Alignment.TopEnd).size(13.dp).background(DmBadgeOrange, CircleShape))
        }
    }
}
