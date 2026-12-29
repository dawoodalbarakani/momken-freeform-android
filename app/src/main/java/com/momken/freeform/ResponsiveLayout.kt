package com.momken.freeform

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal enum class WindowLayoutSize { COMPACT, MEDIUM, EXPANDED }

internal fun windowLayoutSize(width: Dp): WindowLayoutSize = when {
    width < 600.dp -> WindowLayoutSize.COMPACT
    width < 840.dp -> WindowLayoutSize.MEDIUM
    else -> WindowLayoutSize.EXPANDED
}
