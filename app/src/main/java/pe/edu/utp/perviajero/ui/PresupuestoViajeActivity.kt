package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.local.PreferencesHelper
import pe.edu.utp.perviajero.data.model.GastoViaje
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.ViajeroFileExporter
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla de Billetera y Control de Presupuesto del Viaje.
 * Respaldada 100% en SQLite (tabla gastos_viaje — Semanas 16 y 17)
 * con exportación real a fichero CSV (FileOutputStream / OutputStreamWriter — Semanas 11 a 13).
 */
class PresupuestoViajeActivity : AppCompatActivity() {

    companion object {
        private const val KEY_PRESUPUESTO_META = "key_presupuesto_meta_soles"
        private val CATEGORIAS = listOf("Todas", "Transporte", "Hospedaje", "Comida", "Entradas", "Souvenirs", "Otros")
    }

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tvTotalGastado: TextView
    private lateinit var tvSubtitulo: TextView
    private lateinit var pbProgreso: ProgressBar
    private lateinit var btnEditarMeta: MaterialButton
    private lateinit var btnExportarCsv: MaterialButton
    private lateinit var btnCompartirCsv: MaterialButton
    private lateinit var layoutDesgloseVisual: LinearLayout
    private lateinit var chipGroup: ChipGroup
    private lateinit var tvVacio: TextView
    private lateinit var rvGastos: RecyclerView
    private lateinit var fabAgregar: ExtendedFloatingActionButton

