package com.nanerbs25.vimusicrevamped.ui.screens.mood

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.rememberMergedPadding
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import it.vfsfitvnm.innertube.Innertube

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun MoreMoodsScreen(
    onBack: () -> Unit = {},
    onMoodClick: (Innertube.Mood.Item) -> Unit = {}
) {
    val saveableStateHolder = rememberSaveableStateHolder()
    val (colorPalette) = LocalAppearance.current

    PersistMapCleanup(tagPrefix = "more_moods/")

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorPalette.background0,
        topBar = {
            Header(
                title = "Moods & Genres",
                scrollBehavior = scrollBehavior,
                leadingContent = {
                    HeaderIconButton(
                        icon = R.drawable.chevron_back,
                        color = colorPalette.text,
                        onClick = onBack
                    )
                }
            )
        }
    ) { innerPadding ->
        val mergedPadding = rememberMergedPadding(innerPadding)
        saveableStateHolder.SaveableStateProvider(key = 0) {
            MoreMoodsList(
                onMoodClick = onMoodClick,
                modifier = Modifier.padding(mergedPadding)
            )
        }
    }
}
