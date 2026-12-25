package com.example.nodistraccionapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable

/** Material 3 Expressive con la paleta propia. */
@Composable
fun NoDistraccionAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialExpressiveTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
        content = content
    )
}
