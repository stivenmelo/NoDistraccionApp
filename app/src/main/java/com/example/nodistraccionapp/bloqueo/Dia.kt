package com.example.nodistraccionapp.bloqueo

import java.util.Calendar

/** Días del calendario local como números ordenables, p. ej. 20261224. */
object Dia {
    fun hoy(): Int = de(System.currentTimeMillis())

    fun manana(): Int = sumar(hoy(), 1)

    fun inicioMs(dia: Int = hoy()): Long = calendario(dia).timeInMillis

    fun finMs(dia: Int = hoy()): Long = inicioMs(sumar(dia, 1))

    fun de(ms: Long): Int = clave(Calendar.getInstance().apply { timeInMillis = ms })

    fun sumar(dia: Int, dias: Int): Int = clave(calendario(dia).apply { add(Calendar.DAY_OF_MONTH, dias) })

    /** Medianoche con la que empieza [dia]. */
    fun calendario(dia: Int): Calendar = Calendar.getInstance().apply {
        clear()
        set(dia / 10_000, dia / 100 % 100 - 1, dia % 100)
    }

    fun clave(c: Calendar): Int =
        c.get(Calendar.YEAR) * 10_000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
}
