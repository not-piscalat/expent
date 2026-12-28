package com.expent.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun ExpentTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ExpentTypography,
        shapes = ExpentShapes,
        content = content
    )
}

/** Expent shape tokens mapped to Material 3 Shapes. */
private val ExpentShapes = androidx.compose.material3.Shapes(
    small = androidx.compose.foundation.shape.RoundedCornerShape(ExpentShape.small),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(ExpentShape.medium),
    large = androidx.compose.foundation.shape.RoundedCornerShape(ExpentShape.large)
)
