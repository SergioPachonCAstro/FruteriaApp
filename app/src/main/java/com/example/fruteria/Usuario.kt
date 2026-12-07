package com.example.fruteria

// Modelo de datos para mapear los perfiles públicos de la colección "usuarios" en Firestore
data class Usuario(
    val uid: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val fotoUrl: String = "",
    val fechaRegistro: Any? = null
)