    private lateinit var adapter: GastoAdapter
    private var categoriaSeleccionada: String = "Todas"
    private var ultimoArchivoCsv: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_presupuesto_viaje)

        toolbar = findViewById(R.id.toolbarPresupuesto)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        tvTotalGastado = findViewById(R.id.tvPresupuestoTotalGastado)
        tvSubtitulo = findViewById(R.id.tvPresupuestoSubtitulo)
        pbProgreso = findViewById(R.id.pbPresupuestoProgreso)
        btnEditarMeta = findViewById(R.id.btnEditarMetaPresupuesto)
        btnExportarCsv = findViewById(R.id.btnExportarGastosCsv)
        btnCompartirCsv = findViewById(R.id.btnCompartirGastosCsv)
        layoutDesgloseVisual = findViewById(R.id.layoutDesgloseCategoriasVisual)
        chipGroup = findViewById(R.id.chipGroupGastosCat)
        tvVacio = findViewById(R.id.tvGastosVacio)
        rvGastos = findViewById(R.id.rvGastosViaje)
        fabAgregar = findViewById(R.id.fabAgregarGasto)

        adapter = GastoAdapter(
            onEdit = { gasto -> mostrarDialogoGasto(gasto) },
            onDelete = { gasto -> confirmarEliminar(gasto) }
        )
        rvGastos.layoutManager = LinearLayoutManager(this)
        rvGastos.adapter = adapter

        configurarChips()
        configurarEventos()
        recargarDatos()
    }

    private fun obtenerMeta(): Double {
        return PreferencesHelper.getInstance(this)
            .getRawString(KEY_PRESUPUESTO_META)
            ?.toDoubleOrNull()
            ?.coerceAtLeast(100.0) ?: 1500.0
    }

    private fun guardarMeta(meta: Double) {
        PreferencesHelper.getInstance(this).putRawString(KEY_PRESUPUESTO_META, meta.toString())
    }

    private fun configurarChips() {
        chipGroup.removeAllViews()
        for (cat in CATEGORIAS) {
            val chip = Chip(this).apply {
                id = View.generateViewId()
                text = cat
                isCheckable = true
                isChecked = cat == categoriaSeleccionada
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
            categoriaSeleccionada = group.findViewById<Chip>(id)?.text?.toString() ?: "Todas"
            recargarDatos()
        }
    }

    private fun aplicarEstiloChip(chip: Chip, selected: Boolean) {
        if (selected) {
            chip.chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.colorPrimary))
            chip.setTextColor(Color.WHITE)
        } else {
            chip.chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.colorCardBackground))
            chip.setTextColor(ContextCompat.getColor(this, R.color.colorTextPrimary))
        }
    }

    private fun configurarEventos() {
        fabAgregar.setOnClickListener { mostrarDialogoGasto(null) }

        btnEditarMeta.setOnClickListener {
            val input = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(String.format(Locale.US, "%.0f", obtenerMeta()))
                hint = "Presupuesto total en Soles (S/.)"
            }
            val box = LinearLayout(this).apply {
                setPadding(48, 24, 48, 8)
                addView(input)
            }
            MaterialAlertDialogBuilder(this)
                .setTitle("Definir Presupuesto Meta (S/.)")
                .setView(box)
                .setPositiveButton("Guardar") { _, _ ->
                    val nueva = input.text.toString().toDoubleOrNull()
                    if (nueva != null && nueva >= 100.0) {
                        guardarMeta(nueva)
                        recargarDatos()
                    } else {
                        Toast.makeText(this, "Ingresa un monto mayor o igual a S/ 100", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        btnExportarCsv.setOnClickListener {
            val todos = ServiceLocator.getSqliteDao(this).listarGastos("Todas")
            val file = ViajeroFileExporter.exportarGastosCsv(this, todos, obtenerMeta())
            ultimoArchivoCsv = file
            val contenidoLeido = ViajeroFileExporter.leerArchivoTexto(file)
            MaterialAlertDialogBuilder(this)
                .setTitle("Reporte CSV Guardado (Fichero)")
                .setMessage("Archivo: ${file.name}\nRuta interna: ${file.absolutePath}\n\nVista previa:\n${contenidoLeido.take(420)}")
                .setPositiveButton("Compartir") { _, _ -> compartirArchivoCsv(file) }
                .setNegativeButton("Cerrar", null)
                .show()
        }

        btnCompartirCsv.setOnClickListener {
            val file = ultimoArchivoCsv ?: run {
                val todos = ServiceLocator.getSqliteDao(this).listarGastos("Todas")
                ViajeroFileExporter.exportarGastosCsv(this, todos, obtenerMeta()).also { ultimoArchivoCsv = it }
            }
            compartirArchivoCsv(file)
        }
    }

    private fun compartirArchivoCsv(file: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "Presupuesto de Viaje — PerúViajero")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Compartir reporte de gastos"))
        } catch (e: Exception) {
            Toast.makeText(this, "Archivo listo en: ${file.name}", Toast.LENGTH_LONG).show()
        }
    }

    private fun recargarDatos() {
        val dao = ServiceLocator.getSqliteDao(this)
        val todos = dao.listarGastos("Todas")
        val filtrados = dao.listarGastos(categoriaSeleccionada)
        val totalesPorCat = dao.obtenerTotalesPorCategoria()

        val total = todos.sumOf { it.montoSoles }
        val meta = obtenerMeta()
        val saldo = meta - total
        val porcentaje = ((total / meta) * 100).toInt().coerceIn(0, 100)

        tvTotalGastado.text = String.format(Locale.US, "S/ %.2f", total)
        tvSubtitulo.text = if (saldo >= 0) {
            String.format(Locale.US, "Meta S/ %.2f • Disponible: S/ %.2f (%d%%)", meta, saldo, porcentaje)
        } else {
            String.format(Locale.US, "Meta S/ %.2f • Excedido por S/ %.2f", meta, -saldo)
        }
        pbProgreso.progress = porcentaje
        pbProgreso.progressTintList = ColorStateList.valueOf(
            when {
                saldo < 0 -> Color.parseColor("#EF4444")
                porcentaje >= 80 -> Color.parseColor("#FFB300")
                else -> Color.parseColor("#6EE7B7")
            }
        )

        layoutDesgloseVisual.removeAllViews()
        if (totalesPorCat.isEmpty() || total <= 0.0) {
            layoutDesgloseVisual.addView(TextView(this).apply {
                text = "Sin registros aún en SQLite."
                textSize = 13f
            })
        } else {
            val density = resources.displayMetrics.density
            val palette = listOf(R.color.colorPrimary, R.color.colorAdminPrimary, R.color.colorStar, R.color.colorAccent)
            totalesPorCat.entries.forEachIndexed { idx, (cat, sum) ->
                val pct = ((sum / total) * 100).toInt().coerceIn(0, 100)
                val barColor = ContextCompat.getColor(this, palette[idx % palette.size])
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val tvCat = TextView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    text = cat
                    textSize = 13f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(this@PresupuestoViajeActivity, R.color.colorTextPrimary))
                }
                val tvVal = TextView(this).apply {
                    text = String.format(Locale.US, "S/ %.2f (%d%%)", sum, pct)
                    textSize = 12f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setTextColor(barColor)
                }
                row.addView(tvCat)
                row.addView(tvVal)
                val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        (9 * density).toInt()
                    ).apply {
                        topMargin = (3 * density).toInt()
                        bottomMargin = (10 * density).toInt()
                    }
                    max = 100
                    progress = pct.coerceAtLeast(4)
                    progressTintList = ColorStateList.valueOf(barColor)
                }
                layoutDesgloseVisual.addView(row)
                layoutDesgloseVisual.addView(bar)
            }
        }

        if (filtrados.isEmpty()) {
            tvVacio.visibility = View.VISIBLE
            rvGastos.visibility = View.GONE
        } else {
            tvVacio.visibility = View.GONE
            rvGastos.visibility = View.VISIBLE
            adapter.actualizar(filtrados)
        }
    }

    private fun mostrarDialogoGasto(existente: GastoViaje?) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etDesc = EditText(this).apply {
            hint = "Concepto del gasto * (ej. Ticket tren)"
            setText(existente?.descripcion ?: "")
        }
        val etMonto = EditText(this).apply {
            hint = "Monto en Soles (S/.) *"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(existente?.let { String.format(Locale.US, "%.2f", it.montoSoles) } ?: "")
        }
        val etDestino = EditText(this).apply {
            hint = "Destino (ej. Cusco, Paracas)"
            setText(existente?.destinoNombre ?: "Cusco")
        }
        val catsSinTodas = CATEGORIAS.drop(1)
        val spCat = Spinner(this).apply {
            adapter = ArrayAdapter(this@PresupuestoViajeActivity, android.R.layout.simple_spinner_dropdown_item, catsSinTodas)
            val idx = catsSinTodas.indexOfFirst { it.equals(existente?.categoria, ignoreCase = true) }
            if (idx >= 0) setSelection(idx)
        }
        val etNotas = EditText(this).apply {
            hint = "Notas opcionales"
            setText(existente?.notas ?: "")
        }

        listOf(etDesc, etMonto, etDestino, spCat, etNotas).forEach { layout.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existente == null) "Registrar Gasto (SQLite)" else "Editar Gasto")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val desc = etDesc.text.toString().trim()
                val monto = etMonto.text.toString().toDoubleOrNull()
                if (desc.isEmpty() || monto == null || monto < 0) {
                    Toast.makeText(this, "Ingresa concepto y monto válido", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val fecha = existente?.fecha ?: SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                val modelo = GastoViaje(
                    id = existente?.id ?: 0L,
                    destinoNombre = etDestino.text.toString().trim().ifEmpty { "Perú" },
                    categoria = spCat.selectedItem.toString(),
                    descripcion = desc,
                    montoSoles = monto,
                    fecha = fecha,
                    notas = etNotas.text.toString().trim()
                )
                val dao = ServiceLocator.getSqliteDao(this)
                if (existente == null) dao.insertarGasto(modelo) else dao.actualizarGasto(modelo)
                recargarDatos()
                Toast.makeText(this, "Gasto guardado en SQLite", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarEliminar(gasto: GastoViaje) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Eliminar gasto")
            .setMessage("¿Eliminar '${gasto.descripcion}' (S/ ${String.format(Locale.US, "%.2f", gasto.montoSoles)})?")
            .setPositiveButton("Eliminar") { _, _ ->
                ServiceLocator.getSqliteDao(this).eliminarGasto(gasto.id)
                recargarDatos()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private class GastoAdapter(
        private val onEdit: (GastoViaje) -> Unit,
        private val onDelete: (GastoViaje) -> Unit
    ) : RecyclerView.Adapter<GastoAdapter.VH>() {

        private var items: List<GastoViaje> = emptyList()

        fun actualizar(lista: List<GastoViaje>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvCat: TextView = v.findViewById(R.id.tvGastoCategoriaBadge)
            val tvFecha: TextView = v.findViewById(R.id.tvGastoFecha)
            val tvDesc: TextView = v.findViewById(R.id.tvGastoDescripcion)
            val tvDestinoNotas: TextView = v.findViewById(R.id.tvGastoDestinoNotas)
            val tvMonto: TextView = v.findViewById(R.id.tvGastoMonto)
            val btnEliminar: View = v.findViewById(R.id.btnEliminarGasto)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_gasto_viaje, parent, false))
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val g = items[position]
            holder.tvCat.text = g.categoria
            holder.tvFecha.text = g.fecha
            holder.tvDesc.text = g.descripcion
            holder.tvDestinoNotas.text = if (g.notas.isNotBlank()) "${g.destinoNombre} • ${g.notas}" else g.destinoNombre
            holder.tvMonto.text = String.format(Locale.US, "S/ %.2f", g.montoSoles)
            holder.itemView.setOnClickListener { onEdit(g) }
            holder.btnEliminar.setOnClickListener { onDelete(g) }
        }

        override fun getItemCount(): Int = items.size
    }
}
