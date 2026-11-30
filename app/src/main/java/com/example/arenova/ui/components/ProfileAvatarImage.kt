package com.example.arenova.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.arenova.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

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
    localUri: Uri? = null,
    isUploading: Boolean = false,
    contentDescription: String = "Foto Profil"
) {
    val context = LocalContext.current
    val cacheKey = localUri?.toString() ?: photoUrl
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
        } else if (photoUrl.isNotBlank()) {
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

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val currentBitmap = loadedBitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_badminton1),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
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
