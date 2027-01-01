/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone

/**
 * Gerbang kontras tema (R-10): setiap palet pada mode terang, gelap, dan AMOLED wajib
 * memenuhi rasio kontras WCAG AA (>= 4.5:1) untuk pasangan warna teks di atas latarnya.
 * Gagal di sini berarti token palet baru tidak boleh masuk sebelum diperbaiki.
 */

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import id.ac.unimal.unimalone.design.paletteColorScheme
import id.ac.unimal.unimalone.domain.ColorPalette
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {

    private fun luminance(color: Color): Double {
        fun linear(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    private val textPairs: List<Pair<String, (ColorScheme) -> Pair<Color, Color>>> = listOf(
        "onPrimary/primary" to { it.onPrimary to it.primary },
        "onPrimaryContainer/primaryContainer" to { it.onPrimaryContainer to it.primaryContainer },
        "onSecondary/secondary" to { it.onSecondary to it.secondary },
        "onSecondaryContainer/secondaryContainer" to { it.onSecondaryContainer to it.secondaryContainer },
        "onTertiary/tertiary" to { it.onTertiary to it.tertiary },
        "onTertiaryContainer/tertiaryContainer" to { it.onTertiaryContainer to it.tertiaryContainer },
        "onBackground/background" to { it.onBackground to it.background },
        "onSurface/surface" to { it.onSurface to it.surface },
        "onSurfaceVariant/surfaceContainerLow" to { it.onSurfaceVariant to it.surfaceContainerLow },
        "onSurfaceVariant/surfaceContainerHighest" to { it.onSurfaceVariant to it.surfaceContainerHighest },
        "onError/error" to { it.onError to it.error },
        "onErrorContainer/errorContainer" to { it.onErrorContainer to it.errorContainer }
    )

    @Test
    fun allPalettesMeetWcagAaContrast() {
        val modes = listOf(
            Triple("light", false, false),
            Triple("dark", true, false),
            Triple("amoled", true, true)
        )
        val failures = mutableListOf<String>()
        for (palette in ColorPalette.entries) {
            for ((modeName, dark, amoled) in modes) {
                val scheme = paletteColorScheme(palette, dark = dark, amoled = amoled)
                for ((pairName, colors) in textPairs) {
                    val (fg, bg) = colors(scheme)
                    if (fg.alpha < 0.99f || bg.alpha < 0.99f) {
                        failures += "$palette/$modeName $pairName: token tidak opak (fg.a=${fg.alpha}, bg.a=${bg.alpha})"
                        continue
                    }
                    val ratio = contrast(fg, bg)
                    if (ratio < 4.5) {
                        failures += "$palette/$modeName $pairName: ${String.format("%.2f", ratio)}:1 < 4.5:1"
                    }
                }
            }
        }
        assertTrue(
            "Palette contrast failures:\n" + failures.joinToString("\n"),
            failures.isEmpty()
        )
    }
}
