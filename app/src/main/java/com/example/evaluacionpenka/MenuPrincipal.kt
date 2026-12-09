package com.example.evaluacionpenka

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MenuPrincipal : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_menu_principal)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val imgcrud = findViewById<Button>(R.id.cruduser)

        imgcrud.setOnClickListener {
            val intent = Intent(this@MenuPrincipal, usuarioscrud::class.java)
            startActivity(intent)
        }

        val imgsensor = findViewById<Button>(R.id.datasensor)

        imgsensor.setOnClickListener {
            val intent = Intent(this@MenuPrincipal, datossensores::class.java)
            startActivity(intent)
        }

        val imgdesarrolador = findViewById<Button>(R.id.desarrollador)

        imgdesarrolador.setOnClickListener {
            val intent = Intent(this@MenuPrincipal, desarrollador::class.java)
            startActivity(intent)
        }
    }
}