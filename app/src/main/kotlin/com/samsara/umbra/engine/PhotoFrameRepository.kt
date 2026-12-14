package com.samsara.umbra.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.samsara.umbra.data.PhotoSourceMode
import com.samsara.umbra.data.UmbraSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface PhotoFrameItem {
    data class LocalUri(val uriString: String) : PhotoFrameItem
    data class ImmichAsset(
        val assetId: String,
        val serverUrl: String,
        val apiKey: String
    ) : PhotoFrameItem
}

class PhotoFrameRepository(
    context: Context,
    private val immichClient: ImmichClient = ImmichClient()
) {

    private val appContext = context.applicationContext

    suspend fun resolvePlaylist(settings: UmbraSettings): List<PhotoFrameItem> {
        val rawItems: List<PhotoFrameItem> = when (settings.photoSourceMode) {
            PhotoSourceMode.LOCAL_PHOTOS -> {
                settings.photoUriStrings.map { PhotoFrameItem.LocalUri(it) }
            }

            PhotoSourceMode.LOCAL_FOLDER -> {
                val folderUri = settings.photoFolderUri ?: return emptyList()
                listFolderImageUris(folderUri).map { PhotoFrameItem.LocalUri(it) }
            }

            PhotoSourceMode.IMMICH -> {
                val ids = immichClient.fetchImageAssetIds(
                    rawServerUrl = settings.immichServerUrl,
                    apiKey = settings.immichApiKey,
                    albumId = settings.immichAlbumId
                )
                ids.map { id ->
                    PhotoFrameItem.ImmichAsset(
                        assetId = id,
                        serverUrl = settings.immichServerUrl,
                        apiKey = settings.immichApiKey
                    )
                }
            }
        }
        return if (settings.shufflePhotos && rawItems.size > 1) {
            rawItems.shuffled()
        } else {
            rawItems
        }
    }

    suspend fun loadPhotoBitmap(item: PhotoFrameItem, maxDimensionPx: Int = 1280): ImageBitmap? =
        when (item) {
            is PhotoFrameItem.LocalUri -> loadDownsampledBitmap(item.uriString, maxDimensionPx)
            is PhotoFrameItem.ImmichAsset -> immichClient.loadPreviewBitmap(
                rawServerUrl = item.serverUrl,
                apiKey = item.apiKey,
                assetId = item.assetId,
                maxDimensionPx = maxDimensionPx
            )
        }

    suspend fun listFolderImageUris(
        treeUriString: String,
        maxItems: Int = 400
    ): List<String> = withContext(Dispatchers.IO) {
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return@withContext emptyList()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext emptyList()

        val collected = mutableListOf<String>()
        val stack = ArrayDeque<Pair<String, Int>>()
        stack.add(rootDocId to 0)

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        while (stack.isNotEmpty() && collected.size < maxItems) {
            val (docId, depth) = stack.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            runCatching {
                appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext() && collected.size < maxItems) {
                        val childId = cursor.getString(0) ?: continue
                        val mime = cursor.getString(1) ?: ""
                        when {
                            mime == DocumentsContract.Document.MIME_TYPE_DIR && depth < 3 -> {
                                stack.add(childId to (depth + 1))
                            }
                            mime.startsWith("image/") -> {
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                                collected.add(docUri.toString())
                            }
                        }
                    }
                }
            }
        }
        collected
    }

    suspend fun loadDownsampledBitmap(
        uriString: String,
        maxDimensionPx: Int = 1280
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
        runCatching {
            val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(appContext.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val largest = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
                    if (largest > maxDimensionPx) {
                        val scale = maxDimensionPx.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appContext.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val largest = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (largest / sampleSize > maxDimensionPx) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                appContext.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@withContext null
            }
            bitmap.asImageBitmap()
        }.getOrNull()
    }
}
