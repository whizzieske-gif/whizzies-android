package com.example.myapplication

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private var version by mutableStateOf(0)
private var cached: Pair<String, Bitmap>? = null   // user id to photo

private fun loadPhoto(): Bitmap? {
    val me = Backend.userId
    cached?.let { if (it.first == me) return it.second }
    val path = Backend.rpc("my_avatar").trim().trim('"')
    if (path.isBlank() || path == "null") return null
    val bytes = Backend.publicBytes("avatars", path) ?: return null
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { cached = me to it }
}

/** Shrinks the chosen picture to a small square JPEG. */
private fun squareJpeg(ctx: Context, uri: Uri): ByteArray {
    val src: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val big = maxOf(info.size.width, info.size.height)
            d.setTargetSampleSize(maxOf(1, big / 1024))
        }
    } else {
        val o = BitmapFactory.Options().apply { inSampleSize = 4 }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) } ?: error("Can't open that picture")
    }
    val side = minOf(src.width, src.height)
    val cut = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
    val small = Bitmap.createScaledBitmap(cut, 400, 400, true)
    return ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
}

@Composable
fun Avatar(name: String, size: Dp, editable: Boolean = false) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(version) {
        try {
            photo = withContext(Dispatchers.IO) { loadPhoto() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            status = "Uploading..."
            status = try {
                withContext(Dispatchers.IO) {
                    val path = "${Backend.userId}/${System.currentTimeMillis()}.jpg"
                    Backend.upload("avatars", path, squareJpeg(ctx, uri), "image/jpeg")
                    Backend.rpc("set_avatar", JSONObject().put("p_path", path))
                }
                cached = null
                version++
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Couldn't upload: ${e.message}"
            }
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape, color = WzPrimary, contentColor = WzWhite,
            modifier = Modifier.size(size).clip(CircleShape)
                .then(if (editable) Modifier.clickable { pick.launch("image/*") } else Modifier)
        ) {
            val p = photo
            if (p != null) Image(p.asImageBitmap(), "Profile photo", contentScale = ContentScale.Crop)
            else Box(contentAlignment = Alignment.Center) {
                Text(name.trim().take(1).uppercase().ifBlank { "W" }, fontSize = (size.value * 0.4f).sp)
            }
        }
        if (editable) TextButton(onClick = { pick.launch("image/*") }) { Text("Change photo") }
        status?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
    }
}
