package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.ContactoEmergencia
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.LocationHelper
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.util.Locale

/**
 * Centro SOS Turístico del Perú: líneas oficiales de emergencia, coordenadas GPS en vivo,
 * envío rápido de ubicación y contacto de emergencia persistido en SQLite (contacto_emergencia).
 */
class SosEmergenciaActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tvCoordenadas: TextView
    private lateinit var btnEnviarSos: MaterialButton
    private lateinit var tvContactoInfo: TextView
    private lateinit var btnEditarContacto: MaterialButton
    private lateinit var btnLlamarContacto: MaterialButton

    private var ultimaUbicacion: Pair<Double, Double>? = null
    private lateinit var contactoActual: ContactoEmergencia

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sos_emergencia)

        toolbar = findViewById(R.id.toolbarSos)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        tvCoordenadas = findViewById(R.id.tvSosCoordenadas)
        btnEnviarSos = findViewById(R.id.btnEnviarUbicacionSos)
        tvContactoInfo = findViewById(R.id.tvSosContactoInfo)
        btnEditarContacto = findViewById(R.id.btnSosEditarContacto)
        btnLlamarContacto = findViewById(R.id.btnSosLlamarContacto)

        findViewById<MaterialButton>(R.id.btnSosPoliciaTurismo).setOnClickListener { marcarTelefono("014601060") }
        findViewById<MaterialButton>(R.id.btnSosIperu).setOnClickListener { marcarTelefono("015748000") }
        findViewById<MaterialButton>(R.id.btnSosSamu).setOnClickListener { marcarTelefono("106") }
        findViewById<MaterialButton>(R.id.btnSosBomberos).setOnClickListener { marcarTelefono("116") }

        btnEnviarSos.setOnClickListener { compartirUbicacionSos() }
        btnEditarContacto.setOnClickListener { mostrarDialogoEditarContacto() }
        btnLlamarContacto.setOnClickListener { marcarTelefono(contactoActual.telefono) }

        cargarContacto()
        obtenerGps()
    }

    private fun cargarContacto() {
        contactoActual = ServiceLocator.getSqliteDao(this).obtenerContactoEmergencia()
        tvContactoInfo.text = "${contactoActual.nombre} (${contactoActual.parentesco}) • ${contactoActual.telefono}"
    }

    private fun obtenerGps() {
        ultimaUbicacion = ServiceLocator.getSessionRepository(this).getLastLocation()
        actualizarTextoGps()
        LocationHelper(this).obtainCurrentLocation { loc ->
            if (isFinishing || isDestroyed || loc == null) return@obtainCurrentLocation
            ultimaUbicacion = loc.latitude to loc.longitude
            runOnUiThread { actualizarTextoGps() }
        }
    }

    private fun actualizarTextoGps() {
        val loc = ultimaUbicacion
        tvCoordenadas.text = if (loc != null) {
            String.format(Locale.US, "GPS Activo: %.4f, %.4f", loc.first, loc.second)
        } else {
            "GPS en espera • Activa ubicación para enviar enlace"
        }
    }

    private fun marcarTelefono(numero: String) {
        val clean = numero.replace(Regex("[^0-9+]"), "")
        if (clean.isEmpty()) return
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
        } catch (_: Exception) {
            Toast.makeText(this, "Marca: $clean", Toast.LENGTH_LONG).show()
        }
    }

    private fun compartirUbicacionSos() {
        val loc = ultimaUbicacion
        val mapsLink = if (loc != null) {
            String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", loc.first, loc.second)
        } else {
            "(GPS no disponible en este instante)"
        }
        val mensaje = "🚨 ALERTA SOS — PerúViajero\n" +
            "Para: ${contactoActual.nombre} (${contactoActual.telefono})\n" +
            "${contactoActual.mensajeSos}\n" +
            "Ubicación: $mapsLink"

        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, mensaje)
                },
                "Enviar alerta SOS con ubicación"
            )
        )
    }

    private fun mostrarDialogoEditarContacto() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 20, 44, 12)
        }
        val etNombre = EditText(this).apply {
            hint = "Nombre del contacto *"
            setText(contactoActual.nombre)
        }
        val etTel = EditText(this).apply {
            hint = "Teléfono / Celular *"
            inputType = InputType.TYPE_CLASS_PHONE
            setText(contactoActual.telefono)
        }
        val etParentesco = EditText(this).apply {
            hint = "Parentesco (Familiar, Amigo, Guía)"
            setText(contactoActual.parentesco)
        }
        listOf(etNombre, etTel, etParentesco).forEach { layout.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle("Contacto de Emergencia (SQLite)")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val nom = etNombre.text.toString().trim()
                val tel = etTel.text.toString().trim()
                if (nom.isEmpty() || tel.isEmpty()) {
                    Toast.makeText(this, "Ingresa nombre y teléfono", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                ServiceLocator.getSqliteDao(this).guardarContactoEmergencia(
                    contactoActual.copy(
                        nombre = nom,
                        telefono = tel,
                        parentesco = etParentesco.text.toString().trim().ifEmpty { "Familiar" }
                    )
                )
                cargarContacto()
                Toast.makeText(this, "Contacto guardado en SQLite", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
