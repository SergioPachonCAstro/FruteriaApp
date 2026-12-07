package com.example.fruteria

import com.google.firebase.Timestamp

// Modelo de datos para las publicaciones de la comunidad en Firestore
data class Publicacion(
    val id: String = "",
    val autorUid: String = "",
    val autorNombre: String = "",
    val texto: String = "",
    val imagenUrl: String = "",
    val fecha: Timestamp? = null
)
