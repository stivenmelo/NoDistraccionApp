package com.example.nodistraccionapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.nodistraccionapp.R

/** "45 min", "2 h" o "1 h 30 min". */
@Composable
fun textoMinutos(minutos: Int): String = when {
    minutos < 60 -> stringResource(R.string.minutos, minutos)
    minutos % 60 == 0 -> stringResource(R.string.horas, minutos / 60)
    else -> stringResource(R.string.horas_minutos, minutos / 60, minutos % 60)
}

/** Tiempo que falta, redondeado hacia arriba: "45 s", "5 min". */
@Composable
fun textoRestante(ms: Long): String {
    val segundos = ((ms + 999) / 1000).toInt()
    return if (segundos < 60) stringResource(R.string.segundos, segundos) else textoMinutos((segundos + 59) / 60)
}

/** Tiempo ya usado, redondeado hacia abajo para no anunciar el límite antes de cumplirlo. */
@Composable
fun textoUsado(ms: Long): String = textoMinutos((ms / 60_000).toInt())

/** Como [textoUsado], pero sin mostrar "0 min" cuando sí hubo uso. */
@Composable
fun textoUso(ms: Long): String =
    if (ms in 1 until 60_000) stringResource(R.string.menos_de_un_minuto) else textoUsado(ms)
