package com.example.fruteria

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.io.File

class CrearPublicacionViewModel(
    private val repository: PublicacionRepository = PublicacionRepository()
) : ViewModel() {

    private val _cargando = MutableLiveData<Boolean>()
    val cargando: LiveData<Boolean> = _cargando

    private val _exito = MutableLiveData<Boolean>()
    val exito: LiveData<Boolean> = _exito

    private val _mensajeError = MutableLiveData<String?>()
    val mensajeError: LiveData<String?> = _mensajeError

    fun publicar(texto: String, archivoImagen: File?) {
        if (texto.trim().isEmpty()) {
            _mensajeError.value = "Escribe un texto para publicar."
            return
        }

        _cargando.value = true
        repository.crearPublicacion(
            texto = texto,
            archivoImagen = archivoImagen,
            onSuccess = {
                _cargando.value = false
                _exito.value = true
            },
            onError = { mensaje ->
                _cargando.value = false
                _mensajeError.value = mensaje
            }
        )
    }

    fun limpiarMensajeError() {
        _mensajeError.value = null
    }
}
