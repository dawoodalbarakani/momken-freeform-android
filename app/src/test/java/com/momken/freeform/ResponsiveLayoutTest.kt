package com.momken.freeform

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ResponsiveLayoutTest {
    @Test fun compactBreakpointIncludesPhonesAndNarrowWindows() {
        assertEquals(WindowLayoutSize.COMPACT, windowLayoutSize(599.dp))
    }

    @Test fun mediumBreakpointCoversSmallTabletsAndSplitScreen() {
        assertEquals(WindowLayoutSize.MEDIUM, windowLayoutSize(600.dp))
        assertEquals(WindowLayoutSize.MEDIUM, windowLayoutSize(839.dp))
    }

    @Test fun expandedBreakpointStartsAt840Dp() {
        assertEquals(WindowLayoutSize.EXPANDED, windowLayoutSize(840.dp))
    }
}
