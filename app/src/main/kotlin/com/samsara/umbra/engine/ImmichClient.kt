package com.samsara.umbra.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class ImmichAlbum(
    val id: String,
    val name: String,
    val assetCount: Int
)

data class ImmichConnectionStatus(
    val connected: Boolean,
    val message: String,
    val albums: List<ImmichAlbum> = emptyList()
)

class ImmichClient(
    private val previewCacheDir: File? = null,
    private val maxCacheBytes: Long = DEFAULT_MAX_CACHE_BYTES
) {

    suspend fun testConnectionAndFetchAlbums(
        rawServerUrl: String,
        apiKey: String
    ): ImmichConnectionStatus = withContext(Dispatchers.IO) {
        val baseUrl = normalizeServerUrl(rawServerUrl)
        if (baseUrl.isBlank()) {
            return@withContext ImmichConnectionStatus(false, "Enter server URL (e.g. http://192.168.1.50:2283)")
        }
        validateEndpointUrl(baseUrl)?.let { errorMsg ->
            return@withContext ImmichConnectionStatus(false, errorMsg)
        }
        if (apiKey.isBlank()) {
            return@withContext ImmichConnectionStatus(false, "Enter an Immich API key")
        }

        val albumsResult = runCatching {
            val body = httpGet("$baseUrl/api/albums", apiKey)
            parseAlbumsJson(body)
        }
        albumsResult.fold(
            onSuccess = { albums ->
                ImmichConnectionStatus(
                    connected = true,
                    message = "Connected · ${albums.size} albums found",
                    albums = albums
                )
            },
            onFailure = { err ->
                ImmichConnectionStatus(
                    connected = false,
                    message = err.message ?: "Unable to reach Immich server"
                )
            }
        )
    }

    suspend fun fetchImageAssetIds(
        rawServerUrl: String,
        apiKey: String,
        albumId: String?
    ): List<String> = withContext(Dispatchers.IO) {
        val baseUrl = normalizeServerUrl(rawServerUrl)
        if (baseUrl.isBlank() || apiKey.isBlank() || validateEndpointUrl(baseUrl) != null) {
            return@withContext emptyList()
        }

        if (!albumId.isNullOrBlank()) {
            return@withContext runCatching {
                val body = httpGet("$baseUrl/api/albums/$albumId", apiKey)
                val obj = JSONObject(body)
                parseAssetIdsFromArray(obj.optJSONArray("assets"))
            }.getOrDefault(emptyList())
        }

        val randomIds = runCatching {
            val payload = JSONObject().apply {
                put("count", 60)
                put("type", "IMAGE")
            }.toString()
            val body = httpPost("$baseUrl/api/search/random", apiKey, payload)
            parseAssetIdsFromArray(JSONArray(body))
        }.getOrNull()

        if (!randomIds.isNullOrEmpty()) return@withContext randomIds

        runCatching {
            val payload = JSONObject().apply {
                put("type", "IMAGE")
                put("size", 60)
            }.toString()
            val body = httpPost("$baseUrl/api/search/metadata", apiKey, payload)
            val root = JSONObject(body)
            val items = root.optJSONObject("assets")?.optJSONArray("items")
            parseAssetIdsFromArray(items)
        }.getOrDefault(emptyList())
    }

    suspend fun loadPreviewBitmap(
        rawServerUrl: String,
        apiKey: String,
        assetId: String,
        maxDimensionPx: Int = 1280
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val cacheFile = previewCacheDir?.let { dir ->
            if (!dir.exists()) dir.mkdirs()
            File(dir, "${sanitizeCacheKey(assetId)}.img")
        }

        if (cacheFile != null && cacheFile.exists() && cacheFile.length() > 0L) {
            cacheFile.setLastModified(System.currentTimeMillis())
            val cachedBytes = runCatching { cacheFile.readBytes() }.getOrNull()
            if (cachedBytes != null) {
                decodeDownsampled(cachedBytes, maxDimensionPx)?.asImageBitmap()?.let { return@withContext it }
                cacheFile.delete()
            }
        }

        val baseUrl = normalizeServerUrl(rawServerUrl)
        if (baseUrl.isBlank() || apiKey.isBlank() || validateEndpointUrl(baseUrl) != null) {
            return@withContext null
        }

        val url = "$baseUrl/api/assets/$assetId/thumbnail?size=preview"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("x-api-key", apiKey.trim())
            setRequestProperty("Accept", "image/*")
        }
        return@withContext try {
            if (conn.responseCode !in 200..299) return@withContext null
            val bytes = conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                input.copyTo(out)
                out.toByteArray()
            }
            if (cacheFile != null && bytes.isNotEmpty()) {
                runCatching {
                    cacheFile.writeBytes(bytes)
                    evictCacheToLimit(previewCacheDir, maxCacheBytes)
                }
            }
            decodeDownsampled(bytes, maxDimensionPx)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGet(url: String, apiKey: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 6_000
            requestMethod = "GET"
            setRequestProperty("x-api-key", apiKey.trim())
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from Immich")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPost(url: String, apiKey: String, jsonBody: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 6_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("x-api-key", apiKey.trim())
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            conn.outputStream.bufferedWriter().use { it.write(jsonBody) }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from Immich")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun decodeDownsampled(bytes: ByteArray, maxDimensionPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val largest = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (largest / sampleSize > maxDimensionPx) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    companion object {
        const val DEFAULT_MAX_CACHE_BYTES = 32L * 1024L * 1024L

        fun sanitizeCacheKey(assetId: String): String =
            assetId.replace(Regex("[^A-Za-z0-9_-]"), "_")

        fun evictCacheToLimit(cacheDir: File, maxBytes: Long) {
            if (!cacheDir.exists()) return
            val files = cacheDir.listFiles()?.filter { it.isFile } ?: return
            var totalBytes = files.sumOf { it.length() }
            if (totalBytes <= maxBytes) return

            val oldestFirst = files.sortedBy { it.lastModified() }
            for (file in oldestFirst) {
                if (totalBytes <= maxBytes) break
                val len = file.length()
                if (file.delete()) {
                    totalBytes -= len
                }
            }
        }

        fun normalizeServerUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return ""
            return if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "http://$trimmed"
            }
        }

        /**
         * Restricts cleartext HTTP strictly to loopback, RFC1918 LAN IPv4/local IPv6,
         * and local LAN/mDNS hostnames. Public hosts must use HTTPS.
         */
        fun validateEndpointUrl(normalizedUrl: String): String? {
            val uri = runCatching { URI(normalizedUrl) }.getOrNull()
                ?: return "Invalid Immich server URL"
            val scheme = uri.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") {
                return "Server URL must start with http:// or https://"
            }
            val host = uri.host?.lowercase()?.trim('[', ']')
                ?: return "Invalid Immich server host"
            if (scheme == "http" && !isPermittedLanCleartextHost(host)) {
                return "Public Immich servers must use https://"
            }
            return null
        }

        fun isPermittedLanCleartextHost(host: String): Boolean {
            if (host == "localhost" ||
                host == "127.0.0.1" ||
                host == "::1" ||
                host.endsWith(".local") ||
                host.endsWith(".lan") ||
                host.endsWith(".home.arpa") ||
                !host.contains('.')
            ) {
                return true
            }

            // RFC1918 IPv4: 10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16, 169.254.0.0/16
            val parts = host.split('.')
            if (parts.size == 4) {
                val octets = parts.map { it.toIntOrNull() ?: return false }
                if (octets.any { it !in 0..255 }) return false
                val (a, b) = octets[0] to octets[1]
                return a == 10 ||
                    (a == 172 && b in 16..31) ||
                    (a == 192 && b == 168) ||
                    (a == 169 && b == 254) ||
                    a == 127
            }

            // IPv6 Unique Local (fc00::/7) or Link-Local (fe80::/10)
            return host.startsWith("fc") || host.startsWith("fd") || host.startsWith("fe80:")
        }

        fun parseAlbumsJson(rawJson: String): List<ImmichAlbum> {
            val arr = JSONArray(rawJson)
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("albumName").ifBlank { "Untitled Album" }
                    val count = obj.optInt("assetCount", 0)
                    if (id.isNotBlank() && count > 0) {
                        add(ImmichAlbum(id = id, name = name, assetCount = count))
                    }
                }
            }
        }

        fun parseAssetIdsFromArray(array: JSONArray?): List<String> {
            if (array == null) return emptyList()
            return buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val type = obj.optString("type", "IMAGE")
                    if (id.isNotBlank() && type.equals("IMAGE", ignoreCase = true)) {
                        add(id)
                    }
                }
            }
        }
    }
}
