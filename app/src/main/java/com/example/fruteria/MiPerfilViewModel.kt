package com.example.fruteria

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class MiPerfilViewModel(
    private val repository: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    private val _usuario = MutableLiveData<Usuario?>()
    val usuario: LiveData<Usuario?> = _usuario

    private val _cargando = MutableLiveData<Boolean>()
    val cargando: LiveData<Boolean> = _cargando

    private val _mensajeError = MutableLiveData<String?>()
    val mensajeError: LiveData<String?> = _mensajeError

    private val _guardadoExitoso = MutableLiveData<Boolean>()
    val guardadoExitoso: LiveData<Boolean> = _guardadoExitoso

    fun cargarPerfilActual() {
        val uid = repository.obtenerUsuarioActualUid()
        if (uid == null) {
            _mensajeError.value = "No hay sesión de usuario activa."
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
                    _usuario.value = Usuario(uid = uid)
                }
            },
            onError = {
                _cargando.value = false
                _mensajeError.value = "Error al cargar el perfil. Comprueba tu conexión."
            }
        )
    }

    fun guardarCambios(nombre: String, descripcion: String) {
        val uid = repository.obtenerUsuarioActualUid()
        if (uid == null) {
            _mensajeError.value = "Error: Usuario no identificado."
            return
        }

        if (nombre.trim().isEmpty()) {
            _mensajeError.value = "El nombre no puede estar vacío."
            return
        }

        _cargando.value = true
        repository.actualizarPerfil(
            uid = uid,
            nombre = nombre.trim(),
            descripcion = descripcion.trim(),
            onSuccess = {
                _cargando.value = false
                _guardadoExitoso.value = true
            },
            onError = {
                _cargando.value = false
                _mensajeError.value = "Error al guardar los cambios en el perfil."
            }
        )
    }

    fun limpiarMensajeError() {
        _mensajeError.value = null
    }
}
