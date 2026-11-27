package com.example.fruteria

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class LoginActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var campoCorreo: EditText
    private lateinit var campoPassword: EditText
    private lateinit var btnIniciarSesion: Button
    private lateinit var textoIrARegistro: TextView
    private lateinit var cargando: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        // Si ya hay sesión iniciada, abrir la pantalla principal
        if (auth.currentUser != null) {
            irAMainActivity()
            return
        }

        campoCorreo = findViewById(R.id.campoCorreoLogin)
        campoPassword = findViewById(R.id.campoPasswordLogin)
        btnIniciarSesion = findViewById(R.id.btnIniciarSesion)
        textoIrARegistro = findViewById(R.id.textoIrARegistro)
        cargando = findViewById(R.id.cargandoLogin)

        btnIniciarSesion.setOnClickListener {
            iniciarSesion()
        }

        textoIrARegistro.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onStart() {
        super.onStart()
        if (auth.currentUser != null) {
            irAMainActivity()
        }
    }

    private fun iniciarSesion() {
        val correo = campoCorreo.text.toString().trim()
        val password = campoPassword.text.toString().trim()

        // 1. Validar en local
        if (correo.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Por favor, rellena todos los campos.", Toast.LENGTH_SHORT).show()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            Toast.makeText(this, "El correo electrónico no es válido.", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Mostrar carga y desactivar botón
        mostrarCarga(true)

        // 3. Iniciar sesión con Firebase Authentication
        auth.signInWithEmailAndPassword(correo, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // 4. Éxito: abrir pantalla principal
                    irAMainActivity()
                } else {
                    // 5. Fallo: mostrar mensaje de error en español
                    mostrarCarga(false)
                    val e = task.exception
                    val mensaje = when (e) {
                        is FirebaseNetworkException -> "Sin conexión a internet. Comprueba tu red."
                        is FirebaseTooManyRequestsException -> "Demasiados intentos fallidos. Inténtalo más tarde."
                        is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> "Correo o contraseña incorrectos."
                        else -> "Correo o contraseña incorrectos."
                    }
                    Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun mostrarCarga(cargandoActivo: Boolean) {
        cargando.visibility = if (cargandoActivo) View.VISIBLE else View.GONE
        btnIniciarSesion.isEnabled = !cargandoActivo
    }

    private fun irAMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
