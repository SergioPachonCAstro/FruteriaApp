package com.example.fruteria
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface AlimentoDAO {

    // Guarda un alimento en la base de datos
    @Insert
    suspend fun insertar(alimento: Alimento)

    // Obtiene los alimentos del usuario actual, empezando por el último añadido
    @Query("SELECT * FROM Alimentos WHERE userUid = :userUid ORDER BY id DESC")
    suspend fun obtenerPorUsuario(userUid: String): List<Alimento>

    // Obtiene todos los alimentos de la base de datos
    @Query("SELECT * FROM Alimentos ORDER BY id DESC")
    suspend fun obtenerTodas(): List<Alimento>

    // Elimina el alimento indicado
    @Delete
    suspend fun borrar(alimento: Alimento)

    // Elimina los alimentos del usuario actual
    @Query("DELETE FROM Alimentos WHERE userUid = :userUid")
    suspend fun borrarPorUsuario(userUid: String)

    // Elimina todos los alimentos de la base de datos
    @Query("DELETE FROM Alimentos")
    suspend fun borrarTodos()
}