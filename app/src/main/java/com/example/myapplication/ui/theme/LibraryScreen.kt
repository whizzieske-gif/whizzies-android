package com.example.myapplication

import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class Res(val id: Long, val title: String, val path: String, val size: Long, val by: String, val mine: Boolean)

private const val MAX_UPLOAD = 20 * 1024 * 1024

@Composable
fun LibraryScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val tabs = listOf("papers" to "Papers", "notes" to "Notes", "videos" to "Videos")
    var category by remember { mutableStateOf("notes") }
    var search by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<Res>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var picked by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var rights by remember { mutableStateOf(false) }

    LaunchedEffect(category, search, reload) {
        kotlinx.coroutines.delay(300)
        try {
            items = withContext(Dispatchers.IO) {
                val a = JSONArray(
                    Backend.rpc("list_resources", JSONObject().put("p_category", category).put("p_search", search))
                )
                (0 until a.length()).map {
                    val o = a.getJSONObject(it)
                    Res(o.getLong("id"), o.getString("title"), o.getString("path"), o.getLong("size"), o.getString("by"), o.getBoolean("mine"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            status = e.message
        }
    }

    fun task(done: String?, work: () -> Unit) {
        busy = true; status = "Please wait..."
        scope.launch {
            try {
                withContext(Dispatchers.IO) { work() }
                status = done
                reload++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = e.message ?: "Something went wrong"
            } finally {
                busy = false
            }
        }
    }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            picked = uri; rights = false
            title = DocReader.displayName(ctx, uri).substringBeforeLast('.').take(100)
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Whizzies Library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Free sharing. The paid marketplace opens when payments are switched on.", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEach { (v, l) -> WzChip(l, category == v) { category = v } }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(search, { search = it }, placeholder = { Text("Search library...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(
            enabled = !busy, modifier = Modifier.fillMaxWidth(),
            onClick = { pick.launch(if (category == "videos") arrayOf("video/*") else MIME_TYPES) }
        ) { Text("Upload to ${tabs.first { it.first == category }.second} (max 20 MB)") }
        status?.let { Text(it, modifier = Modifier.padding(vertical = 6.dp)) }
        if (items.isEmpty()) Text("Nothing here yet.", Modifier.padding(vertical = 16.dp))
        items.forEach { r ->
            WzCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(r.title, fontWeight = FontWeight.Bold)
                    Text(
                        "${r.path.substringAfterLast('.').uppercase()} · ${"%.1f".format(r.size / 1048576.0)} MB · by ${r.by}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(enabled = !busy, onClick = {
                            scope.launch {
                                try {
                                    val url = withContext(Dispatchers.IO) { Backend.signedUrl("library", r.path) }
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$url&download=")))
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    status = e.message
                                }
                            }
                        }) { Text("Download") }
                        if (r.mine) TextButton(enabled = !busy, onClick = {
                            task("Deleted") {
                                Backend.remove("library", r.path)
                                Backend.rpc("delete_resource", JSONObject().put("p_id", r.id))
                            }
                        }) { Text("Delete") }
                        else TextButton(enabled = !busy, onClick = {
                            task("Reported. Thank you.") {
                                Backend.rpc("report_resource", JSONObject().put("p_id", r.id).put("p_reason", "Reported from app"))
                            }
                        }) { Text("⚑ Report") }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    picked?.let { uri ->
        AlertDialog(
            onDismissRequest = { picked = null },
            title = { Text("Share with students") },
            text = {
                Column {
                    OutlinedTextField(title, { title = it.take(100) }, label = { Text("Title") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(rights, { rights = it })
                        Text("I made this or have permission to share it. No exam leaks or patient details.")
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = rights && title.trim().length >= 3, onClick = {
                    val cat = category
                    val t = title.trim()
                    picked = null
                    task("Uploaded") {
                        val bytes = ctx.contentResolver.openInputStream(uri)?.use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buf = ByteArray(65536)
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                if (out.size() > MAX_UPLOAD) error("File is larger than 20 MB")
                            }
                            out.toByteArray()
                        } ?: error("Can't open that file")
                        val ext = DocReader.displayName(ctx, uri).substringAfterLast('.', "bin")
                            .lowercase().filter { it.isLetterOrDigit() }.take(5).ifBlank { "bin" }
                        val mime = ctx.contentResolver.getType(uri)
                            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
                        val path = "${Backend.userId}/${System.currentTimeMillis()}.$ext"
                        Backend.upload("library", path, bytes, mime)
                        Backend.rpc(
                            "add_resource",
                            JSONObject().put("p_title", t).put("p_category", cat).put("p_path", path)
                                .put("p_size", bytes.size).put("p_rights", true)
                        )
                    }
                }) { Text("Upload") }
            },
            dismissButton = { TextButton(onClick = { picked = null }) { Text("Cancel") } }
        )
    }
}

