package com.example.fruteria

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class PerfilUsuarioActivity : ComponentActivity() {

    private lateinit var viewModel: PerfilUsuarioViewModel
    private lateinit var adapter: PublicacionAdapter

    private lateinit var textoNombre: TextView
    private lateinit var textoDescripcion: TextView
    private lateinit var btnEnviarMensaje: Button
    private lateinit var btnVolver: Button
    private lateinit var cargando: ProgressBar

    private var targetUserId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil_usuario)

        viewModel = ViewModelProvider(this)[PerfilUsuarioViewModel::class.java]

        textoNombre = findViewById(R.id.textoNombrePerfilOtroUsuario)
        textoDescripcion = findViewById(R.id.textoDescripcionPerfilOtroUsuario)
        btnEnviarMensaje = findViewById(R.id.btnEnviarMensaje)
        btnVolver = findViewById(R.id.btnVolverPerfilOtroUsuario)
        cargando = findViewById(R.id.cargandoPerfilOtroUsuario)

        val recyclerPublicaciones = findViewById<RecyclerView>(R.id.listaPublicacionesOtroUsuario)
        recyclerPublicaciones.layoutManager = LinearLayoutManager(this)

        val currentUid = viewModel.obtenerUsuarioActualUid()

        adapter = PublicacionAdapter(
            publicaciones = emptyList(),
            usuarioActualUid = currentUid,
            onBorrarClick = { post ->
                AlertDialog.Builder(this)
                    .setTitle("Eliminar publicación")
                    .setMessage("¿Quieres eliminar esta publicación?")
                    .setPositiveButton("Eliminar") { _, _ ->
                        viewModel.borrarPublicacion(post)
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        )
        recyclerPublicaciones.adapter = adapter

        targetUserId = intent.getStringExtra("USER_ID_EXTRA") ?: ""

        // Botón Enviar mensaje
        if (currentUid != null && targetUserId.isNotEmpty() && currentUid != targetUserId) {
            btnEnviarMensaje.isEnabled = true
            btnEnviarMensaje.setOnClickListener {
                val nombreEnviar = if (textoNombre.text.isNotEmpty()) textoNombre.text.toString() else "Usuario"
                val intentChat = Intent(this, ChatActivity::class.java)
                intentChat.putExtra("OTRO_USER_ID_EXTRA", targetUserId)
                intentChat.putExtra("OTRO_USER_NOMBRE_EXTRA", nombreEnviar)
                startActivity(intentChat)
            }
        } else {
            btnEnviarMensaje.isEnabled = false
        }

        btnVolver.setOnClickListener {
            finish()
        }

        observarViewModel()

        viewModel.cargarPerfilUsuario(targetUserId)
    }

    override fun onStart() {
        super.onStart()
        if (targetUserId.isNotEmpty()) {
            viewModel.iniciarEscuchaPublicacionesUsuario(targetUserId)
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.detenerEscucha()
    }

    private fun observarViewModel() {
        viewModel.usuario.observe(this) { usuario ->
            if (usuario != null) {
                textoNombre.text = if (usuario.nombre.isNotEmpty()) usuario.nombre else "Usuario sin nombre"
                textoDescripcion.text = if (usuario.descripcion.isNotEmpty()) usuario.descripcion else "Sin descripción"
            }
        }

        viewModel.publicaciones.observe(this) { lista ->
            adapter.actualizarLista(lista)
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
