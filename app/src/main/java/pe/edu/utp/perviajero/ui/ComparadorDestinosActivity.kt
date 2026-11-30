package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.Destino
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.domain.ViajeroUtilitiesCalculator
import pe.edu.utp.perviajero.util.CotizadorCalculator
import pe.edu.utp.perviajero.util.GeoMath
import pe.edu.utp.perviajero.util.RegionPeruHelper
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.util.Locale

/**
 * Comparador de Destinos lado a lado para Visitantes y Turistas.
 */
class ComparadorDestinosActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var spA: Spinner
    private lateinit var spB: Spinner
    private lateinit var ivA: ImageView
    private lateinit var ivB: ImageView
    private lateinit var layoutFilas: LinearLayout
    private lateinit var btnVerA: MaterialButton
    private lateinit var btnVerB: MaterialButton

    private var destinos: List<Destino> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comparador_destinos)

        toolbar = findViewById(R.id.toolbarComparador)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        spA = findViewById(R.id.spCompDestinoA)
        spB = findViewById(R.id.spCompDestinoB)
        ivA = findViewById(R.id.ivCompFotoA)
        ivB = findViewById(R.id.ivCompFotoB)
        layoutFilas = findViewById(R.id.layoutFilasComparacion)
        btnVerA = findViewById(R.id.btnCompVerA)
        btnVerB = findViewById(R.id.btnCompVerB)

        destinos = ServiceLocator.getDestinoRepository(this).obtenerDestinosEnCache()
        if (destinos.size < 2) {
            Toast.makeText(this, "Carga primero el catálogo de destinos en Explorar", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val nombres = destinos.map { it.nombre }
        spA.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, nombres)
        spB.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, nombres)
        spA.setSelection(0)
        spB.setSelection(1)

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                renderComparacion()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        spA.onItemSelectedListener = listener
        spB.onItemSelectedListener = listener

        btnVerA.setOnClickListener { abrirDestino(destinos[spA.selectedItemPosition]) }
        btnVerB.setOnClickListener { abrirDestino(destinos[spB.selectedItemPosition]) }

        renderComparacion()
    }

    private fun abrirDestino(dest: Destino) {
        startActivity(Intent(this, DetalleDestinoActivity::class.java).apply {
            putExtra(DetalleDestinoActivity.EXTRA_DESTINO, dest)
        })
    }

    private fun renderComparacion() {
        val a = destinos[spA.selectedItemPosition]
        val b = destinos[spB.selectedItemPosition]

        cargarFoto(a.imageUrl, ivA)
        cargarFoto(b.imageUrl, ivB)
        btnVerA.text = "Ver ${a.nombre.take(14)}"
        btnVerB.text = "Ver ${b.nombre.take(14)}"

        val origin = ServiceLocator.getSessionRepository(this).getLastLocation()
        fun dist(d: Destino): String {
            return if (origin != null && d.latitud != null && d.longitud != null) {
                GeoMath.formatDistance(GeoMath.haversineDistanceKm(origin.first, origin.second, d.latitud, d.longitud))
            } else "Activa GPS"
        }

        val altA = ViajeroUtilitiesCalculator.estimarAltitudPorDepartamento(a.departamento)
        val altB = ViajeroUtilitiesCalculator.estimarAltitudPorDepartamento(b.departamento)
        val precioBase = String.format(Locale.US, "S/ %.0f / pers", CotizadorCalculator.PRECIO_BASE_POR_PERSONA)

        layoutFilas.removeAllViews()
        val filas = listOf(
            Triple("Región", "${RegionPeruHelper.resolveProvincia(a)}, ${a.departamento}", "${RegionPeruHelper.resolveProvincia(b)}, ${b.departamento}"),
            Triple("Categoría", a.categoria, b.categoria),
            Triple("Calificación", "${a.calificacion} ★", "${b.calificacion} ★"),
            Triple("Precio Base", precioBase, precioBase),
            Triple("Distancia GPS", dist(a), dist(b)),
            Triple("Altitud aprox.", "$altA m (${ViajeroUtilitiesCalculator.clasificarRiesgoSoroche(altA)})", "$altB m (${ViajeroUtilitiesCalculator.clasificarRiesgoSoroche(altB)})")
        )

        val density = resources.displayMetrics.density
        for ((titulo, valA, valB) in filas) {
            val tvLabel = TextView(this).apply {
                text = titulo.uppercase(Locale.US)
                textSize = 10.5f
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(this@ComparadorDestinosActivity, R.color.colorPrimary))
                setPadding(0, (8 * density).toInt(), 0, (2 * density).toInt())
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 0, 0, (10 * density).toInt())
            }
            val tvA = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = valA
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(this@ComparadorDestinosActivity, R.color.colorTextPrimary))
            }
            val tvB = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = valB
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(this@ComparadorDestinosActivity, R.color.colorTextPrimary))
            }
            row.addView(tvA)
            row.addView(tvB)
            layoutFilas.addView(tvLabel)
            layoutFilas.addView(row)
        }
    }

    private fun cargarFoto(url: String, iv: ImageView) {
        val model: Any = when {
            url.isBlank() -> R.drawable.bg_destino_placeholder
            url.startsWith("http") -> url
            else -> Uri.parse(url)
        }
        Glide.with(this)
            .load(model)
            .centerCrop()
            .placeholder(R.drawable.bg_destino_placeholder)
            .error(R.drawable.bg_destino_placeholder)
            .into(iv)
    }
}
