package com.example.nodistraccionapp.bloqueo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LimiteDiarioTest {
    private val hoy = 20261231
    private val manana = 20270101
    private val treinta = LimiteDiario(30)

    @Test
    fun `poner o bajar un limite vale al instante`() {
        assertEquals(30, LimiteDiario().cambiar(30, hoy, manana).vigente(hoy))
        assertEquals(10, treinta.cambiar(10, hoy, manana).vigente(hoy))
    }

    @Test
    fun `subir el limite no da mas tiempo hoy`() {
        val nuevo = treinta.cambiar(60, hoy, manana)
        assertEquals(30, nuevo.vigente(hoy))
        assertEquals(60, nuevo.cambioPendiente(hoy))
        assertEquals(60, nuevo.vigente(manana))
        assertNull(nuevo.cambioPendiente(manana))
    }

    @Test
    fun `quitar el limite espera a manana`() {
        val nuevo = treinta.cambiar(null, hoy, manana)
        assertEquals(30, nuevo.vigente(hoy))
        assertEquals(LimiteDiario.SIN_LIMITE, nuevo.cambioPendiente(hoy))
        assertNull(nuevo.vigente(manana))
    }

    @Test
    fun `cambios seguidos no acumulan tiempo y volver atras cancela lo pendiente`() {
        val subido = treinta.cambiar(60, hoy, manana).cambiar(90, hoy, manana)
        assertEquals(30, subido.vigente(hoy))
        val cancelado = subido.cambiar(30, hoy, manana)
        assertNull(cancelado.cambioPendiente(hoy))
        assertEquals(30, cancelado.vigente(manana))
    }

    @Test
    fun `se guarda y se recupera igual`() {
        val pendiente = treinta.cambiar(null, hoy, manana)
        assertEquals(pendiente, LimiteDiario.leer(pendiente.guardar()))
        assertEquals(LimiteDiario(), LimiteDiario.leer(null))
    }
}
