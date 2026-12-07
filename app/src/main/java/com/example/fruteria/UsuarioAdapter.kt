package com.example.fruteria

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class UsuarioAdapter(
    private var usuarios: List<Usuario>,
    private var uidsConMensajesNoLeidos: Set<String> = emptySet(),
    private val onClick: (Usuario) -> Unit
) : RecyclerView.Adapter<UsuarioAdapter.ViewHolder>() {

    class ViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        val nombre = vista.findViewById<TextView>(R.id.nombreFilaUsuario)
        val descripcion = vista.findViewById<TextView>(R.id.descripcionFilaUsuario)
        val indicadorNoLeido = vista.findViewById<ImageView>(R.id.indicadorNoLeidoFilaUsuario)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.fila_usuario, parent, false)
        return ViewHolder(vista)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val usuario = usuarios[position]

        val nombreMostrar = if (usuario.nombre.isNotEmpty()) usuario.nombre else "Usuario sin nombre"
        holder.nombre.text = nombreMostrar

        if (usuario.descripcion.isNotEmpty()) {
            holder.descripcion.text = usuario.descripcion
            holder.descripcion.visibility = View.VISIBLE
        } else {
            holder.descripcion.text = "Sin descripción"
            holder.descripcion.visibility = View.VISIBLE
        }

        // Mostrar punto rojo si este usuario nos envió mensajes sin leer
        if (uidsConMensajesNoLeidos.contains(usuario.uid)) {
            holder.indicadorNoLeido.visibility = View.VISIBLE
        } else {
            holder.indicadorNoLeido.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            onClick(usuario)
        }
    }

    override fun getItemCount(): Int {
        return usuarios.size
    }

    fun actualizarLista(nuevaLista: List<Usuario>, nuevosUidsNoLeidos: Set<String> = uidsConMensajesNoLeidos) {
        usuarios = nuevaLista
        uidsConMensajesNoLeidos = nuevosUidsNoLeidos
        notifyDataSetChanged()
    }
}
