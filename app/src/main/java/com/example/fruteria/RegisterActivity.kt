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
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var campoNombre: EditText
    private lateinit var campoCorreo: EditText
    private lateinit var campoPassword: EditText
    private lateinit var campoRepeatPassword: EditText
    private lateinit var btnRegister: Button
    private lateinit var textoVolverALogin: TextView
    private lateinit var cargando: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        campoNombre = findViewById(R.id.campoNombreRegister)
        campoCorreo = findViewById(R.id.campoCorreoRegister)
        campoPassword = findViewById(R.id.campoPasswordRegister)
        campoRepeatPassword = findViewById(R.id.campoRepeatPasswordRegister)
        btnRegister = findViewById(R.id.btnRegister)
        textoVolverALogin = findViewById(R.id.textoVolverALogin)
        cargando = findViewById(R.id.cargandoRegister)

        btnRegister.setOnClickListener {
            registrarUsuario()
        }

        textoVolverALogin.setOnClickListener {
            finish()
        }
    }

    private fun registrarUsuario() {
        val nombre = campoNombre.text.toString().trim()
        val correo = campoCorreo.text.toString().trim()
        val password = campoPassword.text.toString().trim()
        val repeatPassword = campoRepeatPassword.text.toString().trim()

        // 1. Validaciones en local
        if (nombre.isEmpty() || correo.isEmpty() || password.isEmpty() || repeatPassword.isEmpty()) {
            Toast.makeText(this, "Por favor, rellena todos los campos.", Toast.LENGTH_SHORT).show()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            Toast.makeText(this, "El correo electrónico no es válido.", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.length < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres.", Toast.LENGTH_SHORT).show()
            return
        }

        if (password != repeatPassword) {
            Toast.makeText(this, "Las contraseñas no coinciden.", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Mostrar la carga y desactivar botón
        mostrarCarga(true)

        // 3. Crear cuenta con Firebase Authentication (nunca guardar contraseña en Firestore)
        auth.createUserWithEmailAndPassword(correo, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid
                    if (uid != null) {
                        // Guardar perfil del usuario en la colección "usuarios" con documento = UID
                        guardarPerfilEnFirestore(uid, nombre, correo)
                    } else {
                        mostrarCarga(false)
                        Toast.makeText(this, "Error inesperado al crear la cuenta.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    // Fallo en Auth: mostrar mensaje de error en español
                    mostrarCarga(false)
                    val e = task.exception
                    val mensaje = when (e) {
                        is FirebaseAuthUserCollisionException -> "Este correo electrónico ya está registrado."
                        is FirebaseAuthWeakPasswordException -> "La contraseña debe tener al menos 6 caracteres."
                        is FirebaseAuthInvalidCredentialsException -> "El correo electrónico no es válido."
                        is FirebaseNetworkException -> "Sin conexión a internet. Comprueba tu red."
                        is FirebaseTooManyRequestsException -> "Demasiados intentos fallidos. Inténtalo más tarde."
                        else -> "Error al registrar la cuenta. Inténtalo de nuevo."
                    }
                    Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun guardarPerfilEnFirestore(uid: String, nombre: String, correo: String) {
        val datosUsuario = hashMapOf(
            "nombre" to nombre,
            "email" to correo,
            "fechaRegistro" to FieldValue.serverTimestamp()
        )

        db.collection("usuarios").document(uid)
            .set(datosUsuario)
            .addOnSuccessListener {
                // Registro completado con éxito sólo al guardar en Firestore
                Toast.makeText(this, "Registro completado con éxito.", Toast.LENGTH_SHORT).show()
                irAMainActivity()
            }
            .addOnFailureListener {
                // Si falla el guardado en Firestore, ocultar carga, avisar al usuario, cerrar sesión y volver a Login
                mostrarCarga(false)
                Toast.makeText(
                    this,
                    "Su cuenta se ha creado, pero no se ha podido guardar el perfil. Por favor, vuelva a intentarlo.",
                    Toast.LENGTH_LONG
                ).show()
                auth.signOut()
                finish()
            }
    }

    private fun mostrarCarga(cargandoActivo: Boolean) {
        cargando.visibility = if (cargandoActivo) View.VISIBLE else View.GONE
        btnRegister.isEnabled = !cargandoActivo
    }

    private fun irAMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
