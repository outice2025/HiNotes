package com.hiapps.hinotes.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hiapps.hinotes.R
import com.hiapps.hinotes.ui.theme.AppFontScale
import com.hiapps.hinotes.ui.theme.AppFontWeight

/**
 * The font dialog opened from the Appearance and Editor settings rows.
 *
 * Both settings are sliders over their levels inside one dialog, which is the same shape the accent
 * colour uses: the row stays a plain list item, and its value is edited in a floating panel
 * rather than inline. That keeps the settings page itself compact while still giving the sliders
 * room to breathe. The size slider has more stops than the weight one; neither is a fixed count of
 * four, and the slider follows the finger over its whole track rather than only onto the stops.
 *
 * There is no sample line under the sliders: the sliders are labelled with the steps they select,
 * and a specimen sentence at one arbitrary size told the user nothing the labels did not.
 *
 * The change callbacks fire once per gesture, when a drag ends: [LevelSlider] owns the drag state
 * and only hands over the level the gesture settled on, so no setting is written while a finger
 * is on the track.
 *
 * @param sizeTitle/weightTitle separate labels so the same dialog can drive either the app's
 *   typography or the note content's.
 */
@Composable
fun FontSettingsDialog(
    title: String,
    sizeTitle: String,
    weightTitle: String,
    scale: AppFontScale,
    weight: AppFontWeight,
    onScaleChange: (AppFontScale) -> Unit,
    onWeightChange: (AppFontWeight) -> Unit,
    onDismiss: () -> Unit,
) {
    PickerDialog(
        title = title,
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.common_ok),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            LevelSlider(
                levels = AppFontScale.entries,
                selected = scale.ordinal,
                label = { stringResource(it.labelRes) },
                onSelect = { onScaleChange(AppFontScale.entries[it]) },
                title = sizeTitle,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LevelSlider(
                levels = AppFontWeight.entries,
                selected = weight.ordinal,
                label = { stringResource(it.labelRes) },
                onSelect = { onWeightChange(AppFontWeight.entries[it]) },
                title = weightTitle,
            )
        }
    }
}
