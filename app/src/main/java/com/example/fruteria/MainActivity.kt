package com.example.fruteria

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private val chatRepository = ChatRepository()
    private var listenerUnread: com.google.firebase.firestore.ListenerRegistration? = null

    private var fotoPath: String? = null
    private var archivoFotoActual: File? = null

    private lateinit var clienteUbicacion: FusedLocationProviderClient
    private var latitud: Double? = null
    private var longitud: Double? = null

    private lateinit var ivFoto: ImageView
    private lateinit var textoUbicacion: TextView
    private lateinit var textoSaludo: TextView
    private lateinit var ivMensajesNoLeidos: ImageView
    private lateinit var botonCerrarSesion: Button

    // (1) Lanzador para pedir permiso de Cámara
    private val pedirPermisoCamara = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) lanzarCamara()
        else Toast.makeText(
            this,
            "Sin permiso no puedo hacer la foto",
            Toast.LENGTH_SHORT
        ).show()
    }

    // (2) Lanzador para abrir la cámara y guardar la foto tomada
    private val hacerFoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { exito: Boolean ->
        val archivo = archivoFotoActual
        if (exito && archivo != null) {
            fotoPath = archivo.absolutePath
            val bitmap = Fotos.cargar(fotoPath)
            ivFoto.setImageBitmap(bitmap)
            ivFoto.visibility = View.VISIBLE
        } else {
            archivo?.delete()
        }
    }

    // (3) Lanzador para pedir permisos de Ubicación GPS
    private val pedirPermisosUbicacion = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        val fina = resultado[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val aproximada = resultado[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fina || aproximada) obtenerUbicacion()
        else Toast.makeText(
            this,
            "Sin permiso no puedo saber dónde estás",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Verificar si hay sesión de usuario activa
        val usuarioActual = auth.currentUser
        if (usuarioActual == null) {
            irALoginActivity()
            return
        }

        clienteUbicacion = LocationServices.getFusedLocationProviderClient(this)

        // Relacionamos los elementos del diseño con el código.
        textoSaludo = findViewById(R.id.textoSaludo)
        ivMensajesNoLeidos = findViewById(R.id.ivMensajesNoLeidos)
        botonCerrarSesion = findViewById(R.id.botonCerrarSesion)

        ivMensajesNoLeidos.setOnClickListener {
            val intent = Intent(this, UsuariosActivity::class.java)
            startActivity(intent)
        }

        val campoNombre = findViewById<EditText>(R.id.campoNombre)
        val campoPrecio = findViewById<EditText>(R.id.campoPrecio)
        val grupoTipo = findViewById<RadioGroup>(R.id.grupoTipo)
        val botonAnadir = findViewById<Button>(R.id.botonAnadir)
        val botonCatalogo = findViewById<Button>(R.id.botonCatalogo)

        val botonMiPerfil: ImageButton = findViewById(R.id.botonMiPerfil)
        val botonUsuarios: ImageButton = findViewById(R.id.botonUsuarios)
        val botonComunidad: ImageButton = findViewById(R.id.botonComunidad)

        val botonCamara: ImageButton = findViewById(R.id.botonCamara)
        val botonUbicacion: ImageButton = findViewById(R.id.botonUbicacion)

        ivFoto = findViewById(R.id.ivFoto)
        textoUbicacion = findViewById(R.id.textoUbicacion)

        // Cargar el nombre del usuario desde Firestore
        cargarPerfilUsuario(usuarioActual.uid)

        // Botón Cerrar sesión
        botonCerrarSesion.setOnClickListener {
            auth.signOut()
            irALoginActivity()
        }

        // Botones de Navegación del Usuario y Comunidad
        botonMiPerfil.setOnClickListener {
            val intent = Intent(this, MiPerfilActivity::class.java)
            startActivity(intent)
        }

        botonUsuarios.setOnClickListener {
            val intent = Intent(this, UsuariosActivity::class.java)
            startActivity(intent)
        }

        botonComunidad.setOnClickListener {
            val intent = Intent(this, ComunidadActivity::class.java)
            startActivity(intent)
        }

        // Listeners para los botones de fotos y GPS
        botonCamara.setOnClickListener { pulsarBotonFoto() }
        botonUbicacion.setOnClickListener { pulsarBotonUbicacion() }

        // Abre la pantalla con los productos guardados.
        botonCatalogo.setOnClickListener {
            val intent = Intent(this, CatalogoActivity::class.java)
            startActivity(intent)
        }

        botonAnadir.setOnClickListener {

            // Recogemos lo que ha escrito el usuario.
            val nombre = campoNombre.text.toString().trim()
            val precioTexto = campoPrecio.text.toString().trim()

            // Aceptamos coma o punto y convertimos el precio a número.
            val precio = precioTexto.replace(",", ".").toDoubleOrNull()

            if (nombre.isEmpty()) {
                Toast.makeText(
                    this,
                    "Introduce el nombre del producto",
                    Toast.LENGTH_SHORT
                ).show()

            } else if (precio == null || !precio.isFinite() || precio <= 0) {
                Toast.makeText(
                    this,
                    "Introduce un precio válido mayor que cero",
                    Toast.LENGTH_SHORT
                ).show()

            } else if (grupoTipo.checkedRadioButtonId == -1) {
                Toast.makeText(
                    this,
                    "Selecciona fruta o verdura",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                // Comprobamos qué tipo ha seleccionado.
                val tipo = if (grupoTipo.checkedRadioButtonId == R.id.opcionFruta) {
                    "Fruta"
                } else {
                    "Verdura"
                }

                // Guardamos el alimento en la base de datos de Room con foto y ubicación opcionales asociados al usuario actual.
                val currentUid = auth.currentUser?.uid ?: ""
                val dao = AppDatabase.obtener(this).alimentoDao()
                lifecycleScope.launch {
                    val alimento = Alimento(
                        nombre = nombre,
                        precio = precio,
                        tipo = tipo,
                        latitud = latitud,
                        longitud = longitud,
                        fotoPath = fotoPath,
                        userUid = currentUid
                    )
                    dao.insertar(alimento)
                }

                // Abrimos la ficha y enviamos los datos del producto.
                val intent = Intent(this, DetalleActivity::class.java)

                intent.putExtra("NOMBRE_EXTRA", nombre)
                intent.putExtra("PRECIO_EXTRA", precio)
                intent.putExtra("TIPO_EXTRA", tipo)
                if (fotoPath != null) {
                    intent.putExtra("FOTO_EXTRA", fotoPath)
                }
                if (latitud != null && longitud != null) {
                    intent.putExtra("LATITUD_EXTRA", latitud!!)
                    intent.putExtra("LONGITUD_EXTRA", longitud!!)
                }

                startActivity(intent)

                Toast.makeText(
                    this,
                    "Producto añadido: $nombre",
                    Toast.LENGTH_SHORT
                ).show()

                // Limpiamos el formulario y reseteamos variables para añadir otro producto.
                campoNombre.text.clear()
                campoPrecio.text.clear()
                grupoTipo.clearCheck()
                fotoPath = null
                archivoFotoActual = null
                latitud = null
                longitud = null
                ivFoto.setImageDrawable(null)
                ivFoto.visibility = View.GONE
                textoUbicacion.text = "Sin ubicación"
            }
        }
    }

    private fun pulsarBotonFoto() {
        val permiso = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        if (permiso == PackageManager.PERMISSION_GRANTED) {
            lanzarCamara()
        } else {
            pedirPermisoCamara.launch(Manifest.permission.CAMERA)
        }
    }

    private fun lanzarCamara() {
        val archivo = Fotos.crearArchivo(this)
        archivoFotoActual = archivo
        hacerFoto.launch(Fotos.uriDe(this, archivo))
    }

    private fun tienePermisoUbicacion(): Boolean {
        val fina = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val aprox = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fina == PackageManager.PERMISSION_GRANTED || aprox == PackageManager.PERMISSION_GRANTED
    }

    private fun pulsarBotonUbicacion() {
        if (tienePermisoUbicacion()) {
            obtenerUbicacion()
        } else {
            pedirPermisosUbicacion.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun obtenerUbicacion() {
        clienteUbicacion
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { ubicacion: Location? ->
                if (ubicacion != null) {
                    latitud = ubicacion.latitude
                    longitud = ubicacion.longitude
                    textoUbicacion.text = String.format(
                        Locale.getDefault(),
                        "Ubicación: %.4f, %.4f",
                        ubicacion.latitude,
                        ubicacion.longitude
                    )
                } else {
                    Toast.makeText(
                        this,
                        "No se ha podido obtener la ubicación",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
    }

    override fun onStart() {
        super.onStart()
        if (auth.currentUser == null) {
            irALoginActivity()
            return
        }

        // Escuchar mensajes no leídos en tiempo real para mostrar el icono con indicador rojo
        listenerUnread?.remove()
        listenerUnread = chatRepository.escucharMensajesPendientes { setUids ->
            if (setUids.isNotEmpty()) {
                ivMensajesNoLeidos.visibility = View.VISIBLE
            } else {
                ivMensajesNoLeidos.visibility = View.GONE
            }
        }
    }

    override fun onStop() {
        super.onStop()
        listenerUnread?.remove()
        listenerUnread = null
    }

    override fun onResume() {
        super.onResume()
        // Actualizar saludo por si el usuario cambió su nombre en "Mi Perfil"
        val uid = auth.currentUser?.uid
        if (uid != null) {
            cargarPerfilUsuario(uid)
        }
    }

    private fun cargarPerfilUsuario(uid: String) {
        db.collection("usuarios").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    // Documento existe: mostrar el saludo con su nombre
                    val nombre = document.getString("nombre") ?: ""
                    if (nombre.isNotEmpty()) {
                        textoSaludo.text = "¡Hola, $nombre!"
                    } else {
                        textoSaludo.text = "¡Hola!"
                    }
                } else if (document != null && !document.exists()) {
                    // Documento realmente inexistente en Firestore (usuario antiguo)
                    // Permitir introducir el nombre y completar perfil sin sobrescribir perfiles existentes
                    mostrarDialogoCompletarPerfil(uid)
                } else {
                    textoSaludo.text = "¡Hola!"
                }
            }
            .addOnFailureListener {
                // No confundir un error de conexión con un documento inexistente
                textoSaludo.text = "¡Hola!"
            }
    }

    private fun mostrarDialogoCompletarPerfil(uid: String) {
        val inputNombre = EditText(this)
        inputNombre.hint = "Escribe tu nombre"

        val margin = (16 * resources.displayMetrics.density).toInt()
        val container = android.widget.FrameLayout(this)
        val params = android.widget.FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.leftMargin = margin
        params.rightMargin = margin
        inputNombre.layoutParams = params
        container.addView(inputNombre)

        android.app.AlertDialog.Builder(this)
            .setTitle("Completar perfil")
            .setMessage("No hemos encontrado tu perfil. Introduce tu nombre para completarlo:")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("Guardar") { _, _ ->
                val nombreIngresado = inputNombre.text.toString().trim()
                if (nombreIngresado.isNotEmpty()) {
                    val datosUsuario = hashMapOf(
                        "nombre" to nombreIngresado,
                        "descripcion" to "",
                        "fotoUrl" to "",
                        "fechaRegistro" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )
                    db.collection("usuarios").document(uid).set(datosUsuario)
                        .addOnSuccessListener {
                            textoSaludo.text = "¡Hola, $nombreIngresado!"
                            Toast.makeText(this, "Perfil completado correctamente", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener {
                            textoSaludo.text = "¡Hola, $nombreIngresado!"
                        }
                } else {
                    Toast.makeText(this, "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show()
                    mostrarDialogoCompletarPerfil(uid)
                }
            }
            .show()
    }

    private fun irALoginActivity() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
