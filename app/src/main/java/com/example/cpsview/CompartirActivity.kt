package com.example.cpsview

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.cpsview.databinding.ActivityCompartirBinding
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import java.util.concurrent.TimeUnit


class CompartirActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCompartirBinding
    private val repositorio = FirebaseRepository()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCompartirBinding.inflate(layoutInflater)
        setContentView(binding.root)

        //hacemos que ES sea automatico para la ceunta bancaria
        binding.etCuentaBancaria.setText("ES")
        binding.etCuentaBancaria.setSelection(2)

        configurarTiempoDisponibilidad()

        // Recuperar los datos personales guardados en la cuenta
        cargarPerfil()

        binding.btnGenerarCodigo.setOnClickListener {
            compartirDatos()
        }

        // Abrir la pantalla Mi cuenta al pulsar el icono
        binding.btnCuenta.setOnClickListener {
            val intent = Intent(this, CuentaActivity::class.java)
            startActivity(intent)

        }
    }


    // carga los datos personales de la cuenta y rellena los campos
    private fun cargarPerfil() {
        repositorio.obtenerPerfil { datos ->

            if (datos != null) {
                binding.etNombre.setText(datos["nombre"] ?: "")
                binding.etTelefono.setText(datos["telefono"] ?: "")
                binding.etCorreo.setText(datos["correo"] ?: "")
                binding.etDni.setText(datos["dni"] ?: "")
                binding.etDireccionPostal.setText(
                    datos["direccionPostal"] ?: ""
                )
                val cuentaGuardada = datos["cuentaBancaria"] ?: ""

                if (cuentaGuardada.isEmpty()) {
                    binding.etCuentaBancaria.setText("ES")
                    binding.etCuentaBancaria.setSelection(2)
                } else {
                    binding.etCuentaBancaria.setText(cuentaGuardada)
                    binding.etCuentaBancaria.setSelection(binding.etCuentaBancaria.text.length)
                }
            }
        }
    }

    //funcion de mensaje pop-up
    private fun mostrarError(titulo: String, mensaje: String) {
        AlertDialog.Builder(this)
            .setTitle(titulo)
            .setMessage(mensaje)
            .setPositiveButton("Aceptar", null)
            .show()
    }
    private fun configurarTiempoDisponibilidad() {

        // Lista de duracion que puede elegir el usuario
        val opciones = listOf(
            "1 hora",
            "6 horas",
            "12 horas",
            "24 horas",
            "48 horas"
        )

        // adaptador que muestra las opciones en el selector
        val adaptador = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            opciones
        )

        // opciones al desplegar el selector
        adaptador.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        // asigna las opciones al selector
        binding.spTiempo.adapter = adaptador
    }


    // Recoge los datos seleccionados y los guarda en Firebase
    private fun compartirDatos() {
        val nombre = if (binding.cbNombre.isChecked) {
            binding.etNombre.text.toString()
        } else ""
        val telefono = if (binding.cbTelefono.isChecked) {
            binding.etTelefono.text.toString()
        } else ""
        val correo = if (binding.cbCorreo.isChecked) {
            binding.etCorreo.text.toString()
        } else ""
        val dni = if (binding.cbDni.isChecked) {
            binding.etDni.text.toString()
        } else ""
        val direccion = if (binding.cbDireccionPostal.isChecked) {
            binding.etDireccionPostal.text.toString()
        } else ""
        val cuenta = if (binding.cbCuentaBancaria.isChecked) {
            binding.etCuentaBancaria.text.toString()
        } else ""


        // Comprueba si hay al menos un dato escrito
        val hayDatos = listOf(
            nombre,
            telefono,
            correo,
            dni,
            direccion,
            cuenta
        ).any { it != "" }

        // Si todos los campos están vacíos, muestra un aviso y termina
        if (!hayDatos) {
            mostrarPopup(
                "Seleccione al menos un dato y rellena su campo"

            )

            return
        }
        // comprueba que el DNI tenga un formato válido con el pop-up
        if (binding.cbDni.isChecked && !validarDni(dni)) {
            mostrarError("DNI incorrecto", "El DNI debe contener 8 números y una letra válida.")
            return
        }

        // comprueba que la cuenta bancaria tenga un IBAN y 22 digitos con el pop-up
        if (binding.cbCuentaBancaria.isChecked && !validarCuentaBancaria(cuenta)) {
            mostrarError("Cuenta bancaria incorrecta", "La cuenta debe contener 22 dígitos válidos.")
            return
        }


        // Obtiene la duración elegida
        val tiempoSeleccionado =
            binding.spTiempo.selectedItem?.toString() ?: "24 horas"

        // Convierte la opción elegida en un número de horas
        val duracionHoras = when (tiempoSeleccionado) {
            "1 hora" -> 1L
            "6 horas" -> 6L
            "12 horas" -> 12L
            "24 horas" -> 24L
            "48 horas" -> 48L
            else -> 24L
        }

        // Calcula cuándo caducará el código
        // Primero obtiene la hora actual y después suma la duración
        val fechaCaducidad = System.currentTimeMillis() +
                TimeUnit.HOURS.toMillis(duracionHoras)


        // Agrupa los datos y su fecha de caducidad
        val datos = DatosCompartidos(
            nombre,
            telefono,
            correo,
            dni,
            direccion,
            cuenta,
            java.util.Date(fechaCaducidad)
        )


        // Genera un código aleatorio para identificar los datos compartidos
        val codigo = repositorio.generarCodigo()
        binding.btnGenerarCodigo.isEnabled = false

        // solicita al repositorio que guarde los datos en Firebase
        repositorio.guardarDatos(datos, codigo) { correcto ->
            runOnUiThread {
                binding.btnGenerarCodigo.isEnabled = true

                if (correcto) {
                    // Si Firebase confirma el guardado muestra el código
                    mostrarPopupCodigo(codigo)

                } else {
                    mostrarError(
                        "Error al guardar",
                        "No se han podido guardar los datos"

                    )
                }
            }
        }
    }
    //VENTANA POP UP MENSAJE DE ERROR
    private fun mostrarPopup(mensaje: String) {

        val fondo = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = 80f
        }

        AlertDialog.Builder(this)
            .setTitle("CPSView")
            .setMessage(mensaje)
            .setPositiveButton("Aceptar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
            .apply {
                getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(Color.parseColor("#345B8C"))
            }
    }

    // VENTANA POP UP DE CODIGO
    private fun mostrarPopupCodigo(mensaje: String) {

        // diseño de la ventana popup_codigo.xml
        val vista = layoutInflater.inflate(R.layout.popup_codigo, null)

        // elementos del popup_codigo.xml
        val tvCodigo = vista.findViewById<TextView>(R.id.tvCodigo)
        val ivCodigoQR = vista.findViewById<ImageView>(R.id.ivCodigoQR)

        // muestra el código
        tvCodigo.text = mensaje

        ///////////// GENERA CÓDIGO QR
        val barcodeEncoder = BarcodeEncoder()

        val bitmap = barcodeEncoder.encodeBitmap(
            mensaje,
            BarcodeFormat.QR_CODE,
            400,
            400
        )


        // muestra la imagen QR
        ivCodigoQR.setImageBitmap(bitmap)

        /////////////////// ventana normal

        // creamos la ventana emergente normal
        AlertDialog.Builder(this)
            .setView(vista)
            .setNeutralButton("Copiar código") { _, _ ->

                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Texto", mensaje)

                clipboard.setPrimaryClip(clip)

                mostrarPopup( "Texto copiado")
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
            .apply {
                getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#345B8C"))

                getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(Color.parseColor("#345B8C"))
            }
    }


    private fun validarDni(dni: String): Boolean {
        val formato = Regex("^[0-9]{8}[A-Za-z]$")
        if (!formato.matches(dni))
            return false

        val letras = "TRWAGMYFPDXBNJZSQVHLCKE"
        val numero = dni.substring(0,8).toInt()

        return dni.last().uppercaseChar() == letras[numero % 23]
    }

    private fun validarCuentaBancaria(cuenta: String): Boolean {
        val iban = cuenta.uppercase()

        if (!Regex("^ES[0-9]{22}$").matches(iban))
            return false

        val reorganizado = iban.substring(4) + iban.substring(0, 4)

        //aqui convertimos las letras ES de codigo unicode a valor IBAN
        val convertido = reorganizado.map {
            if (it.isLetter()) (it.code - 55).toString()
            else it.toString()
        }.joinToString("")


        return convertido.toBigInteger().mod(
            java.math.BigInteger("97")
        ).toInt() == 1
    }

}
