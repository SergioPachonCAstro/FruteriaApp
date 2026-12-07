package com.example.fruteria

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.ListenerRegistration

class ComunidadViewModel(
    private val repository: PublicacionRepository = PublicacionRepository()
) : ViewModel() {

    private var listenerRegistration: ListenerRegistration? = null

    private val _publicaciones = MutableLiveData<List<Publicacion>>()
    val publicaciones: LiveData<List<Publicacion>> = _publicaciones

    private val _cargando = MutableLiveData<Boolean>()
    val cargando: LiveData<Boolean> = _cargando

    private val _mensajeError = MutableLiveData<String?>()
    val mensajeError: LiveData<String?> = _mensajeError

    private val _mensajeExito = MutableLiveData<String?>()
    val mensajeExito: LiveData<String?> = _mensajeExito

    fun iniciarEscuchaComunidad() {
        _cargando.value = true
        detenerEscucha()

        listenerRegistration = repository.escucharPublicacionesComunidad(
            onPublicacionesActualizadas = { lista ->
                _cargando.value = false
                _publicaciones.value = lista
            },
            onError = { e ->
                _cargando.value = false
                _mensajeError.value = "Error al cargar las publicaciones: ${e.message}"
            }
        )
    }

    fun detenerEscucha() {
        listenerRegistration?.remove()
        listenerRegistration = null
    }

    fun borrarPublicacion(post: Publicacion) {
        _cargando.value = true
        repository.borrarPublicacion(
            post = post,
            onSuccess = {
                _cargando.value = false
                _mensajeExito.value = "Publicación eliminada correctamente."
            },
            onError = { mensaje ->
                _cargando.value = false
                _mensajeError.value = mensaje
            }
        )
    }

    fun obtenerUsuarioActualUid(): String? {
        return repository.obtenerUsuarioActualUid()
    }

    fun limpiarMensajes() {
        _mensajeError.value = null
        _mensajeExito.value = null
    }

    override fun onCleared() {
        super.onCleared()
        detenerEscucha()
    }
}
