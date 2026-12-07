package com.example.fruteria

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider

class MiPerfilActivity : ComponentActivity() {

    private lateinit var viewModel: MiPerfilViewModel

    private lateinit var campoNombre: EditText
    private lateinit var campoDescripcion: EditText
    private lateinit var btnGuardar: Button
    private lateinit var btnVolver: Button
    private lateinit var cargando: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mi_perfil)

        viewModel = ViewModelProvider(this)[MiPerfilViewModel::class.java]

        campoNombre = findViewById(R.id.campoNombrePerfil)
        campoDescripcion = findViewById(R.id.campoDescripcionPerfil)
        btnGuardar = findViewById(R.id.btnGuardarPerfil)
        btnVolver = findViewById(R.id.btnVolverPerfil)
        cargando = findViewById(R.id.cargandoPerfil)

        observarViewModel()

        btnGuardar.setOnClickListener {
            val nombre = campoNombre.text.toString().trim()
            val descripcion = campoDescripcion.text.toString().trim()
            viewModel.guardarCambios(nombre, descripcion)
        }

        btnVolver.setOnClickListener {
            finish()
        }

        // Cargar perfil actual desde ViewModel / Repository
        viewModel.cargarPerfilActual()
    }

    private fun observarViewModel() {
        viewModel.usuario.observe(this) { usuario ->
            if (usuario != null) {
                campoNombre.setText(usuario.nombre)
                campoDescripcion.setText(usuario.descripcion)
            }
        }

        viewModel.cargando.observe(this) { esCargando ->
            cargando.visibility = if (esCargando) View.VISIBLE else View.GONE
            btnGuardar.isEnabled = !esCargando
        }

        viewModel.mensajeError.observe(this) { error ->
            if (!error.isNullOrEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                viewModel.limpiarMensajeError()
            }
        }

        viewModel.guardadoExitoso.observe(this) { exito ->
            if (exito) {
                Toast.makeText(this, "Cambios guardados correctamente.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
