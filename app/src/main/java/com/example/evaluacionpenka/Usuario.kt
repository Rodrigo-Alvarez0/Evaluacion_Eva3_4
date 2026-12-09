package com.example.evaluacionpenka

/**
 * Modelo simple de usuario para las pantallas de Listar / Modificar.
 * No hay backend: los datos viven solo en memoria mientras la app está abierta.
 */
data class Usuario(
    val id: Int,
    var nombre: String,
    var apellidos: String,
    var email: String = ""
)

/**
 * Repositorio en memoria con datos de ejemplo (mock).
 * Sirve únicamente para simular el listado, la edición y la eliminación
 * de usuarios sin conexión a ninguna API ni base de datos real.
 */
object UsuariosRepositorio {

    val usuarios: MutableList<Usuario> = mutableListOf(
        Usuario(1, "Jorge Luis", "Cortes Gallardo", "jorge.cortes@example.com"),
        Usuario(2, "Camila Andrea", "Muñoz Rojas", "camila.munoz@example.com"),
        Usuario(3, "Matías Ignacio", "Vega Soto", ""),
        Usuario(4, "Fernanda Paz", "Araya Contreras", "fernanda.araya@example.com"),
        Usuario(5, "Diego Alonso", "Pizarro Núñez", "")
    )
}
