package com.example.myapplication

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.unit.Dp

/*
 * Welcome header. The scenery and the students are one picture (res/drawable-nodpi/wz_scene.webp);
 * the logo, title, tagline, menu words and language pill are drawn here in code, so they stay sharp.
 *
 * Needs: res/drawable-nodpi/wz_scene.webp, wz_logo.png
 *        res/font/dm_serif_display.ttf, dm_serif_display_italic.ttf, lato_bold.ttf
 *
 * Every position below is in "artwork pixels": the picture is 900 wide and 1005 tall,
 * and everything scales with the screen width.
 */

private val SerifFont = FontFamily(Font(R.font.dm_serif_display))
private val SerifItalic = FontFamily(Font(R.font.dm_serif_display_italic))
private val SansBold = FontFamily(Font(R.font.lato_bold, FontWeight.Bold))

private val TitleBlue = Color(0xFF12336E)
private val TextBlue = Color(0xFF1B3563)
private val GoldLine = Color(0xFFD2A640)

/** Puts one line of text so that its baseline sits at [baseline] and its middle at [centerX]. */
@Composable
private fun PlacedText(
    u: Dp, text: String, centerX: Float, baseline: Float, size: Float, ascent: Float,
    color: Color, font: FontFamily, weight: FontWeight = FontWeight.Normal,
    scaleX: Float = 1f, boxWidth: Float = 800f
) {
    Box(
        Modifier
            .offset(u * (centerX - boxWidth / 2f), u * (baseline - ascent * size))
            .width(u * boxWidth),
        contentAlignment = Alignment.TopCenter
    ) {
        Text(
            text, color = color, fontFamily = font, fontWeight = weight,
            fontSize = with(LocalDensity.current) { (u * size).toSp() },
            style = TextStyle(
                textGeometricTransform = TextGeometricTransform(scaleX = scaleX),
                textAlign = TextAlign.Center
            ),
            maxLines = 1, softWrap = false
        )
    }
}

@Composable
private fun GlobeIcon(size: Dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            val st = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(TitleBlue, 10f, Offset(12f, 12f), style = st)
            drawOval(TitleBlue, Offset(7.6f, 2f), Size(8.8f, 20f), style = st)
            drawLine(TitleBlue, Offset(2f, 12f), Offset(22f, 12f), strokeWidth = 1.6f)
            drawLine(TitleBlue, Offset(4f, 7f), Offset(20f, 7f), strokeWidth = 1.3f)
            drawLine(TitleBlue, Offset(4f, 17f), Offset(20f, 17f), strokeWidth = 1.3f)
        }
    }
}

@Composable
private fun ChevronDown(size: Dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            val p = Path().apply { moveTo(5.5f, 9f); lineTo(12f, 15.5f); lineTo(18.5f, 9f) }
            drawPath(p, TitleBlue, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun WelcomeHero(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(900f / 1005f)) {
        val u = maxWidth / 900f   // one pixel of the 900-wide artwork

        // scenery + students
        Image(
            painterResource(R.drawable.wz_scene), null,
            Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds
        )

        // logo
        Image(
            painterResource(R.drawable.wz_logo), "Whizzies logo",
            Modifier.offset(u * 326f, u * 24f).height(u * 268f).aspectRatio(0.94f),
            contentScale = ContentScale.Fit
        )

        // title
        PlacedText(u, "Whizzies", centerX = 452f, baseline = 357f, size = 118f, ascent = 1.036f,
            color = TitleBlue, font = SerifFont, scaleX = 1.15f)

        // tagline, two lines
        PlacedText(u, "Where Ideas Meet and", centerX = 452f, baseline = 401f, size = 48.5f, ascent = 1.036f,
            color = TextBlue, font = SerifItalic)
        PlacedText(u, "Knowledge Grows.", centerX = 451f, baseline = 444f, size = 47f, ascent = 1.036f,
            color = TextBlue, font = SerifItalic)

        // gold swoosh under the tagline
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 900f
            val p = Path().apply {
                moveTo(299f * k, 467f * k)
                cubicTo(401f * k, 459f * k, 503f * k, 459f * k, 606f * k, 467f * k)
            }
            drawPath(
                p,
                Brush.horizontalGradient(
                    listOf(Color.Transparent, GoldLine, GoldLine, Color.Transparent),
                    startX = 299f * k, endX = 606f * k
                ),
                style = Stroke(3.4f * k, cap = StrokeCap.Round)
            )
        }

        // Explore | Discuss | Learn | Grow
        listOf("Explore" to 236f, "Discuss" to 388f, "Learn" to 537f, "Grow" to 668f).forEach { (word, x) ->
            PlacedText(u, word, centerX = x, baseline = 509f, size = 26f, ascent = 0.987f,
                color = TextBlue, font = SansBold, weight = FontWeight.Bold, boxWidth = 240f)
        }
        listOf(312f, 466f, 605f).forEach { x ->
            Box(Modifier.offset(u * (x - 1f), u * 488f).width(u * 2f).height(u * 32f).background(GoldLine))
        }

        // language pill (looks like the design; it does not change the language yet)
        val pill = RoundedCornerShape(50)
        Row(
            Modifier
                .offset(u * 708f, u * 88f)
                .size(u * 164f, u * 50f)
                .shadow(u * 5f, pill)
                .background(Color.White, pill)
                .border(u * 1.3f, Color(0xFFD5E3F1), pill),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlobeIcon(u * 26f)
            Spacer(Modifier.width(u * 10f))
            Text(
                "EN", color = TitleBlue, fontFamily = SansBold, fontWeight = FontWeight.Bold,
                fontSize = with(LocalDensity.current) { (u * 21f).toSp() }
            )
            Spacer(Modifier.width(u * 10f))
            ChevronDown(u * 16f)
        }
    }
}
