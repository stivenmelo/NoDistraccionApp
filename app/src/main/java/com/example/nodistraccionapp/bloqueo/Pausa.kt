package com.example.nodistraccionapp.bloqueo

/** Pausa por scroll en curso, en milisegundos del reloj del sistema. */
data class Pausa(val inicio: Long, val fin: Long) {

    val duracionMs get() = fin - inicio

    fun restanteMs(ahora: Long): Long = (fin - ahora).coerceAtLeast(0)

    /**
     * Pasa a durar [nuevaMs] contando lo ya esperado. Nunca la acorta: bajar la duración
     * no puede servir para salir antes.
     */
    fun ampliar(nuevaMs: Long): Pausa = copy(fin = maxOf(fin, inicio + nuevaMs))
}
