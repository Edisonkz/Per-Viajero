package pe.edu.utp.perviajero.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.Reserva
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.ui.common.VoucherDialogHelper
import pe.edu.utp.perviajero.util.NotificationHelper
import pe.edu.utp.perviajero.util.TicketPdfPrinterHelper
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.util.Locale

/**
 * Centro de Alertas de Reservas y Check-in Rápido para el Administrador.
 * Permite validar códigos de voucher PV-..., cambiar el estado de embarque en 1 toque
 * (notificando automáticamente al turista) e imprimir Tickets Oficiales en PDF.
 */
class AdminAlertasReservasActivity : AppCompatActivity() {

    companion object {
        private val FILTROS = listOf("Todas", "Confirmada", "En Ruta", "Completada", "Cancelada")
    }

    private lateinit var toolbar: MaterialToolbar
    private lateinit var etCodigo: EditText
    private lateinit var btnBuscar: MaterialButton
    private lateinit var chipGroup: ChipGroup
    private lateinit var tvResumen: TextView
    private lateinit var rvAlertas: RecyclerView
    private lateinit var adapter: AlertaReservaAdapter

    private var estadoFiltro: String = "Todas"
    private var codigoFiltro: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_alertas_reservas)

        toolbar = findViewById(R.id.toolbarAdminAlertas)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        etCodigo = findViewById(R.id.etAdminValidarCodigo)
        btnBuscar = findViewById(R.id.btnAdminBuscarCodigo)
        chipGroup = findViewById(R.id.chipGroupAdminAlertas)
        tvResumen = findViewById(R.id.tvAdminAlertasResumen)
        rvAlertas = findViewById(R.id.rvAdminAlertasReservas)

        adapter = AlertaReservaAdapter(
            onCheckIn = { reserva, nuevoEstado -> ejecutarCheckIn(reserva, nuevoEstado) },
            onPrintPdf = { reserva ->
                val empresa = ServiceLocator.getSessionRepository(this).getEmpresaInfo()
                TicketPdfPrinterHelper.imprimirBoletoPdf(this, reserva, empresa)
            },
            onOpenVoucher = { reserva -> VoucherDialogHelper.showVoucherDialog(this, reserva) }
        )
        rvAlertas.layoutManager = LinearLayoutManager(this)
        rvAlertas.adapter = adapter

        configurarChips()
        btnBuscar.setOnClickListener {
            codigoFiltro = etCodigo.text.toString().trim()
            recargarAlertas()
        }

        recargarAlertas()
    }

    override fun onResume() {
        super.onResume()
        recargarAlertas()
    }

    private fun configurarChips() {
        chipGroup.removeAllViews()
        for (estado in FILTROS) {
            val chip = Chip(this).apply {
                id = View.generateViewId()
                text = estado
                isCheckable = true
                isChecked = estado == estadoFiltro
                checkedIcon = null
                aplicarEstiloChip(this, isChecked)
            }
            chipGroup.addView(chip)
        }
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            for (i in 0 until group.childCount) {
                val c = group.getChildAt(i) as? Chip ?: continue
                aplicarEstiloChip(c, c.id == id)
            }
            estadoFiltro = group.findViewById<Chip>(id)?.text?.toString() ?: "Todas"
            recargarAlertas()
        }
    }

    private fun aplicarEstiloChip(chip: Chip, selected: Boolean) {
        if (selected) {
            chip.chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.colorAdminPrimary))
            chip.setTextColor(Color.WHITE)
        } else {
            chip.chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.colorCardBackground))
            chip.setTextColor(ContextCompat.getColor(this, R.color.colorTextPrimary))
        }
    }

    private fun recargarAlertas() {
        val todas = ServiceLocator.getReservaRepository(this).getReservas()
        val filtradas = todas.filter { r ->
            val matchEstado = estadoFiltro == "Todas" || r.estado.equals(estadoFiltro, ignoreCase = true)
            val matchCodigo = codigoFiltro.isEmpty() ||
                r.codigoReserva.contains(codigoFiltro, ignoreCase = true) ||
                r.usuarioNombre.contains(codigoFiltro, ignoreCase = true) ||
                r.destinoNombre.contains(codigoFiltro, ignoreCase = true)
            matchEstado && matchCodigo
        }
        val pendientes = todas.count { it.estado.equals("Confirmada", ignoreCase = true) }
        tvResumen.text = "${filtradas.size} alertas mostradas • $pendientes reserva(s) listas para embarque"
        adapter.actualizar(filtradas)
    }

    private fun ejecutarCheckIn(reserva: Reserva, nuevoEstado: String) {
        ServiceLocator.getReservaRepository(this).actualizarEstadoReserva(reserva.codigoReserva, nuevoEstado)
        NotificationHelper.mostrarNotificacionPush(
            this,
            "Actualización de Tour • ${reserva.destinoNombre}",
            "Tu reserva ${reserva.codigoReserva} pasó a estado: $nuevoEstado."
        )
        Toast.makeText(
            this,
            "Voucher ${reserva.codigoReserva} actualizado a '$nuevoEstado'",
            Toast.LENGTH_SHORT
        ).show()
        recargarAlertas()
    }

    private class AlertaReservaAdapter(
        private val onCheckIn: (Reserva, String) -> Unit,
        private val onPrintPdf: (Reserva) -> Unit,
        private val onOpenVoucher: (Reserva) -> Unit
    ) : RecyclerView.Adapter<AlertaReservaAdapter.VH>() {

        private var items: List<Reserva> = emptyList()

        fun actualizar(lista: List<Reserva>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val accentBar: View = v.findViewById(R.id.viewAlertaAccentBar)
            val tvEstadoCodigo: TextView = v.findViewById(R.id.tvAlertaEstadoCodigo)
            val tvMonto: TextView = v.findViewById(R.id.tvAlertaMonto)
            val tvDestino: TextView = v.findViewById(R.id.tvAlertaDestino)
            val tvDetalle: TextView = v.findViewById(R.id.tvAlertaDetalle)
            val btnCheckIn: MaterialButton = v.findViewById(R.id.btnAlertaCheckIn)
            val btnImprimir: MaterialButton = v.findViewById(R.id.btnAlertaImprimirPdf)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_admin_alerta_reserva, parent, false))
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val r = items[position]
            val ctx = holder.itemView.context

            holder.tvEstadoCodigo.text = "${r.estado.uppercase(Locale.US)} • ${r.codigoReserva}"
            holder.tvMonto.text = String.format(Locale.US, "S/ %.2f", r.costoTotal)
            holder.tvDestino.text = r.destinoNombre
            holder.tvDetalle.text = "${r.usuarioNombre} • ${r.cantidadPersonas} pasajero(s) • ${r.fechaSalida} ${r.horarioSalida}"

            val accentColor = when (r.estado.lowercase(Locale.US)) {
                "confirmada" -> ContextCompat.getColor(ctx, R.color.colorStar)
                "en ruta", "completada" -> ContextCompat.getColor(ctx, R.color.colorPrimary)
                else -> ContextCompat.getColor(ctx, R.color.colorAccent)
            }
            holder.accentBar.setBackgroundColor(accentColor)

            when (r.estado.lowercase(Locale.US)) {
                "confirmada" -> {
                    holder.btnCheckIn.visibility = View.VISIBLE
                    holder.btnCheckIn.text = "Check-in En Ruta"
                    holder.btnCheckIn.setOnClickListener { onCheckIn(r, "En Ruta") }
                }
                "en ruta" -> {
                    holder.btnCheckIn.visibility = View.VISIBLE
                    holder.btnCheckIn.text = "Completar Tour"
                    holder.btnCheckIn.setOnClickListener { onCheckIn(r, "Completada") }
                }
                else -> {
                    holder.btnCheckIn.visibility = View.GONE
                }
            }

            holder.btnImprimir.setOnClickListener { onPrintPdf(r) }
            holder.itemView.setOnClickListener { onOpenVoucher(r) }
        }

        override fun getItemCount(): Int = items.size
    }
}
