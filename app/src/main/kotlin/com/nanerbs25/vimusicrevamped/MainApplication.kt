package com.nanerbs25.vimusicrevamped

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import it.vfsfitvnm.innertube.VisitorData
import com.nanerbs25.vimusicrevamped.enums.CoilDiskCacheMaxSize
import com.nanerbs25.vimusicrevamped.utils.coilDiskCacheMaxSizeKey
import com.nanerbs25.vimusicrevamped.utils.getEnum
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.youtubeVisitorDataKey

class MainApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()

        com.kieronquinn.monetcompat.core.MonetCompat.enablePaletteCompat()

        VisitorData.restore(preferences.getString(youtubeVisitorDataKey, null))
        VisitorData.onMinted = { visitorData ->
            preferences.edit().putString(youtubeVisitorDataKey, visitorData).apply()
        }

        com.nanerbs25.vimusicrevamped.utils.GoogleAccountManager.init(this)

        DatabaseInitializer()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .crossfade(true)
            .respectCacheHeaders(false)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .memoryCache(
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            )
            .diskCache(
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil"))
                    .maxSizeBytes(
                        preferences.getEnum(
                            coilDiskCacheMaxSizeKey,
                            CoilDiskCacheMaxSize.`128MB`
                        ).bytes
                    )
                    .build()
            )
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            kotlin.runCatching {
                coil.Coil.imageLoader(this).memoryCache?.clear()
            }
        }
    }
}
