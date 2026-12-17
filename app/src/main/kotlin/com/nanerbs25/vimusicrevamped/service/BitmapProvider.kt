package com.nanerbs25.vimusicrevamped.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.Disposable
import coil.request.ImageRequest
import com.nanerbs25.vimusicrevamped.utils.thumbnail

class BitmapProvider(
    context: Context,
    bitmapSize: Int,
    private val colorProvider: (isSystemInDarkMode: Boolean) -> Int
) {
    private val appContext = context.applicationContext
    private val safeBitmapSize = bitmapSize.coerceAtLeast(1)

    var lastUri: Uri? = null
        private set

    var lastBitmap: Bitmap? = null
        private set

    private var lastIsSystemInDarkMode = false
    private var lastEnqueued: Disposable? = null
    private lateinit var defaultBitmap: Bitmap

    val bitmap: Bitmap
        get() = lastBitmap ?: defaultBitmap

    var listener: ((Bitmap?) -> Unit)? = null
        set(value) {
            field = value
            value?.invoke(lastBitmap)
        }

    init {
        setDefaultBitmap()
    }

    fun setDefaultBitmap(): Boolean {
        val isSystemInDarkMode = appContext.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

        if (::defaultBitmap.isInitialized && isSystemInDarkMode == lastIsSystemInDarkMode) return false

        lastIsSystemInDarkMode = isSystemInDarkMode

        defaultBitmap = createBitmap(safeBitmapSize, safeBitmapSize).applyCanvas {
            drawColor(colorProvider(isSystemInDarkMode))
        }

        return lastBitmap == null
    }

    fun load(uri: Uri?, onDone: (Bitmap) -> Unit) {
        if (lastUri == uri) return

        lastEnqueued?.dispose()
        lastEnqueued = null
        lastUri = uri

        if (uri == null) {
            lastBitmap = null
            onDone(bitmap)
            listener?.invoke(null)
            return
        }

        lastEnqueued = appContext.imageLoader.enqueue(
            ImageRequest.Builder(appContext)
                .data(uri.thumbnail(safeBitmapSize))
                .size(safeBitmapSize)
                .allowHardware(false)
                .listener(
                    onError = { _, _ ->
                        if (lastUri != uri) return@listener
                        lastBitmap = null
                        onDone(bitmap)
                        listener?.invoke(null)
                    },
                    onSuccess = { _, result ->
                        if (lastUri != uri) return@listener
                        val loadedBitmap = (result.drawable as? BitmapDrawable)?.bitmap
                            ?: result.drawable.toBitmap(
                                width = safeBitmapSize,
                                height = safeBitmapSize
                            )
                        lastBitmap = loadedBitmap
                        onDone(loadedBitmap)
                        listener?.invoke(loadedBitmap)
                    }
                )
                .build()
        )
    }
}