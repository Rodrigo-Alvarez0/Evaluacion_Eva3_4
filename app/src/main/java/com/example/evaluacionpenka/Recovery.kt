package com.example.evaluacionpenka

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.widget.Button
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class Recovery : AppCompatActivity() {
    private lateinit var api: ApiClient
    private var cuentaRegresiva: CountDownTimer? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_recovery)
        api = ApiClient(this)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.recovery)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val emailRecovery = findViewById<EditText>(R.id.ingrese_correo_recovery)

        val cod1 = findViewById<EditText>(R.id.cod1)
        val cod2 = findViewById<EditText>(R.id.cod2)
        val cod3 = findViewById<EditText>(R.id.cod3)
        val cod4 = findViewById<EditText>(R.id.cod4)
        val cod5 = findViewById<EditText>(R.id.cod5)
        val contador = findViewById<android.widget.TextView>(R.id.txt_cuenta_regresiva)

        val campos = listOf(cod1, cod2, cod3, cod4, cod5)

        for (i in campos.indices) {
            val actual = campos[i]

            // Avanza al siguiente campo al escribir
            actual.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1 && i < campos.size - 1) {
                        campos[i + 1].requestFocus()
                    }
                }
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            })

            // Retrocede al campo anterior con backspace si está vacío
            actual.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN &&
                    keyCode == KeyEvent.KEYCODE_DEL &&
                    actual.text.isEmpty() && i > 0
                ) {
                    campos[i - 1].requestFocus()
                    campos[i - 1].text.clear()
                }
                false
            }
        }

        val btnRecovery = findViewById<Button>(R.id.btn_Recuperar)
        val btnVerificar = findViewById<Button>(R.id.btn_verificar_codigo)

        btnRecovery.setOnClickListener {
            val emailTxt = emailRecovery.text.toString().trim()

            when {
                emailTxt.isEmpty() -> {
                    Validaciones.mostrarAdvertencia(
                        this,
                        "Debes ingresar tu correo electrónico para recuperar la contraseña."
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
                    btnRecovery.isEnabled = false
                    api.post(mapOf("accion" to "recover_request", "email" to emailTxt), { json ->
                        btnRecovery.isEnabled = true
                        val codigo = json.optString("codigo")
                        cuentaRegresiva?.cancel()
                        cuentaRegresiva = object : CountDownTimer(90_000, 1_000) {
                            override fun onTick(millisUntilFinished: Long) {
                                val segundos = millisUntilFinished / 1000
                                contador.text = if (codigo.length == 5) {
                                    "Código $codigo · $segundos segundos"
                                } else {
                                    "Código válido: $segundos segundos"
                                }
                            }
                            override fun onFinish() { contador.text = "Código vencido. Solicita otro." }
                        }.start()
                        val aviso = if (codigo.length == 5) {
                            "Tu código es $codigo. Escríbelo en los cinco casilleros."
                        } else {
                            "Código enviado a tu correo."
                        }
                        Validaciones.mostrarExito(this, aviso)
                    }, { mensaje ->
                        btnRecovery.isEnabled = true
                        Validaciones.mostrarError(this, mensaje, "No se pudo enviar el código")
                    })
                }
            }
        }

        btnVerificar.setOnClickListener {
            val emailTxt = emailRecovery.text.toString().trim()
            val codigo = campos.joinToString("") { it.text.toString() }
            if (!Validaciones.esEmailValido(emailTxt) || codigo.length != 5) {
                Validaciones.mostrarAdvertencia(this, "Ingresa un correo válido y el código completo.")
            } else {
                api.post(mapOf("accion" to "recover_verify", "email" to emailTxt, "codigo" to codigo), { _ ->
                    cuentaRegresiva?.cancel()
                    Validaciones.mostrarExito(
                        this,
                        "El código fue verificado correctamente. Ahora puedes crear una nueva contraseña.",
                        "Código correcto",
                    ) {
                        startActivity(
                            Intent(this@Recovery, RecuperarClave::class.java)
                                .putExtra("email", emailTxt)
                        )
                    }
                }, { mensaje ->
                    Validaciones.mostrarError(
                        this,
                        mensaje,
                        "Código incorrecto o vencido"
                    )
                })
            }
        }
    }

    override fun onDestroy() {
        cuentaRegresiva?.cancel()
        super.onDestroy()
    }
}
