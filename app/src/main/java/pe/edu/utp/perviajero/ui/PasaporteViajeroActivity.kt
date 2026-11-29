package pe.edu.utp.perviajero.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.CuponAgencia
import pe.edu.utp.perviajero.data.model.RolUsuario
import pe.edu.utp.perviajero.data.model.SelloPasaporte
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.ViajeroFileExporter
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla de Pasaporte Digital del Perú (Gamificación por Regiones) y Cupones de Agencia.
 * Persistencia completa en SQLite (tablas pasaporte_sellos y cupones_agencia — Semanas 16 y 17).
 */
class PasaporteViajeroActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tvNivel: TextView
    private lateinit var tvResumen: TextView
    private lateinit var pbNivel: ProgressBar
    private lateinit var rvSellos: RecyclerView
    private lateinit var btnCrearCuponAdmin: MaterialButton
    private lateinit var rvCupones: RecyclerView

    private lateinit var selloAdapter: SelloAdapter
    private lateinit var cuponAdapter: CuponAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pasaporte_viajero)

        toolbar = findViewById(R.id.toolbarPasaporte)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        tvNivel = findViewById(R.id.tvPasaporteNivel)
        tvResumen = findViewById(R.id.tvPasaporteResumen)
        pbNivel = findViewById(R.id.pbPasaporteNivel)
        rvSellos = findViewById(R.id.rvSellosPasaporte)
        btnCrearCuponAdmin = findViewById(R.id.btnCrearCuponAdmin)
        rvCupones = findViewById(R.id.rvCuponesAgencia)

        selloAdapter = SelloAdapter { sello -> mostrarDialogoSello(sello) }
        rvSellos.layoutManager = GridLayoutManager(this, 2)
        rvSellos.adapter = selloAdapter

        cuponAdapter = CuponAdapter { cupon -> copiarCupon(cupon) }
        rvCupones.layoutManager = LinearLayoutManager(this)
        rvCupones.adapter = cuponAdapter

        val sessionRepo = ServiceLocator.getSessionRepository(this)
        val isAdmin = sessionRepo.isLoggedIn() && sessionRepo.getRolActual() == RolUsuario.ADMIN
        btnCrearCuponAdmin.visibility = if (isAdmin) View.VISIBLE else View.GONE
        btnCrearCuponAdmin.setOnClickListener { mostrarDialogoNuevoCupon() }

        recargarTodo()
    }

    private fun recargarTodo() {
        val dao = ServiceLocator.getSqliteDao(this)
        val sellos = dao.listarSellos()
        val desbloqueados = sellos.count { it.desbloqueado }
        val pct = if (sellos.isEmpty()) 0 else (desbloqueados * 100) / sellos.size
        val (nombreNivel, numNivel) = ViajeroFileExporter.calcularNivelPasaporte(desbloqueados)

        tvNivel.text = "Nivel $numNivel • $nombreNivel"
        tvResumen.text = "$desbloqueados de ${sellos.size} regiones selladas en SQLite • ¡Sigue explorando el Perú!"
        pbNivel.progress = pct

        selloAdapter.actualizar(sellos)
        cuponAdapter.actualizar(dao.listarCupones(soloActivos = true))
    }

    private fun mostrarDialogoSello(sello: SelloPasaporte) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etRecuerdo = EditText(this).apply {
            hint = "Nota o recuerdo de tu visita a ${sello.region}"
            minLines = 2
            setText(sello.notaRecuerdo)
        }
        val etCantidad = EditText(this).apply {
            hint = "Cantidad de destinos visitados en ${sello.region}"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(sello.destinosVisitados.coerceAtLeast(1).toString())
        }
        layout.addView(etRecuerdo)
        layout.addView(etCantidad)

        MaterialAlertDialogBuilder(this)
            .setTitle("${sello.region} — Sello del Pasaporte")
            .setMessage(sello.lema)
            .setView(layout)
            .setPositiveButton(if (sello.desbloqueado) "Actualizar Sello" else "Sellar Región") { _, _ ->
                val fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                val cant = etCantidad.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 1
                ServiceLocator.getSqliteDao(this).actualizarSello(
                    id = sello.id,
                    desbloqueado = true,
                    fechaVisita = fecha,
                    destinosVisitados = cant,
                    notaRecuerdo = etRecuerdo.text.toString().trim()
                )
                recargarTodo()
                Toast.makeText(this, "¡Región ${sello.region} sellada en tu Pasaporte!", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton(if (sello.desbloqueado) "Quitar sello" else "Cancelar") { _, _ ->
                if (sello.desbloqueado) {
                    ServiceLocator.getSqliteDao(this).actualizarSello(sello.id, false, "", 0, "")
                    recargarTodo()
                }
            }
            .show()
    }

    private fun mostrarDialogoNuevoCupon() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etCodigo = EditText(this).apply { hint = "Código (ej. FIESTAS25) *" }
        val etTitulo = EditText(this).apply { hint = "Descripción del beneficio *" }
        val etDesc = EditText(this).apply {
            hint = "Descuento % (5 - 70) *"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val etRegion = EditText(this).apply {
            hint = "Región aplicable (ej. Todo el Perú, Cusco)"
            setText("Todo el Perú")
        }
        listOf(etCodigo, etTitulo, etDesc, etRegion).forEach { layout.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle("Crear Cupón Promocional (SQLite)")
            .setView(layout)
            .setPositiveButton("Publicar") { _, _ ->
                val cod = etCodigo.text.toString().trim().uppercase()
                val tit = etTitulo.text.toString().trim()
                val pct = etDesc.text.toString().toIntOrNull()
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
                        fechaVencimiento = "31/12/2026"
                    )
                )
                recargarTodo()
                Toast.makeText(this, "Cupón $cod guardado en SQLite", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun copiarCupon(cupon: CuponAgencia) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Cupón PerúViajero", cupon.codigo))
        Toast.makeText(this, "Código ${cupon.codigo} (${cupon.descuentoPorcentaje}% OFF) copiado", Toast.LENGTH_SHORT).show()
    }

    private class SelloAdapter(
        private val onClick: (SelloPasaporte) -> Unit
    ) : RecyclerView.Adapter<SelloAdapter.VH>() {

        private var items: List<SelloPasaporte> = emptyList()

        fun actualizar(lista: List<SelloPasaporte>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val card: MaterialCardView = v.findViewById(R.id.cardSelloRegion)
            val tvEstado: TextView = v.findViewById(R.id.tvSelloEstadoBadge)
            val tvRegion: TextView = v.findViewById(R.id.tvSelloRegion)
            val tvLema: TextView = v.findViewById(R.id.tvSelloLema)
            val tvFecha: TextView = v.findViewById(R.id.tvSelloFecha)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_sello_pasaporte, parent, false))
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val s = items[position]
            val ctx = holder.itemView.context
            holder.tvRegion.text = s.region
            holder.tvLema.text = s.lema
            if (s.desbloqueado) {
                holder.tvEstado.text = "✓ SELLADO"
                holder.tvEstado.setTextColor(ContextCompat.getColor(ctx, R.color.colorPrimary))
                holder.tvFecha.text = if (s.fechaVisita.isNotBlank()) "Visita: ${s.fechaVisita}" else "Visitado"
                holder.card.strokeColor = ContextCompat.getColor(ctx, R.color.colorPrimary)
                holder.card.alpha = 1f
            } else {
                holder.tvEstado.text = "POR EXPLORAR"
                holder.tvEstado.setTextColor(ContextCompat.getColor(ctx, R.color.colorTextSecondary))
                holder.tvFecha.text = "Toca para sellar"
                holder.card.strokeColor = 0x22000000
                holder.card.alpha = 0.78f
            }
            holder.itemView.setOnClickListener { onClick(s) }
        }

        override fun getItemCount(): Int = items.size
    }

    private class CuponAdapter(
        private val onCopy: (CuponAgencia) -> Unit
    ) : RecyclerView.Adapter<CuponAdapter.VH>() {

        private var items: List<CuponAgencia> = emptyList()

        fun actualizar(lista: List<CuponAgencia>) {
            items = lista
            notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvPct: TextView = v.findViewById(R.id.tvCuponPorcentaje)
            val tvCod: TextView = v.findViewById(R.id.tvCuponCodigo)
            val tvTit: TextView = v.findViewById(R.id.tvCuponTitulo)
            val tvMeta: TextView = v.findViewById(R.id.tvCuponMeta)
            val btnCopiar: MaterialButton = v.findViewById(R.id.btnCopiarCupon)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(LayoutInflater.from(parent.context).inflate(R.layout.item_cupon_agencia, parent, false))
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val c = items[position]
            holder.tvPct.text = "${c.descuentoPorcentaje}%"
            holder.tvCod.text = c.codigo
            holder.tvTit.text = c.titulo
            holder.tvMeta.text = "Aplica: ${c.regionAplica} • Vence: ${c.fechaVencimiento}"
            holder.btnCopiar.setOnClickListener { onCopy(c) }
        }

        override fun getItemCount(): Int = items.size
    }
}
