package com.nanerbs25.vimusicrevamped.ui.screens.settings

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.internal
import com.nanerbs25.vimusicrevamped.path
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.service.PlayerService
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.intent
import com.nanerbs25.vimusicrevamped.utils.toast
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.system.exitProcess
import kotlinx.coroutines.flow.distinctUntilChanged

@ExperimentalAnimationApi
@Composable
fun DatabaseSettings(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val (colorPalette) = LocalAppearance.current

    val eventsCount by remember {
        Database.eventsCount().distinctUntilChanged()
    }.collectAsState(initial = 0)

    val backupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != android.app.Activity.RESULT_OK) return@rememberLauncherForActivityResult
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult

            query {
                runCatching {
                    Log.d("ViMusicBackup", "Starting database backup to URI: $uri")
                    Database.checkpoint()

                    val dbPath = internal.path ?: throw FileNotFoundException("Database path is null")
                    val dbFile = File(dbPath)
                    Log.d("ViMusicBackup", "Database path: $dbPath, exists: ${dbFile.exists()}, length: ${dbFile.length()}")

                    if (!dbFile.exists() || dbFile.length() == 0L) {
                        throw FileNotFoundException("Database file not found or empty at $dbPath")
                    }

                    context.contentResolver.openOutputStream(uri, "w")?.use { outputStream ->
                        dbFile.inputStream().use { inputStream ->
                            val bytesCopied = inputStream.copyTo(outputStream)
                            outputStream.flush()
                            Log.d("ViMusicBackup", "Successfully copied $bytesCopied bytes to backup URI")
                            if (bytesCopied == 0L) {
                                throw IOException("0 bytes copied from database file")
                            }
                        }
                    } ?: throw IOException("Could not open output stream for URI $uri")
                }.onSuccess {
                    Handler(Looper.getMainLooper()).post {
                        context.toast("Database backed up successfully")
                    }
                }.onFailure { e ->
                    e.printStackTrace()
                    Log.e("ViMusicBackup", "Backup failed", e)
                    Handler(Looper.getMainLooper()).post {
                        context.toast("Backup failed: ${e.localizedMessage}")
                    }
                }
            }
        }

    val restoreLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != android.app.Activity.RESULT_OK) return@rememberLauncherForActivityResult
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult

            query {
                runCatching {
                    Log.d("ViMusicBackup", "Starting database restore from URI: $uri")
                    runCatching { Database.checkpoint() }
                    runCatching { internal.close() }

                    val dbPath = internal.path ?: throw FileNotFoundException("Database path is null")
                    val dbFile = File(dbPath)

                    // Delete existing WAL and SHM files so SQLite doesn't use stale journal data
                    val walFile = File("$dbPath-wal")
                    if (walFile.exists()) walFile.delete()
                    val shmFile = File("$dbPath-shm")
                    if (shmFile.exists()) shmFile.delete()

                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        FileOutputStream(dbFile).use { outputStream ->
                            val bytesCopied = inputStream.copyTo(outputStream)
                            outputStream.flush()
                            Log.d("ViMusicBackup", "Successfully restored $bytesCopied bytes from URI")
                            if (bytesCopied == 0L) {
                                throw IOException("0 bytes copied from backup file")
                            }
                        }
                    } ?: throw IOException("Could not open input stream for URI $uri")

                    // Database Format Converter / Auto-Migration Schema Fixer for Restored Databases
                    runCatching {
                        android.database.sqlite.SQLiteDatabase.openDatabase(
                            dbFile.absolutePath,
                            null,
                            android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
                        ).use { sqliteDb ->
                            val cursor = sqliteDb.rawQuery("PRAGMA table_info(Song)", null)
                            val columns = mutableSetOf<String>()
                            cursor.use {
                                val nameIdx = it.getColumnIndex("name")
                                while (it.moveToNext()) {
                                    if (nameIdx >= 0) columns.add(it.getString(nameIdx))
                                }
                            }

                            if (!columns.contains("explicit")) {
                                sqliteDb.execSQL("ALTER TABLE Song ADD COLUMN explicit INTEGER NOT NULL DEFAULT false")
                            }
                            if (!columns.contains("likedAt")) {
                                sqliteDb.execSQL("ALTER TABLE Song ADD COLUMN likedAt INTEGER")
                            }
                            if (!columns.contains("totalPlayTimeMs")) {
                                sqliteDb.execSQL("ALTER TABLE Song ADD COLUMN totalPlayTimeMs INTEGER NOT NULL DEFAULT 0")
                            }
                            Log.d("ViMusicBackup", "Database format converter successfully verified/updated Song table schema")
                        }
                    }.onFailure { conversionErr ->
                        Log.e("ViMusicBackup", "Database format converter warning: ${conversionErr.localizedMessage}", conversionErr)
                    }
                }.onSuccess {
                    context.stopService(context.intent<PlayerService>())
                    Handler(Looper.getMainLooper()).post {
                        context.toast("Database restored successfully. Restarting...")
                    }
                    Thread.sleep(500)
                    exitProcess(0)
                }.onFailure { e ->
                    e.printStackTrace()
                    Log.e("ViMusicBackup", "Restore failed", e)
                    Handler(Looper.getMainLooper()).post {
                        context.toast("Restore failed: ${e.localizedMessage}")
                    }
                }
            }
        }

    val scrollState = rememberScrollState()
    val topInset = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()

    Box(
        modifier = Modifier
            .background(colorPalette.background0)
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    LocalPlayerAwareWindowInsets.current
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                        .asPaddingValues()
                )
        ) {
            Spacer(modifier = Modifier.height(topInset + 132.dp))

            SettingsEntryGroupText(title = "Cleanup")
            SettingsCardGroup {
                SettingsEntry(
                    title = "Reset quick picks",
                    text = if (eventsCount > 0) {
                        "Delete $eventsCount playback events"
                    } else {
                        "Quick picks are cleared"
                    },
                    isEnabled = eventsCount > 0,
                    onClick = { query(Database::clearEvents) }
                )
            }

            SettingsGroupSpacer()

            SettingsEntryGroupText(title = "Backup & Restore")
            SettingsCardGroup {
                SettingsEntry(
                    title = "Backup",
                    text = "Export the database to the external storage",
                    onClick = {
                        @SuppressLint("SimpleDateFormat")
                        val dateFormat = SimpleDateFormat("yyyyMMddHHmmss")

                        try {
                            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "application/vnd.sqlite3"
                                putExtra(Intent.EXTRA_TITLE, "vimusic_${dateFormat.format(Date())}.db")
                            }
                            backupLauncher.launch(intent)
                        } catch (e: ActivityNotFoundException) {
                            context.toast("Couldn't find an application to create documents")
                        }
                    }
                )
                SettingsDivider()
                SettingsEntry(
                    title = "Restore",
                    text = "Import the database from the external storage",
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "*/*"
                                putExtra(
                                    Intent.EXTRA_MIME_TYPES,
                                    arrayOf("application/vnd.sqlite3", "application/x-sqlite3", "application/octet-stream")
                                )
                            }
                            restoreLauncher.launch(intent)
                        } catch (e: ActivityNotFoundException) {
                            context.toast("Couldn't find an application to open documents")
                        }
                    }
                )
            }

            SettingsDescription(text = "Personal preferences (i.e. the theme mode) and the cache are excluded from backups.")
            ImportantSettingsDescription(text = "Existing data will be overwritten on restore, and ${context.applicationInfo.nonLocalizedLabel} will close itself afterward.")

            Spacer(modifier = Modifier.height(36.dp))
        }

        SettingsTopAppBar(
            title = "Database",
            onBack = onBack,
            topInset = topInset,
            scrollState = scrollState
        )
    }
}
