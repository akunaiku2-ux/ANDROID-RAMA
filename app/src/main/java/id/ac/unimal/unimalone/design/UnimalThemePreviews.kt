/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.domain.ColorPalette
import id.ac.unimal.unimalone.domain.ThemeMode

/**
 * G3: design-system preview matrix (checklist item 149).
 * 8 palettes x LIGHT/DARK/AMOLED via one parameter provider, plus
 * font-scale and high-contrast spot previews. Renders in Android Studio;
 * CI only compile-verifies (no visual gate available in this pipeline).
 */
class PaletteModePreviewProvider : PreviewParameterProvider<Pair<ColorPalette, ThemeMode>> {
    override val values: Sequence<Pair<ColorPalette, ThemeMode>> = sequence {
        for (palette in ColorPalette.values()) {
            for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.AMOLED)) {
                yield(palette to mode)
            }
        }
    }
}

@Composable
private fun UnimalPreviewHost(palette: ColorPalette, mode: ThemeMode, highContrast: Boolean = false) {
    UnimalOneTheme(themeMode = mode, colorPalette = palette, highContrast = highContrast) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(palette.labelRes) + " · " + mode.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(id.ac.unimal.unimalone.R.string.home_greeting),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(palette.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = mode.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Palette matrix 8x3", widthDp = 360, heightDp = 220, showBackground = true)
@Composable
private fun UnimalThemePaletteMatrixPreview(
    @PreviewParameter(PaletteModePreviewProvider::class) paletteMode: Pair<ColorPalette, ThemeMode>
) {
    UnimalPreviewHost(paletteMode.first, paletteMode.second)
}

@Preview(name = "Font scale 0.85", widthDp = 360, heightDp = 220, showBackground = true, fontScale = 0.85f)
@Composable
private fun UnimalThemeSmallFontPreview() {
    UnimalPreviewHost(ColorPalette.EMERALD, ThemeMode.LIGHT)
}

@Preview(name = "Font scale 1.30", widthDp = 360, heightDp = 220, showBackground = true, fontScale = 1.3f)
@Composable
private fun UnimalThemeLargeFontPreview() {
    UnimalPreviewHost(ColorPalette.EMERALD, ThemeMode.DARK)
}

@Preview(name = "High contrast", widthDp = 360, heightDp = 220, showBackground = true)
@Composable
private fun UnimalThemeHighContrastPreview() {
    UnimalPreviewHost(ColorPalette.EMERALD, ThemeMode.LIGHT, highContrast = true)
}
