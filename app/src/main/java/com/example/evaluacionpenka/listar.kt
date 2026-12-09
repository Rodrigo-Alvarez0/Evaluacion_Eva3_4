package com.example.evaluacionpenka

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ListView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray
import java.text.Normalizer

/**
 * Pantalla 9: Listado de usuarios.
 * Muestra Nombre + Apellidos (y Email si existe) y permite filtrar por
 * nombre o apellido sin distinguir mayúsculas/minúsculas ni acentos.
 * Al tocar un usuario se abre la pantalla Modificar con sus datos.
 *
 * No hay API ni base de datos: los usuarios vienen de UsuariosRepositorio (en memoria).
 */
class listar : AppCompatActivity() {

    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var etBuscar: EditText
    private var todosLosUsuarios: List<Usuario> = emptyList()
    private var usuariosMostrados: MutableList<Usuario> = mutableListOf()
    private lateinit var api: ApiClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_listar)
        api = ApiClient(this)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        etBuscar = findViewById(R.id.et_buscar)
        val lvUsuarios = findViewById<ListView>(R.id.lv_usuarios)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, android.R.id.text1, mutableListOf())
        lvUsuarios.adapter = adapter

        cargarUsuarios()

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                actualizarLista(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        lvUsuarios.setOnItemClickListener { _, _, position, _ ->
            val usuarioSeleccionado = usuariosMostrados[position]
            val intent = Intent(this@listar, Modificar::class.java)
            intent.putExtra("id_usuario", usuarioSeleccionado.id)
            intent.putExtra("nombre", usuarioSeleccionado.nombre)
            intent.putExtra("apellidos", usuarioSeleccionado.apellidos)
            intent.putExtra("email", usuarioSeleccionado.email)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::api.isInitialized) cargarUsuarios()
    }

    private fun cargarUsuarios() {
        api.post(mapOf("accion" to "list"), { response ->
            val datos = response.optJSONArray("usuarios") ?: JSONArray()
            todosLosUsuarios = List(datos.length()) { index ->
                val usuario = datos.getJSONObject(index)
                Usuario(
                    id = usuario.getInt("id"),
                    nombre = usuario.getString("nombre"),
                    apellidos = usuario.getString("apellidos"),
                    email = usuario.optString("email")
                )
            }
            usuariosMostrados = todosLosUsuarios.toMutableList()
            actualizarLista(etBuscar.text.toString())
        }, { mensaje ->
            todosLosUsuarios = emptyList()
            actualizarLista("")
            Validaciones.mostrarError(this, mensaje, "No se pudo cargar")
        })
    }

    private fun actualizarLista(filtro: String) {
        val filtroNormalizado = normalizar(filtro)

        usuariosMostrados = todosLosUsuarios.filter { usuario ->
            val nombreCompleto = normalizar("${usuario.nombre} ${usuario.apellidos}")
            filtroNormalizado.isBlank() || nombreCompleto.contains(filtroNormalizado)
        }.toMutableList()

        adapter.clear()
        for (usuario in usuariosMostrados) {
            val linea1 = "${usuario.nombre} ${usuario.apellidos}"
            val linea2 = usuario.email.ifBlank { "Sin email registrado" }
            adapter.add("$linea1\n$linea2")
        }
        adapter.notifyDataSetChanged()
    }

    private fun normalizar(texto: String): String {
        val sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}"), "")
        return sinAcentos.lowercase().trim()
    }
}
