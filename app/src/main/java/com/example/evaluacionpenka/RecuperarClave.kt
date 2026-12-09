package com.example.evaluacionpenka

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class RecuperarClave : AppCompatActivity() {
    private lateinit var api: ApiClient
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_recuperar_clave)
        api = ApiClient(this)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val clave = findViewById<EditText>(R.id.editTextTextPassword4)
        val repetirClave = findViewById<EditText>(R.id.editTextTextPassword5)
        val btnCrear = findViewById<Button>(R.id.btn_crear)
        val email = intent.getStringExtra("email").orEmpty()

        btnCrear.setOnClickListener {
            val claveTxt = clave.text.toString()
            val repetirTxt = repetirClave.text.toString()

            when {
                claveTxt.isEmpty() || repetirTxt.isEmpty() -> {
                    Validaciones.mostrarAdvertencia(
                        this,
                        "Debes ingresar y confirmar tu nueva contraseña."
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
                    btnCrear.isEnabled = false
                    api.post(mapOf("accion" to "recover_reset", "email" to email, "clave" to claveTxt), { _ ->
                        btnCrear.isEnabled = true
                        Validaciones.mostrarExito(this, "Tu contraseña fue actualizada correctamente.") {
                            startActivity(Intent(this@RecuperarClave, MainActivity::class.java))
                        }
                    }, { mensaje ->
                        btnCrear.isEnabled = true
                        Validaciones.mostrarError(this, mensaje, "No se pudo actualizar")
                    })
                }
            }
        }
    }
}
