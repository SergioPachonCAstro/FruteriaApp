package com.example.fruteria

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

// Repositorio para gestionar la persistencia y lectura en tiempo real del chat privado en Firestore
class ChatRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    fun obtenerUsuarioActualUid(): String? {
        return auth.currentUser?.uid
    }

    // Genera un ID único e idéntico para ambos participantes ordenando sus UIDs alfabéticamente
    fun generarIdConversacion(uid1: String, uid2: String): String {
        return if (uid1 < uid2) "${uid1}_${uid2}" else "${uid2}_${uid1}"
    }

    // Escucha en tiempo real los mensajes de una conversación específica ordenados de más antiguo a más reciente
    fun escucharMensajes(
        conversacionId: String,
        onMensajesActualizados: (List<Mensaje>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("conversaciones")
            .document(conversacionId)
            .collection("mensajes")
            .orderBy("fecha", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val lista = mutableListOf<Mensaje>()
                    for (doc in snapshot.documents) {
                        val msg = Mensaje(
                            id = doc.id,
                            autorUid = doc.getString("autorUid") ?: "",
                            texto = doc.getString("texto") ?: "",
                            fecha = doc.getTimestamp("fecha")
                        )
                        lista.add(msg)
                    }
                    onMensajesActualizados(lista)
                }
            }
    }

    // Envía un mensaje en la conversación y actualiza la conversación padre
    fun enviarMensaje(
        otroUid: String,
        texto: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            onError("Debes iniciar sesión para enviar mensajes.")
            return
        }

        if (currentUid == otroUid) {
            onError("No puedes iniciar un chat contigo mismo.")
            return
        }

        val textoLimpio = texto.trim()
        if (textoLimpio.isEmpty()) {
            onError("No se pueden enviar mensajes vacíos.")
            return
        }

        val conversacionId = generarIdConversacion(currentUid, otroUid)
        val participantes = listOf(currentUid, otroUid).sorted()

        // Datos para la conversación padre con estado de lectura inicial para el remitente
        val datosConversacion = hashMapOf(
            "participantes" to participantes,
            "ultimoMensaje" to textoLimpio,
            "fechaUltimo" to FieldValue.serverTimestamp(),
            "ultimoAutorUid" to currentUid,
            "leidoPor" to listOf(currentUid)
        )

        // Datos para el mensaje en la subcolección
        val datosMensaje = hashMapOf(
            "autorUid" to currentUid,
            "texto" to textoLimpio,
            "fecha" to FieldValue.serverTimestamp()
        )

        val docRefConversacion = db.collection("conversaciones").document(conversacionId)

        // 1. Guardar o actualizar la conversación padre
        docRefConversacion.set(datosConversacion, SetOptions.merge())
            .addOnSuccessListener {
                // 2. Añadir el mensaje a la subcolección "mensajes"
                docRefConversacion.collection("mensajes").add(datosMensaje)
                    .addOnSuccessListener {
                        onSuccess()
                    }
                    .addOnFailureListener { e ->
                        onError("Error al enviar el mensaje: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                onError("Error al actualizar la conversación: ${e.message}")
            }
    }

    // Marca la conversación como leída para el usuario actual
    fun marcarComoLeido(conversacionId: String) {
        val currentUid = auth.currentUser?.uid ?: return
        if (conversacionId.isEmpty()) return

        db.collection("conversaciones").document(conversacionId)
            .update("leidoPor", FieldValue.arrayUnion(currentUid))
            .addOnFailureListener {
                db.collection("conversaciones").document(conversacionId)
                    .set(mapOf("leidoPor" to listOf(currentUid)), SetOptions.merge())
            }
    }

    // Escucha en tiempo real si el usuario actual tiene conversaciones con mensajes pendientes de leer
    fun escucharMensajesPendientes(
        onResultado: (Set<String>) -> Unit
    ): ListenerRegistration? {
        val currentUid = auth.currentUser?.uid ?: return null

        return db.collection("conversaciones")
            .whereArrayContains("participantes", currentUid)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val uidsConPendientes = mutableSetOf<String>()
                    for (doc in snapshot.documents) {
                        val ultimoAutor = doc.getString("ultimoAutorUid") ?: ""
                        @Suppress("UNCHECKED_CAST")
                        val leidoPor = doc.get("leidoPor") as? List<String> ?: emptyList()

                        // Hay mensajes pendientes si el último mensaje lo envió otra persona y el usuario actual no está en leidoPor
                        if (ultimoAutor.isNotEmpty() && ultimoAutor != currentUid && !leidoPor.contains(currentUid)) {
                            uidsConPendientes.add(ultimoAutor)
                        }
                    }
                    onResultado(uidsConPendientes)
                }
            }
    }
}
