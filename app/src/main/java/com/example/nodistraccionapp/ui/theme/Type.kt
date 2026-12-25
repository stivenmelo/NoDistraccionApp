package com.example.nodistraccionapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight

private val base = Typography()

/** Escala de Material 3 con los estilos "Emphasized" más rotundos en títulos y cifras. */
val Typography = base.copy(
    displayMediumEmphasized = base.displayMediumEmphasized.copy(fontWeight = FontWeight.ExtraBold),
    displaySmallEmphasized = base.displaySmallEmphasized.copy(fontWeight = FontWeight.ExtraBold),
    headlineLargeEmphasized = base.headlineLargeEmphasized.copy(fontWeight = FontWeight.Bold),
    headlineMediumEmphasized = base.headlineMediumEmphasized.copy(fontWeight = FontWeight.Bold),
    headlineSmallEmphasized = base.headlineSmallEmphasized.copy(fontWeight = FontWeight.Bold),
    titleLargeEmphasized = base.titleLargeEmphasized.copy(fontWeight = FontWeight.Bold),
    titleMediumEmphasized = base.titleMediumEmphasized.copy(fontWeight = FontWeight.Bold),
)
