package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.Reserva
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.domain.AdminAnalyticsCalculator
import pe.edu.utp.perviajero.util.TicketPdfPrinterHelper
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Panel Ejecutivo de Reportes Gráficos, Exportación Gerencial CSV e Impresión
 * del Manifiesto Consolidado SUTRAN en PDF para el Administrador.
 */
class AdminReportesActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tvIngresos: TextView
    private lateinit var tvPasajeros: TextView
    private lateinit var layoutBarras: LinearLayout
    private lateinit var layoutEstadosVisual: LinearLayout
    private lateinit var spDestino: Spinner
    private lateinit var btnImprimirSutran: MaterialButton
    private lateinit var btnExportarCsv: MaterialButton

    private var todasReservas: List<Reserva> = emptyList()
    private var destinosSpinner: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_reportes)

        toolbar = findViewById(R.id.toolbarAdminReportes)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        tvIngresos = findViewById(R.id.tvRepIngresosTotales)
        tvPasajeros = findViewById(R.id.tvRepTotalPasajeros)
        layoutBarras = findViewById(R.id.layoutBarrasIngresos)
        layoutEstadosVisual = findViewById(R.id.layoutEstadosVisual)
        spDestino = findViewById(R.id.spRepDestinoManifiesto)
        btnImprimirSutran = findViewById(R.id.btnRepImprimirSutranPdf)
        btnExportarCsv = findViewById(R.id.btnRepExportarCsv)

        cargarAnalitica()
        configurarAcciones()
    }

    private fun cargarAnalitica() {
        todasReservas = ServiceLocator.getReservaRepository(this).getReservas()
        val activas = todasReservas.filterNot { it.estado.equals("Cancelada", ignoreCase = true) }
        val ingresos = activas.sumOf { it.costoTotal }
        val pasajeros = activas.sumOf { it.cantidadPersonas }

        tvIngresos.text = String.format(Locale.US, "S/ %,.0f", ingresos)
        tvPasajeros.text = pasajeros.toString()

        // Renderizar gráfico horizontal nativo por destino
        layoutBarras.removeAllViews()
        val metricas = AdminAnalyticsCalculator.ingresosPorDestino(todasReservas)
        if (metricas.isEmpty()) {
            layoutBarras.addView(TextView(this).apply {
                text = "Aún no hay reservas activas para graficar."
                textSize = 13f
            })
        } else {
            val density = resources.displayMetrics.density
            for (m in metricas) {
                val label = TextView(this).apply {
                    text = String.format(
                        Locale.US,
                        "%s — S/ %.2f (%d%% • %d pax)",
                        m.destinoNombre,
                        m.ingresosSoles,
                        m.porcentajeDelTotal,
                        m.totalPasajeros
                    )
                    textSize = 12.5f
                    setTextColor(ContextCompat.getColor(this@AdminReportesActivity, R.color.colorTextPrimary))
                }
                val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        (10 * density).toInt()
                    ).apply {
                        topMargin = (4 * density).toInt()
                        bottomMargin = (12 * density).toInt()
                    }
                    max = 100
                    progress = m.porcentajeDelTotal.coerceAtLeast(4)
                    progressTintList = android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(this@AdminReportesActivity, R.color.colorPrimary)
                    )
                }
                layoutBarras.addView(label)
                layoutBarras.addView(bar)
            }
        }

        val estados = AdminAnalyticsCalculator.conteoPorEstado(todasReservas)
        val total = todasReservas.size.coerceAtLeast(1)
        val density = resources.displayMetrics.density
        layoutEstadosVisual.removeAllViews()
        for ((st, count) in estados) {
            val pct = (count * 100) / total
            val colorRes = when (st.lowercase(Locale.US)) {
                "confirmada" -> R.color.colorStar
                "en ruta" -> R.color.colorPrimary
                "completada" -> R.color.colorAdminPrimary
                else -> R.color.colorAccent
            }
            val colorInt = ContextCompat.getColor(this, colorRes)
            val rowHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            val tvLabel = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                text = st
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@AdminReportesActivity, R.color.colorTextPrimary))
            }
            val tvCount = TextView(this).apply {
                text = "$count reserva(s) • $pct%"
                textSize = 12f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(colorInt)
            }
            rowHeader.addView(tvLabel)
            rowHeader.addView(tvCount)

            val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (9 * density).toInt()
                ).apply {
                    topMargin = (4 * density).toInt()
                    bottomMargin = (10 * density).toInt()
                }
                max = 100
                progress = pct.coerceAtLeast(if (count > 0) 6 else 0)
                progressTintList = android.content.res.ColorStateList.valueOf(colorInt)
            }
            layoutEstadosVisual.addView(rowHeader)
            layoutEstadosVisual.addView(bar)
        }

        destinosSpinner = listOf("Todos los Destinos") + todasReservas.map { it.destinoNombre }.distinct().sorted()
        spDestino.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, destinosSpinner)
    }

    private fun configurarAcciones() {
        btnImprimirSutran.setOnClickListener {
            val destinoSel = destinosSpinner.getOrElse(spDestino.selectedItemPosition) { "Todos los Destinos" }
            val filtradas = if (destinoSel == "Todos los Destinos") {
                todasReservas.filterNot { it.estado.equals("Cancelada", ignoreCase = true) }
            } else {
                todasReservas.filter {
                    it.destinoNombre.equals(destinoSel, ignoreCase = true) &&
                        !it.estado.equals("Cancelada", ignoreCase = true)
                }
            }
            val empresa = ServiceLocator.getSessionRepository(this).getEmpresaInfo()
            TicketPdfPrinterHelper.imprimirManifiestoSutranPdf(this, destinoSel, filtradas, empresa)
        }

        btnExportarCsv.setOnClickListener {
            try {
                val dir = File(filesDir, "Exports").apply { if (!exists()) mkdirs() }
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                val file = File(dir, "reporte_gerencial_admin_$stamp.csv")
                val csv = AdminAnalyticsCalculator.buildReporteGerencialCsv(todasReservas)
                FileOutputStream(file).use { fos ->
                    OutputStreamWriter(fos, StandardCharsets.UTF_8).use { it.write(csv) }
                }
                val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
                startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "Reporte Gerencial PerúViajero")
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        },
                        "Compartir Reporte Gerencial CSV"
                    )
                )
            } catch (e: Exception) {
                Toast.makeText(this, "Error al exportar CSV: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
