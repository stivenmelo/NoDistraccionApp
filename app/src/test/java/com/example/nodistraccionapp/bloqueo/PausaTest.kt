package com.example.nodistraccionapp.bloqueo

import org.junit.Assert.assertEquals
import org.junit.Test

class PausaTest {
    private val min = 60_000L
    private val pausa = Pausa(inicio = 0, fin = 5 * min)

    @Test
    fun `al ampliar descuenta lo ya esperado`() {
        assertEquals(7 * min, pausa.ampliar(10 * min).restanteMs(ahora = 3 * min))
    }

    @Test
    fun `bajar la duracion no acorta la pausa en curso`() {
        assertEquals(2 * min, pausa.ampliar(1 * min).restanteMs(ahora = 3 * min))
        assertEquals(10 * min, pausa.ampliar(10 * min).ampliar(5 * min).duracionMs)
    }

    @Test
    fun `ampliar varias veces no suma de mas`() {
        assertEquals(15 * min, pausa.ampliar(10 * min).ampliar(15 * min).duracionMs)
    }
}
