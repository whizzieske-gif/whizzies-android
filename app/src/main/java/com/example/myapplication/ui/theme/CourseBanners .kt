package com.example.myapplication

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/**
 * Banners built from the HTML designs. Pictures come from res/drawable-nodpi:
 *   hero_<slug>.webp (top banner) and banner_<slug>.webp (bottom banner).
 * kind 0 = "<university> · NAME" small line and the year big in yellow (MBChB)
 * kind 1 = three title lines, the last one yellow
 * kind 2 = one white word
 */
data class BannerSpec(
    val slug: String, val gradient: List<Pair<Float, Color>>, val kind: Int,
    val shortName: String, val lines: List<String>, val tag: String, val chips: List<String>,
    val bottomTop: String, val bottomBold: String,
    val heroRatio: Float, val bannerRatio: Float   // picture width / height
)

private val BlueHero = listOf(0f to Color(0xFF0A2A78), 0.55f to Color(0xFF123F9C), 1f to Color(0xFF1A56C4))
private val GreenGoldHero = listOf(0f to Color(0xFF0B5A3C), 0.45f to Color(0xFF0F6A47), 1f to Color(0xFFC9A227))

private val BASE_SPECS: Map<String, BannerSpec> = listOf(
    BannerSpec("mbchb", BlueHero, 0, "MBChB", emptyList(), "Learn. Practice. Excel together.",
        listOf("Anatomy", "Physiology", "Pathology", "Pharmacology"), "Together we achieve", "more!", 0.7576f, 1.1000f),
    BannerSpec("clinical_medicine", BlueHero, 1, "", listOf("Clinical", "Medicine &", "Surgery"), "Heal. Serve. Inspire.",
        listOf("Internal Med", "Surgery", "Diagnostics", "Emergency"), "Together we heal", "and learn!", 0.8485f, 1.1333f),
    BannerSpec("nursing", BlueHero, 2, "", listOf("Nursing"), "Care. Support. Make a difference.",
        listOf("Patient Care", "Community Health", "Midwifery", "Public Health"), "Together we care", "better!", 0.7727f, 1.1333f),
    BannerSpec("medical_laboratory", BlueHero, 1, "", listOf("Medical", "Laboratory", "Sciences"), "Test. Analyse. Discover.",
        listOf("Microbiology", "Hematology", "Biochemistry", "Blood Bank"), "Together for", "better diagnostics!", 0.8222f, 1.1000f),
    BannerSpec("pharmacy", GreenGoldHero, 2, "", listOf("Pharmacy"), "Care. Support. Educate.",
        listOf("Pharmacology", "Clinical Pharmacy", "Drug Safety", "Therapeutics"), "Together for", "safe and rational use!", 1.1333f, 1.1000f)
).associateBy { it.slug }

/** The degree versions share the diploma banners; Dental Surgery has none yet and uses the drawn banner. */
val BANNER_SPECS: Map<String, BannerSpec> = BASE_SPECS + mapOf(
    "nursing_bscn" to BASE_SPECS.getValue("nursing"),
    "pharmacy_bpharm" to BASE_SPECS.getValue("pharmacy"),
    "medical_laboratory_bsc" to BASE_SPECS.getValue("medical_laboratory")
)

// Uses res/font/kalam_bold.ttf, the same font as the bottom navigation bar
private val BannerFont = FontFamily(Font(R.font.kalam_bold, FontWeight.Bold))

private val Yellow = Color(0xFFFFD23F)

@Composable
private fun emSp(em: Dp, k: Float): TextUnit = with(LocalDensity.current) { (em * k).toSp() }

private fun path(d: String) = PathParser().parsePathString(d).toPath()

@Composable
private fun PeopleIcon(size: Dp) {
    val paths = remember { listOf(path("M3 20v-1.5A5 5 0 0 1 8 14h2a5 5 0 0 1 5 4.5V20"), path("M17 14a4 4 0 0 1 4 4v2")) }
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 24f
        withTransform({ scale(s, s, Offset.Zero) }) {
            val st = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            paths.forEach { drawPath(it, Color.White, style = st) }
            drawCircle(Color.White, 3.2f, Offset(9f, 8f), style = st)
            drawCircle(Color.White, 2.4f, Offset(17f, 9f), style = st)
        }
    }
}

@Composable
private fun CrownIcon(size: Dp) {
    val p = remember { path("M3 8l4.5 4L12 5l4.5 7L21 8l-2 11H5z") }
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 24f
        withTransform({ scale(s, s, Offset.Zero) }) {
            drawPath(p, Color(0xFFF6B91A))
            drawPath(p, Color(0xFFC98A00), style = Stroke(1.2f, join = StrokeJoin.Round))
        }
    }
}

