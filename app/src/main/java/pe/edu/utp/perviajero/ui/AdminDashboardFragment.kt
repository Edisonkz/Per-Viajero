package pe.edu.utp.perviajero.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.adapter.ReservaAdapter
import pe.edu.utp.perviajero.data.model.Reserva
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.ui.common.VoucherDialogHelper
import pe.edu.utp.perviajero.util.AdminFilterHelper
import pe.edu.utp.perviajero.util.NotificationHelper
import java.util.Locale

/**
 * Pantalla de Gestión de Reservas de Turistas exclusiva para el Administrador.
 * Cuenta con buscador rápido y un panel de filtros avanzado colapsable (Estado, Destino,
 * Terminal de Embarque y Horario de Salida) para mantener amplia visibilidad de la lista.
 */
class AdminDashboardFragment : Fragment() {

    private lateinit var etBuscarReserva: EditText
    private lateinit var btnToggleFiltros: MaterialButton
    private lateinit var panelFiltros: View
    private lateinit var cardFiltroDestino: View
    private lateinit var tvFiltroDestino: TextView
    private lateinit var cardFiltroTerminal: View
    private lateinit var tvFiltroTerminal: TextView
    private lateinit var cardFiltroHorario: View
    private lateinit var tvFiltroHorario: TextView
    private lateinit var btnLimpiarFiltros: MaterialButton
    private lateinit var btnCerrarFiltros: MaterialButton
    private lateinit var tvResumenFiltro: TextView
    private lateinit var tvReservasVacio: TextView
    private lateinit var chipGroupEstado: ChipGroup
    private lateinit var rvAdminReservas: RecyclerView

    private lateinit var adapter: ReservaAdapter
    private var todasReservas: List<Reserva> = emptyList()
    private var destinoFiltro: String = "Todos"
    private var terminalFiltro: String = "Todos"
    private var horarioFiltro: String = "Todos"
    private var estadoFiltro: String = "Todas"
    private var panelFiltrosAbierto: Boolean = false

    companion object {
        private val ESTADOS_ADMIN = listOf("Todas", "Confirmada", "En Ruta", "Completada", "Cancelada")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_admin_dashboard, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etBuscarReserva = view.findViewById(R.id.etBuscarReservaAdmin)
        btnToggleFiltros = view.findViewById(R.id.btnToggleFiltrosAdmin)
        panelFiltros = view.findViewById(R.id.panelFiltrosAdmin)
        cardFiltroDestino = view.findViewById(R.id.cardFiltroDestinoAdmin)
        tvFiltroDestino = view.findViewById(R.id.tvFiltroDestinoAdmin)
        cardFiltroTerminal = view.findViewById(R.id.cardFiltroTerminalAdmin)
        tvFiltroTerminal = view.findViewById(R.id.tvFiltroTerminalAdmin)
        cardFiltroHorario = view.findViewById(R.id.cardFiltroHorarioAdmin)
        tvFiltroHorario = view.findViewById(R.id.tvFiltroHorarioAdmin)
        btnLimpiarFiltros = view.findViewById(R.id.btnLimpiarFiltrosAdmin)
        btnCerrarFiltros = view.findViewById(R.id.btnCerrarFiltrosAdmin)
        tvResumenFiltro = view.findViewById(R.id.tvResumenFiltroReservasAdmin)
        tvReservasVacio = view.findViewById(R.id.tvAdminReservasVacio)
        chipGroupEstado = view.findViewById(R.id.chipGroupEstadoAdmin)
        rvAdminReservas = view.findViewById(R.id.rvAdminReservas)

        adapter = ReservaAdapter(
            emptyList(),
            esModoAdmin = true,
            onCambiarEstadoClicked = { reserva -> mostrarDialogoCambiarEstado(reserva) },
            onItemClicked = { reserva -> VoucherDialogHelper.showVoucherDialog(requireContext(), reserva) }
        )
        rvAdminReservas.layoutManager = LinearLayoutManager(requireContext())
        rvAdminReservas.adapter = adapter

        configurarFiltros()
        cargarReservas()
    }

    override fun onResume() {
        super.onResume()
        cargarReservas()
    }

    private fun configurarFiltros() {
        btnToggleFiltros.setOnClickListener {
            panelFiltrosAbierto = !panelFiltrosAbierto
            panelFiltros.visibility = if (panelFiltrosAbierto) View.VISIBLE else View.GONE
            actualizarTextoBotonFiltros()
        }

        btnCerrarFiltros.setOnClickListener {
            panelFiltrosAbierto = false
            panelFiltros.visibility = View.GONE
            actualizarTextoBotonFiltros()
        }

        btnLimpiarFiltros.setOnClickListener {
            destinoFiltro = "Todos"
            terminalFiltro = "Todos"
            horarioFiltro = "Todos"
            estadoFiltro = "Todas"
            etBuscarReserva.setText("")
            tvFiltroDestino.text = "Destino: Todos ▾"
            tvFiltroTerminal.text = "Terminal: Todos ▾"
            tvFiltroHorario.text = "Horario: Todos ▾"
            reconstruirChipsEstado()
            aplicarFiltroReservas()
        }

        reconstruirChipsEstado()

        chipGroupEstado.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            for (i in 0 until group.childCount) {
                val c = group.getChildAt(i) as? Chip ?: continue
                aplicarEstiloChipAdmin(c, c.id == checkedId)
            }
            val selected = group.findViewById<Chip>(checkedId) ?: return@setOnCheckedStateChangeListener
            estadoFiltro = selected.text.toString()
            aplicarFiltroReservas()
        }

