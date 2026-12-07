package com.example.fruteria

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider

class PerfilUsuarioActivity : ComponentActivity() {

    private lateinit var viewModel: PerfilUsuarioViewModel

    private lateinit var textoNombre: TextView
    private lateinit var textoDescripcion: TextView
    private lateinit var btnEnviarMensaje: Button
    private lateinit var btnVolver: Button
    private lateinit var cargando: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil_usuario)

        viewModel = ViewModelProvider(this)[PerfilUsuarioViewModel::class.java]

        textoNombre = findViewById(R.id.textoNombrePerfilOtroUsuario)
        textoDescripcion = findViewById(R.id.textoDescripcionPerfilOtroUsuario)
        btnEnviarMensaje = findViewById(R.id.btnEnviarMensaje)
        btnVolver = findViewById(R.id.btnVolverPerfilOtroUsuario)
        cargando = findViewById(R.id.cargandoPerfilOtroUsuario)

        // Botón Enviar mensaje permanece desactivado
        btnEnviarMensaje.isEnabled = false
        btnEnviarMensaje.setOnClickListener {
            Toast.makeText(this, "El chat se implementará en el próximo bloque.", Toast.LENGTH_SHORT).show()
        }

        btnVolver.setOnClickListener {
            finish()
        }

        observarViewModel()

        val userId = intent.getStringExtra("USER_ID_EXTRA") ?: ""
        viewModel.cargarPerfilUsuario(userId)
    }

    private fun observarViewModel() {
        viewModel.usuario.observe(this) { usuario ->
            if (usuario != null) {
                textoNombre.text = if (usuario.nombre.isNotEmpty()) usuario.nombre else "Usuario sin nombre"
                textoDescripcion.text = if (usuario.descripcion.isNotEmpty()) usuario.descripcion else "Sin descripción"
            }
        }

        viewModel.cargando.observe(this) { esCargando ->
            cargando.visibility = if (esCargando) View.VISIBLE else View.GONE
        }

        viewModel.mensajeError.observe(this) { error ->
            if (!error.isNullOrEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                viewModel.limpiarMensajeError()
            }
        }
    }
}
