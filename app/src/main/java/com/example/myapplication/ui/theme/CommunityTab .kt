package com.example.myapplication

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CommunityTab(
    sub: Int, onSub: (Int) -> Unit, a: AuthUi, auth: AuthVm,
    chat: ChatVm, dm: DmVm, events: EventsVm,
    quizTitle: String?, onQuiz: () -> Unit, onStudy: () -> Unit
) {
    val t = LocalCourse.current
    val groupSel = sub == 0 || sub == 1
    Column(Modifier.fillMaxSize()) {
        Surface(color = Color.White, shadowElevation = 2.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                listOf(0 to ("👥" to "Group"), 3 to ("📖" to "Library")).forEach { (idx, pair) ->
                    val sel = if (idx == 0) groupSel else sub == 3
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                            .background(if (sel) t.primary else Color.Transparent)
                            .clickable { onSub(idx) }.padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        Text(pair.first, fontSize = 14.sp)
                        Spacer(Modifier.width(4.dp))
                        Text(pair.second, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, color = if (sel) Color.White else Color(0xFF173447))
                    }
                }
                // Messages: an envelope icon
                val msgSel = sub == 2
                Box(
                    Modifier.size(46.dp).clip(CircleShape)
                        .background(if (msgSel) t.primary else t.primary.copy(alpha = 0.12f))
                        .clickable { onSub(2) },
                    contentAlignment = Alignment.Center
                ) { EnvelopeIcon(if (msgSel) Color.White else t.primary, Modifier.size(24.dp)) }
            }
        }
        Box(Modifier.weight(1f)) {
            when (sub) {
                2 -> DmScreen(dm)
                3 -> LibraryScreen()
                else -> Column(Modifier.fillMaxSize()) {
                    GroupSwitcher(
                        current = a.group?.course.orEmpty(),
                        onSwitched = { chat.reset(); dm.reset(); events.reset(); auth.loadGroup(); events.refresh() },
                        onJoinAnother = auth::changeGroup
                    )
                    Box(Modifier.weight(1f)) {
                        androidx.compose.runtime.key(a.group?.course) {
                            GroupHome(
                                a, events, quizTitle, onQuiz, onStudy,
                                onMessage = { userId: String -> dm.request(userId); onSub(2) },
                                onKicked = { auth.loadGroup() }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A line envelope icon, drawn in code. */
@Composable
fun EnvelopeIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val st = androidx.compose.ui.graphics.drawscope.Stroke(
            width = w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round
        )
        drawRoundRect(color, androidx.compose.ui.geometry.Offset(w * 0.06f, h * 0.18f),
            androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.64f), androidx.compose.ui.geometry.CornerRadius(w * 0.12f), style = st)
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.10f, h * 0.26f); lineTo(w * 0.5f, h * 0.58f); lineTo(w * 0.90f, h * 0.26f)
        }
        drawPath(p, color, style = st)
    }
}
