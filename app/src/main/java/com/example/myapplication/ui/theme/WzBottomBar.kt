package com.example.myapplication

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Needs res/font/kalam_bold.ttf
private val NavFont = FontFamily(Font(R.font.kalam_bold, FontWeight.Bold))

private val BarColor = Color(0xFFFDFCFA)
private val ActiveBar = Color(0xFF44228F)

/** One line icon: SVG paths + circles, drawn in a viewBox (x, y, w, h). */
private class NavIcon(
    val vbX: Float, val vbY: Float, val vbW: Float, val vbH: Float,
    val paths: List<String>,
    val circles: List<Triple<Float, Float, Float>> = emptyList()
)

private class NavSpec(
    val label: String,
    val icon: NavIcon,
    val border: Color,
    val text: Color,
    val stroke: Color
)

private val NavSpecs = listOf(
    NavSpec(
        "Home",
        NavIcon(
            0f, 0f, 64f, 64f,
            listOf("M7 31 L32 9 L57 31", "M15 27 V54 H27 V41 A5 5 0 0 1 37 41 V54 H49 V27")
        ),
        Color(0xFF14285B), Color(0xFF14285B), Color(0xFF14285B)
    ),
    NavSpec(
        "Study",
        NavIcon(
            0f, 0f, 64f, 64f,
            listOf(
                "M9 18 L32 8 L56 17 L56 22 L33 32 L9 23 Z",
                "M9 18 V23 M33 27 V32",
                "M9 31 L33 40 L56 30 M9 31 V36 L33 45 L56 35 V30",
                "M9 44 L33 53 L56 43 M9 44 V49 L33 58 L56 48 V43"
            )
        ),
        Color(0xFF1A66C2), Color(0xFF1757B0), Color(0xFF1A5FB4)
    ),
    NavSpec(
        "Compete",
        NavIcon(
            4f, 2f, 56f, 58f,
            listOf(
                "M20 9 H44 V25 A12 12 0 0 1 20 25 Z",
                "M20 14 C7 13 7 29 22 31",
                "M44 14 C57 13 57 29 42 31",
                "M32 37 V48",
                "M25 48 H39 L41 54 H23 Z",
                "M19 55 H45"
            )
        ),
        Color(0xFFDD9D12), Color(0xFFB9710F), Color(0xFFD4920F)
    ),
    NavSpec(
        "Community",
        NavIcon(
            0f, 0f, 64f, 64f,
            listOf(
                "M17 49 V44 A15 12 0 0 1 47 44 V49 Z",
                "M13 33 A9 8 0 0 0 4 41 V45 H15",
                "M51 33 A9 8 0 0 1 60 41 V45 H49"
            ),
            listOf(Triple(32f, 17f, 7.5f), Triple(14f, 26f, 5f), Triple(50f, 26f, 5f))
        ),
        Color(0xFF6A35D1), Color(0xFF3B1D8F), Color(0xFF4A2490)
    ),
    NavSpec(
        "Profile",
        NavIcon(
            0f, 0f, 64f, 64f,
            listOf("M11 53 V47 A21 14 0 0 1 53 47 V53 Z"),
            listOf(Triple(32f, 19f, 10f))
        ),
        Color(0xFF17693F), Color(0xFF17693F), Color(0xFF17693F)
    )
)

/**
 * Floating pill nav bar (port of whizzies-nav.html).
 * Everything is sized from one unit `em`, so the bar scales with screen width.
 */
@Composable
fun WzBottomBar(selected: Int, liveBadge: Boolean, onSelect: (Int) -> Unit) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        val em: Dp = (maxWidth / 74.4f).coerceIn(4.6.dp, 25.dp)
        val barShape = RoundedCornerShape(em * 6.6f)

        // One label size for all tabs, shrunk until the longest label fits inside a button
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val baseSp = with(density) { maxOf(em * 2.05f, 11.dp).toSp() }
        val availPx = with(density) { (em * 12.96f - em * 2.4f).toPx() }
        val labelSp = remember(em, density) {
            var size = baseSp.value
            NavSpecs.forEach { item ->
                val w = measurer.measure(
                    item.label,
                    style = TextStyle(fontFamily = NavFont, fontWeight = FontWeight.Bold, fontSize = baseSp),
                    maxLines = 1,
                    softWrap = false
                ).size.width
                if (w > availPx) size = minOf(size, baseSp.value * availPx / w)
            }
            size.sp
        }

        Row(
            Modifier
                .align(Alignment.Center)
                .width(em * 74.4f)
                .height(em * 13.2f)
                .shadow(10.dp, barShape, clip = false)
                .background(BarColor, barShape)
                .padding(start = em * 1.9f, end = em * 1.7f),
            horizontalArrangement = Arrangement.spacedBy(em * 1.5f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavSpecs.forEachIndexed { i, spec ->
                NavItem(
                    spec = spec,
                    em = em,
                    labelSp = labelSp,
                    selected = selected == i,
                    badge = i == 2 && liveBadge,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelect(i) }
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    spec: NavSpec, em: Dp, labelSp: androidx.compose.ui.unit.TextUnit,
    selected: Boolean, badge: Boolean,
    modifier: Modifier, onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    val shape = RoundedCornerShape(em * 4.6f)

    Box(
        modifier
            .height(em * 9.8f)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .border(maxOf(em * 0.17f, 1.dp), spec.border, shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // icon, label and (when active) the underline all sit in one centred stack,
        // so the line is always below the text and inside the button
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            NavGlyph(spec.icon, spec.stroke, Modifier.size(em * 5f))
            Spacer(Modifier.height(em * 0.1f))
            Text(
                spec.label,
                color = spec.text,
                fontFamily = NavFont,
                fontWeight = FontWeight.Bold,
                fontSize = labelSp,
                lineHeight = labelSp * 1.2f,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
            if (selected) {
                Spacer(Modifier.height(em * 0.25f))
                Box(
                    Modifier
                        .width(em * 6f)
                        .height(em * 0.45f)
                        .background(ActiveBar, RoundedCornerShape(50))
                )
            }
        }

        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = em * 1.4f)
                    .size(em * 1.3f)
                    .background(Color(0xFFFF0000), CircleShape)
            )
        }
    }
}

@Composable
private fun NavGlyph(icon: NavIcon, color: Color, modifier: Modifier) {
    val paths = remember(icon) { icon.paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier) {
        val s = minOf(size.width / icon.vbW, size.height / icon.vbH)
        val dx = (size.width - icon.vbW * s) / 2f
        val dy = (size.height - icon.vbH * s) / 2f
        withTransform({
            translate(dx, dy)
            scale(s, s, Offset.Zero)
            translate(-icon.vbX, -icon.vbY)
        }) {
            val stroke = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            paths.forEach { drawPath(it, color, style = stroke) }
            icon.circles.forEach { (cx, cy, r) ->
                drawCircle(color, r, Offset(cx, cy), style = stroke)
            }
        }
    }
}
