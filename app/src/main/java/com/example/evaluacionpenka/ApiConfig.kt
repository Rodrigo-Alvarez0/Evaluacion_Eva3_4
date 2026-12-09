package com.example.evaluacionpenka

object ApiConfig {
    // Reemplazar por la IP elastica o dominio de la instancia EC2.
    const val BASE_URL = "http://18.213.117.245/acceso.php"

    // Control de acceso del ESP32 (RFID, barrera y eventos). Subir esp32/acceso.php a la misma instancia.
    const val ESP32_URL = "http://18.213.117.245/acceso.php"
}