package com.myapp.adventure.ui.reader

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderLayoutSpecTest {

    @Test
    fun phonePortraitUsesStandardPadding() {
        val layout = ReaderLayoutSpec.forScreen(widthDp = 411, heightDp = 891)

        assertEquals(16.dp, layout.horizontalPadding)
        assertEquals(16.dp, layout.verticalPadding)
    }

    @Test
    fun phoneLandscapeUsesWiderHorizontalAndTighterVerticalPadding() {
        val layout = ReaderLayoutSpec.forScreen(widthDp = 891, heightDp = 411)

        assertEquals(24.dp, layout.horizontalPadding)
        assertEquals(8.dp, layout.verticalPadding)
    }

    @Test
    fun tabletUsesWidePadding() {
        val layout = ReaderLayoutSpec.forScreen(widthDp = 800, heightDp = 1280)

        assertEquals(24.dp, layout.horizontalPadding)
        assertEquals(20.dp, layout.verticalPadding)
    }

    @Test
    fun tabletLandscapeStillUsesTabletPadding() {
        val layout = ReaderLayoutSpec.forScreen(widthDp = 1280, heightDp = 800)

        assertEquals(24.dp, layout.horizontalPadding)
        assertEquals(20.dp, layout.verticalPadding)
    }

    @Test
    fun smallestWidthAtTabletBreakpointUsesTabletPadding() {
        val layout = ReaderLayoutSpec.forScreen(widthDp = 600, heightDp = 960)

        assertEquals(24.dp, layout.horizontalPadding)
        assertEquals(20.dp, layout.verticalPadding)
    }
}
