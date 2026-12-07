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

    // Fondo verde pastel para tarjetas de mensajes propios
    private val fondoPropio = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(Color.parseColor("#D8F3DC"))
        cornerRadius = 24f
    }

    // Fondo gris claro para tarjetas de mensajes recibidos
    private val fondoRecibido = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(Color.parseColor("#E8E8E8"))
        cornerRadius = 24f
    }

    class ViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        val burbuja = vista.findViewById<LinearLayout>(R.id.contenedorBurbujaMensaje)
        val autor = vista.findViewById<TextView>(R.id.autorFilaMensaje)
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

        val displayMetrics = holder.itemView.context.resources.displayMetrics
        val density = displayMetrics.density
        val padding12dp = (12 * density).toInt()
        val marginVertical = (4 * density).toInt()

        // Calcular ancho uniforme aproximado al 75% de la pantalla
        val cardWidth = (displayMetrics.widthPixels * 0.75).toInt()

        val params = holder.burbuja.layoutParams as LinearLayout.LayoutParams
        params.width = cardWidth
        params.height = LinearLayout.LayoutParams.WRAP_CONTENT

        // Diferenciar mensajes propios (derecha, verde pastel, "Tú") vs recibidos (izquierda, gris claro, "Remitente")
        if (currentUid != null && mensaje.autorUid == currentUid) {
            params.gravity = Gravity.END
            params.setMargins(0, marginVertical, 0, marginVertical)
            holder.burbuja.background = fondoPropio
            holder.autor.text = "Tú"
            holder.autor.setTextColor(Color.parseColor("#1B4332"))
            holder.texto.setTextColor(Color.parseColor("#1B4332"))
        } else {
            params.gravity = Gravity.START
            params.setMargins(0, marginVertical, 0, marginVertical)
            holder.burbuja.background = fondoRecibido
            holder.autor.text = "Remitente"
            holder.autor.setTextColor(Color.parseColor("#555555"))
            holder.texto.setTextColor(Color.parseColor("#222222"))
        }

        // Aplicar el padding de 12dp al contenedor completo de la tarjeta
        holder.burbuja.setPadding(padding12dp, padding12dp, padding12dp, padding12dp)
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
