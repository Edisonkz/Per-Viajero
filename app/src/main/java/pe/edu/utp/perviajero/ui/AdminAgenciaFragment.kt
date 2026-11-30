package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.NotificationHelper

/**
 * Hub Operativo de Agencia exclusivo del Administrador (pestaña central "Agencia").
 * Centraliza los módulos independientes de operación, flota y finanzas sin saturar el Dashboard Ejecutivo.
 */
class AdminAgenciaFragment : Fragment() {

    private lateinit var tvRazonSocial: TextView
    private lateinit var tvRuc: TextView
    private lateinit var tvDireccion: TextView
    private lateinit var tvTerminalesSub: TextView
    private lateinit var tvGuiasSub: TextView
    private lateinit var tvCuponesSub: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_admin_agencia, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvRazonSocial = view.findViewById(R.id.tvAgenciaRazonSocial)
        tvRuc = view.findViewById(R.id.tvAgenciaRuc)
        tvDireccion = view.findViewById(R.id.tvAgenciaDireccion)
        tvTerminalesSub = view.findViewById(R.id.tvAgenciaTerminalesSub)
        tvGuiasSub = view.findViewById(R.id.tvAgenciaGuiasSub)
        tvCuponesSub = view.findViewById(R.id.tvAgenciaCuponesSub)

        view.findViewById<MaterialButton>(R.id.btnAgenciaEditarFiscal).setOnClickListener {
            startActivity(Intent(requireContext(), AdminEmpresaActivity::class.java))
        }
        view.findViewById<View>(R.id.cardAgenciaAlertas).setOnClickListener {
            startActivity(Intent(requireContext(), AdminAlertasReservasActivity::class.java))
        }
        view.findViewById<View>(R.id.cardAgenciaTerminales).setOnClickListener {
            startActivity(Intent(requireContext(), AdminTerminalesActivity::class.java))
        }
        view.findViewById<View>(R.id.cardAgenciaGuias).setOnClickListener {
            startActivity(Intent(requireContext(), AdminGuiasActivity::class.java))
        }
        view.findViewById<View>(R.id.cardAgenciaPush).setOnClickListener {
            mostrarDialogoEmitirPush()
        }
        view.findViewById<View>(R.id.cardAgenciaReportes).setOnClickListener {
            startActivity(Intent(requireContext(), AdminReportesActivity::class.java))
        }
        view.findViewById<View>(R.id.cardAgenciaCupones).setOnClickListener {
            startActivity(Intent(requireContext(), AdminCuponesActivity::class.java))
        }

        cargarResumenAgencia()
    }

    override fun onResume() {
        super.onResume()
        cargarResumenAgencia()
    }

    private fun cargarResumenAgencia() {
        val ctx = requireContext()
        val empresa = ServiceLocator.getSessionRepository(ctx).getEmpresaInfo()
        val sqlite = ServiceLocator.getSqliteDao(ctx).obtenerResumenDiagnostico()

        tvRazonSocial.text = empresa.razonSocial
        tvRuc.text = "RUC: ${empresa.ruc} • Reg. ${empresa.registroMincetur}"
        tvDireccion.text = empresa.direccion

        tvTerminalesSub.text = "${sqlite.totalTerminales} terminales registrados en SQLite • Horarios SUTRAN"
        tvGuiasSub.text = "${sqlite.totalGuias} guías oficiales registrados en SQLite • Idiomas y rutas"
        tvCuponesSub.text = "${sqlite.totalCupones} cupones promocionales configurados en SQLite"
    }

    private fun mostrarDialogoEmitirPush() {
        val ctx = requireContext()
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 12)
        }
        val tilTitulo = TextInputLayout(ctx).apply { hint = "Título de la Alerta Turística" }
        val etTitulo = TextInputEditText(ctx).apply { setText("Aviso Operativo PerúViajero") }
        tilTitulo.addView(etTitulo)

        val tilMsg = TextInputLayout(ctx).apply { hint = "Mensaje para todos los viajeros" }
        val etMsg = TextInputEditText(ctx).apply {
            setText("Confirmamos salidas puntuales desde Terminal Wanchaq con 20% de descuento en tours de temporada.")
        }
        tilMsg.addView(etMsg)

        container.addView(tilTitulo)
        container.addView(tilMsg)

        MaterialAlertDialogBuilder(ctx)
            .setTitle("Emitir Alerta Push a Turistas")
            .setView(container)
            .setPositiveButton("Enviar Ahora") { _, _ ->
                val titulo = etTitulo.text?.toString()?.trim().orEmpty().ifEmpty { "Aviso PerúViajero" }
                val msg = etMsg.text?.toString()?.trim().orEmpty().ifEmpty { "Consulta las novedades de la agencia." }
                NotificationHelper.mostrarNotificacionPush(
                    context = ctx,
                    titulo = titulo,
                    cuerpo = msg,
                    tipo = "aviso",
                    region = "Perú",
                    url = ""
                )
                Toast.makeText(ctx, "Alerta push emitida y registrada en la bandeja", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
