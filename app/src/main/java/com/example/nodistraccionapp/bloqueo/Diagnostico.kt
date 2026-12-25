package com.example.nodistraccionapp.bloqueo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** [momento] usa el reloj de SystemClock.elapsedRealtime. */
data class LecturaScroll(val sesionMs: Long, val momento: Long)

/** Lecturas en memoria para comprobar qué apps informan su scroll. */
object Diagnostico {
    private val _lecturas = MutableStateFlow<Map<String, LecturaScroll>>(emptyMap())
    val lecturas: StateFlow<Map<String, LecturaScroll>> = _lecturas.asStateFlow()

    fun registrar(paquete: String, sesionMs: Long, momento: Long) = _lecturas.update {
        it + (paquete to LecturaScroll(sesionMs, momento))
    }
}
