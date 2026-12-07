package com.example.fruteria

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import java.io.File

class CrearPublicacionActivity : ComponentActivity() {

    private lateinit var viewModel: CrearPublicacionViewModel

    private lateinit var campoTexto: EditText
    private lateinit var btnCamara: ImageButton
    private lateinit var btnGaleria: Button
    private lateinit var ivVistaPrevia: ImageView
    private lateinit var btnPublicar: Button
    private lateinit var btnVolver: Button
    private lateinit var cargando: ProgressBar

    private var archivoFotoSeleccionada: File? = null

    // Permiso de Cámara
    private val pedirPermisoCamara = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) lanzarCamara()
        else Toast.makeText(this, "Sin permiso no puedo abrir la cámara", Toast.LENGTH_SHORT).show()
    }

    // Cámara foto
    private val hacerFoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { exito: Boolean ->
        val archivo = archivoFotoSeleccionada
        if (exito && archivo != null) {
            val bitmap = Fotos.cargar(archivo.absolutePath)
            ivVistaPrevia.setImageBitmap(bitmap)
            ivVistaPrevia.visibility = View.VISIBLE
        } else {
            archivo?.delete()
            archivoFotoSeleccionada = null
        }
    }

    // Galería
    private val elegirDeGaleria = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val ruta = Fotos.copiarDesdeUri(this, uri)
            if (ruta != null) {
                archivoFotoSeleccionada = File(ruta)
                val bitmap = Fotos.cargar(ruta)
                ivVistaPrevia.setImageBitmap(bitmap)
                ivVistaPrevia.visibility = View.VISIBLE
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_crear_publicacion)

        viewModel = ViewModelProvider(this)[CrearPublicacionViewModel::class.java]

        campoTexto = findViewById(R.id.campoTextoPublicacion)
        btnCamara = findViewById(R.id.btnCamaraPublicacion)
        btnGaleria = findViewById(R.id.btnGaleriaPublicacion)
        ivVistaPrevia = findViewById(R.id.ivVistaPreviaPublicacion)
        btnPublicar = findViewById(R.id.btnPublicar)
        btnVolver = findViewById(R.id.btnVolverCrearPublicacion)
        cargando = findViewById(R.id.cargandoCrearPublicacion)

        // Verificar si se ha recibido texto preparado (por ejemplo desde DetalleActivity)
        val textoPreparado = intent.getStringExtra("TEXTO_PREPARADO_EXTRA")
        if (!textoPreparado.isNullOrEmpty()) {
            campoTexto.setText(textoPreparado)
        }

        btnCamara.setOnClickListener { pulsarBotonCamara() }
        btnGaleria.setOnClickListener { pulsarBotonGaleria() }

        btnPublicar.setOnClickListener {
            val texto = campoTexto.text.toString().trim()
            viewModel.publicar(texto, archivoFotoSeleccionada)
        }

        btnVolver.setOnClickListener {
            finish()
        }

        observarViewModel()
    }

    private fun pulsarBotonCamara() {
        val permiso = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        if (permiso == PackageManager.PERMISSION_GRANTED) {
            lanzarCamara()
        } else {
            pedirPermisoCamara.launch(Manifest.permission.CAMERA)
        }
    }

    private fun lanzarCamara() {
        val archivo = Fotos.crearArchivo(this)
        archivoFotoSeleccionada = archivo
        hacerFoto.launch(Fotos.uriDe(this, archivo))
    }

    private fun pulsarBotonGaleria() {
        elegirDeGaleria.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    private fun observarViewModel() {
        viewModel.cargando.observe(this) { esCargando ->
            cargando.visibility = if (esCargando) View.VISIBLE else View.GONE
            btnPublicar.isEnabled = !esCargando
            btnCamara.isEnabled = !esCargando
            btnGaleria.isEnabled = !esCargando
        }

        viewModel.exito.observe(this) { exito ->
            if (exito) {
                Toast.makeText(this, "Publicación creada con éxito.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        viewModel.mensajeError.observe(this) { error ->
            if (!error.isNullOrEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show()
                viewModel.limpiarMensajeError()
            }
        }
    }
}
