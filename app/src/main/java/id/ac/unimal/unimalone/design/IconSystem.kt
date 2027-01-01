/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.design

/**
 * Sistem ikon terpusat Unimal One: satu skala optis, satu keluarga geometris (Outlined default, Filled khusus state aktif), dan monogram brand U-1 biar konsisten se-aplikasi.
 */

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingFlat
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Optical icon sizing scale aligned with Plus Jakarta Sans body metrics (DESIGN.md & icon-system-skill).
 */
object UnimalIconSize {
    val Xs: Dp = 14.dp
    val Sm: Dp = 16.dp
    val Md: Dp = 20.dp
    val Lg: Dp = 24.dp
    val Xl: Dp = 32.dp
    val Hero: Dp = 48.dp
}

/**
 * Unified single-family icon registry:
 * - Outlined for all resting/inactive/utility icons (consistent stroke & crisp Swiss geometry).
 * - Filled strictly for active/selected states (nav tabs, bookmarked, starred).
 */
object UnimalIcons {
    // Navigation pairs (Stroke resting <-> Filled active)
    val NavHome: ImageVector = Icons.Outlined.Home
    val NavHomeActive: ImageVector = Icons.Filled.Home
    val NavRama: ImageVector = Icons.Outlined.AutoStories
    val NavRamaActive: ImageVector = Icons.Filled.AutoStories
    val NavPortal: ImageVector = Icons.Outlined.School
    val NavPortalActive: ImageVector = Icons.Filled.School
    val NavTools: ImageVector = Icons.Outlined.GridView
    val NavToolsActive: ImageVector = Icons.Filled.GridView
    val NavSettings: ImageVector = Icons.Outlined.Tune
    val NavSettingsActive: ImageVector = Icons.Filled.Tune

    // State toggle pairs
    val BookmarkOutline: ImageVector = Icons.Outlined.BookmarkBorder
    val BookmarkActive: ImageVector = Icons.Filled.Bookmark
    val BookmarkAdd: ImageVector = Icons.Outlined.BookmarkAdd
    val BookmarkAdded: ImageVector = Icons.Outlined.BookmarkAdded
    val StarOutline: ImageVector = Icons.Outlined.StarBorder
    val StarActive: ImageVector = Icons.Filled.Star

    // Core UI actions (strictly Outlined + AutoMirrored)
    val Add: ImageVector = Icons.Outlined.Add
    val Remove: ImageVector = Icons.Outlined.Remove
    val Close: ImageVector = Icons.Outlined.Close
    val Check: ImageVector = Icons.Outlined.Check
    val CheckCircle: ImageVector = Icons.Outlined.CheckCircle
    val Search: ImageVector = Icons.Outlined.Search
    val Refresh: ImageVector = Icons.Outlined.Refresh
    val Sync: ImageVector = Icons.Outlined.Sync
    val Send: ImageVector = Icons.AutoMirrored.Outlined.Send
    val ArrowBack: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack
    val ChevronRight: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight
    val ChevronUp: ImageVector = Icons.Outlined.KeyboardArrowUp
    val ArrowDropDown: ImageVector = Icons.Outlined.ArrowDropDown
    val FitScreen: ImageVector = Icons.Outlined.FitScreen
    val TrendingUp: ImageVector = Icons.AutoMirrored.Outlined.TrendingUp
    val TrendingDown: ImageVector = Icons.AutoMirrored.Outlined.TrendingDown
    val TrendingFlat: ImageVector = Icons.AutoMirrored.Outlined.TrendingFlat
    val Play: ImageVector = Icons.Outlined.PlayArrow
    val Pause: ImageVector = Icons.Outlined.Pause
    val Stop: ImageVector = Icons.Outlined.Stop
    val SkipNext: ImageVector = Icons.Outlined.SkipNext
}

/**
 * Reusable geometric U-1 monogram brand mark (single path, optical balance, inherits color via tint).
 * Use [showTile] = true for app identity anchors (Onboarding, App Lock, About); false for inline/monochrome use.
 */
@Composable
fun UnimalBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = UnimalIconSize.Hero,
    showTile: Boolean = true,
    tileColor: Color? = null,
    tint: Color = if (showTile) Color.White else LocalContentColor.current,
    contentDescription: String? = null
) {
    if (showTile) {
        val corner = (size.value * 0.24f).dp
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(corner),
            color = tileColor ?: MaterialTheme.colorScheme.primary
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_brand_mark),
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(size * 0.88f)
                )
            }
        }
    } else {
        Icon(
            painter = painterResource(id = R.drawable.ic_brand_mark),
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.size(size)
        )
    }
}
