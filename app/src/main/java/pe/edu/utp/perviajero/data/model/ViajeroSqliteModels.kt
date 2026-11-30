package pe.edu.utp.perviajero.data.model

import java.io.Serializable

/**
 * Modelos de dominio persistidos en la base de datos relacional SQLite (peruviajero.db — Semanas 16 y 17).
 */
data class GastoViaje(
    val id: Long = 0L,
    val destinoNombre: String,
    val categoria: String,
    val descripcion: String,
    val montoSoles: Double,
    val fecha: String,
    val notas: String = ""
) : Serializable

data class ItemEquipaje(
    val id: Long = 0L,
    val categoria: String,
    val nombreItem: String,
    val regionObjetivo: String,
    val empacado: Boolean = false,
    val cantidad: Int = 1
) : Serializable

data class NotaBitacora(
    val id: Long = 0L,
    val titulo: String,
    val destinoNombre: String,
    val region: String,
    val contenido: String,
    val estadoAnimo: String = "Épico",
    val fechaCreacion: String
) : Serializable

data class SelloPasaporte(
    val id: Long = 0L,
    val region: String,
    val lema: String,
    val desbloqueado: Boolean = false,
    val fechaVisita: String = "",
    val destinosVisitados: Int = 0,
    val notaRecuerdo: String = ""
) : Serializable

data class CuponAgencia(
    val id: Long = 0L,
    val codigo: String,
    val titulo: String,
    val descuentoPorcentaje: Int,
    val regionAplica: String,
    val activo: Boolean = true,
    val fechaVencimiento: String
) : Serializable

data class ContactoEmergencia(
    val id: Long = 1L,
    val nombre: String,
    val telefono: String,
    val parentesco: String = "Familiar",
    val mensajeSos: String = "Necesito ayuda urgente. Esta es mi ubicación GPS actual en Perú:"
) : Serializable

data class TerminalEmbarque(
    val id: Long = 0L,
    val nombreTerminal: String,
    val ciudad: String,
    val horario: String,
    val tipoMovilidad: String,
    val activo: Boolean = true
) : Serializable

data class GuiaOficial(
    val id: Long = 0L,
    val nombre: String,
    val idiomas: String,
    val telefono: String,
    val licenciaMincetur: String = "MINCETUR-2026",
    val calificacion: Double = 4.9,
    val activo: Boolean = true
) : Serializable

data class SqliteResumenDiagnostico(
    val dbName: String,
    val dbVersion: Int,
    val sizeKb: Double,
    val totalGastos: Int,
    val totalEquipaje: Int,
    val totalBitacora: Int,
    val totalSellos: Int,
    val sellosDesbloqueados: Int,
    val totalCupones: Int,
    val totalTerminales: Int = 0,
    val totalGuias: Int = 0
)
