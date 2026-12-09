package com.example.evaluacionpenka

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class Register : AppCompatActivity() {
    private lateinit var api: ApiClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)
        api = ApiClient(this)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.recovery)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val nombre = findViewById<EditText>(R.id.nombre_register)
        val apellidos = findViewById<EditText>(R.id.Apellidos_register)
        val email = findViewById<EditText>(R.id.email_register)
        val clave = findViewById<EditText>(R.id.contraseña_register)
        val repetirClave = findViewById<EditText>(R.id.repetir_clave_register)
        val btn_registrar = findViewById<Button>(R.id.boton_registrar)

        btn_registrar.setOnClickListener {
            val nombreTxt = nombre.text.toString().trim()
            val apellidosTxt = apellidos.text.toString().trim()
            val emailTxt = email.text.toString().trim()
            val claveTxt = clave.text.toString()
            val repetirTxt = repetirClave.text.toString()

            when {
                nombreTxt.isEmpty() || apellidosTxt.isEmpty() || emailTxt.isEmpty() ||
                        claveTxt.isEmpty() || repetirTxt.isEmpty() -> {
                    Validaciones.mostrarAdvertencia(this, "Todos los campos son obligatorios.")
                }
                !Validaciones.esEmailValido(emailTxt) -> {
                    Validaciones.mostrarError(
                        this,
                        "Ingresa un correo electrónico con un formato válido.",
                        "Formato inválido"
                    )
                }
                !Validaciones.esClaveRobusta(claveTxt) -> {
                    Validaciones.mostrarError(
                        this,
                        "La contraseña debe tener mínimo 8 caracteres e incluir mayúscula, minúscula, número y carácter especial.",
                        "Contraseña débil"
                    )
                }
                claveTxt != repetirTxt -> {
                    Validaciones.mostrarError(
                        this,
                        "Las contraseñas ingresadas no coinciden.",
                        "Las claves no coinciden"
                    )
                }
                else -> {
                    btn_registrar.isEnabled = false
                    api.post(
                        mapOf(
                            "accion" to "register",
                            "nombre" to nombreTxt,
                            "apellidos" to apellidosTxt,
                            "email" to emailTxt,
                            "clave" to claveTxt
                        ),
                        onSuccess = {
                            btn_registrar.isEnabled = true
                            Validaciones.mostrarExito(this, "Usuario registrado correctamente.") {
                                startActivity(Intent(this@Register, MainActivity::class.java))
                            }
                        },
                        onError = { mensaje ->
                            btn_registrar.isEnabled = true
                            Validaciones.mostrarError(this, mensaje, "No se pudo registrar")
                        }
                    )
                }
            }
        }
    }
}
