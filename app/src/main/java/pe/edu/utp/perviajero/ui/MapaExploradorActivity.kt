package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.Destino
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.GeoMath
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.util.Locale

/**
 * Mapa Explorador Nacional (OSMDroid): muestra todos los destinos del Perú como pines interactivos
 * filtrables por categoría, con tarjeta flotante inferior de acceso rápido al detalle.
 */
class MapaExploradorActivity : AppCompatActivity() {

    companion object {
        private val CATEGORIAS = listOf("Todos", "Arqueología", "Naturaleza", "Aventura", "Cultura", "Playa")
    }

    private lateinit var toolbar: MaterialToolbar
    private lateinit var chipGroup: ChipGroup
    private lateinit var mapView: MapView
    private lateinit var cardPreview: View
    private lateinit var ivFoto: ImageView
    private lateinit var tvNombre: TextView
    private lateinit var tvMeta: TextView
    private lateinit var btnVer: MaterialButton

    private var todosDestinos: List<Destino> = emptyList()
    private var categoriaActual: String = "Todos"
    private var destinoSeleccionado: Destino? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_mapa_explorador)

        toolbar = findViewById(R.id.toolbarMapaExplorador)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        chipGroup = findViewById(R.id.chipGroupMapaExplCat)
        mapView = findViewById(R.id.mapViewExploradorPeru)
        cardPreview = findViewById(R.id.cardMapaDestinoPreview)
        ivFoto = findViewById(R.id.ivMapaPreviewFoto)
        tvNombre = findViewById(R.id.tvMapaPreviewNombre)
        tvMeta = findViewById(R.id.tvMapaPreviewMeta)
        btnVer = findViewById(R.id.btnMapaPreviewVer)

        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.controller.setZoom(5.8)
        mapView.controller.setCenter(GeoPoint(-9.8, -75.0)) // Centro del Perú

        todosDestinos = ServiceLocator.getDestinoRepository(this).obtenerDestinosEnCache()
        configurarChips()
        pintarPines()

        btnVer.setOnClickListener {
            val dest = destinoSeleccionado ?: return@setOnClickListener
            startActivity(Intent(this, DetalleDestinoActivity::class.java).apply {
                putExtra(DetalleDestinoActivity.EXTRA_DESTINO, dest)
            })
        }
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        mapView.onPause()
        super.onPause()
    }

    private fun configurarChips() {
        chipGroup.removeAllViews()
        for (cat in CATEGORIAS) {
            val chip = Chip(this).apply {
                id = View.generateViewId()
                text = cat
                isCheckable = true
                isChecked = cat == categoriaActual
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
            categoriaActual = group.findViewById<Chip>(id)?.text?.toString() ?: "Todos"
            pintarPines()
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

    private fun pintarPines() {
        mapView.overlays.clear()
        val filtrados = todosDestinos.filter { d ->
            d.latitud != null && d.longitud != null &&
                (categoriaActual == "Todos" || d.categoria.equals(categoriaActual, ignoreCase = true))
        }

        for (dest in filtrados) {
            val lat = dest.latitud ?: continue
            val lng = dest.longitud ?: continue
            val marker = Marker(mapView).apply {
                position = GeoPoint(lat, lng)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = dest.nombre
                snippet = "${dest.departamento} • ${dest.calificacion} ★"
                setOnMarkerClickListener { _, _ ->
                    mostrarPreview(dest)
                    mapView.controller.animateTo(GeoPoint(lat, lng))
                    true
                }
            }
            mapView.overlays.add(marker)
        }
        mapView.invalidate()

        filtrados.firstOrNull()?.let { mostrarPreview(it) } ?: run {
            cardPreview.visibility = View.GONE
        }
    }

    private fun mostrarPreview(dest: Destino) {
        destinoSeleccionado = dest
        cardPreview.visibility = View.VISIBLE
        tvNombre.text = dest.nombre
        val origin = ServiceLocator.getSessionRepository(this).getLastLocation()
        val distStr = if (origin != null && dest.latitud != null && dest.longitud != null) {
            val km = GeoMath.haversineDistanceKm(origin.first, origin.second, dest.latitud, dest.longitud)
            " • A ${GeoMath.formatDistance(km)}"
        } else ""
        tvMeta.text = String.format(Locale.US, "%s • %s • %.1f ★%s", dest.departamento, dest.categoria, dest.calificacion, distStr)

        val model: Any = when {
            dest.imageUrl.isBlank() -> R.drawable.bg_destino_placeholder
            dest.imageUrl.startsWith("http") -> dest.imageUrl
            else -> Uri.parse(dest.imageUrl)
        }
        Glide.with(this)
            .load(model)
            .centerCrop()
            .placeholder(R.drawable.bg_destino_placeholder)
            .error(R.drawable.bg_destino_placeholder)
            .into(ivFoto)
    }
}
