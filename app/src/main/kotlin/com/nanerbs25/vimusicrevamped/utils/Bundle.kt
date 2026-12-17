package com.nanerbs25.vimusicrevamped.utils

import android.content.Intent
import android.os.Bundle

class SongBundleAccessor(val bundle: Bundle) {
    val mediaId: String? get() = bundle.getString("mediaId")
    val title: String? get() = bundle.getString("title")
    val artist: String? get() = bundle.getString("artist")
    val durationText: String? get() = bundle.getString("durationText")
    val explicit: Boolean get() = bundle.getBoolean("explicit", false)
}

inline val Bundle.songBundle get() = SongBundleAccessor(this)

class ActivityIntentBundleAccessor(val bundle: Bundle) {
    val query: String? get() = bundle.getString("query")
    val text: String? get() = bundle.getString(Intent.EXTRA_TEXT)
}

inline val Bundle.activityIntentBundle get() = ActivityIntentBundleAccessor(this)
