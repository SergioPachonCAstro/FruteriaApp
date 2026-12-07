package com.example.fruteria

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class ChatActivity : ComponentActivity() {

    private lateinit var viewModel: ChatViewModel
    private lateinit var adapter: MensajeAdapter

    private lateinit var textoNombre: TextView
    private lateinit var campoTextoMensaje: EditText
    private lateinit var btnEnviar: Button
    private lateinit var btnVolver: Button
    private lateinit var cargando: ProgressBar
    private lateinit var recyclerView: RecyclerView

    private var otroUid: String = ""
    private var otroNombre: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        viewModel = ViewModelProvider(this)[ChatViewModel::class.java]

        otroUid = intent.getStringExtra("OTRO_USER_ID_EXTRA") ?: ""
        otroNombre = intent.getStringExtra("OTRO_USER_NOMBRE_EXTRA") ?: "Chat"

        val currentUid = viewModel.obtenerUsuarioActualUid()

        if (otroUid.isEmpty() || currentUid == otroUid) {
            Toast.makeText(this, "No puedes iniciar un chat contigo mismo.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        textoNombre = findViewById(R.id.textoNombreChat)
        campoTextoMensaje = findViewById(R.id.campoTextoMensaje)
        btnEnviar = findViewById(R.id.btnEnviarMensajeChat)
        btnVolver = findViewById(R.id.btnVolverChat)
        cargando = findViewById(R.id.cargandoChat)
        recyclerView = findViewById(R.id.listaMensajes)

        textoNombre.text = otroNombre

        val layoutManager = LinearLayoutManager(this)
        recyclerView.layoutManager = layoutManager

        adapter = MensajeAdapter(
            mensajes = emptyList(),
            currentUid = currentUid
        )
        recyclerView.adapter = adapter

        btnEnviar.setOnClickListener {
            val texto = campoTextoMensaje.text.toString()
            viewModel.enviarMensaje(otroUid, texto)
        }

        btnVolver.setOnClickListener {
            finish()
        }

        observarViewModel()
    }

    override fun onStart() {
        super.onStart()
        if (otroUid.isNotEmpty()) {
            viewModel.iniciarEscuchaChat(otroUid)
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.detenerEscucha()
    }

    private fun observarViewModel() {
        viewModel.mensajes.observe(this) { lista ->
            adapter.actualizarLista(lista)
            if (adapter.itemCount > 0) {
                recyclerView.scrollToPosition(adapter.itemCount - 1)
            }
        }

        viewModel.cargando.observe(this) { esCargando ->
            cargando.visibility = if (esCargando) View.VISIBLE else View.GONE
        }

        viewModel.enviando.observe(this) { esEnviando ->
            btnEnviar.isEnabled = !esEnviando
        }

        viewModel.mensajeEnviadoExitosamente.observe(this) { enviado ->
            if (enviado) {
                campoTextoMensaje.text.clear()
                viewModel.limpiarMensajes()
            }
        }

        viewModel.mensajeError.observe(this) { error ->
            if (!error.isNullOrEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                viewModel.limpiarMensajes()
            }
        }
    }
}
