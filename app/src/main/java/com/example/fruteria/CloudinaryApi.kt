package com.example.fruteria

import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import java.io.File

// Modelo para desempaquetar la respuesta JSON de Cloudinary
data class CloudinaryResponse(
    val url: String? = null,
    val secure_url: String? = null,
    val public_id: String? = null
)

// Interfaz Retrofit para subida multipart sin firma a Cloudinary
interface CloudinaryApi {
    @Multipart
    @POST("v1_1/{cloud_name}/image/upload")
    suspend fun subirImagen(
        @Path("cloud_name") cloudName: String,
        @Part file: MultipartBody.Part,
        @Part("upload_preset") uploadPreset: RequestBody
    ): Response<CloudinaryResponse>
}

// Configuración y Cliente Singleton para Cloudinary
object CloudinaryClient {
    private const val BASE_URL = "https://api.cloudinary.com/"

    // =========================================================================
    // CONFIGURACIÓN DE CLOUDINARY
    // Datos configurados de la cuenta de Cloudinary (Modo Unsigned)
    // =========================================================================
    const val CLOUD_NAME = "m0yzu9s2"
    const val UPLOAD_PRESET = "fruteria_imagenes"

    val instance: CloudinaryApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CloudinaryApi::class.java)
    }

    // Método helper para realizar la subida de una imagen local a Cloudinary mediante Retrofit
    suspend fun subirImagenLocal(archivoImagen: File): String? {
        try {
            val mediaType = MediaType.parse("image/*")
            val requestFile = RequestBody.create(mediaType, archivoImagen)
            val body = MultipartBody.Part.createFormData("file", archivoImagen.name, requestFile)
            val presetPart = RequestBody.create(MediaType.parse("text/plain"), UPLOAD_PRESET)

            val respuesta = instance.subirImagen(
                cloudName = CLOUD_NAME,
                file = body,
                uploadPreset = presetPart
            )

            if (respuesta.isSuccessful && respuesta.body() != null) {
                return respuesta.body()?.secure_url ?: respuesta.body()?.url
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }
}
