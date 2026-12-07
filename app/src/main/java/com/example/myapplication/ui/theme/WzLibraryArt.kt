package com.example.myapplication

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- palette (navy + gold library theme) ----------
val LibNavy = Color(0xFF0B2448)
val LibNavyDeep = Color(0xFF081A36)
val LibGoldBright = Color(0xFFF2A81D)
val LibCream = Color(0xFFFCF3DC)

private val GoldBrush = Brush.horizontalGradient(listOf(WzGold, Color(0xFFF3D985), WzGold))
private val ShelfColors = listOf(
    Color(0xFF3B2A1E), Color(0xFF1E3A66), Color(0xFF5A3A22),
    Color(0xFF24456F), Color(0xFF4A2E2E), Color(0xFF2D4A3A)
)

// ---------- drawing helpers ----------
/** A closed book seen from the side: cover, cream pages, gold edge. */
fun DrawScope.drawBookH(x: Float, y: Float, wd: Float, ht: Float, cover: Color) {
    val r = ht * 0.18f
    drawRoundRect(cover, Offset(x, y), Size(wd, ht), CornerRadius(r))
    drawRoundRect(Color(0xFFFFF3D6), Offset(x + wd * 0.06f, y + ht * 0.28f), Size(wd * 0.94f, ht * 0.44f), CornerRadius(r * 0.5f))
    for (i in 1..2) {
        val ly = y + ht * (0.28f + 0.15f * i)
        drawLine(Color(0xFFE2CFA0), Offset(x + wd * 0.10f, ly), Offset(x + wd * 0.99f, ly), strokeWidth = maxOf(ht * 0.015f, 1f))
    }
    drawLine(WzGold, Offset(x + wd * 0.02f, y + ht * 0.08f), Offset(x + wd * 0.98f, y + ht * 0.08f), strokeWidth = maxOf(ht * 0.04f, 1.5f))
}