/** Fades the picture's edges like the CSS radial mask in the HTML design. */
private fun Modifier.ellipseFade(cx: Float, cy: Float, rx: Float, ry: Float, solid: Float, clear: Float): Modifier =
    this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val x = size.width * cx; val y = size.height * cy
        val radX = size.width * rx; val radY = size.height * ry
        withTransform({ scale(radX / radY, 1f, Offset(x, y)) }) {
            drawRect(
                Brush.radialGradient(
                    0f to Color.Black, solid to Color.Black, clear to Color.Transparent,
                    center = Offset(x, y), radius = radY
                ),
                topLeft = Offset(-20000f, -20000f), size = Size(40000f, 40000f), blendMode = BlendMode.DstIn
            )
        }
    }

/** CSS "linear-gradient(<deg>, stops)" for a box of this size. */
private fun cssGradient(deg: Float, stops: List<Pair<Float, Color>>, w: Float, h: Float): Brush {
    val a = Math.toRadians(deg.toDouble())
    val dx = Math.sin(a).toFloat(); val dy = (-Math.cos(a)).toFloat()
    val len = Math.abs(w * dx) + Math.abs(h * dy)
    val c = Offset(w / 2f, h / 2f)
    return Brush.linearGradient(
        colorStops = stops.toTypedArray(),
        start = Offset(c.x - dx * len / 2f, c.y - dy * len / 2f),
        end = Offset(c.x + dx * len / 2f, c.y + dy * len / 2f)
    )
}

/** One neat translucent box that holds a single piece of the banner text. */
@Composable
private fun InfoBox(em: Dp, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(em * 0.9f)
    Box(
        Modifier.fillMaxWidth()
            .background(Color.White.copy(alpha = 0.14f), shape)
            .border(em * 0.07f, Color.White.copy(alpha = 0.4f), shape)
            .padding(horizontal = em * 0.9f, vertical = em * 0.4f),
        contentAlignment = Alignment.CenterStart
    ) { content() }
}

