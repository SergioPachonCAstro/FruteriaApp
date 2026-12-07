package com.example.fruteria

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class PerfilUsuarioViewModel(
    private val repository: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    private val _usuario = MutableLiveData<Usuario?>()
    val usuario: LiveData<Usuario?> = _usuario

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

    fun limpiarMensajeError() {
        _mensajeError.value = null
    }
}
