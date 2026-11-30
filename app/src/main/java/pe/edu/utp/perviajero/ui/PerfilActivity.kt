package pe.edu.utp.perviajero.ui

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.local.PreferencesHelper
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.WindowInsetsHelper

/**
 * Pantalla de Mi Perfil de Viajero con estadísticas en tiempo real y gestión de sesión.
 */
class PerfilActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tvNombre: TextView
    private lateinit var tvCorreo: TextView
    private lateinit var tvRol: TextView
    private lateinit var tvStatReservas: TextView
    private lateinit var tvStatFavoritos: TextView
    private lateinit var btnCerrarSesion: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil)

        toolbar = findViewById(R.id.toolbarPerfil)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        tvNombre = findViewById(R.id.tvPerfilNombre)
        tvCorreo = findViewById(R.id.tvPerfilCorreo)
        tvRol = findViewById(R.id.tvPerfilRol)
        tvStatReservas = findViewById(R.id.tvStatReservas)
        tvStatFavoritos = findViewById(R.id.tvStatFavoritos)
        btnCerrarSesion = findViewById(R.id.btnPerfilCerrarSesion)

        val prefs = PreferencesHelper.getInstance(this)
        val usuario = prefs.getUsuarioActual()
        val correo = usuario?.email ?: "invitado@peruviajero.pe"
        val nombre = usuario?.nombre ?: "Viajero Invitado"
        val rol = usuario?.rol?.name ?: "INVITADO"

        tvNombre.text = nombre
        tvCorreo.text = correo
        tvRol.text = "ROL: $rol"

        try {
            val reservasCount = ServiceLocator.getReservaRepository(this).getReservas().size
            val favoritosCount = ServiceLocator.getFavoritoRepository(this).getFavoritosIds().size
            tvStatReservas.text = reservasCount.toString()
            tvStatFavoritos.text = favoritosCount.toString()
        } catch (_: Exception) {
            tvStatReservas.text = "0"
            tvStatFavoritos.text = "0"
        }

        val loggedIn = prefs.isLoggedIn()
        btnCerrarSesion.text = if (loggedIn) "Cerrar Sesión" else "Iniciar Sesión / Registrarme"
        btnCerrarSesion.setOnClickListener {
            if (loggedIn) {
                prefs.logout()
                Toast.makeText(this, "Sesión cerrada. Ahora navegas como Visitante.", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }
    }
}
