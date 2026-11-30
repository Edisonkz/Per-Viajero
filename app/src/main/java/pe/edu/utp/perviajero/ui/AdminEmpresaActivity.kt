package pe.edu.utp.perviajero.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import pe.edu.utp.perviajero.R
import pe.edu.utp.perviajero.data.model.EmpresaInfo
import pe.edu.utp.perviajero.di.ServiceLocator
import pe.edu.utp.perviajero.util.WindowInsetsHelper

/**
 * Pantalla B2B Exclusiva para Administradores: Gestión de Datos Fiscales y MINCETUR de la Agencia.
 */
class AdminEmpresaActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var etRazonSocial: TextInputEditText
    private lateinit var etRuc: TextInputEditText
    private lateinit var etMincetur: TextInputEditText
    private lateinit var etTelefono: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var btnGuardar: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_empresa)

        toolbar = findViewById(R.id.toolbarAdminEmpresa)
        WindowInsetsHelper.applyToolbarActivityInsets(this, toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        etRazonSocial = findViewById(R.id.etAdminEmpresaRazonSocial)
        etRuc = findViewById(R.id.etAdminEmpresaRuc)
        etMincetur = findViewById(R.id.etAdminEmpresaMincetur)
        etTelefono = findViewById(R.id.etAdminEmpresaTelefono)
        etEmail = findViewById(R.id.etAdminEmpresaEmail)
        btnGuardar = findViewById(R.id.btnAdminGuardarEmpresa)

        val sessionRepo = ServiceLocator.getSessionRepository(this)
        val empresa = sessionRepo.getEmpresaInfo()

        etRazonSocial.setText(empresa.razonSocial)
        etRuc.setText(empresa.ruc)
        etMincetur.setText(empresa.registroMincetur)
        etTelefono.setText(empresa.telefono)
        etEmail.setText(empresa.email)

        btnGuardar.setOnClickListener {
            val razon = etRazonSocial.text.toString().trim()
            val ruc = etRuc.text.toString().trim()
            val mincetur = etMincetur.text.toString().trim()
            val tel = etTelefono.text.toString().trim()
            val email = etEmail.text.toString().trim()

            if (razon.isEmpty() || ruc.isEmpty()) {
                Toast.makeText(this, "Razón Social y RUC son obligatorios", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val nuevaInfo = empresa.copy(
                razonSocial = razon,
                ruc = ruc,
                registroMincetur = if (mincetur.isNotEmpty()) mincetur else empresa.registroMincetur,
                telefono = if (tel.isNotEmpty()) tel else empresa.telefono,
                email = if (email.isNotEmpty()) email else empresa.email
            )
            sessionRepo.guardarEmpresaInfo(nuevaInfo)
            Toast.makeText(this, "Datos fiscales actualizados correctamente", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