fun DrawScope.drawStar(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx, cy - r)
        quadraticBezierTo(cx, cy, cx + r, cy)
        quadraticBezierTo(cx, cy, cx, cy + r)
        quadraticBezierTo(cx, cy, cx - r, cy)
        quadraticBezierTo(cx, cy, cx, cy - r)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawLibraryHero() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF07122A), Color(0xFF0F2A55))))

    // shelves of books on the left
    val rowH = h * 0.17f
    for (row in 0..3) {
        val y = h * 0.10f + row * rowH
        var x = 0f
        var i = 0
        while (x < w * 0.66f) {
            val bw = w * (0.018f + 0.012f * ((i * 7 + row * 3) % 4))
            val bh = rowH * (0.62f + 0.30f * (((i * 5 + row * 2) % 5) / 4f))
            drawRect(ShelfColors[(i + row * 2) % ShelfColors.size], Offset(x, y + rowH - bh), Size(bw * 0.9f, bh))
            x += bw
            i++
        }
        drawRect(Color(0xCC3A2A1A), Offset(0f, y + rowH), Size(w * 0.70f, h * 0.008f))
    }
    // dim the left so the title stays readable
    drawRect(Brush.horizontalGradient(listOf(Color(0xCC07122A), Color.Transparent), 0f, w * 0.72f))

    // warm lamp glow, top right
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xCCFFB347), Color(0x55FF9A2E), Color.Transparent),
            center = Offset(w * 0.92f, h * 0.20f), radius = w * 0.60f
        )
    )
    val shade = Path().apply {
        moveTo(w * 0.86f, h * 0.11f); lineTo(w * 0.99f, h * 0.11f)
        lineTo(w * 1.02f, h * 0.20f); lineTo(w * 0.83f, h * 0.20f); close()
    }
    drawPath(shade, Color(0xFF22314F))
    drawOval(Color(0xFFFFE2A8), Offset(w * 0.84f, h * 0.195f), Size(w * 0.17f, h * 0.025f))

    // table
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF8A5A2B), Color(0xFF3A2410)), startY = h * 0.78f, endY = h),
        Offset(w * 0.45f, h * 0.78f), Size(w * 0.55f, h * 0.22f)
    )

    // book stack
    val ht = h * 0.085f
    drawBookH(w * 0.54f, h * 0.70f, w * 0.44f, ht, LibNavy)
    drawBookH(w * 0.57f, h * 0.615f, w * 0.40f, ht, Color(0xFF16356B))
    drawBookH(w * 0.60f, h * 0.53f, w * 0.36f, ht, LibNavy)

    // graduation cap
    val base = Path().apply {
        moveTo(w * 0.68f, h * 0.47f); lineTo(w * 0.68f, h * 0.51f)
        cubicTo(w * 0.72f, h * 0.56f, w * 0.84f, h * 0.56f, w * 0.88f, h * 0.51f)
        lineTo(w * 0.88f, h * 0.47f); close()
    }
    drawPath(base, Color(0xFF0F1B3A))
    val board = Path().apply {
        moveTo(w * 0.58f, h * 0.43f); lineTo(w * 0.78f, h * 0.37f)
        lineTo(w * 0.98f, h * 0.42f); lineTo(w * 0.78f, h * 0.49f); close()
    }
    drawPath(board, Color(0xFF0B1630))
    drawPath(board, WzGold.copy(alpha = 0.8f), style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round))
    drawLine(WzGold, Offset(w * 0.78f, h * 0.43f), Offset(w * 0.62f, h * 0.45f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(WzGold, Offset(w * 0.62f, h * 0.45f), Offset(w * 0.61f, h * 0.55f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
    drawRoundRect(WzGold, Offset(w * 0.595f, h * 0.55f), Size(w * 0.03f, h * 0.04f), CornerRadius(4f))

    // ink bottle + quill
    drawCircle(Color(0xFF0A1636), h * 0.045f, Offset(w * 0.90f, h * 0.76f))
    drawRect(Color(0xFF0A1636), Offset(w * 0.885f, h * 0.70f), Size(w * 0.03f, h * 0.03f))
    drawRect(WzGold, Offset(w * 0.88f, h * 0.695f), Size(w * 0.04f, h * 0.008f))
    drawFeather(w * 0.90f, h * 0.72f, h * 0.30f, 14f, Color(0xFFD8D2C8), Color(0xFF8A8478))

    // cream area rising from the bottom, with a gold edge
    val wedge = Path().apply {
        moveTo(0f, h * 0.93f)
        cubicTo(w * 0.35f, h * 0.885f, w * 0.70f, h * 0.95f, w, h * 0.90f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(wedge, LibCream)
    val edge = Path().apply {
        moveTo(0f, h * 0.918f)
        cubicTo(w * 0.35f, h * 0.873f, w * 0.70f, h * 0.938f, w, h * 0.888f)
    }
    drawPath(edge, GoldBrush, style = Stroke(width = 2.5.dp.toPx()))
}

// ---------- line icons ----------
private fun DrawScope.line(): Stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

@Composable
fun DocGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * .22f, h * .08f); lineTo(w * .62f, h * .08f); lineTo(w * .82f, h * .28f)
            lineTo(w * .82f, h * .92f); lineTo(w * .22f, h * .92f); close()
            moveTo(w * .62f, h * .08f); lineTo(w * .62f, h * .28f); lineTo(w * .82f, h * .28f)
        }
        drawPath(p, color, style = line())
        for (f in listOf(.48f, .62f, .76f)) drawLine(color, Offset(w * .34f, h * f), Offset(w * .70f, h * f), 2.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun NotesGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRoundRect(color, Offset(w * .10f, h * .14f), Size(w * .60f, h * .76f), CornerRadius(w * .08f), style = line())
        for (f in listOf(.36f, .52f, .68f)) drawLine(color, Offset(w * .22f, h * f), Offset(w * .50f, h * f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(w * .50f, h * .78f), Offset(w * .90f, h * .22f), 4.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun PlayGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply { moveTo(w * .22f, h * .10f); lineTo(w * .92f, h * .50f); lineTo(w * .22f, h * .90f); close() }
        drawPath(p, color)
    }
}

@Composable
fun BookOpenGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val left = Path().apply { moveTo(w * .5f, h * .25f); lineTo(w * .08f, h * .16f); lineTo(w * .08f, h * .78f); lineTo(w * .5f, h * .88f); close() }
        val right = Path().apply { moveTo(w * .5f, h * .25f); lineTo(w * .92f, h * .16f); lineTo(w * .92f, h * .78f); lineTo(w * .5f, h * .88f); close() }
        drawPath(left, color, style = line()); drawPath(right, color, style = line())
        for (f in listOf(.38f, .52f, .66f)) {
            drawLine(color, Offset(w * .18f, h * f), Offset(w * .40f, h * (f + .04f)), 1.5.dp.toPx(), StrokeCap.Round)
            drawLine(color, Offset(w * .60f, h * (f + .04f)), Offset(w * .82f, h * f), 1.5.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
fun SearchGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        drawCircle(color, w * .28f, Offset(w * .42f, w * .42f), style = Stroke(width = 2.5.dp.toPx()))
        drawLine(color, Offset(w * .64f, w * .64f), Offset(w * .90f, w * .90f), 3.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun CloudUpGlyph(cloud: Color, arrow: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawCircle(cloud, w * .20f, Offset(w * .30f, h * .62f))
        drawCircle(cloud, w * .26f, Offset(w * .50f, h * .45f))
        drawCircle(cloud, w * .20f, Offset(w * .72f, h * .60f))
        drawRect(cloud, Offset(w * .30f, h * .62f), Size(w * .42f, h * .18f))
        val s = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(arrow, Offset(w * .5f, h * .76f), Offset(w * .5f, h * .40f), s.width, StrokeCap.Round)
        drawLine(arrow, Offset(w * .5f, h * .40f), Offset(w * .38f, h * .53f), s.width, StrokeCap.Round)
        drawLine(arrow, Offset(w * .5f, h * .40f), Offset(w * .62f, h * .53f), s.width, StrokeCap.Round)
    }
}

/** Little gold sparks either side of the upload button. */
@Composable
fun Sparks(left: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val x0 = if (left) w else 0f
        val x1 = if (left) 0f else w
        for (dy in listOf(-0.38f, 0f, 0.38f)) {
            drawLine(LibGoldBright, Offset(x0, h * 0.5f + h * dy * 0.25f), Offset(x1, h * 0.5f + h * dy), 3.dp.toPx(), StrokeCap.Round)
        }
    }
}

// ---------- big composables ----------
@Composable
private fun TopPill(onGroups: () -> Unit, onDm: () -> Unit, unread: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)
            .shadow(6.dp, RoundedCornerShape(40.dp)).clip(RoundedCornerShape(40.dp))
            .background(DmCard).padding(8.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically
    ) {
        Row(
            Modifier.clip(CircleShape).clickable(onClick = onGroups).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PeopleGlyph(LibNavy, Modifier.size(26.dp))
            Spacer(Modifier.width(6.dp))
            Text("Group", color = LibNavy, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        }
        Row(
            Modifier.clip(RoundedCornerShape(30.dp)).background(LibNavy).padding(horizontal = 26.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookOpenGlyph(Color.White, Modifier.size(26.dp))
            Spacer(Modifier.width(8.dp))
            Text("Library", color = Color.White, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
        }
        Box {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFF3E6C6)).clickable(onClick = onDm),
                Alignment.Center
            ) { EnvelopeIcon(LibNavy, Modifier.size(26.dp)) }
            if (unread) Box(Modifier.align(Alignment.TopEnd).size(12.dp).background(DmBadgeOrange, CircleShape))
        }
    }
}

@Composable
private fun LibTabs(tabs: List<Pair<String, String>>, selected: String, onTab: (String) -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp)) {
        tabs.forEach { (v, l) ->
            val sel = v == selected
            val shape = RoundedCornerShape(30.dp)
            Box(Modifier.weight(1f).height(58.dp)) {
                Row(
                    Modifier.fillMaxSize().shadow(4.dp, shape).clip(shape)
                        .background(if (sel) LibNavy else DmCard)
                        .then(if (sel) Modifier.border(2.dp, WzGold, shape) else Modifier)
                        .clickable { onTab(v) },
                    Arrangement.Center, Alignment.CenterVertically
                ) {
                    val c = if (sel) Color.White else LibNavy
                    val m = Modifier.size(24.dp)
                    when (v) {
                        "papers" -> DocGlyph(c, m)
                        "notes" -> NotesGlyph(c, m)
                        else -> PlayGlyph(c, m)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(l, color = c, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, maxLines = 1)
                }
                if (sel) Canvas(Modifier.align(Alignment.BottomCenter).offset(y = 9.dp).size(width = 18.dp, height = 10.dp)) {
                    val p = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }
                    drawPath(p, WzGold)
                }
            }
        }
    }
}

/** Navy hero (shelves, lamp, books, cap, quill) with the title, top pill and the Papers/Notes/Videos tabs. */
@Composable
fun LibraryHero(
    tabs: List<Pair<String, String>>, selected: String, onTab: (String) -> Unit,
    onGroups: () -> Unit, onDm: () -> Unit, unread: Boolean
) {
    Box(Modifier.fillMaxWidth().height(380.dp)) {
        Canvas(Modifier.fillMaxSize()) { drawLibraryHero() }
        Column(Modifier.fillMaxWidth()) {
            TopPill(onGroups, onDm, unread)
            Column(Modifier.padding(start = 22.dp, top = 14.dp)) {
                Text(
                    "Whizzies", color = Color.White, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, lineHeight = 46.sp
                )
                Text(
                    "Library", color = WzGold, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.ExtraBold, fontSize = 46.sp, lineHeight = 48.sp
                )
                Canvas(Modifier.size(width = 190.dp, height = 14.dp)) {
                    val p = Path().apply { moveTo(0f, size.height * 0.8f); quadraticBezierTo(size.width * 0.5f, -size.height * 0.3f, size.width, size.height * 0.6f) }
                    drawPath(p, LibGoldBright, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Free sharing. The paid marketplace opens when payments are switched on.",
                    color = Color.White, fontStyle = FontStyle.Italic, fontSize = 13.sp, lineHeight = 17.sp,
                    modifier = Modifier.widthIn(max = 250.dp)
                )
            }
        }
        LibTabs(tabs, selected, onTab, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun LibSearchBar(value: String, onChange: (String) -> Unit) {
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(30.dp), color = DmCard, shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(start = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchGlyph(LibNavy, Modifier.size(26.dp))
            androidx.compose.material3.TextField(
                value = value, onValueChange = onChange, singleLine = true,
                placeholder = { Text("Search library...", fontStyle = FontStyle.Italic, color = Color(0xFF5B6478), fontSize = 18.sp) },
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = LibNavy, unfocusedTextColor = LibNavy, cursorColor = LibNavy
                ),
                modifier = Modifier.weight(1f)
            )
            if (value.isNotEmpty()) Text(
                "\u2715", color = LibNavy, fontSize = 18.sp,
                modifier = Modifier.clip(CircleShape).clickable { onChange("") }.padding(14.dp)
            )
        }
    }
}

@Composable
fun LibUploadButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Sparks(true, Modifier.size(width = 26.dp, height = 40.dp))
        Spacer(Modifier.width(6.dp))
        val shape = RoundedCornerShape(36.dp)
        Row(
            Modifier.weight(1f).height(62.dp).shadow(6.dp, shape).clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF16356B), LibNavyDeep)))
                .border(2.dp, WzGold.copy(alpha = 0.85f), shape)
                .clickable(enabled = enabled, onClick = onClick),
            Arrangement.Center, Alignment.CenterVertically
        ) {
            CloudUpGlyph(Color.White, LibNavy, Modifier.size(34.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                "Upload to $label (max 20 MB)", color = Color.White, fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1
            )
        }
        Spacer(Modifier.width(6.dp))
        Sparks(false, Modifier.size(width = 26.dp, height = 40.dp))
    }
}

