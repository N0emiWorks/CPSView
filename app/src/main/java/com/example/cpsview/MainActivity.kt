
package com.example.cpsview

import android.os.Bundle
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
import com.example.cpsview.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // botón COMPARTIR DATOS
        binding.btnCompartir.setOnClickListener {
            startActivity(
                Intent(this, CompartirActivity::class.java)
            )
        }

        // botón CONSULTAR DATOS
        binding.btnConsultar.setOnClickListener {
            startActivity(
                Intent(this, ConsultarActivity::class.java)
            )
        }
    }
}
