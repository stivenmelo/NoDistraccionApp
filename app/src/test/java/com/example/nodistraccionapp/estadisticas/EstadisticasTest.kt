package com.example.nodistraccionapp.estadisticas

import com.example.nodistraccionapp.bloqueo.Dia
import com.example.nodistraccionapp.bloqueo.Tramo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EstadisticasTest {
    private val min = 60_000L
    private val hoy = 20261224 // jueves

    @Test
    fun `los periodos siguen el calendario`() {
        val semana = Periodo.de(Escala.SEMANA, hoy)
        assertEquals(20261221 to 20261227, semana.inicio to semana.fin)
        assertEquals(7, semana.dias.size)
        assertEquals(20261228 to 20270103, semana.siguiente().let { it.inicio to it.fin })
        assertEquals(20261221, Periodo.de(Escala.SEMANA, 20261227).inicio)
        assertEquals(20261221, Periodo.de(Escala.SEMANA, 20261221).inicio)
        assertEquals(20270201 to 20270228, Periodo.de(Escala.MES, 20270215).let { it.inicio to it.fin })
        assertEquals(20261201, Periodo.de(Escala.MES, 20270115).anterior().inicio)
    }

    @Test
    fun `un rato que cruza la medianoche se reparte entre horas y dias`() {
        val medianoche = Dia.inicioMs(hoy)
        val filas = repartirPorHora(listOf(Tramo("a", medianoche - 70 * min, medianoche + 5 * min)))
        assertEquals(
            listOf(
                FilaUso(20261223, 22, "a", 10 * min),
                FilaUso(20261223, 23, "a", 60 * min),
                FilaUso(hoy, 0, "a", 5 * min),
            ),
            filas,
        )
    }

    @Test
    fun `hoy se compara con ayer a la misma hora`() {
        val filas = listOf(
            FilaUso(20261223, 9, "a", 30 * min),
            FilaUso(20261223, 10, "a", 40 * min),
            FilaUso(20261223, 20, "a", 60 * min),
            FilaUso(hoy, 9, "a", 20 * min),
            FilaUso(hoy, 10, "b", 25 * min),
        )
        val e = calcularEstadisticas(
            Periodo.de(Escala.DIA, hoy), filas, setOf(20261223, hoy), hoy, ahora = 10 * 60 + 30
        )
        assertEquals(45 * min, e.totalMs)
        assertEquals(-5 * min, e.cambioMs) // Ayer a las 10:30 llevaba 30 + 20.
        assertEquals(listOf(UsoApp("b", 25 * min), UsoApp("a", 20 * min)), e.apps)
        assertEquals(mapOf("a" to 20 * min), e.barras[9])
        assertNull(e.barras[11]) // Aún no llega.
    }

    @Test
    fun `la semana promedia dias terminados y distingue sin uso de sin datos`() {
        val filas = listOf(
            FilaUso(20261215, 8, "a", 90 * min),
            FilaUso(20261221, 8, "a", 60 * min),
            FilaUso(hoy, 8, "a", 10 * min),
        )
        val dias = setOf(20261215, 20261221, 20261222, hoy)
        val e = calcularEstadisticas(Periodo.de(Escala.SEMANA, hoy), filas, dias, hoy, ahora = 600)
        assertEquals(70 * min, e.totalMs)
        assertEquals(30 * min, e.promedioMs) // (60 + 0) / 2: hoy no ha terminado.
        assertEquals(-60 * min, e.cambioMs)
        assertEquals(
            listOf(mapOf("a" to 60 * min), emptyMap<String, Long>(), null, mapOf("a" to 10 * min), null, null, null),
            e.barras,
        )
    }

    @Test
    fun `sin periodo anterior no hay comparacion`() {
        val e = calcularEstadisticas(Periodo.de(Escala.MES, hoy), emptyList(), setOf(hoy), hoy, ahora = 600)
        assertNull(e.cambioMs)
        assertEquals(0L, e.totalMs)
        assertEquals(31, e.barras.size)
    }

    @Test
    fun `cada barra separa el uso por app y la media por hora tambien`() {
        val filas = listOf(
            FilaUso(20261221, 8, "a", 60 * min),
            FilaUso(20261221, 9, "a", 10 * min),
            FilaUso(20261221, 8, "b", 20 * min),
            FilaUso(20261222, 8, "b", 40 * min),
        )
        val e = calcularEstadisticas(
            Periodo.de(Escala.SEMANA, hoy), filas, setOf(20261221, 20261222), hoy, ahora = 600
        )
        assertEquals(mapOf("a" to 70 * min, "b" to 20 * min), e.barras[0])
        assertEquals(mapOf("a" to 30 * min, "b" to 30 * min), e.porHora[8])
    }
}