@Composable
fun LibEmptyState(label: String) {
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth(0.92f).height(210.dp)) {
            val w = size.width; val h = size.height
            val blob = Path().apply {
                moveTo(w * .10f, h * .55f)
                cubicTo(w * .05f, h * .25f, w * .35f, h * .05f, w * .50f, h * .12f)
                cubicTo(w * .70f, h * .00f, w * .95f, h * .20f, w * .92f, h * .50f)
                cubicTo(w * .98f, h * .80f, w * .70f, h * .95f, w * .50f, h * .90f)
                cubicTo(w * .25f, h * 1.0f, w * .05f, h * .85f, w * .10f, h * .55f)
                close()
            }
            drawPath(blob, Color(0xFFF6DFA6).copy(alpha = 0.55f))

            // book stack, right
            drawRoundRect(LibNavy, Offset(w * .24f, h * .26f), Size(w * .13f, h * .36f), CornerRadius(6f))
            drawRect(WzGold, Offset(w * .24f, h * .38f), Size(w * .13f, h * .03f))
            drawBookH(w * .50f, h * .26f, w * .38f, h * .12f, LibNavy)
            drawBookH(w * .54f, h * .38f, w * .34f, h * .11f, Color(0xFFC9972B))
            drawBookH(w * .55f, h * .49f, w * .33f, h * .11f, LibNavy)

            // open book
            val cover = Path().apply {
                moveTo(w * .13f, h * .62f); lineTo(w * .50f, h * .82f); lineTo(w * .79f, h * .64f)
                lineTo(w * .79f, h * .73f); lineTo(w * .50f, h * .92f); lineTo(w * .13f, h * .71f); close()
            }
            drawPath(cover, LibNavy)
            val lp = Path().apply { moveTo(w * .16f, h * .60f); lineTo(w * .20f, h * .40f); lineTo(w * .48f, h * .36f); lineTo(w * .50f, h * .78f); close() }
            val rp = Path().apply { moveTo(w * .50f, h * .78f); lineTo(w * .48f, h * .36f); lineTo(w * .76f, h * .42f); lineTo(w * .78f, h * .62f); close() }
            drawPath(lp, Color(0xFFFFF6DC)); drawPath(rp, Color(0xFFFFF6DC))
            drawPath(lp, WzGold, style = Stroke(1.5.dp.toPx())); drawPath(rp, WzGold, style = Stroke(1.5.dp.toPx()))
            for (i in 0..4) {
                drawLine(Color(0xFFC9AE72), Offset(w * .23f, h * (.46f + .055f * i)), Offset(w * .45f, h * (.43f + .06f * i)), 2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFFC9AE72), Offset(w * .53f, h * (.43f + .06f * i)), Offset(w * .72f, h * (.47f + .055f * i)), 2.dp.toPx(), StrokeCap.Round)
            }
            val ribbon = Path().apply {
                moveTo(w * .47f, h * .76f); lineTo(w * .52f, h * .76f); lineTo(w * .52f, h * .97f)
                lineTo(w * .495f, h * .92f); lineTo(w * .47f, h * .97f); close()
            }
            drawPath(ribbon, WzGold)

            // leaf sprigs
            for (a in listOf(-35f, -8f, 18f)) drawFeather(w * .10f, h * .90f, h * .26f, a, LibNavy, LibNavy)
            for (a in listOf(-18f, 8f, 35f)) drawFeather(w * .92f, h * .90f, h * .26f, a, LibNavy, LibNavy)

            // sparkles
            drawStar(w * .13f, h * .30f, h * .06f, WzGold)
            drawStar(w * .38f, h * .17f, h * .04f, WzGold)
            drawStar(w * .86f, h * .20f, h * .06f, WzGold)
            drawStar(w * .86f, h * .56f, h * .045f, WzGold)
            drawStar(w * .08f, h * .62f, h * .045f, Color(0xFF5B6478))
        }
        Text(
            "Nothing here yet.", color = LibNavy, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.ExtraBold, fontSize = 30.sp
        )
        Text(
            "Upload some ${label.lowercase()} to get started!", color = LibNavy, fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic, fontSize = 19.sp
        )
        Canvas(Modifier.padding(top = 6.dp).size(width = 120.dp, height = 12.dp)) {
            val p = Path().apply { moveTo(0f, size.height * 0.8f); quadraticBezierTo(size.width * 0.5f, -size.height * 0.2f, size.width, size.height * 0.7f) }
            drawPath(p, LibGoldBright, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** Navy wave with a gold line, fixed at the bottom of the page. */
@Composable
fun LibraryWave(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(80.dp)) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(0f, h * 0.38f)
            cubicTo(w * 0.30f, h * 0.05f, w * 0.60f, h * 0.65f, w, h * 0.22f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(p, Brush.horizontalGradient(listOf(LibNavyDeep, LibNavy)))
        val g = Path().apply {
            moveTo(0f, h * 0.34f)
            cubicTo(w * 0.30f, h * 0.01f, w * 0.60f, h * 0.61f, w, h * 0.18f)
        }
        drawPath(g, GoldBrush, style = Stroke(width = 3.dp.toPx()))
    }
}

/** List of the user's groups; tapping one calls [onOpen]. */
@Composable
fun WzGroupsDialog(groups: List<MyGroup>, onOpen: (MyGroup) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Your groups") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (groups.isEmpty()) Text("You're not in a group yet.")
                groups.forEach { g ->
                    val title = g.name.ifBlank { g.course }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .clickable { onClose(); onOpen(g) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RingAvatar(title, 46.dp, group = true)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(title, fontWeight = FontWeight.Bold)
                            Text("${g.members} members" + if (g.isLeader) " \u00B7 leader" else "", fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}
