package pe.edu.utp.perviajero.ui

import android.os.Bundle
import android.text.InputType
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
import pe.edu.utp.perviajero.data.model.GuiaOficial
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.util.Locale

/**
 * Pantalla B2B Exclusiva para Administradores: Gestión CRUD en SQLite de Guías Oficiales MINCETUR.
 */
class AdminGuiasActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var rvGuias: RecyclerView
    private lateinit var fabAgregarGuia: ExtendedFloatingActionButton
    private lateinit var adapter: GuiaAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_guias)

        toolbar = findViewById(R.id.toolbarAdminGuias)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        rvGuias = findViewById(R.id.rvAdminGuias)
        fabAgregarGuia = findViewById(R.id.btnAdminAgregarGuia)

        adapter = GuiaAdapter(
            onEdit = { guia -> mostrarDialogoGuia(guia) },
            onDelete = { guia -> confirmarEliminar(guia) }
        )
        rvGuias.layoutManager = LinearLayoutManager(this)
        rvGuias.adapter = adapter

        fabAgregarGuia.setOnClickListener { mostrarDialogoGuia(null) }
        recargarGuias()
    }

    private fun recargarGuias() {
        val lista = ServiceLocator.getSqliteDao(this).listarGuias(soloActivos = false)
        toolbar.subtitle = "${lista.size} guías acreditados en SQLite"
        adapter.actualizar(lista)
    }

    private fun confirmarEliminar(guia: GuiaOficial) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Dar de baja Guía Oficial")
            .setMessage("¿Deseas eliminar al guía '${guia.nombre}'?")
            .setPositiveButton("Eliminar") { _, _ ->
                ServiceLocator.getSqliteDao(this).eliminarGuia(guia.id)
                recargarGuias()
                Toast.makeText(this, "Guía eliminado de SQLite", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoGuia(existente: GuiaOficial?) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etNombre = EditText(this).apply {
            hint = "Nombre y Apellidos del Guía *"
            setText(existente?.nombre ?: "")
        }
        val etIdiomas = EditText(this).apply {
            hint = "Idiomas (ej. Español, Inglés, Quechua)"
            setText(existente?.idiomas ?: "Español, Inglés")
        }
        val etTelefono = EditText(this).apply {
            hint = "Teléfono de Contacto"
            inputType = InputType.TYPE_CLASS_PHONE
            setText(existente?.telefono ?: "+51 984 ")
        }
        val etLicencia = EditText(this).apply {
            hint = "Registro / Carné MINCETUR"
            setText(existente?.licenciaMincetur ?: "MINCETUR-2026")
        }
        val etCalif = EditText(this).apply {
            hint = "Calificación (1.0 - 5.0)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(String.format(Locale.US, "%.1f", existente?.calificacion ?: 4.9))
        }

        listOf(etNombre, etIdiomas, etTelefono, etLicencia, etCalif).forEach { layout.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existente == null) "Registrar Guía Oficial (SQLite)" else "Editar Guía Oficial")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val nom = etNombre.text.toString().trim()
                if (nom.isEmpty()) {
                    Toast.makeText(this, "Ingresa el nombre del guía", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val modelo = GuiaOficial(
                    id = existente?.id ?: 0L,
                    nombre = nom,
                    idiomas = etIdiomas.text.toString().trim().ifEmpty { "Español" },
                    telefono = etTelefono.text.toString().trim().ifEmpty { "+51 900000000" },
                    licenciaMincetur = etLicencia.text.toString().trim().ifEmpty { "MINCETUR-2026" },
                    calificacion = etCalif.text.toString().toDoubleOrNull()?.coerceIn(1.0, 5.0) ?: 4.9,
                    activo = true
                )
                val dao = ServiceLocator.getSqliteDao(this)
                if (existente == null) dao.insertarGuia(modelo) else dao.actualizarGuia(modelo)
                recargarGuias()
                Toast.makeText(this, "Guía oficial guardado en SQLite", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private class GuiaAdapter(
        private val onEdit: (GuiaOficial) -> Unit,
        private val onDelete: (GuiaOficial) -> Unit
    ) : RecyclerView.Adapter<GuiaAdapter.VH>() {

        private var items: List<GuiaOficial> = emptyList()

        fun actualizar(lista: List<GuiaOficial>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvNombre: TextView = itemView.findViewById(R.id.tvAdminGuiaNombre)
            val tvIdiomas: TextView = itemView.findViewById(R.id.tvAdminGuiaIdiomas)
            val tvTelefono: TextView = itemView.findViewById(R.id.tvAdminGuiaTelefono)
            val btnEliminar: ImageButton = itemView.findViewById(R.id.btnAdminGuiaEliminar)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_guia, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val guia = items[position]
            holder.tvNombre.text = guia.nombre
            holder.tvIdiomas.text = "Idiomas: ${guia.idiomas} • ${guia.licenciaMincetur}"
            holder.tvTelefono.text = String.format(Locale.US, "Tel: %s • ★ %.1f", guia.telefono, guia.calificacion)
            holder.itemView.setOnClickListener { onEdit(guia) }
            holder.btnEliminar.setOnClickListener { onDelete(guia) }
        }

        override fun getItemCount(): Int = items.size
    }
}
