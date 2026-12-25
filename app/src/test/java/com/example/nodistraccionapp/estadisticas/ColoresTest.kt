package com.example.nodistraccionapp.estadisticas

import org.junit.Assert.assertEquals
import org.junit.Test

class ColoresTest {
    @Test
    fun `la primera vez se reparten en orden`() {
        assertEquals(mapOf("a" to 0, "b" to 1), asignarColores(listOf("a", "b"), emptyMap(), 3))
    }

    @Test
    fun `una app conserva su color aunque cambie de puesto o falten otras`() {
        val guardados = mapOf("a" to 0, "b" to 1)
        assertEquals(mapOf("b" to 1, "a" to 0), asignarColores(listOf("b", "a"), guardados, 3))
        assertEquals(mapOf("b" to 1), asignarColores(listOf("b"), guardados, 3))
        assertEquals(mapOf("b" to 1, "c" to 2), asignarColores(listOf("c", "b"), guardados, 3))
    }

    @Test
    fun `nunca se repite un color a la vez`() {
        val guardados = mapOf("a" to 0, "b" to 1, "c" to 2, "d" to 0)
        assertEquals(mapOf("d" to 0, "a" to 1), asignarColores(listOf("d", "a"), guardados, 3))
    }
}
