package com.example.fruteria

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.ListenerRegistration

class PerfilUsuarioViewModel(
    private val repository: UsuarioRepository = UsuarioRepository(),
    private val publicacionRepository: PublicacionRepository = PublicacionRepository()
) : ViewModel() {

    private var listenerRegistration: ListenerRegistration? = null

    private val _usuario = MutableLiveData<Usuario?>()
    val usuario: LiveData<Usuario?> = _usuario

    private val _publicaciones = MutableLiveData<List<Publicacion>>()
    val publicaciones: LiveData<List<Publicacion>> = _publicaciones

    private val _cargando = MutableLiveData<Boolean>()
    val cargando: LiveData<Boolean> = _cargando

    private val _mensajeError = MutableLiveData<String?>()
    val mensajeError: LiveData<String?> = _mensajeError

    fun cargarPerfilUsuario(uid: String) {
        if (uid.isEmpty()) {
            _mensajeError.value = "Usuario no válido."
            return
        }

        _cargando.value = true
        repository.obtenerPerfil(
            uid = uid,
            onSuccess = { usr, existe ->
                _cargando.value = false
                if (existe) {
                    _usuario.value = usr
                } else {
                    _mensajeError.value = "El usuario seleccionado no existe."
                }
            },
            onError = {
                _cargando.value = false
                _mensajeError.value = "Error al cargar el perfil del usuario."
            }
        )
    }

    fun iniciarEscuchaPublicacionesUsuario(uid: String) {
        detenerEscucha()
        if (uid.isEmpty()) return

        listenerRegistration = publicacionRepository.escucharPublicacionesDeUsuario(
            autorUid = uid,
            onPublicacionesActualizadas = { lista ->
                _publicaciones.value = lista
            },
            onError = {
                _mensajeError.value = "Error al cargar las publicaciones del usuario."
            }
        )
    }

    fun detenerEscucha() {
        listenerRegistration?.remove()
        listenerRegistration = null
    }

    fun borrarPublicacion(post: Publicacion) {
        publicacionRepository.borrarPublicacion(
            post = post,
            onSuccess = {},
            onError = { mensaje -> _mensajeError.value = mensaje }
        )
    }

    fun obtenerUsuarioActualUid(): String? {
        return publicacionRepository.obtenerUsuarioActualUid()
    }

    fun limpiarMensajeError() {
        _mensajeError.value = null
    }

    override fun onCleared() {
        super.onCleared()
        detenerEscucha()
    }
}
