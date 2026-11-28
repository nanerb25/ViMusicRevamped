package com.nanerbs25.vimusicrevamped

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import it.vfsfitvnm.innertube.VisitorData
import com.nanerbs25.vimusicrevamped.enums.CoilDiskCacheMaxSize
import com.nanerbs25.vimusicrevamped.utils.coilDiskCacheMaxSizeKey
import com.nanerbs25.vimusicrevamped.utils.getEnum
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.youtubeVisitorDataKey

class MainApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()

        VisitorData.restore(preferences.getString(youtubeVisitorDataKey, null))
        VisitorData.onMinted = { visitorData ->
            preferences.edit().putString(youtubeVisitorDataKey, visitorData).apply()
        }

        DatabaseInitializer()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .crossfade(true)
            .respectCacheHeaders(false)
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
}
