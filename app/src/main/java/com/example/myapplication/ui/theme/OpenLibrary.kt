package com.example.myapplication

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private fun openLink(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(ctx, "No browser found to open this link", Toast.LENGTH_SHORT).show() }
}

/**
 * The free, open courses and textbooks picked for each unit of the student's course.
 * Tap a unit to see its picks; tap a pick to open it in the browser.
 */
@Composable
fun OpenCourseLibrary(course: CourseTheme) {
    val ctx = LocalContext.current
    val units = remember(course.slug) { OpenSources.forCourse(course.slug) }
    var open by remember(course.slug) { mutableStateOf<String?>(null) }

    SectionTitle("Free open courses for your units")
    if (units.isEmpty()) {
        Text(
            "Join your course group to see open courses picked for your units.",
            style = MaterialTheme.typography.labelLarge
        )
        return
    }
    Text(
        "Hand-picked from ${OpenSources.ALL.take(4).joinToString(", ") { it.name }} and more. " +
            "Ask AI points you to these too.",
        style = MaterialTheme.typography.labelMedium
    )
    Spacer(Modifier.height(6.dp))

    units.forEach { (unit, picks) ->
        val isOpen = open == unit
        WzCard(
            Modifier.fillMaxWidth().padding(vertical = 3.dp),
            onClick = { open = if (isOpen) null else unit }, selected = isOpen
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(unit, fontWeight = FontWeight.Bold)
                    Text(
                        if (picks.any { !it.search }) "${picks.count { !it.search }} hand-picked" else "Search the open sources",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Text(if (isOpen) "▲" else "▼", style = MaterialTheme.typography.labelLarge)
            }
            if (isOpen) picks.forEach { p ->
                HorizontalDivider(color = WzLine)
                Row(
                    Modifier.fillMaxWidth().clickable { openLink(ctx, p.url) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(p.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("${p.source.name} · ${p.source.licence}", style = MaterialTheme.typography.labelMedium)
                    }
                    Text("↗", color = WzPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
