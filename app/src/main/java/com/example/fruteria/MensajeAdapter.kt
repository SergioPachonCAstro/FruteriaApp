package com.example.fruteria

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Locale

class MensajeAdapter(
    private var mensajes: List<Mensaje>,
    private val currentUid: String?
) : RecyclerView.Adapter<MensajeAdapter.ViewHolder>() {

    private val formatoHora = SimpleDateFormat("HH:mm", Locale.getDefault())

    // Fondo verde pastel para mensajes propios
    private val fondoPropio = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(Color.parseColor("#D8F3DC"))
        cornerRadius = 32f
    }

    // Fondo neutro para mensajes recibidos
    private val fondoRecibido = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(Color.parseColor("#E8E8E8"))
        cornerRadius = 32f
    }

    class ViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        val burbuja = vista.findViewById<LinearLayout>(R.id.contenedorBurbujaMensaje)
        val texto = vista.findViewById<TextView>(R.id.textoMensaje)
        val fecha = vista.findViewById<TextView>(R.id.fechaMensaje)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.fila_mensaje, parent, false)
        return ViewHolder(vista)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val mensaje = mensajes[position]

        holder.texto.text = mensaje.texto

        if (mensaje.fecha != null) {
            holder.fecha.text = formatoHora.format(mensaje.fecha.toDate())
        } else {
            holder.fecha.text = ""
        }

        val params = holder.burbuja.layoutParams as LinearLayout.LayoutParams

        // Diferenciar mensajes propios (derecha, verde) vs recibidos (izquierda, gris)
        if (currentUid != null && mensaje.autorUid == currentUid) {
            params.gravity = Gravity.END
            holder.burbuja.background = fondoPropio
            holder.texto.setTextColor(Color.parseColor("#1B4332"))
        } else {
            params.gravity = Gravity.START
            holder.burbuja.background = fondoRecibido
            holder.texto.setTextColor(Color.parseColor("#222222"))
        }

        holder.burbuja.layoutParams = params
    }

    override fun getItemCount(): Int {
        return mensajes.size
    }

    fun actualizarLista(nuevaLista: List<Mensaje>) {
        mensajes = nuevaLista
        notifyDataSetChanged()
    }
}
