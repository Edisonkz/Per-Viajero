package pe.edu.utp.perviajero.ui

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.switchmaterial.SwitchMaterial
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.CuponAgencia
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.WindowInsetsHelper

/**
 * Gestor Completo de Cupones y Campañas Promocionales para el Administrador (SQLite cupones_agencia).
 */
class AdminCuponesActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tvResumen: TextView
    private lateinit var rvCupones: RecyclerView
    private lateinit var fabNuevo: ExtendedFloatingActionButton
    private lateinit var adapter: AdminCuponAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_cupones)

        toolbar = findViewById(R.id.toolbarAdminCupones)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        tvResumen = findViewById(R.id.tvAdminCuponesResumen)
        rvCupones = findViewById(R.id.rvAdminCupones)
        fabNuevo = findViewById(R.id.fabAdminNuevoCupon)

        adapter = AdminCuponAdapter(
            onToggle = { cupon, activo ->
                ServiceLocator.getSqliteDao(this).toggleCuponActivo(cupon.id, activo)
                recargar()
            },
            onDelete = { cupon ->
                MaterialAlertDialogBuilder(this)
                    .setTitle("Eliminar cupón")
                    .setMessage("¿Eliminar permanentemente el cupón ${cupon.codigo}?")
                    .setPositiveButton("Eliminar") { _, _ ->
                        ServiceLocator.getSqliteDao(this).eliminarCupon(cupon.id)
                        recargar()
                        Toast.makeText(this, "Cupón ${cupon.codigo} eliminado", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        )
        rvCupones.layoutManager = LinearLayoutManager(this)
        rvCupones.adapter = adapter

        fabNuevo.setOnClickListener { mostrarDialogoNuevoCupon() }
        recargar()
    }

    private fun recargar() {
        val lista = ServiceLocator.getSqliteDao(this).listarCupones(soloActivos = false)
        val activos = lista.count { it.activo }
        val pausados = lista.size - activos
        tvResumen.text = "$activos cupones activos • $pausados pausados • SQLite cupones_agencia"
        adapter.actualizar(lista)
    }

    private fun mostrarDialogoNuevoCupon() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etCod = EditText(this).apply { hint = "Código promocional * (ej. ANDES25)" }
        val etTit = EditText(this).apply { hint = "Descripción del beneficio *" }
        val etPct = EditText(this).apply {
            hint = "Porcentaje de descuento (5 - 70) *"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val etRegion = EditText(this).apply {
            hint = "Región (Todo el Perú, Cusco, Costa, Sierra, Selva)"
            setText("Todo el Perú")
        }
        val etVence = EditText(this).apply {
            hint = "Fecha vencimiento (ej. 31/12/2026)"
            setText("31/12/2026")
        }
        listOf(etCod, etTit, etPct, etRegion, etVence).forEach { layout.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle("Crear Cupón Promocional (SQLite)")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val cod = etCod.text.toString().trim().uppercase()
                val tit = etTit.text.toString().trim()
                val pct = etPct.text.toString().toIntOrNull()
                if (cod.isEmpty() || tit.isEmpty() || pct == null) {
                    Toast.makeText(this, "Completa código, descripción y porcentaje", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                ServiceLocator.getSqliteDao(this).insertarCupon(
                    CuponAgencia(
                        codigo = cod,
                        titulo = tit,
                        descuentoPorcentaje = pct,
                        regionAplica = etRegion.text.toString().trim().ifEmpty { "Todo el Perú" },
                        activo = true,
                        fechaVencimiento = etVence.text.toString().trim().ifEmpty { "31/12/2026" }
                    )
                )
                recargar()
                Toast.makeText(this, "Cupón $cod activado en SQLite", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private class AdminCuponAdapter(
        private val onToggle: (CuponAgencia, Boolean) -> Unit,
        private val onDelete: (CuponAgencia) -> Unit
    ) : RecyclerView.Adapter<AdminCuponAdapter.VH>() {

        private var items: List<CuponAgencia> = emptyList()

        fun actualizar(lista: List<CuponAgencia>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvPct: TextView = v.findViewById(R.id.tvAdminCuponPct)
            val tvCod: TextView = v.findViewById(R.id.tvAdminCuponCodigo)
            val tvTit: TextView = v.findViewById(R.id.tvAdminCuponTitulo)
            val tvMeta: TextView = v.findViewById(R.id.tvAdminCuponMeta)
            val swActivo: SwitchMaterial = v.findViewById(R.id.swAdminCuponActivo)
            val btnEliminar: View = v.findViewById(R.id.btnAdminCuponEliminar)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_admin_cupon, parent, false))
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val c = items[position]
            holder.tvPct.text = "${c.descuentoPorcentaje}%"
            holder.tvCod.text = c.codigo
            holder.tvTit.text = c.titulo
            holder.tvMeta.text = "${c.regionAplica} • Vence: ${c.fechaVencimiento}"
            holder.itemView.alpha = if (c.activo) 1f else 0.6f
            holder.swActivo.setOnCheckedChangeListener(null)
            holder.swActivo.isChecked = c.activo
            holder.swActivo.setOnCheckedChangeListener { _, isChecked -> onToggle(c, isChecked) }
            holder.btnEliminar.setOnClickListener { onDelete(c) }
        }

        override fun getItemCount(): Int = items.size
    }
}
