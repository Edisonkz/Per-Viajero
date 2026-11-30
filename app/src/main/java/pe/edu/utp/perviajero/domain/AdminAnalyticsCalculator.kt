package pe.edu.utp.perviajero.domain

import pe.edu.utp.perviajero.data.model.Reserva
import java.util.Locale

/**
 * Motor puro de analítica y reportes ejecutivos para el Administrador (SRP / Clean Architecture).
 */
object AdminAnalyticsCalculator {

    data class DestinoIngresoMetric(
        val destinoNombre: String,
        val ingresosSoles: Double,
        val totalReservas: Int,
        val totalPasajeros: Int,
        val porcentajeDelTotal: Int
    )

    fun ingresosPorDestino(reservas: List<Reserva>): List<DestinoIngresoMetric> {
        val activas = reservas.filterNot { it.estado.equals("Cancelada", ignoreCase = true) }
        val totalGlobal = activas.sumOf { it.costoTotal }.coerceAtLeast(0.01)
        return activas
            .groupBy { it.destinoNombre }
            .map { (nombre, lista) ->
                val suma = lista.sumOf { it.costoTotal }
                DestinoIngresoMetric(
                    destinoNombre = nombre,
                    ingresosSoles = suma,
                    totalReservas = lista.size,
                    totalPasajeros = lista.sumOf { it.cantidadPersonas },
                    porcentajeDelTotal = ((suma / totalGlobal) * 100.0).toInt().coerceIn(0, 100)
                )
            }
            .sortedByDescending { it.ingresosSoles }
    }

    fun conteoPorEstado(reservas: List<Reserva>): Map<String, Int> {
        val estados = listOf("Confirmada", "En Ruta", "Completada", "Cancelada")
        return estados.associateWith { st ->
            reservas.count { it.estado.equals(st, ignoreCase = true) }
        }
    }

    fun buildReporteGerencialCsv(reservas: List<Reserva>): String {
        val sb = StringBuilder()
        sb.appendLine("Codigo,Destino,Cliente,Email,FechaSalida,Pasajeros,MetodoPago,Estado,Total_Soles")
        var totalActivas = 0.0
        for (r in reservas) {
            if (!r.estado.equals("Cancelada", ignoreCase = true)) {
                totalActivas += r.costoTotal
            }
            sb.appendLine(
                "\"${r.codigoReserva}\",\"${r.destinoNombre}\",\"${r.usuarioNombre}\"," +
                    "\"${r.usuarioEmail}\",\"${r.fechaSalida}\",${r.cantidadPersonas}," +
                    "\"${r.metodoPago}\",\"${r.estado}\",${String.format(Locale.US, "%.2f", r.costoTotal)}"
            )
        }
        sb.appendLine()
        sb.appendLine("TOTAL_RESERVAS,${reservas.size}")
        sb.appendLine("INGRESOS_ACTIVOS_SOLES,${String.format(Locale.US, "%.2f", totalActivas)}")
        return sb.toString()
    }
}
