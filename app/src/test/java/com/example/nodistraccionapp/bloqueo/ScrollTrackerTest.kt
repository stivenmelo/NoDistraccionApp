package com.example.nodistraccionapp.bloqueo

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollTrackerTest {
    private val tracker = ScrollTracker(pausaMaximaMs = 60_000)

    @Test
    fun `acumula el tiempo mientras las pausas son cortas`() {
        assertEquals(0, tracker.registrar("a", 1_000))
        assertEquals(30_000, tracker.registrar("a", 31_000))
        assertEquals(90_000, tracker.registrar("a", 91_000))
    }

    @Test
    fun `una pausa larga reinicia la sesion`() {
        tracker.registrar("a", 0)
        assertEquals(0, tracker.registrar("a", 60_001))
        assertEquals(10_000, tracker.registrar("a", 70_001))
    }

    @Test
    fun `cada app tiene su propia sesion`() {
        tracker.registrar("a", 0)
        assertEquals(0, tracker.registrar("b", 20_000))
        assertEquals(40_000, tracker.registrar("a", 40_000))
    }

    @Test
    fun `reiniciar borra la sesion`() {
        tracker.registrar("a", 0)
        tracker.reiniciar("a")
        assertEquals(0, tracker.registrar("a", 10_000))
    }
}
