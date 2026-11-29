package com.myapp.adventure.ui.reader

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
internal fun Modifier.readerFocusRing(
    interactionSource: InteractionSource,
    shape: Shape = ButtonDefaults.shape,
): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    return if (focused) {
        border(
            width = 2.dp,
            color = MaterialTheme.colorScheme.primary,
            shape = shape,
        )
    } else {
        this
    }
}
