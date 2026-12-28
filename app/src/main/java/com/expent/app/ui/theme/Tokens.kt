package com.expent.app.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Expent design tokens — the single source of truth for spacing, shapes, and
 * dimensions. Colors live in [Color.kt]; typography in [Type.kt].
 *
 * All values follow the 4dp grid: 4, 8, 12, 16, 20, 24, 28, 32, 40, 48, 56, 64.
 */
object ExpentSpacing {
    /** Screen edge padding. */
    val screen = 16.dp
    /** Card inner padding. */
    val card = 20.dp
    /** Compact card inner padding. */
    val cardCompact = 16.dp
    /** Section vertical spacing. */
    val section = 24.dp
    /** Element vertical spacing within a section. */
    var element = 16.dp
    /** Tight spacing between related elements. */
    val tight = 8.dp
    /** Extra-tight spacing. */
    val extraTight = 4.dp
    /** Loose spacing between major blocks. */
    val loose = 32.dp
}

object ExpentShape {
    /** Small component radius (chips, buttons, avatars). */
    val small = 12.dp
    /** Medium component radius (cards, sheets). */
    val medium = 16.dp
    /** Large container radius (dialogs, bottom sheets). */
    val large = 24.dp
    /** Full circle. */
    val full = 50.dp
}

object ExpentDimension {
    /** Minimum touch target per Material accessibility guidelines. */
    val minTouchTarget = 48.dp
    /** Bottom navigation height. */
    val bottomNavHeight = 80.dp
    /** Top app bar height. */
    val topAppBarHeight = 56.dp
    /** FAB size. */
    val fabSize = 56.dp
    /** FAB mini size. */
    val fabMiniSize = 40.dp
    /** Avatar small size. */
    val avatarSmall = 32.dp
    /** Avatar medium size. */
    val avatarMedium = 40.dp
    /** Avatar large size. */
    val avatarLarge = 48.dp
    /** Chip height. */
    val chipHeight = 32.dp
    /** List item height. */
    val listItemHeight = 56.dp
    /** Chart bar max height fraction. */
    val chartHeight = 200.dp
}
