package com.example.evaluacionpenka

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Pantalla 10: Modificar datos de usuario.
 * Recibe el índice del usuario seleccionado en la pantalla Listar,
 * precarga sus datos y permite Modificar o Eliminar (con confirmación).
 *
 * No hay API ni base de datos: los cambios se aplican directo sobre
 * UsuariosRepositorio (en memoria) para simular el flujo completo.
 */
class Modificar : AppCompatActivity() {

    private var idUsuario: Int = -1
    private lateinit var api: ApiClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_modificar)
        api = ApiClient(this)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val etNombres = findViewById<EditText>(R.id.et_nombres_modificar)
        val etApellidos = findViewById<EditText>(R.id.et_apellidos_modificar)
        val etEmail = findViewById<EditText>(R.id.et_email_modificar)
        val btnModificar = findViewById<Button>(R.id.btn_modificar)
        val btnEliminar = findViewById<Button>(R.id.btn_eliminar)

        idUsuario = intent.getIntExtra("id_usuario", -1)
        if (idUsuario < 0) {
            Validaciones.mostrarError(this, "No se encontró el usuario seleccionado.", "Usuario no válido")
            btnModificar.isEnabled = false
            btnEliminar.isEnabled = false
            return
        }

        intent.getStringExtra("nombre")?.let(etNombres::setText)
        intent.getStringExtra("apellidos")?.let(etApellidos::setText)
        intent.getStringExtra("email")?.let(etEmail::setText)

        btnModificar.setOnClickListener {
            val nombresTxt = etNombres.text.toString().trim()
            val apellidosTxt = etApellidos.text.toString().trim()
            val emailTxt = etEmail.text.toString().trim()

            when {
                nombresTxt.isEmpty() || apellidosTxt.isEmpty() || emailTxt.isEmpty() -> {
                    Validaciones.mostrarAdvertencia(
                        this,
                        "Nombres, apellidos y email son obligatorios."
                    )
                }
                !Validaciones.esNombreValido(nombresTxt) -> {
                    Validaciones.mostrarError(
                        this,
                        "Los nombres solo pueden contener letras y espacios.",
                        "Nombre inválido"
                    )
                }
                !Validaciones.esNombreValido(apellidosTxt) -> {
                    Validaciones.mostrarError(
                        this,
                        "Los apellidos solo pueden contener letras y espacios.",
                        "Apellido inválido"
                    )
                }
                !Validaciones.esEmailValido(emailTxt) -> {
                    Validaciones.mostrarError(
                        this,
                        "Ingresa un correo electrónico con un formato válido.",
                        "Formato inválido"
                    )
                }
                else -> {
                    btnModificar.isEnabled = false
                    api.post(
                        mapOf("accion" to "update", "id" to idUsuario.toString(), "nombre" to nombresTxt,
                            "apellidos" to apellidosTxt, "email" to emailTxt),
                        onSuccess = {
                            btnModificar.isEnabled = true
                            Validaciones.mostrarExito(this, "Usuario modificado correctamente.") { finish() }
                        },
                        onError = { mensaje ->
                            btnModificar.isEnabled = true
                            Validaciones.mostrarError(this, mensaje, "No se pudo modificar")
                        }
                    )
                }
            }
        }

        btnEliminar.setOnClickListener {
            Validaciones.mostrarConfirmacion(
                this,
                mensaje = "Esta acción eliminará el usuario seleccionado.",
                titulo = "¿Eliminar usuario?",
                textoConfirmar = "Sí, eliminar"
            ) {
                api.post(
                    mapOf("accion" to "delete", "id" to idUsuario.toString()),
                    onSuccess = { Validaciones.mostrarExito(this, "Usuario eliminado correctamente.") { finish() } },
                    onError = { mensaje ->
                        Validaciones.mostrarError(this, mensaje, "No se pudo eliminar")
                    }
                )
            }
        }
    }
}
