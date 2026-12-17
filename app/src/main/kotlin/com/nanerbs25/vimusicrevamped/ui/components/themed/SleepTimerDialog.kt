package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.service.PlayerService
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.formatAsDuration
import kotlin.math.abs
import kotlinx.coroutines.launch

private val QuickSleepPresets = listOf(
    "15m" to 15 * 60 * 1000L,
    "30m" to 30 * 60 * 1000L,
    "45m" to 45 * 60 * 1000L,
    "1h" to 60 * 60 * 1000L,
    "2h" to 120 * 60 * 1000L
)

@Composable
fun SleepTimerDialog(
    binder: PlayerService.Binder?,
    sleepTimerMillisLeft: Long?,
    onDismiss: () -> Unit
) {
    val colorPalette = LocalAppearance.current.colorPalette
    val hapticFeedback = LocalHapticFeedback.current
    var hours by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(30) }
    var seconds by rememberSaveable { mutableIntStateOf(0) }

    val isTimerActive = sleepTimerMillisLeft != null
    val totalMillis = (hours * 3600L + minutes * 60L + seconds) * 1000L
    val onAccentColor = remember(colorPalette.accent) {
        if (colorPalette.accent.luminance() > 0.5f) Color(0xFF121212) else Color.White
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colorPalette.background1,
        titleContentColor = colorPalette.text,
        textContentColor = colorPalette.text,
        title = {
            Text(
                text = if (isTimerActive) "Sleep timer active" else "Set sleep timer",
                style = MaterialTheme.typography.headlineSmall,
                color = colorPalette.text
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (sleepTimerMillisLeft != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorPalette.background0,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp)
                        ) {
                            Text(
                                text = formatAsDuration(sleepTimerMillisLeft.coerceAtLeast(0L)),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorPalette.accent
                            )
                            Text(
                                text = "remaining",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorPalette.textSecondary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorPalette.background0,
                                contentColor = colorPalette.text
                            ),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                binder?.extendSleepTimer(10 * 60 * 1000L)
                            }
                        ) {
                            Text("+10m")
                        }
                        FilledTonalButton(
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorPalette.background0,
                                contentColor = colorPalette.text
                            ),
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                binder?.extendSleepTimer(30 * 60 * 1000L)
                            }
                        ) {
                            Text("+30m")
                        }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickSleepPresets.forEach { (label, presetMillis) ->
                            SuggestionChip(
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = colorPalette.background0,
                                    labelColor = colorPalette.text
                                ),
                                border = BorderStroke(1.dp, colorPalette.background2),
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    binder?.startSleepTimer(presetMillis)
                                    onDismiss()
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        NumberWheelPicker(
                            value = hours,
                            range = 0..12,
                            label = "Hour",
                            onValueChange = { hours = it }
                        )
                        Text(
                            text = ":",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorPalette.textSecondary,
                            modifier = Modifier.padding(top = 18.dp)
                        )
                        NumberWheelPicker(
                            value = minutes,
                            range = 0..59,
                            label = "Minute",
                            onValueChange = { minutes = it }
                        )
                        Text(
                            text = ":",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorPalette.textSecondary,
                            modifier = Modifier.padding(top = 18.dp)
                        )
                        NumberWheelPicker(
                            value = seconds,
                            range = 0..59,
                            label = "Second",
                            onValueChange = { seconds = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isTimerActive) {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorPalette.accent,
                        contentColor = onAccentColor
                    ),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        binder?.cancelSleepTimer()
                        onDismiss()
                    }
                ) {
                    Text("Stop timer")
                }
            } else {
                Button(
                    enabled = totalMillis > 0L,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorPalette.accent,
                        contentColor = onAccentColor,
                        disabledContainerColor = colorPalette.background2,
                        disabledContentColor = colorPalette.textDisabled
                    ),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (totalMillis > 0L) {
                            binder?.startSleepTimer(totalMillis)
                            onDismiss()
                        }
                    }
                ) {
                    Text("Set")
                }
            }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(
                    contentColor = colorPalette.textSecondary
                ),
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDismiss()
                }
            ) {
                Text(if (isTimerActive) "Close" else "Cancel")
            }
        }
    )
}

@Composable
fun NumberWheelPicker(
    value: Int,
    range: IntRange,
    label: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorPalette = LocalAppearance.current.colorPalette
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val itemCount = range.count()
    val initialIndex = (value - range.first).coerceIn(0, (itemCount - 1).coerceAtLeast(0))

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centeredIndex by remember(itemCount) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                initialIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visibleItems.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index ?: initialIndex
            }
        }
    }

    var previousIndex by remember { mutableIntStateOf(initialIndex) }

    LaunchedEffect(centeredIndex) {
        if (centeredIndex != previousIndex) {
            previousIndex = centeredIndex
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(listState.isScrollInProgress, centeredIndex) {
        if (!listState.isScrollInProgress) {
            val snappedValue = (range.first + centeredIndex).coerceIn(range)
            if (snappedValue != value) {
                onValueChange(snappedValue)
            }
        }
    }

    LaunchedEffect(value) {
        val targetIndex = (value - range.first).coerceIn(0, (itemCount - 1).coerceAtLeast(0))
        if (!listState.isScrollInProgress && centeredIndex != targetIndex) {
            listState.scrollToItem(targetIndex)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.width(64.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorPalette.textSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(108.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colorPalette.background0)
        ) {
            // Center selection pill indicator
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(36.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colorPalette.accent.copy(alpha = 0.16f))
            )

            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(vertical = 36.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(itemCount, key = { it }) { index ->
                    val itemValue = range.first + index
                    val distance = abs(index - centeredIndex)
                    val isSelected = distance == 0

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(36.dp)
                            .fillMaxWidth()
                            .clickable {
                                if (index != centeredIndex) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(index)
                                    }
                                }
                            }
                    ) {
                        Text(
                            text = itemValue.toString().padStart(2, '0'),
                            style = if (isSelected) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = when (distance) {
                                0 -> colorPalette.accent
                                1 -> colorPalette.textSecondary
                                else -> colorPalette.textDisabled
                            }
                        )
                    }
                }
            }
        }
    }
}