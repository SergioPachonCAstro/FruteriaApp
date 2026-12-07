package com.example.fruteria

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException

class UsuariosViewModel(
    private val repository: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    private val _listaUsuarios = MutableLiveData<List<Usuario>>()
    val listaUsuarios: LiveData<List<Usuario>> = _listaUsuarios

    private val _cargando = MutableLiveData<Boolean>()
    val cargando: LiveData<Boolean> = _cargando

    private val _mensajeError = MutableLiveData<String?>()
    val mensajeError: LiveData<String?> = _mensajeError

    fun cargarListaUsuarios() {
        _cargando.value = true
        repository.obtenerTodosLosUsuarios(
            onSuccess = { lista ->
                _cargando.value = false
                _listaUsuarios.value = lista
            },
            onError = { exception ->
                _cargando.value = false
                val mensaje = when {
                    exception is FirebaseFirestoreException && exception.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Acceso denegado. Publica las nuevas reglas de lectura en la consola de Firebase."
                    exception is FirebaseNetworkException ->
                        "Sin conexión a internet. Comprueba tu red."
                    else ->
                        "Error al cargar la lista de usuarios."
                }
                _mensajeError.value = mensaje
            }
        )
    }

    fun limpiarMensajeError() {
        _mensajeError.value = null
    }
}
