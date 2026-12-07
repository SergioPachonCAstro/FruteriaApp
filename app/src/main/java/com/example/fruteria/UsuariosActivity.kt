package com.example.fruteria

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

class UsuariosActivity : ComponentActivity() {

    private lateinit var viewModel: UsuariosViewModel
    private lateinit var adapter: UsuarioAdapter

    private lateinit var cargando: ProgressBar
    private lateinit var btnVolver: Button

    private var uidsNoLeidosActuales: Set<String> = emptySet()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_usuarios)

        viewModel = ViewModelProvider(this)[UsuariosViewModel::class.java]

        val listaRecyclerView = findViewById<RecyclerView>(R.id.listaUsuarios)
        cargando = findViewById(R.id.cargandoUsuarios)
        btnVolver = findViewById(R.id.btnVolverUsuarios)

        listaRecyclerView.layoutManager = LinearLayoutManager(this)

        adapter = UsuarioAdapter(
            usuarios = emptyList(),
            uidsConMensajesNoLeidos = emptySet(),
            onClick = { usuario ->
                val intent = Intent(this, PerfilUsuarioActivity::class.java)
                intent.putExtra("USER_ID_EXTRA", usuario.uid)
                startActivity(intent)
            }
        )
        listaRecyclerView.adapter = adapter

        btnVolver.setOnClickListener {
            finish()
        }

        observarViewModel()

        viewModel.cargarListaUsuarios()
    }

    override fun onStart() {
        super.onStart()
        viewModel.iniciarEscuchaMensajesPendientes()
    }

    override fun onStop() {
        super.onStop()
        viewModel.detenerEscuchaMensajesPendientes()
    }

    private fun observarViewModel() {
        viewModel.listaUsuarios.observe(this) { lista ->
            adapter.actualizarLista(lista, uidsNoLeidosActuales)
        }

        viewModel.uidsNoLeidos.observe(this) { setUids ->
            uidsNoLeidosActuales = setUids
            val listaActual = viewModel.listaUsuarios.value ?: emptyList()
            adapter.actualizarLista(listaActual, setUids)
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
