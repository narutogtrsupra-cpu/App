package com.auria.music.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.auria.music.R
import com.auria.music.domain.model.EqualizerState
import com.auria.music.ui.components.AuriaChip
import com.auria.music.ui.theme.Spacing
import kotlin.math.abs
import kotlin.math.roundToInt

/** Equalizer, bass boost, surround and loudness boost for the music Auria plays itself. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    viewModel: EqualizerViewModel,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.eq_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.enabled,
                    onCheckedChange = viewModel::setEnabled,
                    enabled = state.available,
                )
            }

            if (!state.available) {
                Text(
                    text = stringResource(R.string.eq_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            if (state.presets.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(vertical = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    itemsIndexed(items = state.presets) { index, name ->
                        AuriaChip(
                            label = name,
                            selected = state.preset == index,
                            onClick = { viewModel.selectPreset(index) },
                        )
                    }
                }
                if (state.preset == -1) {
                    Text(
                        text = stringResource(R.string.eq_custom),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            state.bands.forEachIndexed { index, band ->
                LabeledSlider(
                    label = formatFrequency(band.centerFreqHz),
                    value = band.level.toFloat(),
                    valueRange = state.minLevel.toFloat()..state.maxLevel.toFloat(),
                    valueText = formatDecibels(band.level),
                    enabled = state.enabled,
                    onValueChange = { viewModel.setBandLevel(index, it.roundToInt()) },
                )
            }

            if (state.bassSupported) {
                LabeledSlider(
                    label = stringResource(R.string.eq_bass),
                    value = state.bassStrength.toFloat(),
                    valueRange = 0f..1000f,
                    valueText = "${state.bassStrength / 10}%",
                    enabled = state.enabled,
                    onValueChange = { viewModel.setBass(it.roundToInt()) },
                )
            }
            if (state.virtualizerSupported) {
                LabeledSlider(
                    label = stringResource(R.string.eq_surround),
                    value = state.virtualizerStrength.toFloat(),
                    valueRange = 0f..1000f,
                    valueText = "${state.virtualizerStrength / 10}%",
                    enabled = state.enabled,
                    onValueChange = { viewModel.setVirtualizer(it.roundToInt()) },
                )
            }
            if (state.loudnessSupported) {
                LabeledSlider(
                    label = stringResource(R.string.eq_loudness),
                    value = state.loudnessGain.toFloat(),
                    valueRange = 0f..EqualizerState.MAX_LOUDNESS_GAIN.toFloat(),
                    valueText = formatDecibels(state.loudnessGain),
                    enabled = state.enabled,
                    onValueChange = { viewModel.setLoudness(it.roundToInt()) },
                )
                Text(
                    text = stringResource(R.string.eq_loudness_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TextButton(onClick = viewModel::reset, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.eq_reset))
            }
            Text(
                text = stringResource(R.string.eq_scope_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(76.dp),
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(56.dp),
        )
    }
}

private fun formatFrequency(hz: Int): String =
    if (hz >= 1000) {
        val khz = hz / 1000f
        if (khz % 1f == 0f) "${khz.toInt()} kHz" else "${(khz * 10).roundToInt() / 10f} kHz"
    } else {
        "$hz Hz"
    }

/** Millibels to a readable decibel value, for example +3.5 dB. */
private fun formatDecibels(millibels: Int): String {
    val db = millibels / 100f
    val sign = if (millibels > 0) "+" else if (millibels < 0) "-" else ""
    val magnitude = abs(db)
    val text = if (magnitude % 1f == 0f) "${magnitude.toInt()}" else "%.1f".format(magnitude)
    return "$sign$text dB"
}
