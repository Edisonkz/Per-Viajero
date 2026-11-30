package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import pe.edu.utp.perviajero.MainActivity
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.domain.AdminAnalyticsCalculator
import java.util.Locale

/**
 * Pantalla de Inicio (Dashboard Ejecutivo) exclusiva para el Administrador de Agencia de Turismo.
 * Muestra KPIs financieros y operativos en tiempo real, semáforo de estados, ranking visual de
 * ingresos por destino, conteo vivo de recursos SQLite (Terminales, Guías, Cupones) y accesos directos.
 */
class AdminInicioDashboardFragment : Fragment() {

    private lateinit var tvEmpresaNombre: TextView
    private lateinit var tvEmpresaMeta: TextView
    private lateinit var tvKpiIngresos: TextView
    private lateinit var tvKpiTicketProm: TextView
    private lateinit var tvKpiPasajeros: TextView
    private lateinit var tvKpiEfectividad: TextView
    private lateinit var tvKpiTopDestino: TextView
    private lateinit var layoutEstados: LinearLayout
    private lateinit var layoutIngresos: LinearLayout
    private lateinit var btnTerminales: MaterialButton
    private lateinit var btnGuias: MaterialButton
    private lateinit var btnCupones: MaterialButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_admin_inicio_dashboard, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvEmpresaNombre = view.findViewById(R.id.tvDashEmpresaNombre)
        tvEmpresaMeta = view.findViewById(R.id.tvDashEmpresaMeta)
        tvKpiIngresos = view.findViewById(R.id.tvDashKpiIngresos)
        tvKpiTicketProm = view.findViewById(R.id.tvDashKpiTicketProm)
        tvKpiPasajeros = view.findViewById(R.id.tvDashKpiPasajeros)
        tvKpiEfectividad = view.findViewById(R.id.tvDashKpiEfectividad)
        tvKpiTopDestino = view.findViewById(R.id.tvDashKpiTopDestino)
        layoutEstados = view.findViewById(R.id.layoutDashEstadosBarras)
        layoutIngresos = view.findViewById(R.id.layoutDashIngresosDestinos)
        btnTerminales = view.findViewById(R.id.btnDashTerminales)
        btnGuias = view.findViewById(R.id.btnDashGuias)
        btnCupones = view.findViewById(R.id.btnDashCupones)

        view.findViewById<MaterialButton>(R.id.btnDashIrReservas).setOnClickListener {
            (activity as? MainActivity)?.seleccionarTab(MainActivity.MainTab.RESERVAS)
        }
        view.findViewById<MaterialButton>(R.id.btnDashAlertasCheckIn).setOnClickListener {
            startActivity(Intent(requireContext(), AdminAlertasReservasActivity::class.java))
        }
        btnTerminales.setOnClickListener {
            startActivity(Intent(requireContext(), AdminTerminalesActivity::class.java))
        }
        btnGuias.setOnClickListener {
            startActivity(Intent(requireContext(), AdminGuiasActivity::class.java))
        }
        btnCupones.setOnClickListener {
            startActivity(Intent(requireContext(), AdminCuponesActivity::class.java))
        }
        view.findViewById<MaterialButton>(R.id.btnDashReportesSutran).setOnClickListener {
            startActivity(Intent(requireContext(), AdminReportesActivity::class.java))
        }
        view.findViewById<MaterialButton>(R.id.btnDashEmpresaFiscal).setOnClickListener {
            startActivity(Intent(requireContext(), AdminEmpresaActivity::class.java))
        }

