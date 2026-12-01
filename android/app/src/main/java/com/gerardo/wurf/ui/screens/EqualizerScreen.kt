@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.gerardo.wurf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gerardo.wurf.R
import com.gerardo.wurf.data.SettingsRepo
import com.gerardo.wurf.playback.EqualizerManager
import kotlin.math.roundToInt

private data class EqPreset(val id: String, val nameRes: Int, val values: List<Float>)

private val presets = listOf(
    EqPreset("flat", R.string.eq_flat, listOf(0f, 0f, 0f, 0f, 0f)),
    EqPreset("rock", R.string.eq_rock, listOf(4f, 2f, -1f, 2f, 5f)),
    EqPreset("pop", R.string.eq_pop, listOf(-1f, 2f, 4f, 2f, -1f)),
    EqPreset("jazz", R.string.eq_jazz, listOf(3f, 1f, 2f, 3f, 4f)),
    EqPreset("classical", R.string.eq_classical, listOf(4f, 2f, 0f, 2f, 4f)),
    EqPreset("electronic", R.string.eq_electronic, listOf(5f, 2f, 1f, 2f, 4f)),
    EqPreset("vocal", R.string.eq_vocal, listOf(-2f, -1f, 3f, 4f, 2f)),
    EqPreset("bass", R.string.eq_bass_boost, listOf(7f, 4f, 0f, 0f, 0f))
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = remember { SettingsRepo.get() }
    val enabled by settings.eqEnabled.collectAsState()
    val preset by settings.eqPreset.collectAsState()
    val bands by settings.eqBands.collectAsState()
    val bass by settings.bassBoost.collectAsState()
    val virtualizer by settings.virtualizer.collectAsState()
    val loudness by settings.loudness.collectAsState()
    val supported = remember { EqualizerManager.supported }
    val deviceBands = remember { EqualizerManager.bandCount }

    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
            Text(
                text = stringResource(R.string.eq_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.eq_enable),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.eq_device, deviceBands),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            settings.setEqEnabled(it)
                            EqualizerManager.apply()
                        }
                    )
                }
            }

            if (!supported) {
                item {
                    Text(
                        text = stringResource(R.string.eq_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            item {
                Text(
                    text = stringResource(R.string.eq_presets),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { item ->
                        FilterChip(
                            selected = preset == item.id,
                            onClick = {
                                settings.setEqPreset(item.id, item.values)
                                if (!settings.eqEnabled.value) settings.setEqEnabled(true)
                                EqualizerManager.apply()
                            },
                            label = { Text(stringResource(item.nameRes)) }
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                ) {
                    bands.forEachIndexed { index, value ->
                        BandSlider(
                            label = EqualizerManager.bandLabels.getOrElse(index) { "${index + 1}" },
                            value = value,
                            enabled = enabled,
                            onChange = { newValue ->
                                val updated = bands.toMutableList()
                                updated[index] = newValue
                                settings.setEqBands(updated, "custom")
                                EqualizerManager.apply()
                            }
                        )
                    }
                }
            }

            item {
                SliderSettingCard(
                    title = stringResource(R.string.eq_bass_boost),
                    value = bass / 1000f,
                    enabled = enabled,
                    onChange = {
                        settings.setBassBoost((it * 1000).roundToInt())
                        EqualizerManager.apply()
                    }
                )
            }

            item {
                SliderSettingCard(
                    title = stringResource(R.string.eq_virtualizer),
                    value = virtualizer / 1000f,
                    enabled = enabled,
                    onChange = {
                        settings.setVirtualizer((it * 1000).roundToInt())
                        EqualizerManager.apply()
                    }
                )
            }

            item {
                SliderSettingCard(
                    title = stringResource(R.string.eq_loudness),
                    value = loudness / 1500f,
                    enabled = enabled,
                    onChange = {
                        settings.setLoudness((it * 1500).roundToInt())
                        EqualizerManager.apply()
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.eq_start_playback),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        settings.setEqPreset("flat", listOf(0f, 0f, 0f, 0f, 0f))
                        settings.setBassBoost(0)
                        settings.setVirtualizer(0)
                        settings.setLoudness(0)
                        EqualizerManager.apply()
                    }) {
                        Text(stringResource(R.string.eq_reset))
                    }
                }
            }
        }
    }
}

@Composable
private fun BandSlider(
    label: String,
    value: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(50.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = -15f..15f,
            steps = 28,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            thumb = {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            if (enabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        )
        Text(
            text = if (value > 0) "+${value.roundToInt()}" else value.roundToInt().toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun SliderSettingCard(
    title: String,
    value: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            enabled = enabled,
            colors = SliderDefaults.colors(
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            thumb = {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            if (enabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        )
    }
}
