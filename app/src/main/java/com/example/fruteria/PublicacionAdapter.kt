package com.example.fruteria

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.text.SimpleDateFormat
import java.util.Locale

class PublicacionAdapter(
    private var publicaciones: List<Publicacion>,
    private val usuarioActualUid: String?,
    private val onBorrarClick: (Publicacion) -> Unit
) : RecyclerView.Adapter<PublicacionAdapter.ViewHolder>() {

    private val formatoFecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    class ViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        val autorNombre = vista.findViewById<TextView>(R.id.autorNombreFilaPublicacion)
        val fecha = vista.findViewById<TextView>(R.id.fechaFilaPublicacion)
        val texto = vista.findViewById<TextView>(R.id.textoFilaPublicacion)
        val ivImagen = vista.findViewById<ImageView>(R.id.ivImagenFilaPublicacion)
        val btnBorrar = vista.findViewById<Button>(R.id.btnBorrarFilaPublicacion)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.fila_publicacion, parent, false)
        return ViewHolder(vista)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val post = publicaciones[position]

        holder.autorNombre.text = if (post.autorNombre.isNotEmpty()) post.autorNombre else "Usuario"
        holder.texto.text = post.texto

        if (post.fecha != null) {
            holder.fecha.text = formatoFecha.format(post.fecha.toDate())
        } else {
            holder.fecha.text = "Reciente"
        }

        // Cargar imagen con Glide solo si tiene URL
        if (post.imagenUrl.isNotEmpty()) {
            holder.ivImagen.visibility = View.VISIBLE
            Glide.with(holder.itemView.context)
                .load(post.imagenUrl)
                .centerCrop()
                .into(holder.ivImagen)
        } else {
            holder.ivImagen.visibility = View.GONE
            holder.ivImagen.setImageDrawable(null)
        }

        // Mostrar botón borrar solo si la publicación pertenece al usuario en sesión
        if (usuarioActualUid != null && usuarioActualUid == post.autorUid) {
            holder.btnBorrar.visibility = View.VISIBLE
            holder.btnBorrar.setOnClickListener {
                onBorrarClick(post)
            }
        } else {
            holder.btnBorrar.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int {
        return publicaciones.size
    }

    fun actualizarLista(nuevaLista: List<Publicacion>) {
        publicaciones = nuevaLista
        notifyDataSetChanged()
    }
}
