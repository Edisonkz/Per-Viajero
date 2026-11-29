package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.ItemEquipaje
import pe.edu.utp.perviajero.data.model.NotaBitacora
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.ViajeroFileExporter
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla dual de Mochila Inteligente (Checklist de Equipaje) y Diario / Bitácora Offline.
 * Persistencia relacional en SQLite (tablas checklist_equipaje y bitacora_viaje con Foreign Key)
 * + exportación de bitácora a archivo .TXT real (FileOutputStream / BufferedReader).
 */
class EquipajeChecklistActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var btnTabEquipaje: MaterialButton
    private lateinit var btnTabDiario: MaterialButton
    private lateinit var panelEquipaje: View
    private lateinit var panelDiario: View
    private lateinit var tvEquipajeProgreso: TextView
    private lateinit var pbEquipajeProgreso: ProgressBar
    private lateinit var btnKitSierra: MaterialButton
    private lateinit var btnKitCosta: MaterialButton
    private lateinit var btnKitSelva: MaterialButton
    private lateinit var rvEquipaje: RecyclerView
    private lateinit var tvDiarioResumen: TextView
    private lateinit var btnExportarDiarioTxt: MaterialButton
    private lateinit var rvBitacora: RecyclerView
    private lateinit var fabAccion: ExtendedFloatingActionButton

    private lateinit var equipajeAdapter: EquipajeAdapter
    private lateinit var bitacoraAdapter: BitacoraAdapter
    private var mostrandoEquipaje = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_equipaje_diario)

        toolbar = findViewById(R.id.toolbarEquipajeDiario)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        btnTabEquipaje = findViewById(R.id.btnTabEquipaje)
        btnTabDiario = findViewById(R.id.btnTabDiario)
        panelEquipaje = findViewById(R.id.panelEquipaje)
        panelDiario = findViewById(R.id.panelDiario)
        tvEquipajeProgreso = findViewById(R.id.tvEquipajeProgreso)
        pbEquipajeProgreso = findViewById(R.id.pbEquipajeProgreso)
        btnKitSierra = findViewById(R.id.btnKitSierra)
        btnKitCosta = findViewById(R.id.btnKitCosta)
        btnKitSelva = findViewById(R.id.btnKitSelva)
        rvEquipaje = findViewById(R.id.rvEquipaje)
        tvDiarioResumen = findViewById(R.id.tvDiarioResumen)
        btnExportarDiarioTxt = findViewById(R.id.btnExportarDiarioTxt)
        rvBitacora = findViewById(R.id.rvBitacora)
        fabAccion = findViewById(R.id.fabEquipajeDiario)

        equipajeAdapter = EquipajeAdapter(
            onToggle = { item, checked ->
                ServiceLocator.getSqliteDao(this).toggleEmpacado(item.id, checked)
                recargarEquipaje()
            },
            onDelete = { item ->
                ServiceLocator.getSqliteDao(this).eliminarItemEquipaje(item.id)
                recargarEquipaje()
            }
        )
        rvEquipaje.layoutManager = LinearLayoutManager(this)
        rvEquipaje.adapter = equipajeAdapter

        bitacoraAdapter = BitacoraAdapter(
            onDelete = { nota ->
                MaterialAlertDialogBuilder(this)
                    .setTitle("Eliminar recuerdo")
                    .setMessage("¿Eliminar '${nota.titulo}' de tu bitácora?")
                    .setPositiveButton("Eliminar") { _, _ ->
                        ServiceLocator.getSqliteDao(this).eliminarNota(nota.id)
                        recargarBitacora()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        )
        rvBitacora.layoutManager = LinearLayoutManager(this)
        rvBitacora.adapter = bitacoraAdapter

        configurarEventos()
        cambiarPestana(true)
        recargarEquipaje()
        recargarBitacora()
    }

    private fun configurarEventos() {
        btnTabEquipaje.setOnClickListener { cambiarPestana(true) }
        btnTabDiario.setOnClickListener { cambiarPestana(false) }

        btnKitSierra.setOnClickListener { agregarKit("Sierra / Frío") }
        btnKitCosta.setOnClickListener { agregarKit("Costa / Playa") }
        btnKitSelva.setOnClickListener { agregarKit("Selva / Lluvia") }

        btnExportarDiarioTxt.setOnClickListener {
            val notas = ServiceLocator.getSqliteDao(this).listarNotas()
            val file = ViajeroFileExporter.exportarDiarioTxt(this, notas)
            val preview = ViajeroFileExporter.leerArchivoTexto(file)
            MaterialAlertDialogBuilder(this)
                .setTitle("Bitácora Exportada (.TXT)")
                .setMessage("Archivo guardado: ${file.name}\n\n${preview.take(460)}")
                .setPositiveButton("Compartir") { _, _ ->
                    try {
                        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
                        startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                },
                                "Compartir diario de viaje"
                            )
                        )
                    } catch (_: Exception) {
                        Toast.makeText(this, "Guardado en ${file.name}", Toast.LENGTH_LONG).show()
                    }
                }
                .setNegativeButton("Cerrar", null)
                .show()
        }

        fabAccion.setOnClickListener {
            if (mostrandoEquipaje) mostrarDialogoNuevoItem() else mostrarDialogoNuevaNota()
        }
    }

    private fun cambiarPestana(esEquipaje: Boolean) {
        mostrandoEquipaje = esEquipaje
        panelEquipaje.visibility = if (esEquipaje) View.VISIBLE else View.GONE
        panelDiario.visibility = if (esEquipaje) View.GONE else View.VISIBLE
        fabAccion.text = if (esEquipaje) "+ Ítem" else "+ Nota"

        val primary = ContextCompat.getColor(this, R.color.colorPrimary)
        val transparent = Color.TRANSPARENT
        val textPrimary = ContextCompat.getColor(this, R.color.colorTextPrimary)

        if (esEquipaje) {
            btnTabEquipaje.backgroundTintList = ColorStateList.valueOf(primary)
            btnTabEquipaje.setTextColor(Color.WHITE)
            btnTabDiario.backgroundTintList = ColorStateList.valueOf(transparent)
            btnTabDiario.setTextColor(textPrimary)
        } else {
            btnTabDiario.backgroundTintList = ColorStateList.valueOf(primary)
            btnTabDiario.setTextColor(Color.WHITE)
            btnTabEquipaje.backgroundTintList = ColorStateList.valueOf(transparent)
            btnTabEquipaje.setTextColor(textPrimary)
        }
    }

    private fun agregarKit(region: String) {
        val agregados = ServiceLocator.getSqliteDao(this).insertarKitSugeridoPorRegion(region)
        recargarEquipaje()
        val msg = if (agregados > 0) "Se agregaron $agregados ítems del kit $region" else "El kit $region ya estaba en tu mochila"
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun recargarEquipaje() {
        val lista = ServiceLocator.getSqliteDao(this).listarEquipaje("Todos")
        val empacados = lista.count { it.empacado }
        val pct = if (lista.isEmpty()) 0 else (empacados * 100) / lista.size
        tvEquipajeProgreso.text = "$empacados de ${lista.size} empacados ($pct%)"
        pbEquipajeProgreso.progress = pct
        equipajeAdapter.actualizar(lista)
    }

    private fun recargarBitacora() {
        val notas = ServiceLocator.getSqliteDao(this).listarNotas()
        tvDiarioResumen.text = "${notas.size} recuerdos guardados en SQLite (offline)"
        bitacoraAdapter.actualizar(notas)
    }

    private fun mostrarDialogoNuevoItem() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etNombre = EditText(this).apply { hint = "¿Qué llevarás? * (ej. Botella térmica)" }
        val categorias = listOf("Documentos", "Ropa", "Botiquín", "Tecnología", "Aventura")
        val spCat = Spinner(this).apply {
            adapter = ArrayAdapter(this@EquipajeChecklistActivity, android.R.layout.simple_spinner_dropdown_item, categorias)
        }
        val climas = listOf("General", "Sierra / Frío", "Costa / Playa", "Selva / Lluvia")
        val spClima = Spinner(this).apply {
            adapter = ArrayAdapter(this@EquipajeChecklistActivity, android.R.layout.simple_spinner_dropdown_item, climas)
        }
        listOf(etNombre, spCat, spClima).forEach { layout.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle("Agregar a la Mochila (SQLite)")
            .setView(layout)
            .setPositiveButton("Agregar") { _, _ ->
                val nombre = etNombre.text.toString().trim()
                if (nombre.isEmpty()) return@setPositiveButton
                ServiceLocator.getSqliteDao(this).insertarItemEquipaje(
                    ItemEquipaje(
                        categoria = spCat.selectedItem.toString(),
                        nombreItem = nombre,
                        regionObjetivo = spClima.selectedItem.toString()
                    )
                )
                recargarEquipaje()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoNuevaNota() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etTitulo = EditText(this).apply { hint = "Título del recuerdo *" }
        val etDestino = EditText(this).apply { hint = "Lugar visitado (ej. Laguna Humantay)" }
        val regiones = listOf("Cusco", "Arequipa", "Ica", "Puno", "Áncash", "Amazonas", "Piura", "Loreto", "La Libertad", "Lima")
        val spRegion = Spinner(this).apply {
            adapter = ArrayAdapter(this@EquipajeChecklistActivity, android.R.layout.simple_spinner_dropdown_item, regiones)
        }
        val animos = listOf("Épico", "Aventura", "Gastronomía", "Relax", "Cultural")
        val spAnimo = Spinner(this).apply {
            adapter = ArrayAdapter(this@EquipajeChecklistActivity, android.R.layout.simple_spinner_dropdown_item, animos)
        }
        val etContenido = EditText(this).apply {
            hint = "Escribe tu experiencia de viaje..."
            minLines = 3
        }
        listOf(etTitulo, etDestino, spRegion, spAnimo, etContenido).forEach { layout.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle("Nueva Entrada de Bitácora (SQLite)")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val titulo = etTitulo.text.toString().trim()
                val contenido = etContenido.text.toString().trim()
                if (titulo.isEmpty() || contenido.isEmpty()) {
                    Toast.makeText(this, "Completa título y relato", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                ServiceLocator.getSqliteDao(this).insertarNota(
                    NotaBitacora(
                        titulo = titulo,
                        destinoNombre = etDestino.text.toString().trim().ifEmpty { spRegion.selectedItem.toString() },
                        region = spRegion.selectedItem.toString(),
                        contenido = contenido,
                        estadoAnimo = spAnimo.selectedItem.toString(),
                        fechaCreacion = fecha
                    )
                )
                recargarBitacora()
                Toast.makeText(this, "Recuerdo guardado en SQLite", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private class EquipajeAdapter(
        private val onToggle: (ItemEquipaje, Boolean) -> Unit,
        private val onDelete: (ItemEquipaje) -> Unit
    ) : RecyclerView.Adapter<EquipajeAdapter.VH>() {

        private var items: List<ItemEquipaje> = emptyList()

        fun actualizar(lista: List<ItemEquipaje>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val cb: CheckBox = v.findViewById(R.id.cbEquipajeEmpacado)
            val tvNombre: TextView = v.findViewById(R.id.tvEquipajeNombre)
            val tvMeta: TextView = v.findViewById(R.id.tvEquipajeMeta)
            val btnQuitar: View = v.findViewById(R.id.btnEliminarEquipaje)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_equipaje_check, parent, false))
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.cb.setOnCheckedChangeListener(null)
            holder.cb.isChecked = item.empacado
            holder.tvNombre.text = item.nombreItem
            holder.tvNombre.paintFlags = if (item.empacado) {
                holder.tvNombre.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                holder.tvNombre.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            holder.tvMeta.text = "${item.categoria} • ${item.regionObjetivo} • Cant: ${item.cantidad}"
            holder.cb.setOnCheckedChangeListener { _, checked -> onToggle(item, checked) }
            holder.btnQuitar.setOnClickListener { onDelete(item) }
        }

        override fun getItemCount(): Int = items.size
    }

    private class BitacoraAdapter(
        private val onDelete: (NotaBitacora) -> Unit
    ) : RecyclerView.Adapter<BitacoraAdapter.VH>() {

        private var items: List<NotaBitacora> = emptyList()

        fun actualizar(lista: List<NotaBitacora>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvAnimo: TextView = v.findViewById(R.id.tvNotaAnimoBadge)
            val tvFecha: TextView = v.findViewById(R.id.tvNotaFecha)
            val tvTitulo: TextView = v.findViewById(R.id.tvNotaTitulo)
            val tvDestino: TextView = v.findViewById(R.id.tvNotaDestino)
            val tvContenido: TextView = v.findViewById(R.id.tvNotaContenido)
            val btnEliminar: View = v.findViewById(R.id.btnEliminarNota)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_nota_bitacora, parent, false))
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val n = items[position]
            holder.tvAnimo.text = n.estadoAnimo
            holder.tvFecha.text = "${n.region} • ${n.fechaCreacion}"
            holder.tvTitulo.text = n.titulo
            holder.tvDestino.text = n.destinoNombre
            holder.tvContenido.text = n.contenido
            holder.btnEliminar.setOnClickListener { onDelete(n) }
        }

        override fun getItemCount(): Int = items.size
    }
}
