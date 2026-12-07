package com.example.myapplication

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

private data class Picture(val bitmap: Bitmap, val title: String, val page: String)

/** Free pictures from Wikipedia. Only the term and note title are sent. */
private object Wiki {
    private val http = OkHttpClient()
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Picture>()

    private fun get(url: String): ByteArray? {
        val r = Request.Builder().url(url).header("User-Agent", "Whizzies/1.0 (Android study app)").build()
        return http.newCall(r).execute().use { if (it.isSuccessful) it.body?.bytes() else null }
    }

    /** Blocking: call on IO. */
    fun find(query: String): Picture? {
        cache[query]?.let { return it }
        val url = "https://en.wikipedia.org/w/api.php".toHttpUrl().newBuilder()
            .addQueryParameter("action", "query").addQueryParameter("format", "json")
            .addQueryParameter("generator", "search").addQueryParameter("gsrsearch", query)
            .addQueryParameter("gsrlimit", "5").addQueryParameter("prop", "pageimages|info")
            .addQueryParameter("inprop", "url").addQueryParameter("piprop", "thumbnail")
            .addQueryParameter("pithumbsize", "640").build().toString()
        val pages = JSONObject(String(get(url) ?: return null)).optJSONObject("query")?.optJSONObject("pages") ?: return null
        val best = pages.keys().asSequence().map { pages.getJSONObject(it) }
            .filter { it.has("thumbnail") }.minByOrNull { it.optInt("index", 99) } ?: return null
        val bytes = get(best.getJSONObject("thumbnail").getString("source")) ?: return null
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return Picture(bmp, best.getString("title"), best.getString("fullurl")).also { cache[query] = it }
    }
}

@Composable
fun TermPicture(term: String, topic: String) {
    val ctx = LocalContext.current
    var pic by remember(term) { mutableStateOf<Picture?>(null) }
    var loading by remember(term) { mutableStateOf(true) }
    LaunchedEffect(term) {
        try {
            pic = withContext(Dispatchers.IO) { Wiki.find(term) ?: Wiki.find("$term $topic") }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        } finally {
            loading = false
        }
    }
    val p = pic
    if (p != null) {
        Image(p.bitmap.asImageBitmap(), p.title, Modifier.fillMaxWidth().height(200.dp), contentScale = ContentScale.Fit)
        Text(
            "Picture: Wikipedia, \"${p.title}\" (tap for source). It may not match exactly.",
            style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
            modifier = Modifier.clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.page))) }.padding(6.dp)
        )
    } else if (loading) {
        CircularProgressIndicator()
    } else {
        Text("No picture found", style = MaterialTheme.typography.labelSmall)
    }
}
