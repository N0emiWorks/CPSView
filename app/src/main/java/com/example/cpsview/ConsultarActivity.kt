package com.example.cpsview

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.cpsview.databinding.ActivityConsultarBinding

class ConsultarActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConsultarBinding

    //Repositorio encargado de gestionar las operaciones de Firebase
    private val repositorio = FirebaseRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityConsultarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnConsultarDatos.setOnClickListener {
            consultarDatos()
        }
    }

    //Función para consultar información compartida
    private fun consultarDatos() {
        //Obtiene el código introducido convirtiendolo a string
        val codigo = binding.etCodigoConsulta.text.toString().trim()

        //comprueba si el usuario ha dejado el campo vacio
        if (codigo.isBlank()) {
            binding.cajaResultado.visibility = View.GONE
            binding.tvResultadoConsulta.visibility = View.VISIBLE
            binding.tvResultadoConsulta.text =
                "Introduce el código que has recibido."
            return
        }

        //desactiva temporalmente el botón para que no se pulse tantas veces y muestra el resultado
        binding.btnConsultarDatos.isEnabled = false
        binding.cajaResultado.visibility = View.GONE
        binding.tvResultadoConsulta.visibility = View.VISIBLE
        binding.tvResultadoConsulta.text = "Consultando datos..."

        //solicita al repositorio los datos del codigo introducido
        repositorio.consultarDatos(codigo) { datos ->
            binding.btnConsultarDatos.isEnabled = true

            //muestra mensaje si no existe el código o los datos han caducado
            if (datos == null) {
                binding.cajaResultado.visibility = View.GONE
                binding.tvResultadoConsulta.text =
                    "No se han encontrado los datos. " + "Comprueba el código o verifica si ha caducado."
                return@consultarDatos
            }

            //Lista con etiquetas y valores de cada campo
            val campos = listOf(
                "Nombre" to datos.nombre,
                "Teléfono" to datos.telefono,
                "Correo electrónico" to datos.correo,
                "DNI" to datos.dni,
                "Dirección postal" to datos.direccionPostal,
                "Cuenta bancaria" to datos.cuentaBancaria
            )

            //muestra los datos de forma ordenada
            val resultado = campos
                .filter { it.second.isNotBlank() }
                .joinToString("\n\n") { (etiqueta, valor) ->
                    "$etiqueta: $valor"
                }
            //si los campos estan vacios muestra el mensaje
            // Muestra los datos dentro de la caja gris.
            if (resultado.isBlank()) {
                binding.cajaResultado.visibility = View.VISIBLE
                binding.tvResultadoConsulta.text = "El documento no contiene datos."
            } else {
                binding.cajaResultado.visibility = View.VISIBLE
                binding.tvResultadoConsulta.text = resultado
            }
        }
    }
}
