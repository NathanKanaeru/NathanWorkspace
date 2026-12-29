package com.nathan.workspace.core

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Avatar GitHub yang diunduh sekali lalu disimpan di `cacheDir`.
 *
 * Dipakai layar Profil; kalau unduhan gagal, pemanggil cukup memakai ikon bawaan
 * `ic_github_mark` sebagai gantinya.
 */
private val avatarClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()

private val memoryCache = mutableMapOf<String, ImageBitmap>()

@Composable
fun rememberRemoteAvatar(url: String): ImageBitmap? {
    val context = LocalContext.current
    var image by remember(url) { mutableStateOf(memoryCache[url]) }

    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        if (memoryCache.containsKey(url)) {
            image = memoryCache[url]
            return@LaunchedEffect
        }
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(context.cacheDir, "avatar_${url.hashCode()}.img")
                if (!file.exists() || file.length() == 0L) {
                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "NathanWorkspace-Android/4.3")
                        .build()
                    val response = avatarClient.newCall(request).execute()
                    val body = response.body
                    if (!response.isSuccessful || body == null) return@runCatching null
                    body.byteStream().use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            }.getOrNull()
        }
        if (bitmap != null) {
            memoryCache[url] = bitmap
            image = bitmap
        }
    }

    return image
}