        cargarIndicadores()
    }

    override fun onResume() {
        super.onResume()
        cargarIndicadores()
    }

    private fun cargarIndicadores() {
        val ctx = requireContext()
        val empresa = ServiceLocator.getSessionRepository(ctx).getEmpresaInfo()
        val reservas = ServiceLocator.getReservaRepository(ctx).getReservas()
        val sqlite = ServiceLocator.getSqliteDao(ctx).obtenerResumenDiagnostico()

        tvEmpresaNombre.text = empresa.razonSocial
        tvEmpresaMeta.text = "RUC: ${empresa.ruc} • Reg. ${empresa.registroMincetur}"

        val activas = reservas.filterNot { it.estado.equals("Cancelada", ignoreCase = true) }
        val ingresos = activas.sumOf { it.costoTotal }
        val pasajeros = activas.sumOf { it.cantidadPersonas }
        val ticketProm = if (activas.isNotEmpty()) ingresos / activas.size else 0.0
        val efectividad = if (reservas.isNotEmpty()) (activas.size * 100) / reservas.size else 100
        val topDestino = activas.groupBy { it.destinoNombre }.maxByOrNull { it.value.size }?.key ?: "Sin datos"

        tvKpiIngresos.text = String.format(Locale.US, "S/ %,.0f", ingresos)
        tvKpiTicketProm.text = String.format(Locale.US, "S/ %.0f", ticketProm)
        tvKpiPasajeros.text = "$pasajeros pax"
        tvKpiEfectividad.text = "$efectividad%"
        tvKpiTopDestino.text = topDestino

        btnTerminales.text = "Terminales\n(${sqlite.totalTerminales} SQLite)"
        btnGuias.text = "Guías\n(${sqlite.totalGuias} oficiales)"
        btnCupones.text = "Cupones\n(${sqlite.totalCupones} SQLite)"

        // Render visual de estados
        val density = resources.displayMetrics.density
        val estados = AdminAnalyticsCalculator.conteoPorEstado(reservas)
        val totalRes = reservas.size.coerceAtLeast(1)
        layoutEstados.removeAllViews()
        for ((st, count) in estados) {
            val pct = (count * 100) / totalRes
            val colorInt = ContextCompat.getColor(
                ctx,
                when (st.lowercase(Locale.US)) {
                    "confirmada" -> R.color.colorStar
                    "en ruta" -> R.color.colorPrimary
                    "completada" -> R.color.colorAdminPrimary
                    else -> R.color.colorAccent
                }
            )
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                text = st
                textSize = 12.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.colorTextPrimary))
            })
            row.addView(TextView(ctx).apply {
                text = "$count ($pct%)"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(colorInt)
            })
            val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (8 * density).toInt()).apply {
                    topMargin = (3 * density).toInt()
                    bottomMargin = (9 * density).toInt()
                }
                max = 100
                progress = pct.coerceAtLeast(if (count > 0) 6 else 0)
                progressTintList = ColorStateList.valueOf(colorInt)
            }
            layoutEstados.addView(row)
            layoutEstados.addView(bar)
        }

        // Render visual de ranking por destino
        val metricas = AdminAnalyticsCalculator.ingresosPorDestino(reservas)
        layoutIngresos.removeAllViews()
        if (metricas.isEmpty()) {
            layoutIngresos.addView(TextView(ctx).apply {
                text = "Aún no hay ventas registradas."
                textSize = 13f
            })
        } else {
            metricas.take(5).forEachIndexed { idx, m ->
                val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(TextView(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    text = "#${idx + 1}  ${m.destinoNombre}"
                    textSize = 12.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(ctx, R.color.colorTextPrimary))
                })
                row.addView(TextView(ctx).apply {
                    text = String.format(Locale.US, "S/ %.0f (%d pax)", m.ingresosSoles, m.totalPasajeros)
                    textSize = 12f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(ctx, R.color.colorPrimary))
                })
                val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (8 * density).toInt()).apply {
                        topMargin = (3 * density).toInt()
                        bottomMargin = (9 * density).toInt()
                    }
                    max = 100
                    progress = m.porcentajeDelTotal.coerceAtLeast(6)
                    progressTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.colorPrimary))
                }
                layoutIngresos.addView(row)
                layoutIngresos.addView(bar)
            }
        }
    }
}
