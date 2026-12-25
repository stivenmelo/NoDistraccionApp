package com.example.nodistraccionapp.bloqueo

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculadorUsoTest {
    private val calculo = CalculadorUso(inicioMs = 1_000)

    private fun uso(ahora: Long) = calculo.resultado(ahora).getValue("a")

    @Test
    fun `suma varias visitas y la que sigue abierta`() {
        calculo.abrir("a", "X", 2_000)
        calculo.pausar("a", "X", 5_000)
        calculo.abrir("a", "X", 10_000)
        assertEquals(Uso(4_000, enPrimerPlano = true), uso(11_000))
    }

    @Test
    fun `solo cuenta desde medianoche`() {
        calculo.abrir("a", "X", 100)
        calculo.pausar("a", "X", 1_500)
        assertEquals(Uso(500, enPrimerPlano = false), uso(9_000))
    }

    @Test
    fun `cambiar de pantalla dentro de la app no corta ni duplica`() {
        calculo.abrir("a", "X", 2_000)
        calculo.abrir("a", "Y", 3_000)
        calculo.pausar("a", "X", 3_100)
        calculo.detener("a", "X", 3_500)
        assertEquals(Uso(4_000, enPrimerPlano = true), uso(6_000))
    }

    @Test
    fun `la parada tardia de una pantalla igual no cierra la nueva`() {
        calculo.abrir("a", "X", 2_000)
        calculo.pausar("a", "X", 3_000)
        calculo.abrir("a", "X", 3_000)
        calculo.detener("a", "X", 3_400)
        assertEquals(Uso(4_000, enPrimerPlano = true), uso(6_000))
    }

    @Test
    fun `un cierre brusco o la pantalla apagada detienen la cuenta`() {
        calculo.abrir("a", "X", 2_000)
        calculo.detener("a", "X", 3_000)
        calculo.abrir("a", "X", 4_000)
        calculo.cerrarTodo(5_000)
        assertEquals(Uso(2_000, enPrimerPlano = false), uso(9_000))
    }
}
