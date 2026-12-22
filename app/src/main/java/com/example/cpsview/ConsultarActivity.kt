package com.example.cpsview

import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.cpsview.databinding.ActivityConsultarBinding
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import io.scanbot.sdk.ui_v2.barcode.BarcodeScannerActivity
import io.scanbot.sdk.ui_v2.barcode.configuration.BarcodeScannerScreenConfiguration
import io.scanbot.sdk.ui_v2.barcode.configuration.SingleScanningMode
import io.scanbot.sdk.ui_v2.common.ScanbotColor
import io.scanbot.sdk.ui_v2.common.activity.registerForActivityResultOk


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

        findViewById<Button>(R.id.btnEscanearQR).setOnClickListener {
            val config = BarcodeScannerScreenConfiguration().apply {

                // colores para la configuracion de scann para que quede acorde la paleta de colores de la app
                this.palette.apply {
                    this.sbColorPrimary = ScanbotColor("#2457C5")
                    this.sbColorOnPrimary = ScanbotColor("#FFFFFF")
                    this.sbColorSecondary = ScanbotColor("#EAF0FF")
                    this.sbColorOnSecondary = ScanbotColor("#2457C5")
                }

                // Configuración del escaneo
                this.useCase = SingleScanningMode().apply {
                    this.confirmationSheetEnabled = true

                    this.cancelButton.text = "Cancelar"

                    this.submitButton.text = "Confirmar"

                }
            }

            barcodeResultLauncher.launch(config)
        }
    }

    private val barcodeResultLauncher: ActivityResultLauncher<BarcodeScannerScreenConfiguration> =
        registerForActivityResultOk(BarcodeScannerActivity.ResultContract()) { resultEntity ->

            val barcodeItem = resultEntity.result?.items?.firstOrNull()
            val codigo = barcodeItem?.barcode?.text

            //config para que se vean los datos
            if (!codigo.isNullOrBlank()) {
                binding.etCodigoConsulta.setText(codigo)
                consultarDatos()
            } else {
                Toast.makeText(
                    this, "No se ha podido leer el código QR", Toast.LENGTH_SHORT).show()
            }
        }

    //Función para consultar información compartida
    private fun consultarDatos() {
        //Obtiene el código introducido convirtiendolo a string
        val codigo = binding.etCodigoConsulta.text.toString()

        //comprueba si el usuario ha dejado el campo vacio
        if (codigo.isBlank()) {
            binding.cajaResultado.visibility = View.GONE
            binding.tvResultadoConsulta.visibility = View.VISIBLE
            binding.tvResultadoConsulta.text = "Introduce el código que has recibido."
            return
        }

        //desactiva temporalmente el botón para que no se pulse tantas veces y muestra el resultado
        binding.btnConsultarDatos.isEnabled = false
        binding.cajaResultado.visibility = View.GONE
        binding.tvResultadoConsulta.visibility = View.VISIBLE
        binding.tvResultadoConsulta.text = "Consultando datos..."

        //solicita al repositorio los datos del codigo introducido
        repositorio.consultarDatos(codigo) { datos -> binding.btnConsultarDatos.isEnabled = true

            //muestra mensaje si no existe el código o los datos han caducado
            if (datos == null) {
                binding.cajaResultado.visibility = View.GONE
                binding.tvResultadoConsulta.text = "No se han encontrado los datos. " + "Comprueba el código o verifica si ha caducado."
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
            val resultado = StringBuilder()

            for ((etiqueta, valor) in campos) {
                if (valor.isNotBlank()) {
                    resultado.append("$etiqueta: $valor\n\n")
                }
            }

            //si los campos estan vacios muestra el mensaje
            // Muestra los datos dentro de la caja gris
            if (resultado.isBlank()) {
                binding.cajaResultado.visibility = View.VISIBLE
                binding.tvResultadoConsulta.text = "El documento no contiene datos."
            } else {
                binding.cajaResultado.visibility = View.VISIBLE
                binding.tvResultadoConsulta.text = resultado.toString()
            }
        }
    }

}