        cardFiltroDestino.setOnClickListener {
            val destinos = listOf("Todos") + todasReservas.map { it.destinoNombre }.distinct().sorted()
            val checked = destinos.indexOfFirst { it.equals(destinoFiltro, ignoreCase = true) }.coerceAtLeast(0)
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filtrar por Destino")
                .setSingleChoiceItems(destinos.toTypedArray(), checked) { dialog, which ->
                    destinoFiltro = destinos[which]
                    tvFiltroDestino.text = if (destinoFiltro == "Todos") "Destino: Todos ▾" else "Destino: $destinoFiltro ▾"
                    aplicarFiltroReservas()
                    dialog.dismiss()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        cardFiltroTerminal.setOnClickListener {
            val terminales = listOf("Todos") + todasReservas
                .map { it.terminalEmbarque.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
            val checked = terminales.indexOfFirst { it.equals(terminalFiltro, ignoreCase = true) }.coerceAtLeast(0)
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filtrar por Terminal de Embarque")
                .setSingleChoiceItems(terminales.toTypedArray(), checked) { dialog, which ->
                    terminalFiltro = terminales[which]
                    tvFiltroTerminal.text = if (terminalFiltro == "Todos") "Terminal: Todos ▾" else "$terminalFiltro ▾"
                    aplicarFiltroReservas()
                    dialog.dismiss()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        cardFiltroHorario.setOnClickListener {
            val horarios = listOf("Todos") + todasReservas
                .map { it.horarioSalida.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
            val checked = horarios.indexOfFirst { it.equals(horarioFiltro, ignoreCase = true) }.coerceAtLeast(0)
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filtrar por Horario de Salida")
                .setSingleChoiceItems(horarios.toTypedArray(), checked) { dialog, which ->
                    horarioFiltro = horarios[which]
                    tvFiltroHorario.text = if (horarioFiltro == "Todos") "Horario: Todos ▾" else "$horarioFiltro ▾"
                    aplicarFiltroReservas()
                    dialog.dismiss()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        etBuscarReserva.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                aplicarFiltroReservas()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun reconstruirChipsEstado() {
        chipGroupEstado.removeAllViews()
        for (estado in ESTADOS_ADMIN) {
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = estado
                isCheckable = true
                isChecked = estado == estadoFiltro
                checkedIcon = null
                shapeAppearanceModel = shapeAppearanceModel.toBuilder().setAllCornerSizes(100f).build()
                aplicarEstiloChipAdmin(this, isChecked)
            }
            chipGroupEstado.addView(chip)
        }
    }

    private fun actualizarTextoBotonFiltros() {
        val activos = listOf(
            destinoFiltro != "Todos",
            terminalFiltro != "Todos",
            horarioFiltro != "Todos",
            estadoFiltro != "Todas"
        ).count { it }

        btnToggleFiltros.text = when {
            panelFiltrosAbierto -> "Ocultar ▴"
            activos > 0 -> "Filtros ($activos) ▾"
            else -> "Filtros ▾"
        }
    }

    private fun aplicarEstiloChipAdmin(chip: Chip, isSelected: Boolean) {
        val adminColor = ContextCompat.getColor(requireContext(), R.color.colorAdminPrimary)
        val cardBg = ContextCompat.getColor(requireContext(), R.color.colorCardBackground)
        val textPrimary = ContextCompat.getColor(requireContext(), R.color.colorTextPrimary)
        if (isSelected) {
            chip.chipBackgroundColor = ColorStateList.valueOf(adminColor)
            chip.setTextColor(Color.WHITE)
            chip.chipStrokeWidth = 0f
        } else {
            chip.chipBackgroundColor = ColorStateList.valueOf(cardBg)
            chip.setTextColor(textPrimary)
            chip.chipStrokeColor = ColorStateList.valueOf(Color.argb(40, 0, 0, 0))
            chip.chipStrokeWidth = 2f
        }
    }

    private fun cargarReservas() {
        todasReservas = ServiceLocator.getReservaRepository(requireContext()).getReservas()
        aplicarFiltroReservas()
    }

    private fun aplicarFiltroReservas() {
        val filtradas = AdminFilterHelper.filtrarReservas(
            reservas = todasReservas,
            destinoFiltro = destinoFiltro,
            estadoFiltro = estadoFiltro,
            query = etBuscarReserva.text?.toString().orEmpty(),
            terminalFiltro = terminalFiltro,
            horarioFiltro = horarioFiltro
        )
        val pax = filtradas.sumOf { it.cantidadPersonas }
        val monto = filtradas.sumOf { it.costoTotal }
        tvResumenFiltro.text = String.format(
            Locale.US,
            "Mostrando %d reserva(s) • %d pasajero(s) • S/ %.2f",
            filtradas.size,
            pax,
            monto
        )
        tvReservasVacio.visibility = if (filtradas.isEmpty()) View.VISIBLE else View.GONE
        adapter.actualizarLista(filtradas)
        actualizarTextoBotonFiltros()
    }

    private fun mostrarDialogoCambiarEstado(reserva: Reserva) {
        val estadosDisponibles = arrayOf("Confirmada", "En Ruta", "Completada", "Cancelada")
        val indiceActual = estadosDisponibles.indexOf(reserva.estado).coerceAtLeast(0)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Despacho de Tour [${reserva.codigoReserva}]")
            .setSingleChoiceItems(estadosDisponibles, indiceActual) { dialog, which ->
                val nuevoEstado = estadosDisponibles[which]
                ServiceLocator.getReservaRepository(requireContext())
                    .actualizarEstadoReserva(reserva.codigoReserva, nuevoEstado)
                NotificationHelper.notificarActualizacionEstado(
                    requireContext(),
                    reserva.codigoReserva,
                    reserva.destinoNombre,
                    nuevoEstado
                )
                cargarReservas()
                Toast.makeText(requireContext(), "Reserva actualizada a: $nuevoEstado", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
