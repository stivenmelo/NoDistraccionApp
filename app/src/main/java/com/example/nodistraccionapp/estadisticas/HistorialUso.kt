package com.example.nodistraccionapp.estadisticas

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.nodistraccionapp.bloqueo.Dia
import com.example.nodistraccionapp.bloqueo.MedidorUso

/** [periodo] viaja con los datos para no mezclarlos con otro mientras se carga el siguiente. */
class DatosUso(val periodo: Periodo, val filas: List<FilaUso>, val dias: Set<Int>, val primerDia: Int)

/**
 * Historial propio de uso, solo en el dispositivo. Android borra el detalle a los pocos días,
 * así que los días terminados se copian aquí para poder consultar semanas y meses completos.
 * Hoy no se guarda: se lee en vivo.
 */
class HistorialUso private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "historial_uso.db", null, 1) {

    private val medidor = MedidorUso(context.applicationContext)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE uso (dia INTEGER, hora INTEGER, paquete TEXT, ms INTEGER, " +
                "PRIMARY KEY (dia, hora, paquete)) WITHOUT ROWID"
        )
        // Aparte, para distinguir un día sin uso de un día sin datos.
        db.execSQL("CREATE TABLE dias (dia INTEGER PRIMARY KEY)")
    }

    override fun onUpgrade(db: SQLiteDatabase, anterior: Int, nueva: Int) = Unit

    /** Copia los días terminados que falten. */
    @Synchronized
    fun sincronizar() {
        if (!medidor.tienePermiso()) return
        val hoy = Dia.hoy()
        val ultimo = extremo("MAX")
        val desde = maxOf(ultimo?.let { Dia.sumar(it, 1) } ?: 0, Dia.sumar(hoy, -DIAS_RECUPERABLES))
        if (desde >= hoy) return

        val fin = Dia.inicioMs(hoy)
        val lectura = medidor.leer(Dia.inicioMs(desde), fin)
        val primerEvento = lectura.primerEvento ?: return
        // El día en que empiezan los eventos de Android está incompleto: se descarta.
        val primero = maxOf(desde, Dia.sumar(Dia.de(primerEvento), 1))
        val filas = repartirPorHora(lectura.calculo.tramos(fin)).filter { it.dia in primero..<hoy }

        val db = writableDatabase
        db.beginTransaction()
        try {
            generateSequence(primero) { Dia.sumar(it, 1) }.takeWhile { it < hoy }.forEach {
                db.insertWithOnConflict(
                    "dias", null, ContentValues().apply { put("dia", it) }, SQLiteDatabase.CONFLICT_IGNORE
                )
            }
            filas.forEach {
                val valores = ContentValues().apply {
                    put("dia", it.dia)
                    put("hora", it.hora)
                    put("paquete", it.paquete)
                    put("ms", it.ms)
                }
                db.insertWithOnConflict("uso", null, valores, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Uso de [periodo] y del anterior, con hoy en vivo si corresponde. Fuera del hilo principal. */
    @Synchronized
    fun consultar(periodo: Periodo): DatosUso {
        sincronizar()
        val hoy = Dia.hoy()
        val desde = periodo.anterior().inicio
        val rango = arrayOf(desde.toString(), periodo.fin.toString())
        val filas = mutableListOf<FilaUso>()
        readableDatabase.rawQuery("SELECT dia, hora, paquete, ms FROM uso WHERE dia BETWEEN ? AND ?", rango).use {
            while (it.moveToNext()) filas += FilaUso(it.getInt(0), it.getInt(1), it.getString(2), it.getLong(3))
        }
        val dias = mutableSetOf<Int>()
        readableDatabase.rawQuery("SELECT dia FROM dias WHERE dia BETWEEN ? AND ?", rango).use {
            while (it.moveToNext()) dias += it.getInt(0)
        }
        if (periodo.contiene(hoy) && medidor.tienePermiso()) {
            val ahora = System.currentTimeMillis()
            filas += repartirPorHora(medidor.leer(Dia.inicioMs(hoy), ahora).calculo.tramos(ahora))
            dias += hoy
        }
        return DatosUso(periodo, filas, dias, primerDia = extremo("MIN") ?: hoy)
    }

    private fun extremo(funcion: String): Int? =
        readableDatabase.rawQuery("SELECT $funcion(dia) FROM dias", null).use {
            if (it.moveToFirst() && !it.isNull(0)) it.getInt(0) else null
        }

    companion object {
        private const val DIAS_RECUPERABLES = 10

        @Volatile
        private var instancia: HistorialUso? = null

        fun de(context: Context): HistorialUso = instancia ?: synchronized(this) {
            instancia ?: HistorialUso(context).also { instancia = it }
        }
    }
}
