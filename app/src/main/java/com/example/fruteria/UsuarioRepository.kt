package com.example.fruteria

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

// Repositorio para centralizar operaciones de Firebase Auth y Firestore relacionadas con usuarios
class UsuarioRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun obtenerUsuarioActualUid(): String? {
        return auth.currentUser?.uid
    }

    fun obtenerUsuarioActualEmail(): String? {
        return auth.currentUser?.email
    }

    fun cerrarSesion() {
        auth.signOut()
    }

    // Consulta el perfil de un usuario específico en Firestore
    fun obtenerPerfil(
        uid: String,
        onSuccess: (Usuario, Boolean) -> Unit, // (Usuario, existeDocumento)
        onError: (Exception) -> Unit
    ) {
        db.collection("usuarios").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val usuario = Usuario(
                        uid = document.id,
                        nombre = document.getString("nombre") ?: "",
                        descripcion = document.getString("descripcion") ?: "",
                        fotoUrl = document.getString("fotoUrl") ?: "",
                        fechaRegistro = document.get("fechaRegistro")
                    )
                    onSuccess(usuario, true)
                } else {
                    // Documento realmente no existe en Firestore
                    onSuccess(Usuario(uid = uid), false)
                }
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    // Guarda un nuevo perfil en Firestore inicializando descripcion y fotoUrl vacíos (sin guardar email)
    fun guardarNuevoPerfil(
        uid: String,
        nombre: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val datosUsuario = hashMapOf(
            "nombre" to nombre,
            "descripcion" to "",
            "fotoUrl" to "",
            "fechaRegistro" to FieldValue.serverTimestamp()
        )

        db.collection("usuarios").document(uid)
            .set(datosUsuario)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }

    // Actualiza nombre y descripcion de un perfil existente
    fun actualizarPerfil(
        uid: String,
        nombre: String,
        descripcion: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val actualizaciones = hashMapOf<String, Any>(
            "nombre" to nombre,
            "descripcion" to descripcion
        )

        db.collection("usuarios").document(uid)
            .update(actualizaciones)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                // Si la actualización falla por no existir el documento, intentamos un set parcial
                db.collection("usuarios").document(uid)
                    .set(actualizaciones, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onError(exception) }
            }
    }

    // Obtiene el listado de todos los usuarios registrados en Firestore
    fun obtenerTodosLosUsuarios(
        onSuccess: (List<Usuario>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        db.collection("usuarios").get()
            .addOnSuccessListener { result ->
                val listaUsuarios = mutableListOf<Usuario>()
                for (document in result) {
                    val usuario = Usuario(
                        uid = document.id,
                        nombre = document.getString("nombre") ?: "",
                        descripcion = document.getString("descripcion") ?: "",
                        fotoUrl = document.getString("fotoUrl") ?: "",
                        fechaRegistro = document.get("fechaRegistro")
                    )
                    listaUsuarios.add(usuario)
                }
                onSuccess(listaUsuarios)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
    }
}
