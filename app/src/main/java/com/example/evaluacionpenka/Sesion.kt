package com.example.evaluacionpenka

import android.content.Context
import org.json.JSONObject

object Sesion {
    private const val PREFS = "sesion_penka"

    fun guardar(context: Context, json: JSONObject) {
        val usuario = json.optJSONObject("usuario") ?: json
        val rol = usuario.optString("rol", json.optString("rol", "ADMIN")).ifBlank { "ADMIN" }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("id", usuario.optInt("id", usuario.optInt("id_usuario", json.optInt("id", 0))))
            .putString("nombre", usuario.optString("nombre", json.optString("nombre", "")))
            .putString("apellidos", usuario.optString("apellidos", ""))
            .putString("email", usuario.optString("email", json.optString("email", "")))
            .putString("rol", rol)
            .putInt(
                "id_departamento",
                usuario.optInt("id_departamento", json.optInt("id_departamento", 0))
            )
            .apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun idUsuario(context: Context): Int = prefs(context).getInt("id", 0)

    fun nombre(context: Context): String {
        val nombre = prefs(context).getString("nombre", "").orEmpty()
        val apellidos = prefs(context).getString("apellidos", "").orEmpty()
        return listOf(nombre, apellidos).filter { it.isNotBlank() }.joinToString(" ")
    }

    fun rol(context: Context): String =
        prefs(context).getString("rol", "ADMIN").orEmpty().ifBlank { "ADMIN" }

    fun esAdministrador(context: Context): Boolean {
        val rol = rol(context).uppercase()
        return rol == "ADMIN" || rol == "ADMINISTRADOR"
    }

    fun idDepartamento(context: Context): Int = prefs(context).getInt("id_departamento", 0)
}
