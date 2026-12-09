package com.example.evaluacionpenka

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class usuarioscrud : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_usuarioscrud)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val txt_ingresar = findViewById<TextView>(R.id.txt_ingrs)

        txt_ingresar.setOnClickListener {
            val intent = Intent(this@usuarioscrud, Register::class.java)
            startActivity(intent)
        }

        val txt_lst = findViewById<TextView>(R.id.txt_lstar)

        txt_lst.setOnClickListener {
            val intent = Intent(this@usuarioscrud, listar::class.java)
            startActivity(intent)
        }
    }
}