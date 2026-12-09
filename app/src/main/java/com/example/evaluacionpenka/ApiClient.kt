package com.example.evaluacionpenka

import android.content.Context
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

class ApiClient(context: Context) {
    private val queue: RequestQueue = Volley.newRequestQueue(context.applicationContext)

    fun post(
        params: Map<String, String>,
        onSuccess: (JSONObject) -> Unit,
        onError: (String) -> Unit,
        url: String = ApiConfig.BASE_URL
    ) {
        val request = object : StringRequest(
            Request.Method.POST,
            url,
            { response ->
                try {
                    val json = JSONObject(response)
                    if (json.optBoolean("ok", false)) onSuccess(json)
                    else onError(json.optString("mensaje", "La API rechazo la operacion."))
                } catch (_: Exception) {
                    onError("La respuesta del servidor no es un JSON valido.")
                }
            },
            { error -> onError(error.message ?: "No se pudo conectar con EC2.") }
        ) {
            override fun getParams(): MutableMap<String, String> = params.toMutableMap()
        }
        queue.add(request)
    }
}