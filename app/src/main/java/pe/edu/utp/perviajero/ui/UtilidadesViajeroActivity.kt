package pe.edu.utp.perviajero.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.domain.ViajeroUtilitiesCalculator
import pe.edu.utp.perviajero.util.WindowInsetsHelper
import java.util.Locale

/**
 * Pantalla de Utilidades del Viajero: Conversor de Moneda PEN <-> USD <-> EUR,
 * Guía de Altitud/Soroche integrada con Mochila SQLite y Frases Útiles en Quechua.
 */
class UtilidadesViajeroActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var etMontoSoles: EditText
    private lateinit var tvUsd: TextView
    private lateinit var tvEur: TextView
    private lateinit var layoutAltitudesVisual: LinearLayout
    private lateinit var btnCargarKitSierra: MaterialButton
    private lateinit var layoutQuechua: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_utilidades_viajero)

        toolbar = findViewById(R.id.toolbarUtilidades)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        etMontoSoles = findViewById(R.id.etUtilMontoSoles)
        tvUsd = findViewById(R.id.tvUtilUsd)
        tvEur = findViewById(R.id.tvUtilEur)
        layoutAltitudesVisual = findViewById(R.id.layoutUtilAltitudesVisual)
        btnCargarKitSierra = findViewById(R.id.btnUtilCargarKitSierra)
        layoutQuechua = findViewById(R.id.layoutFrasesQuechua)

        etMontoSoles.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                actualizarConversion()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        actualizarConversion()

        val densityAlt = resources.displayMetrics.density
        layoutAltitudesVisual.removeAllViews()
        for (info in ViajeroUtilitiesCalculator.catalogoAltitudes()) {
            val riskColor = ContextCompat.getColor(
                this,
                when (info.riesgoSoroche) {
                    "Alto" -> R.color.colorAccent
                    "Moderado" -> R.color.colorStar
                    else -> R.color.colorPrimary
                }
            )
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_pill_soft)
                setPadding((12 * densityAlt).toInt(), (10 * densityAlt).toInt(), (12 * densityAlt).toInt(), (10 * densityAlt).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (8 * densityAlt).toInt() }
            }
            val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val tvCity = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = "${info.ciudad} (${info.altitudMetros} m)"
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@UtilidadesViajeroActivity, R.color.colorTextPrimary))
            }
            val tvRisk = TextView(this).apply {
                text = "Riesgo ${info.riesgoSoroche}"
                textSize = 11f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(riskColor)
            }
            header.addView(tvCity)
            header.addView(tvRisk)

            val meter = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (7 * densityAlt).toInt()
                ).apply {
                    topMargin = (5 * densityAlt).toInt()
                    bottomMargin = (4 * densityAlt).toInt()
                }
                max = 4500
                progress = info.altitudMetros.coerceIn(0, 4500)
                progressTintList = android.content.res.ColorStateList.valueOf(riskColor)
            }
            val tvTip = TextView(this).apply {
                text = info.consejo
                textSize = 11.5f
                setTextColor(ContextCompat.getColor(this@UtilidadesViajeroActivity, R.color.colorTextSecondary))
            }
            card.addView(header)
            card.addView(meter)
            card.addView(tvTip)
            layoutAltitudesVisual.addView(card)
        }

        btnCargarKitSierra.setOnClickListener {
            val n = ServiceLocator.getSqliteDao(this).insertarKitSugeridoPorRegion("Sierra / Frío")
            val msg = if (n > 0) "Se agregaron $n ítems de altura a tu Mochila SQLite" else "El kit Sierra ya estaba cargado en tu Mochila"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        val density = resources.displayMetrics.density
        for (frase in ViajeroUtilitiesCalculator.frasesQuechua()) {
            val tv = TextView(this).apply {
                text = "• ${frase.quechua}  (${frase.pronunciacion})\n   Significado: ${frase.espanol}"
                textSize = 13f
                setTextColor(ContextCompat.getColor(this@UtilidadesViajeroActivity, R.color.colorTextPrimary))
                setBackgroundResource(R.drawable.bg_pill_soft)
                setPadding((14 * density).toInt(), (10 * density).toInt(), (14 * density).toInt(), (10 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (8 * density).toInt() }
                setOnClickListener {
                    val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Quechua", "${frase.quechua} (${frase.espanol})"))
                    Toast.makeText(this@UtilidadesViajeroActivity, "Copiado: ${frase.quechua}", Toast.LENGTH_SHORT).show()
                }
            }
            layoutQuechua.addView(tv)
        }
    }

    private fun actualizarConversion() {
        val monto = etMontoSoles.text.toString().toDoubleOrNull() ?: 0.0
        val conv = ViajeroUtilitiesCalculator.convertirDesdeSoles(monto)
        tvUsd.text = String.format(Locale.US, "USD $ %.2f", conv.dolares)
        tvEur.text = String.format(Locale.US, "EUR € %.2f", conv.euros)
    }
}
