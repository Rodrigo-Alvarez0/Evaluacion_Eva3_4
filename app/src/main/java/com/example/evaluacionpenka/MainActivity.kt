package com.example.evaluacionpenka

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import cn.pedant.SweetAlert.SweetAlertDialog

class MainActivity : AppCompatActivity() {
    private lateinit var api: ApiClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        api = ApiClient(this)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.recovery)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val txtIr = findViewById<TextView>(R.id.txt_registrarme)

        txtIr.setOnClickListener {
            val intent = Intent(this@MainActivity, Register::class.java)
            startActivity(intent)
        }

        val txtolvidar = findViewById<TextView>(R.id.olvidaste_contraseña)

        txtolvidar.setOnClickListener {
            val intent = Intent(this@MainActivity, Recovery::class.java)
            startActivity(intent)
        }

        val correo = findViewById<EditText>(R.id.correo_login)
        val clave = findViewById<EditText>(R.id.contraseña_login)
        val btn_principal = findViewById<Button>(R.id.btn_ingresar)

        btn_principal.setOnClickListener {
            val emailTxt = correo.text.toString().trim()
            val claveTxt = clave.text.toString()

            when {
                emailTxt.isEmpty() || claveTxt.isEmpty() -> {
                    Validaciones.mostrarAdvertencia(
                        this,
                        "Debes ingresar tu usuario/email y tu contraseña para continuar."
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
                    btn_principal.isEnabled = false

                    val pDialog = SweetAlertDialog(this, SweetAlertDialog.PROGRESS_TYPE)
                    pDialog.titleText = "Ingresando..."
                    pDialog.setCancelable(false)
                    pDialog.show()

                    api.post(
                        mapOf("accion" to "login", "email" to emailTxt, "clave" to claveTxt),
                        onSuccess = { json ->
                            Sesion.guardar(this@MainActivity, json)
                            pDialog.dismissWithAnimation()
                            btn_principal.isEnabled = true
                            startActivity(Intent(this@MainActivity, MenuPrincipal::class.java))
                        },
                        onError = { mensaje ->
                            pDialog.dismissWithAnimation()
                            btn_principal.isEnabled = true
                            Validaciones.mostrarError(this, mensaje, "No se pudo iniciar sesión")
                        }
                    )
                }
            }
        }
    }
}
