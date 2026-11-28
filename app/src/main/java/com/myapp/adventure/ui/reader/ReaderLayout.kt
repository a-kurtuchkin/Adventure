package com.myapp.adventure.ui.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun rememberReaderLayoutSpec(): ReaderLayoutSpec {
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    return remember(containerSize, density) {
        ReaderLayoutSpec.forScreen(
            widthDp = with(density) { containerSize.width.toDp().value.roundToInt() },
            heightDp = with(density) { containerSize.height.toDp().value.roundToInt() },
        )
    }
}

internal data class ReaderLayoutSpec(
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
) {
    companion object {
        private const val TABLET_MIN_WIDTH_DP = 600

        private val PhonePortrait = ReaderLayoutSpec(
            horizontalPadding = 16.dp,
            verticalPadding = 16.dp,
        )
        private val PhoneLandscape = ReaderLayoutSpec(
            horizontalPadding = 24.dp,
            verticalPadding = 8.dp,
        )
        private val Tablet = ReaderLayoutSpec(
            horizontalPadding = 24.dp,
            verticalPadding = 20.dp,
        )

        fun forScreen(widthDp: Int, heightDp: Int): ReaderLayoutSpec = when {
            minOf(widthDp, heightDp) >= TABLET_MIN_WIDTH_DP -> Tablet
            widthDp > heightDp -> PhoneLandscape
            else -> PhonePortrait
        }
    }
}
