package com.example.fruteria

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class ComunidadActivity : ComponentActivity() {

    private lateinit var viewModel: ComunidadViewModel
    private lateinit var adapter: PublicacionAdapter

    private lateinit var cargando: ProgressBar
    private lateinit var btnNuevaPublicacion: Button
    private lateinit var btnVolver: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comunidad)

        viewModel = ViewModelProvider(this)[ComunidadViewModel::class.java]

        val recyclerView = findViewById<RecyclerView>(R.id.listaComunidad)
        cargando = findViewById(R.id.cargandoComunidad)
        btnNuevaPublicacion = findViewById(R.id.btnNuevaPublicacion)
        btnVolver = findViewById(R.id.btnVolverComunidad)

        recyclerView.layoutManager = LinearLayoutManager(this)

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
        recyclerView.adapter = adapter

        btnNuevaPublicacion.setOnClickListener {
            val intent = Intent(this, CrearPublicacionActivity::class.java)
            startActivity(intent)
        }

        btnVolver.setOnClickListener {
            finish()
        }

        observarViewModel()
    }

    override fun onStart() {
        super.onStart()
        // Iniciar la escucha en tiempo real de Firestore
        viewModel.iniciarEscuchaComunidad()
    }

    override fun onStop() {
        super.onStop()
        // Desactivar la escucha en tiempo real al dejar de estar visible
        viewModel.detenerEscucha()
    }

    private fun observarViewModel() {
        viewModel.publicaciones.observe(this) { lista ->
            adapter.actualizarLista(lista)
        }

        viewModel.cargando.observe(this) { esCargando ->
            cargando.visibility = if (esCargando) View.VISIBLE else View.GONE
        }

        viewModel.mensajeError.observe(this) { error ->
            if (!error.isNullOrEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                viewModel.limpiarMensajes()
            }
        }

        viewModel.mensajeExito.observe(this) { exito ->
            if (!exito.isNullOrEmpty()) {
                Toast.makeText(this, exito, Toast.LENGTH_SHORT).show()
                viewModel.limpiarMensajes()
            }
        }
    }
}
