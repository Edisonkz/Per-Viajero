package pe.edu.utp.perviajero.services

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import pe.edu.utp.perviajero.data.local.PreferencesHelper
import pe.edu.utp.perviajero.data.model.Reserva

/**
 * Servicio de Reservas alimentado inicialmente desde assets/services/reservas.json.
 */
class ReservaService(
    private val context: Context,
    private val prefs: PreferencesHelper
) {
    private val gson = Gson()

    companion object {
        private const val ASSET_RESERVAS = "services/reservas.json"
        private const val KEY_RESERVAS = "key_reservas"
        private const val KEY_RESERVAS_SEED_VER = "key_reservas_seed_ver"
        private const val CURRENT_SEED_VER = "v2_demo"
    }

    fun getReservas(): List<Reserva> {
        val seedVersion = prefs.getRawString(KEY_RESERVAS_SEED_VER)
        val json = prefs.getRawString(KEY_RESERVAS)
        val existentes: List<Reserva> = if (!json.isNullOrEmpty()) {
            try {
                val type = object : TypeToken<List<Reserva>>() {}.type
                gson.fromJson<List<Reserva>>(json, type).orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        if (seedVersion == CURRENT_SEED_VER && existentes.isNotEmpty()) {
            return existentes
        }

        val type = object : TypeToken<List<Reserva>>() {}.type
        val seed = JsonAssetReader.read<List<Reserva>>(context, ASSET_RESERVAS, type).orEmpty()
        val codigosExistentes = existentes.map { it.codigoReserva }.toSet()
        val combinadas = existentes + seed.filterNot { it.codigoReserva in codigosExistentes }
        prefs.putRawString(KEY_RESERVAS_SEED_VER, CURRENT_SEED_VER)
        guardarLista(combinadas)
        return combinadas
    }

    fun guardarReserva(reserva: Reserva) {
        val lista = getReservas().toMutableList()
        lista.add(0, reserva)
        guardarLista(lista)
    }

    fun actualizarEstadoReserva(codigo: String, nuevoEstado: String): Boolean {
        val lista = getReservas().toMutableList()
        val index = lista.indexOfFirst { it.codigoReserva == codigo }
        if (index == -1) return false
        lista[index].estado = nuevoEstado
        guardarLista(lista)
        return true
    }

    private fun guardarLista(lista: List<Reserva>) {
        prefs.putRawString(KEY_RESERVAS, gson.toJson(lista))
    }
}
