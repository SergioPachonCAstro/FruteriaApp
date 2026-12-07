package com.example.fruteria

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Repositorio para gestionar las publicaciones de la comunidad en Firestore y la subida a Cloudinary
class PublicacionRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun obtenerUsuarioActualUid(): String? {
        return auth.currentUser?.uid
    }

    // Escucha en tiempo real la colección "posts" ordenada de más nueva a más antigua (máximo 50)
    fun escucharPublicacionesComunidad(
        onPublicacionesActualizadas: (List<Publicacion>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("posts")
            .orderBy("fecha", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val lista = mutableListOf<Publicacion>()
                    for (doc in snapshot.documents) {
                        val pub = Publicacion(
                            id = doc.id,
                            autorUid = doc.getString("autorUid") ?: "",
                            autorNombre = doc.getString("autorNombre") ?: "",
                            texto = doc.getString("texto") ?: "",
                            imagenUrl = doc.getString("imagenUrl") ?: "",
                            fecha = doc.getTimestamp("fecha")
                        )
                        lista.add(pub)
                    }
                    onPublicacionesActualizadas(lista)
                }
            }
    }

    // Escucha en tiempo real las publicaciones de un usuario en específico
    fun escucharPublicacionesDeUsuario(
        autorUid: String,
        onPublicacionesActualizadas: (List<Publicacion>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("posts")
            .whereEqualTo("autorUid", autorUid)
            .orderBy("fecha", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val lista = mutableListOf<Publicacion>()
                    for (doc in snapshot.documents) {
                        val pub = Publicacion(
                            id = doc.id,
                            autorUid = doc.getString("autorUid") ?: "",
                            autorNombre = doc.getString("autorNombre") ?: "",
                            texto = doc.getString("texto") ?: "",
                            imagenUrl = doc.getString("imagenUrl") ?: "",
                            fecha = doc.getTimestamp("fecha")
                        )
                        lista.add(pub)
                    }
                    onPublicacionesActualizadas(lista)
                }
            }
    }

    // Subir imagen a Cloudinary (si existe) y luego guardar publicación en Firestore
    fun crearPublicacion(
        texto: String,
        archivoImagen: File?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onError("Debes iniciar sesión para publicar.")
            return
        }

        if (texto.trim().isEmpty()) {
            onError("El texto de la publicación no puede estar vacío.")
            return
        }

        // Obtener nombre del usuario desde Firestore
        db.collection("usuarios").document(uid).get()
            .addOnSuccessListener { doc ->
                val nombreAutor = doc?.getString("nombre")?.ifEmpty { "Usuario" } ?: "Usuario"

                // Ejecutar subida de imagen si se seleccionó una
                CoroutineScope(Dispatchers.IO).launch {
                    var urlImagenFinal = ""
                    if (archivoImagen != null && archivoImagen.exists()) {
                        val urlSubida = CloudinaryClient.subirImagenLocal(archivoImagen)
                        if (urlSubida == null) {
                            withContext(Dispatchers.Main) {
                                onError("Error al subir la imagen a Cloudinary. No se guardó la publicación.")
                            }
                            return@launch
                        }
                        urlImagenFinal = urlSubida
                    }

                    // Guardar la publicación en la colección "posts" de Firestore
                    val datosPost = hashMapOf(
                        "autorUid" to uid,
                        "autorNombre" to nombreAutor,
                        "texto" to texto.trim(),
                        "imagenUrl" to urlImagenFinal,
                        "fecha" to FieldValue.serverTimestamp()
                    )

                    db.collection("posts").add(datosPost)
                        .addOnSuccessListener {
                            CoroutineScope(Dispatchers.Main).launch {
                                onSuccess()
                            }
                        }
                        .addOnFailureListener { exception ->
                            CoroutineScope(Dispatchers.Main).launch {
                                onError("Error al guardar la publicación en Firestore: ${exception.message}")
                            }
                        }
                }
            }
            .addOnFailureListener {
                onError("No se pudo obtener la información de tu perfil de usuario.")
            }
    }

    // Eliminar una publicación de Firestore
    fun borrarPublicacion(
        post: Publicacion,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null || uid != post.autorUid) {
            onError("Solo puedes borrar tus propias publicaciones.")
            return
        }

        db.collection("posts").document(post.id).delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e -> onError("Error al borrar la publicación: ${e.message}") }
    }
}
