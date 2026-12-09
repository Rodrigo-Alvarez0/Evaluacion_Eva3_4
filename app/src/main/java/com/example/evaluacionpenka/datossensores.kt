package com.example.evaluacionpenka

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray
import org.json.JSONObject

class datossensores : AppCompatActivity() {
    private lateinit var api: ApiClient
    private lateinit var txtRol: TextView
    private lateinit var txtConexion: TextView
    private lateinit var txtBarrera: TextView
    private lateinit var txtResultado: TextView
    private lateinit var txtPersona: TextView
    private lateinit var inputCodigo: EditText
    private lateinit var listaSensores: LinearLayout
    private lateinit var listaEventos: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private var eventoActualId = 0
    private var refrescando = false
    private var refrescoPendiente = false

    private val poll = object : Runnable {
        override fun run() {
            refrescar()
            handler.postDelayed(this, 3_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_datossensores)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        api = ApiClient(this)
        txtRol = findViewById(R.id.txt_rol)
        txtConexion = findViewById(R.id.txt_conexion)
        txtBarrera = findViewById(R.id.txt_estado_barrera)
        txtResultado = findViewById(R.id.txt_evento_resultado)
        txtPersona = findViewById(R.id.txt_evento_persona)
        inputCodigo = findViewById(R.id.input_codigo)
        listaSensores = findViewById(R.id.lista_sensores)
        listaEventos = findViewById(R.id.lista_eventos)

        val admin = Sesion.esAdministrador(this)
        val quien = Sesion.nombre(this).ifBlank { if (admin) "Administrador" else "Operador" }
        txtRol.text = if (admin) "$quien · Administrador · ESP32" else "$quien · Operador · llavero digital"
        findViewById<View>(R.id.grupo_admin).visibility = if (admin) View.VISIBLE else View.GONE

        val tipos = ArrayAdapter(this, R.layout.item_spinner, listOf("Llavero", "Tarjeta"))
        tipos.setDropDownViewResource(R.layout.item_spinner)
        findViewById<Spinner>(R.id.sp_tipo).adapter = tipos

        val estados = ArrayAdapter(
            this,
            R.layout.item_spinner,
            listOf("ACTIVO", "INACTIVO", "PERDIDO", "BLOQUEADO")
        )
        estados.setDropDownViewResource(R.layout.item_spinner)
        findViewById<Spinner>(R.id.sp_estado).adapter = estados

        findViewById<Button>(R.id.btn_abrir).setOnClickListener { enviarComando("ABRIR") }
        findViewById<Button>(R.id.btn_cerrar).setOnClickListener { enviarComando("CERRAR") }
        findViewById<Button>(R.id.btn_permitir).setOnClickListener { enviarComando("PERMITIR") }
        findViewById<Button>(R.id.btn_denegar).setOnClickListener { enviarComando("DENEGAR") }
        findViewById<Button>(R.id.btn_registrar).setOnClickListener { registrarSensor() }
    }

    override fun onStart() {
        super.onStart()
        handler.removeCallbacks(poll)
        handler.post(poll)
    }

    override fun onStop() {
        handler.removeCallbacks(poll)
        super.onStop()
    }

    private fun refrescar() {
        if (isFinishing) return
        if (refrescando) {
            refrescoPendiente = true
            return
        }
        refrescando = true
        api.post(
            mapOf(
                "accion" to "panel_acceso",
                "id_usuario" to Sesion.idUsuario(this).toString()
            ),
            onSuccess = { json ->
                terminarRefresco()
                if (!isFinishing) pintarPanel(json)
            },
            onError = { mensaje ->
                terminarRefresco()
                if (!isFinishing) {
                    txtConexion.text = mensaje
                    txtConexion.setTextColor(Color.parseColor("#B3261E"))
                }
            },
            url = ApiConfig.ESP32_URL
        )
    }

    private fun terminarRefresco() {
        refrescando = false
        if (refrescoPendiente && !isFinishing) {
            refrescoPendiente = false
            refrescar()
        }
    }

    private fun pintarPanel(json: JSONObject) {
        txtConexion.text = "Módulo ESP32 en línea"
        txtConexion.setTextColor(Color.parseColor("#246B36"))

        val abierta = json.optString("barrera").equals("ABIERTA", ignoreCase = true)
        txtBarrera.text = if (abierta) "Estado: ABIERTA" else "Estado: CERRADA"
        txtBarrera.setTextColor(Color.parseColor(if (abierta) "#246B36" else "#B3261E"))

        val actual = json.optJSONObject("evento_actual")
        if (actual == null) {
            eventoActualId = 0
            txtResultado.text = "Esperando lectura del ESP32"
            txtResultado.setTextColor(Color.parseColor("#292B27"))
            txtPersona.text = "Acerca una tarjeta o llavero al lector RFID"
        } else {
            eventoActualId = actual.optInt("id_evento", actual.optInt("id", 0))
            val resultado = actual.optString("resultado")
            txtResultado.text = etiquetaResultado(resultado)
            txtResultado.setTextColor(colorResultado(resultado))
            txtPersona.text = listOf(
                actual.optString("nombre").ifBlank { "Desconocido" },
                actual.optString("codigo_sensor", actual.optString("codigo", "")),
                etiquetaTipo(actual.optString("tipo_evento")),
                actual.optString("fecha_hora")
            ).filter { it.isNotBlank() }.joinToString(" · ")
        }

        if (Sesion.esAdministrador(this)) {
            pintarSensores(json.optJSONArray("sensores"))
        }
        pintarEventos(json.optJSONArray("eventos"))
    }

    private fun pintarSensores(sensores: JSONArray?) {
        listaSensores.removeAllViews()
        if (sensores == null || sensores.length() == 0) {
            listaSensores.addView(textoVacio("No hay sensores registrados."))
            return
        }
        for (i in 0 until sensores.length()) {
            val sensor = sensores.getJSONObject(i)
            val id = sensor.optInt("id_sensor")
            val vista = layoutInflater.inflate(R.layout.item_sensor, listaSensores, false)
            vista.findViewById<TextView>(R.id.txt_sensor_codigo).text =
                sensor.optString("codigo_sensor")
            vista.findViewById<TextView>(R.id.txt_sensor_detalle).text =
                "${sensor.optString("tipo")} · ${sensor.optString("estado")}"
            vista.findViewById<Button>(R.id.btn_activar).setOnClickListener {
                cambiarEstado(id, "ACTIVO")
            }
            vista.findViewById<Button>(R.id.btn_desactivar).setOnClickListener {
                cambiarEstado(id, "INACTIVO")
            }
            vista.findViewById<Button>(R.id.btn_perdido).setOnClickListener {
                cambiarEstado(id, "PERDIDO")
            }
            vista.findViewById<Button>(R.id.btn_bloquear).setOnClickListener {
                cambiarEstado(id, "BLOQUEADO")
            }
            listaSensores.addView(vista)
        }
    }

    private fun pintarEventos(eventos: JSONArray?) {
        listaEventos.removeAllViews()
        if (eventos == null || eventos.length() == 0) {
            listaEventos.addView(textoVacio("Aún no hay eventos de acceso."))
            return
        }
        for (i in 0 until eventos.length()) {
            val evento = eventos.getJSONObject(i)
            val vista = layoutInflater.inflate(R.layout.item_evento, listaEventos, false)
            val resultado = evento.optString("resultado")
            val titulo = vista.findViewById<TextView>(R.id.txt_evento_titulo)
            titulo.text = "${etiquetaResultado(resultado)} · ${evento.optString("fecha_hora")}"
            titulo.setTextColor(colorResultado(resultado))
            vista.findViewById<TextView>(R.id.txt_evento_detalle).text = listOf(
                evento.optString("nombre").ifBlank { "Desconocido" },
                evento.optString("codigo_sensor"),
                etiquetaTipo(evento.optString("tipo_evento"))
            ).filter { it.isNotBlank() }.joinToString(" · ")
            listaEventos.addView(vista)
        }
    }

    private fun textoVacio(mensaje: String): TextView {
        return TextView(this).apply {
            text = mensaje
            setTextColor(Color.parseColor("#60645A"))
            textSize = 14f
            setPadding(0, 16, 0, 8)
        }
    }

    private fun registrarSensor() {
        val codigo = inputCodigo.text.toString().trim()
        if (codigo.length < 4) {
            Validaciones.mostrarAdvertencia(this, "Ingresa el código MAC o UID de la tarjeta o llavero.")
            return
        }
        val params = mutableMapOf(
            "accion" to "registrar_sensor",
            "codigo" to codigo,
            "tipo" to findViewById<Spinner>(R.id.sp_tipo).selectedItem.toString(),
            "estado" to findViewById<Spinner>(R.id.sp_estado).selectedItem.toString(),
            "id_usuario" to Sesion.idUsuario(this).toString()
        )
        val departamento = Sesion.idDepartamento(this)
        if (departamento > 0) params["id_departamento"] = departamento.toString()

        api.post(params, onSuccess = {
            inputCodigo.text.clear()
            Validaciones.mostrarExito(this, "El sensor quedó registrado para el ESP32.")
            refrescar()
        }, onError = { mensaje ->
            Validaciones.mostrarError(this, mensaje, "No se pudo registrar")
        }, url = ApiConfig.ESP32_URL)
    }

    private fun cambiarEstado(idSensor: Int, estado: String) {
        api.post(
            mapOf(
                "accion" to "cambiar_estado_sensor",
                "id_sensor" to idSensor.toString(),
                "estado" to estado,
                "id_usuario" to Sesion.idUsuario(this).toString()
            ),
            onSuccess = { refrescar() },
            onError = { mensaje ->
                Validaciones.mostrarError(this, mensaje, "No se pudo cambiar el estado")
            },
            url = ApiConfig.ESP32_URL
        )
    }

    private fun enviarComando(comando: String) {
        val params = mutableMapOf(
            "accion" to "comando_esp32",
            "comando" to comando,
            "id_usuario" to Sesion.idUsuario(this).toString()
        )
        if (eventoActualId > 0) params["id_evento"] = eventoActualId.toString()
        api.post(params, onSuccess = { refrescar() }, onError = { mensaje ->
            Validaciones.mostrarError(this, mensaje, "El ESP32 no recibió la orden")
        }, url = ApiConfig.ESP32_URL)
    }

    private fun etiquetaResultado(resultado: String): String {
        val valor = resultado.uppercase()
        return when {
            valor.contains("PERMIT") || valor.contains("VALID") -> "Acceso válido"
            valor.contains("DENEG") || valor.contains("RECHAZ") || valor.contains("FALL") -> "Acceso fallido"
            valor.isBlank() -> "Sin resultado"
            else -> resultado
        }
    }

    private fun etiquetaTipo(tipo: String): String = when (tipo.uppercase()) {
        "ACCESO_VALIDO" -> "RFID válido"
        "ACCESO_RECHAZADO" -> "RFID rechazado"
        "APERTURA_MANUAL" -> "Apertura manual"
        "CIERRE_MANUAL" -> "Cierre manual"
        "PERMITIR_APP" -> "Permitido desde la app"
        "DENEGAR_APP" -> "Denegado desde la app"
        else -> tipo
    }

    private fun colorResultado(resultado: String): Int {
        val valor = resultado.uppercase()
        return when {
            valor.contains("PERMIT") || valor.contains("VALID") -> Color.parseColor("#246B36")
            valor.contains("DENEG") || valor.contains("RECHAZ") || valor.contains("FALL") -> Color.parseColor("#B3261E")
            else -> Color.parseColor("#795700")
        }
    }
}
