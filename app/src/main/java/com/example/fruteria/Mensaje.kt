package com.example.fruteria

import com.google.firebase.Timestamp

// Modelo de datos para un mensaje individual dentro del chat privado
data class Mensaje(
    val id: String = "",
    val autorUid: String = "",
    val texto: String = "",
    val fecha: Timestamp? = null
)
