package com.example.media

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.core.graphics.drawable.toDrawable
import coil.ImageLoader
import coil.decode.DataSource
import coil.disk.DiskCache
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.memory.MemoryCache
import coil.request.Options

data class LocalAudioArtwork(
    val mediaUri: String,
    val albumArtUri: String?
)

data class LocalVideoThumbnail(
    val videoUri: String
)

class LocalAudioArtworkFetcher(
    private val context: Context,
    private val data: LocalAudioArtwork
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        // 1. Try MediaStore album art URI first
        data.albumArtUri?.let { artUriStr ->
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(artUriStr))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { bitmap ->
                return DrawableResult(
                    drawable = bitmap.toDrawable(context.resources),
                    isSampled = false,
                    dataSource = DataSource.DISK
                )
            }
        }

        // 2. Fallback to embedded picture via MediaMetadataRetriever
        val retriever = MediaMetadataRetriever()
        val bitmap = try {
            retriever.setDataSource(context, Uri.parse(data.mediaUri))
            val bytes = retriever.embeddedPicture
            if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }

        return bitmap?.let {
            DrawableResult(
                drawable = it.toDrawable(context.resources),
                isSampled = true,
                dataSource = DataSource.DISK
            )
        }
    }

    class Factory(private val context: Context) : Fetcher.Factory<LocalAudioArtwork> {
        override fun create(data: LocalAudioArtwork, options: Options, imageLoader: ImageLoader): Fetcher {
            return LocalAudioArtworkFetcher(context, data)
        }
    }
}

class LocalVideoThumbnailFetcher(
    private val context: Context,
    private val data: LocalVideoThumbnail
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val uri = Uri.parse(data.videoUri)

        // 1. Android 10+ native MediaStore thumbnail loader (fast & system cached)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val loaded = runCatching {
                context.contentResolver.loadThumbnail(uri, Size(512, 320), null)
            }.getOrNull()
            if (loaded != null) {
                return DrawableResult(
                    drawable = loaded.toDrawable(context.resources),
                    isSampled = true,
                    dataSource = DataSource.DISK
                )
            }
        }

        // 2. Fallback to MediaMetadataRetriever frame extraction
        val retriever = MediaMetadataRetriever()
        val frame = try {
            retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(1_500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }

        return frame?.let {
            DrawableResult(
                drawable = it.toDrawable(context.resources),
                isSampled = true,
                dataSource = DataSource.DISK
            )
        }
    }

    class Factory(private val context: Context) : Fetcher.Factory<LocalVideoThumbnail> {
        override fun create(data: LocalVideoThumbnail, options: Options, imageLoader: ImageLoader): Fetcher {
            return LocalVideoThumbnailFetcher(context, data)
        }
    }
}

object VmImageLoaderFactory {
    fun create(context: Context): ImageLoader {
        val appContext = context.applicationContext
        return ImageLoader.Builder(appContext)
            .components {
                add(LocalAudioArtworkFetcher.Factory(appContext))
                add(LocalVideoThumbnailFetcher.Factory(appContext))
            }
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve("vm_artwork_cache"))
                    .maxSizePercent(0.05)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
