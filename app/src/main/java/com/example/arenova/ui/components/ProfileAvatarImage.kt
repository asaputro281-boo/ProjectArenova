package com.example.arenova.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

data class AvatarPreset(
    val key: String,
    val label: String,
    val startColor: Color,
    val endColor: Color
)

val ArenovaAvatarPresets = listOf(
    AvatarPreset("preset:emerald", "Emerald", Color(0xFF43A047), Color(0xFF1B5E20)),
    AvatarPreset("preset:ocean", "Ocean", Color(0xFF0284C7), Color(0xFF0369A1)),
    AvatarPreset("preset:violet", "Violet", Color(0xFF7C3AED), Color(0xFF5B21B6)),
    AvatarPreset("preset:sunset", "Sunset", Color(0xFFEA580C), Color(0xFFC2410C)),
    AvatarPreset("preset:teal", "Teal", Color(0xFF0D9488), Color(0xFF115E59)),
    AvatarPreset("preset:crimson", "Crimson", Color(0xFFE11D48), Color(0xFF9F1239)),
    AvatarPreset("preset:amber", "Amber", Color(0xFFD97706), Color(0xFF92400E)),
    AvatarPreset("preset:slate", "Slate", Color(0xFF334155), Color(0xFF0F172A))
)

fun extractAvatarInitials(name: String): String {
    val parts = name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "AR"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

fun resolveAvatarPreset(photoUrl: String, userName: String): AvatarPreset {
    if (photoUrl.startsWith("preset:")) {
        ArenovaAvatarPresets.firstOrNull { it.key == photoUrl }?.let { return it }
    }
    val seed = userName.trim().lowercase().ifBlank { "arenova" }
    val index = abs(seed.hashCode()) % ArenovaAvatarPresets.size
    return ArenovaAvatarPresets[index]
}

private object ProfileAvatarMemoryCache {
    private val cache = object : LruCache<String, ImageBitmap>(16) {}

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }
}

@Composable
fun ProfileAvatarImage(
    photoUrl: String,
    modifier: Modifier = Modifier,
    userName: String = "Pengguna",
    localUri: Uri? = null,
    isUploading: Boolean = false,
    contentDescription: String = "Foto Profil"
) {
    val context = LocalContext.current
    val isRemoteImageUrl = photoUrl.startsWith("http://", ignoreCase = true) ||
        photoUrl.startsWith("https://", ignoreCase = true)
    val cacheKey = localUri?.toString() ?: if (isRemoteImageUrl) photoUrl else ""

    var loadedBitmap by remember(cacheKey) {
        mutableStateOf(
            if (cacheKey.isNotBlank()) ProfileAvatarMemoryCache.get(cacheKey) else null
        )
    }

    LaunchedEffect(localUri, photoUrl) {
        if (localUri != null) {
            val key = localUri.toString()
            val cached = ProfileAvatarMemoryCache.get(key)
            if (cached != null) {
                loadedBitmap = cached
            } else {
                val bmp = withContext(Dispatchers.IO) {
                    decodeBitmapFromUri(context, localUri)
                }?.asImageBitmap()
                if (bmp != null) {
                    ProfileAvatarMemoryCache.put(key, bmp)
                    loadedBitmap = bmp
                }
            }
        } else if (isRemoteImageUrl) {
            val cached = ProfileAvatarMemoryCache.get(photoUrl)
            if (cached != null) {
                loadedBitmap = cached
            } else {
                val bmp = withContext(Dispatchers.IO) {
                    downloadBitmapFromUrl(photoUrl)
                }?.asImageBitmap()
                if (bmp != null) {
                    ProfileAvatarMemoryCache.put(photoUrl, bmp)
                    loadedBitmap = bmp
                }
            }
        } else {
            loadedBitmap = null
        }
    }

    val activePreset = remember(photoUrl, userName) {
        resolveAvatarPreset(photoUrl, userName)
    }
    val initials = remember(userName) {
        extractAvatarInitials(userName)
    }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val currentBitmap = loadedBitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val dynamicFontSize = (minOf(maxWidth.value, maxHeight.value) * 0.36f).coerceIn(14f, 40f).sp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(activePreset.startColor, activePreset.endColor)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    color = Color.White,
                    fontSize = dynamicFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        if (isUploading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 512 || bounds.outHeight / sampleSize > 512) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    } catch (_: Exception) {
        null
    }
}

private fun downloadBitmapFromUrl(urlString: String): Bitmap? {
    var connection: HttpURLConnection? = null
    return try {
        val url = URL(urlString)
        connection = (url.openConnection() as? HttpURLConnection)?.apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            doInput = true
        }
        connection?.inputStream?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}