@Composable
fun SpecHero(spec: BannerSpec, uni: String, year: String, members: Int, leader: Boolean, units: List<String> = emptyList()) {
    val ctx = LocalContext.current
    val art = remember(spec.slug) { ctx.resources.getIdentifier("hero_${spec.slug}", "drawable", ctx.packageName) }
    val wave1 = remember { path("M0 100C60 70 110 130 190 100S330 60 418 95V160H0z") }
    val wave2 = remember { path("M0 128C70 104 130 150 210 124S340 96 418 120V160H0z") }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val em = maxWidth / 39f
        val shape = RoundedCornerShape(em * 1.6f)
        Row(
            Modifier.fillMaxWidth().heightIn(min = em * 16.2f).shadow(em * 0.5f, shape).clip(shape).drawBehind {
                drawRect(cssGradient(120f, spec.gradient, size.width, size.height))
                drawRect(
                    Brush.radialGradient(
                        listOf(Color(0x477AB4FF), Color.Transparent),
                        center = Offset(size.width * 0.7f, size.height * 0.4f), radius = size.width * 0.6f
                    )
                )
                withTransform({ scale(size.width / 418f, size.height / 160f, Offset.Zero) }) {
                    drawPath(wave1, Color.White.copy(alpha = 0.07f))
                    drawPath(wave2, Color.White.copy(alpha = 0.08f))
                }
            }.padding(start = em * 1.3f, end = em * 1.1f, top = em * 1.2f, bottom = em * 1.2f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: every line of text sits in its own box, stacked in order
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(em * 0.45f)) {
                when (spec.kind) {
                    0 -> {
                        InfoBox(em) {
                            Text("$uni · ${spec.shortName}", color = Color.White, fontFamily = BannerFont, fontWeight = FontWeight.ExtraBold,
                                fontSize = emSp(em, 2.3f), lineHeight = emSp(em, 3f), maxLines = 1)
                        }
                        InfoBox(em) {
                            Text(year, color = Yellow, fontFamily = BannerFont, fontWeight = FontWeight.ExtraBold,
                                fontSize = emSp(em, 3.4f), lineHeight = emSp(em, 4.2f), maxLines = 1)
                        }
                    }
                    1 -> InfoBox(em) {
                        Text(
                            buildAnnotatedString {
                                spec.lines.forEachIndexed { i, l ->
                                    if (i > 0) append("\n")
                                    if (i == spec.lines.lastIndex) withStyle(SpanStyle(color = Yellow)) { append(l) } else append(l)
                                }
                            },
                            color = Color.White, fontFamily = BannerFont, fontWeight = FontWeight.ExtraBold,
                            fontSize = emSp(em, 2.2f), lineHeight = emSp(em, 2.9f)
                        )
                    }
                    else -> InfoBox(em) {
                        Text(spec.lines.first(), color = Color.White, fontFamily = BannerFont, fontWeight = FontWeight.ExtraBold,
                            fontSize = emSp(em, 3f), lineHeight = emSp(em, 3.8f), maxLines = 1)
                    }
                }
                InfoBox(em) {
                    Text(spec.tag, color = Color.White, fontStyle = FontStyle.Italic, fontFamily = BannerFont, fontWeight = FontWeight.SemiBold,
                        fontSize = emSp(em, 1.2f), lineHeight = emSp(em, 1.6f), maxLines = 2)
                }
                InfoBox(em) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PeopleIcon(em * 1.3f)
                        Spacer(Modifier.width(em * 0.5f))
                        Text(
                            "$members member${if (members == 1) "" else "s"}",
                            color = Color.White, fontFamily = BannerFont, fontWeight = FontWeight.Medium,
                            fontSize = emSp(em, 1f), lineHeight = emSp(em, 1.4f), maxLines = 1
                        )
                    }
                }
                if (leader) {
                    InfoBox(em) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CrownIcon(em * 1.4f)
                            Spacer(Modifier.width(em * 0.5f))
                            Text(
                                "You are the group leader",
                                color = Color.White, fontFamily = BannerFont, fontWeight = FontWeight.Medium,
                                fontSize = emSp(em, 1f), lineHeight = emSp(em, 1.4f), maxLines = 2
                            )
                        }
                    }
                }
            }

            // Middle: the picture, in its own space so it never covers the text
            if (art != 0) {
                Spacer(Modifier.width(em * 0.4f))
                Image(
                    painterResource(art), null,
                    Modifier.height(em * 9.5f).aspectRatio(spec.heroRatio)
                        .ellipseFade(0.52f, 0.5f, 0.58f, 0.62f, 0.48f, 0.98f)
                )
                Spacer(Modifier.width(em * 0.4f))
            } else {
                Spacer(Modifier.width(em * 0.8f))
            }

            // Right: the unit chips
            Column(Modifier.width(em * 8.8f), verticalArrangement = Arrangement.spacedBy(em * 0.55f)) {
                units.ifEmpty { spec.chips }.take(MAX_UNITS).forEach { c ->
                    val cs = RoundedCornerShape(em * 0.9f)
                    Box(
                        Modifier.fillMaxWidth().shadow(em * 0.3f, cs)
                            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE7F1FF))), cs)
                            .border(em * 0.08f, Color.White.copy(alpha = 0.9f), cs)
                            .padding(vertical = em * 0.5f, horizontal = em * 0.1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(c, color = Color(0xFF0A2A78), fontFamily = BannerFont, fontWeight = FontWeight.SemiBold, fontSize = emSp(em, if (c.length > 20) 0.7f else if (c.length > 14) 0.82f else 0.9f),
                            maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
fun SpecFooter(spec: BannerSpec) {
    val ctx = LocalContext.current
    val pic = remember(spec.slug) { ctx.resources.getIdentifier("banner_${spec.slug}", "drawable", ctx.packageName) }
    val ecg = remember { path("M0 22h50l8-14 10 28 8-20 6 6h118") }
    val steth = remember { path("M6 6v14a14 14 0 0 0 28 0V6M20 34c0 12 18 12 30 6s30-8 38-2") }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val em = maxWidth / 39f
        val shape = RoundedCornerShape(em * 1.2f)
        Box(
            Modifier.fillMaxWidth().height(em * 7.2f).shadow(em * 0.5f, shape).clip(shape)
                .drawBehind { drawRect(cssGradient(100f, listOf(0f to Color(0xFF0B3A9C), 1f to Color(0xFF1A56C4)), size.width, size.height)) }
        ) {
            Canvas(Modifier.offset(em * 17.94f, em * 2.6f).width(em * 14f).height(em * 2.8f)) {
                withTransform({ scale(size.width / 200f, size.height / 40f, Offset.Zero) }) {
                    drawPath(ecg, Color(0xFF7FD0FF).copy(alpha = 0.85f), style = Stroke(1.8f))
                }
            }
            Canvas(Modifier.align(Alignment.TopEnd).padding(end = em * 0.6f, top = em * 1f).width(em * 12f).height(em * 5.45f)) {
                withTransform({ scale(size.width / 110f, size.height / 50f, Offset.Zero) }) {
                    drawPath(steth, Color(0xFFB9D4EE), style = Stroke(3.4f, cap = StrokeCap.Round))
                    drawCircle(Color(0xFFD8E6F5), 11f, Offset(94f, 26f))
                    drawCircle(Color(0xFF8FB0D4), 11f, Offset(94f, 26f), style = Stroke(3f))
                    drawCircle(Color.White, 4f, Offset(94f, 26f))
                }
            }
            Row(Modifier.fillMaxSize().padding(horizontal = em * 1.3f), verticalAlignment = Alignment.CenterVertically) {
                if (pic != 0) Image(
                    painterResource(pic), null,
                    Modifier.height(em * 5.2f).aspectRatio(spec.bannerRatio).ellipseFade(0.5f, 0.5f, 0.70f, 0.72f, 0.55f, 1f)
                )
                Spacer(Modifier.width(em * 1f))
                Column {
                    Text(spec.bottomTop, color = Color.White, fontFamily = BannerFont, fontWeight = FontWeight.SemiBold,
                        fontSize = emSp(em, 1.55f), lineHeight = emSp(em, 1.86f))
                    Text(spec.bottomBold, color = Yellow, fontFamily = BannerFont, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic,
                        fontSize = emSp(em, 1.94f), lineHeight = emSp(em, 2.3f))
                }
            }
        }
    }
}
