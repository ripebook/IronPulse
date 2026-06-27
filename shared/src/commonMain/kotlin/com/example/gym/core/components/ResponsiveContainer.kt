package com.example.gym.core.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.isSpecified
import com.example.gym.core.theme.LocalGymDimensions

@Composable
fun ResponsiveContainer(
    modifier: Modifier = Modifier,
    horizontalPaddingEnabled: Boolean = true,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable () -> Unit
) {
    val dimensions = LocalGymDimensions.current
    
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val containerModifier = Modifier
            .fillMaxWidth()
            .then(
                if (dimensions.maxContentWidth.isSpecified) {
                    Modifier.widthIn(max = dimensions.maxContentWidth)
                } else {
                    Modifier
                }
            )
            .then(
                if (horizontalPaddingEnabled) {
                    Modifier.padding(horizontal = dimensions.screenHorizontalPadding)
                } else {
                    Modifier
                }
            )
            .then(modifier)

        Box(
            modifier = containerModifier,
            contentAlignment = contentAlignment
        ) {
            content()
        }
    }
}
