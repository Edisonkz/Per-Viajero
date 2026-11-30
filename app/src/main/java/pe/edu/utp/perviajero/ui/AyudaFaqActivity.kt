package pe.edu.utp.perviajero.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.util.WindowInsetsHelper

/**
 * Pantalla de Centro de Ayuda y Preguntas Frecuentes (FAQ) para el viajero.
 */
class AyudaFaqActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ayuda_faq)

        toolbar = findViewById(R.id.toolbarFaq)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }
    }
}
