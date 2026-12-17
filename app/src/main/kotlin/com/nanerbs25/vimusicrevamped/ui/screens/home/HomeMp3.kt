package com.nanerbs25.vimusicrevamped.ui.screens.home

import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.nanerbs25.vimusicrevamped.ui.components.themed.rememberMergedPadding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.SectionHeader
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.formatAsDuration
import com.nanerbs25.vimusicrevamped.utils.isLocalMp3ExtraKey
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable

@OptIn(ExperimentalMaterial3Api::class)
@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun HomeMp3(
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onSearchClick: () -> Unit = {},
    onSelectOnlineSongs: () -> Unit,
) {
    val (colorPalette, typography) = LocalAppearance.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val binder = LocalPlayerServiceBinder.current
    var mediaItems by remember { mutableStateOf(emptyList<MediaItem>()) }

    LaunchedEffect(hasAudioPermission) {
        if (!hasAudioPermission) {
            mediaItems = emptyList()
            return@LaunchedEffect
        }

        mediaItems = withContext(Dispatchers.IO) {
            runCatching {
                val projection = arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.ALBUM,
                    MediaStore.Audio.Media.ALBUM_ID,
                    MediaStore.Audio.Media.DURATION,
                )
                val selection: String
                val selectionArgs: Array<String>
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    selection = "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ? OR ${MediaStore.Audio.Media.IS_MUSIC} = 1"
                    selectionArgs = arrayOf("Music/%")
                } else {
                    @Suppress("DEPRECATION")
                    val musicFolder = Environment.getExternalStorageDirectory()
                        .absolutePath.trimEnd('/') + "/Music/"
                    @Suppress("DEPRECATION")
                    selection = "${MediaStore.Audio.Media.IS_MUSIC} = 1 OR ${MediaStore.Audio.Media.DATA} LIKE ?"
                    selectionArgs = arrayOf("$musicFolder%")
                }
                val cursor = context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
                )

                cursor?.use { rows ->
                    val idColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val nameColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                    val artistColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durationColumn = rows.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                    buildList {
                        while (rows.moveToNext()) {
                            val audioUri = ContentUris.withAppendedId(
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                                rows.getLong(idColumn)
                            )
                            val displayName = rows.getString(nameColumn).orEmpty()
                            val title = rows.getString(titleColumn)
                                ?.takeIf(String::isNotBlank)
                                ?: displayName.substringBeforeLast('.')
                            val albumId = rows.getLong(albumIdColumn)
                            val artworkUri = if (albumId > 0L) {
                                ContentUris.withAppendedId(
                                    Uri.parse("content://media/external/audio/albumart"),
                                    albumId
                                )
                            } else null
                            val duration = rows.getLong(durationColumn)
                            val metadata = MediaMetadata.Builder()
                                .setTitle(title)
                                .setArtist(rows.getString(artistColumn)?.takeUnless { it == "<unknown>" })
                                .setAlbumTitle(rows.getString(albumColumn))
                                .setArtworkUri(artworkUri)
                                .setExtras(android.os.Bundle().apply {
                                    putBoolean(isLocalMp3ExtraKey, true)
                                    putString("durationText", formatAsDuration(duration))
                                })
                                .build()

                            add(
                                MediaItem.Builder()
                                    .setMediaId(audioUri.toString())
                                    .setUri(audioUri)
                                    .setCustomCacheKey(audioUri.toString())
                                    .setMediaMetadata(metadata)
                                    .build()
                            )
                        }
                    }
                } ?: emptyList()
            }.getOrElse { emptyList() }
        }
    }

    val thumbnailSizeDp = Dimensions.thumbnails.song
    val thumbnailSizePx = thumbnailSizeDp.px

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorPalette.background0,
        topBar = {
            Header(
                title = "Songs",
                scrollBehavior = scrollBehavior,
                bottomContent = {
                    SongsSourceSelector(
                        isLocalSelected = true,
                        onSelectOnline = onSelectOnlineSongs,
                        onSelectLocal = {}
                    )
                }
            ) {
                HeaderIconButton(
                    icon = R.drawable.search,
                    color = colorPalette.text,
                    onClick = onSearchClick
                )
            }
        }
    ) { innerPadding ->
        val mergedPadding = rememberMergedPadding(innerPadding)

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = mergedPadding,
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "local-songs-section") {
                    SectionHeader(
                        title = "On this device",
                        subtitle = when {
                            !hasAudioPermission -> "Grant access to scan your music"
                            mediaItems.isEmpty() -> "No local tracks found yet"
                            else -> "${mediaItems.size} local tracks"
                        }
                    )
                }

                if (hasAudioPermission) {
                    if (mediaItems.isEmpty()) {
                        item(key = "empty") {
                            BasicText(
                                text = "No music files found in /sdcard/Music",
                                style = typography.xs.secondary.copy(textAlign = TextAlign.Center),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 40.dp)
                            )
                        }
                    } else {
                        itemsIndexed(mediaItems, key = { index, item -> "${item.mediaId}_$index" }) { index, item ->
                            SongItem(
                                thumbnailUrl = item.mediaMetadata.artworkUri?.toString()
                                    ?.thumbnail(thumbnailSizePx),
                                title = item.mediaMetadata.title?.toString(),
                                authors = item.mediaMetadata.artist?.toString(),
                                duration = item.mediaMetadata.extras?.getString("durationText"),
                                thumbnailSizeDp = thumbnailSizeDp,
                                modifier = Modifier.animatedClickable {
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayAtIndex(mediaItems, index)
                                }
                            )
                        }
                    }
                } else {
                    item(key = "permission") {
                        BasicText(
                            text = "Allow audio access to scan /sdcard/Music",
                            style = typography.xs.secondary.copy(textAlign = TextAlign.Center),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animatedClickable(onClick = onRequestAudioPermission)
                                .padding(horizontal = 24.dp, vertical = 40.dp)
                        )
                    }
                }

                item(key = "footer") {
                    BasicText(
                        text = "Local files indexed by Android are listed here. Playback support depends on your device's audio decoders.",
                        style = typography.xs.secondary.copy(textAlign = TextAlign.Center),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 40.dp)
                    )
                }
            }

            FloatingActionsContainerWithScrollToTop(
                lazyListState = listState
            )
        }
    }
}
