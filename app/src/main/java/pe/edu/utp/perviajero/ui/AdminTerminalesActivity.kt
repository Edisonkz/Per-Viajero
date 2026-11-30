package pe.edu.utp.perviajero.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.TerminalEmbarque
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.WindowInsetsHelper

/**
 * Pantalla B2B Exclusiva para Administradores: Gestión CRUD en SQLite de Terminales de Embarque y Horarios.
 * Los terminales activos se reflejan automáticamente en el cotizador de ReservaTourActivity.
 */
class AdminTerminalesActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var rvTerminales: RecyclerView
    private lateinit var fabAgregarTerminal: ExtendedFloatingActionButton
    private lateinit var adapter: TerminalAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_terminales)

        toolbar = findViewById(R.id.toolbarAdminTerminales)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        rvTerminales = findViewById(R.id.rvAdminTerminales)
        fabAgregarTerminal = findViewById(R.id.btnAdminAgregarTerminal)

        adapter = TerminalAdapter(
            onEdit = { terminal -> mostrarDialogoTerminal(terminal) },
            onDelete = { terminal -> confirmarEliminar(terminal) }
        )
        rvTerminales.layoutManager = LinearLayoutManager(this)
        rvTerminales.adapter = adapter

        fabAgregarTerminal.setOnClickListener { mostrarDialogoTerminal(null) }
        recargarTerminales()
    }

    private fun recargarTerminales() {
        val lista = ServiceLocator.getSqliteDao(this).listarTerminales(soloActivos = false)
        toolbar.subtitle = "${lista.size} terminales registrados en SQLite"
        adapter.actualizar(lista)
    }

    private fun confirmarEliminar(item: TerminalEmbarque) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Eliminar Terminal")
            .setMessage("¿Deseas eliminar el terminal '${item.nombreTerminal}'?")
            .setPositiveButton("Eliminar") { _, _ ->
                ServiceLocator.getSqliteDao(this).eliminarTerminal(item.id)
                recargarTerminales()
                Toast.makeText(this, "Terminal eliminado de SQLite", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoTerminal(existente: TerminalEmbarque?) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etNombre = EditText(this).apply {
            hint = "Nombre del Terminal *"
            setText(existente?.nombreTerminal ?: "")
        }
        val etCiudad = EditText(this).apply {
            hint = "Ciudad / Departamento (ej. Cusco, Lima)"
            setText(existente?.ciudad ?: "")
        }
        val etHorario = EditText(this).apply {
            hint = "Horario de Salida (ej. 07:00 AM)"
            setText(existente?.horario ?: "07:00 AM")
        }
        val etMovilidad = EditText(this).apply {
            hint = "Tipo de Movilidad (ej. Van Turística Sprinter)"
            setText(existente?.tipoMovilidad ?: "Van Turística Sprinter")
        }

        listOf(etNombre, etCiudad, etHorario, etMovilidad).forEach { layout.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existente == null) "Registrar Terminal y Horario (SQLite)" else "Editar Terminal")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val nom = etNombre.text.toString().trim()
                if (nom.isEmpty()) {
                    Toast.makeText(this, "Ingresa el nombre del terminal", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val modelo = TerminalEmbarque(
                    id = existente?.id ?: 0L,
                    nombreTerminal = nom,
                    ciudad = etCiudad.text.toString().trim().ifEmpty { "Lima" },
                    horario = etHorario.text.toString().trim().ifEmpty { "08:00 AM" },
                    tipoMovilidad = etMovilidad.text.toString().trim().ifEmpty { "Van Turística" },
                    activo = true
                )
                val dao = ServiceLocator.getSqliteDao(this)
                if (existente == null) dao.insertarTerminal(modelo) else dao.actualizarTerminal(modelo)
                recargarTerminales()
                Toast.makeText(this, "Terminal guardado y disponible para Turistas", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private class TerminalAdapter(
        private val onEdit: (TerminalEmbarque) -> Unit,
        private val onDelete: (TerminalEmbarque) -> Unit
    ) : RecyclerView.Adapter<TerminalAdapter.VH>() {

        private var items: List<TerminalEmbarque> = emptyList()

        fun actualizar(lista: List<TerminalEmbarque>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvNombre: TextView = itemView.findViewById(R.id.tvAdminTerminalNombre)
            val tvCiudad: TextView = itemView.findViewById(R.id.tvAdminTerminalCiudad)
            val tvMovilidad: TextView = itemView.findViewById(R.id.tvAdminTerminalMovilidad)
            val btnEliminar: ImageButton = itemView.findViewById(R.id.btnAdminTerminalEliminar)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_terminal, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.tvNombre.text = item.nombreTerminal
            holder.tvCiudad.text = "Ciudad: ${item.ciudad} • Salida: ${item.horario}"
            holder.tvMovilidad.text = "Flota: ${item.tipoMovilidad}"
            holder.itemView.setOnClickListener { onEdit(item) }
            holder.btnEliminar.setOnClickListener { onDelete(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
