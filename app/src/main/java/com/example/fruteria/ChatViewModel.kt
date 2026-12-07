package com.example.fruteria

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.ListenerRegistration

class ChatViewModel(
    private val repository: ChatRepository = ChatRepository()
) : ViewModel() {

    private var listenerRegistration: ListenerRegistration? = null

    private val _mensajes = MutableLiveData<List<Mensaje>>()
    val mensajes: LiveData<List<Mensaje>> = _mensajes

    private val _cargando = MutableLiveData<Boolean>()
    val cargando: LiveData<Boolean> = _cargando

    private val _enviando = MutableLiveData<Boolean>()
    val enviando: LiveData<Boolean> = _enviando

    private val _mensajeEnviadoExitosamente = MutableLiveData<Boolean>()
    val mensajeEnviadoExitosamente: LiveData<Boolean> = _mensajeEnviadoExitosamente

    private val _mensajeError = MutableLiveData<String?>()
    val mensajeError: LiveData<String?> = _mensajeError

    fun iniciarEscuchaChat(otroUid: String) {
        val currentUid = repository.obtenerUsuarioActualUid()
        if (currentUid == null || otroUid.isEmpty() || currentUid == otroUid) {
            _mensajeError.value = "Identificador de chat no válido."
            return
        }

        val conversacionId = repository.generarIdConversacion(currentUid, otroUid)

        _cargando.value = true
        detenerEscucha()

        listenerRegistration = repository.escucharMensajes(
            conversacionId = conversacionId,
            onMensajesActualizados = { lista ->
                _cargando.value = false
                _mensajes.value = lista
                // Marcar automáticamente la conversación como leída al recibir mensajes
                repository.marcarComoLeido(conversacionId)
            },
            onError = { _ ->
                _cargando.value = false
                // Si la conversación aún no existe en Firestore, mantenemos la lista vacía a la espera del primer mensaje
                if (_mensajes.value == null) {
                    _mensajes.value = emptyList()
                }
            }
        )
    }

    fun detenerEscucha() {
        listenerRegistration?.remove()
        listenerRegistration = null
    }

    fun enviarMensaje(otroUid: String, texto: String) {
        if (texto.trim().isEmpty()) {
            _mensajeError.value = "No puedes enviar un mensaje vacío."
            return
        }

        _enviando.value = true
        repository.enviarMensaje(
            otroUid = otroUid,
            texto = texto,
            onSuccess = {
                _enviando.value = false
                _mensajeEnviadoExitosamente.value = true
                // Reactivar la escucha en tiempo real tras la creación/envío del primer mensaje
                iniciarEscuchaChat(otroUid)
            },
            onError = { mensaje ->
                _enviando.value = false
                _mensajeError.value = mensaje
            }
        )
    }

    fun obtenerUsuarioActualUid(): String? {
        return repository.obtenerUsuarioActualUid()
    }

    fun limpiarMensajes() {
        _mensajeError.value = null
        _mensajeEnviadoExitosamente.value = false
    }

    override fun onCleared() {
        super.onCleared()
        detenerEscucha()
    }
}
