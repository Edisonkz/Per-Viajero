package pe.edu.utp.perviajero.util

import pe.edu.utp.perviajero.data.model.Reserva
import java.util.Locale

/**
 * Funciones puras de filtrado multidimensional de reservas para el Panel Administrador
 * (por destino, terminal de embarque, horario de salida, estado y búsqueda libre).
 */
object AdminFilterHelper {

    fun filtrarReservas(
        reservas: List<Reserva>,
        destinoFiltro: String = "Todos",
        estadoFiltro: String = "Todas",
        query: String = "",
        terminalFiltro: String = "Todos",
        horarioFiltro: String = "Todos"
    ): List<Reserva> {
        val q = query.trim().lowercase(Locale.US)
        return reservas.filter { r ->
            val matchDestino = destinoFiltro.isBlank() ||
                destinoFiltro.equals("Todos", ignoreCase = true) ||
                r.destinoNombre.equals(destinoFiltro, ignoreCase = true)
            val matchTerminal = terminalFiltro.isBlank() ||
                terminalFiltro.equals("Todos", ignoreCase = true) ||
                r.terminalEmbarque.equals(terminalFiltro, ignoreCase = true) ||
                r.terminalEmbarque.contains(terminalFiltro, ignoreCase = true)
            val matchHorario = horarioFiltro.isBlank() ||
                horarioFiltro.equals("Todos", ignoreCase = true) ||
                r.horarioSalida.equals(horarioFiltro, ignoreCase = true) ||
                r.horarioSalida.contains(horarioFiltro, ignoreCase = true)
            val matchEstado = estadoFiltro.isBlank() ||
                estadoFiltro.equals("Todas", ignoreCase = true) ||
                r.estado.equals(estadoFiltro, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                r.codigoReserva.lowercase(Locale.US).contains(q) ||
                r.usuarioNombre.lowercase(Locale.US).contains(q) ||
                r.usuarioEmail.lowercase(Locale.US).contains(q) ||
                r.destinoNombre.lowercase(Locale.US).contains(q) ||
                r.terminalEmbarque.lowercase(Locale.US).contains(q) ||
                r.horarioSalida.lowercase(Locale.US).contains(q)
            matchDestino && matchTerminal && matchHorario && matchEstado && matchQuery
        }
    }
}
