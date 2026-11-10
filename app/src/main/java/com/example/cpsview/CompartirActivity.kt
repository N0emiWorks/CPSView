package com.example.cpsview

// Permite copiar el código generado
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

//color para la ventana emergente
import android.content.res.ColorStateList
import android.graphics.Color

import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

//Crea la ventana emergente
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

import com.example.cpsview.databinding.ActivityCompartirBinding
import java.util.concurrent.TimeUnit


class CompartirActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCompartirBinding
    private val repositorio = FirebaseRepository()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCompartirBinding.inflate(layoutInflater)
        setContentView(binding.root)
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


    // Carga los datos personales de la cuenta y rellena los campos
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
                binding.etCuentaBancaria.setText(
                    datos["cuentaBancaria"] ?: ""
                )
            }
        }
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

        // Crea el adaptador que muestra las opciones en el selector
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
            binding.etNombre.text.toString().trim()
        } else ""
        val telefono = if (binding.cbTelefono.isChecked) {
            binding.etTelefono.text.toString().trim()
        } else ""
        val correo = if (binding.cbCorreo.isChecked) {
            binding.etCorreo.text.toString().trim()
        } else ""
        val dni = if (binding.cbDni.isChecked) {
            binding.etDni.text.toString().trim()
        } else ""
        val direccion = if (binding.cbDireccionPostal.isChecked) {
            binding.etDireccionPostal.text.toString().trim()
        } else ""
        val cuenta = if (binding.cbCuentaBancaria.isChecked) {
            binding.etCuentaBancaria.text.toString().trim()
        } else ""


        // Comprueba si hay al menos un dato escrito
        val hayDatos = listOf(
            nombre,
            telefono,
            correo,
            dni,
            direccion,
            cuenta
        ).any { it.isNotBlank() }

        // Si todos los campos están vacíos, muestra un aviso y termina
        if (!hayDatos) {
            Toast.makeText(
                this,
                "Seleccione al menos un dato y rellena su campo",
                Toast.LENGTH_LONG
            ).show()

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
                    Toast.makeText(
                        this,
                        "No se han podido guardar los datos",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }


    // VENTANA EMERGENTE CUANDO SE COPIA EL CÓDIGO
    private fun mostrarPopupCodigo(codigo: String) {
        val azul = Color.rgb(36, 87, 197)
        val gris = Color.rgb(95, 99, 104)
        val negro = Color.rgb(32, 33, 36)

        val contenedor = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(20), dp(24), dp(24))

            // Crea un fondo blanco con las esquinas redondeadas.
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(20).toFloat()
            }
        }


        // Crea la fila superior con el título y la X para cerrar
        val cabecera = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }


        // Texto del título de la ventana
        val titulo = TextView(this).apply {
            text = "¡Código generado!"
            textSize = 21f
            setTextColor(negro)
            setTypeface(null, Typeface.BOLD)
        }

        // El título ocupa el espacio disponible
        cabecera.addView(
            titulo,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )


        // Crea la X que permite cerrar el popup
        val cerrar = TextView(this).apply {
            text = "×"
            textSize = 32f
            setTextColor(gris)
            gravity = Gravity.CENTER
            contentDescription = "Cerrar ventana"
            isClickable = true
            isFocusable = true
        }

        // Añade la X a la cabecera
        cabecera.addView(
            cerrar,
            LinearLayout.LayoutParams(dp(40), dp(40))
        )

        // Añade la cabecera al contenedor principal
        contenedor.addView(cabecera)

        val descripcion = TextView(this).apply {
            text = "¡Copia este código y compártelo con la persona que quieras!"
            textSize = 15f
            setTextColor(gris)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(20))
        }

        contenedor.addView(descripcion)



        val textoCodigo = TextView(this).apply {
            text = codigo
            textSize = 19f
            setTextColor(azul)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER

            setPadding(dp(12), dp(18), dp(12), dp(18))

            // Fondo del recuadro del código
            background = GradientDrawable().apply {
                setColor(Color.rgb(241, 245, 255))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.rgb(213, 225, 255))
            }
        }

        // Hace que el recuadro ocupe todo el ancho disponible
        contenedor.addView(
            textoCodigo,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )


        // Crea el botón que copia el código
        val botonCopiar = Button(this).apply {
            text = "Copiar código"
            textSize = 16f
            setTextColor(Color.WHITE)

            backgroundTintList = ColorStateList.valueOf(
                Color.parseColor("#345B8C")
            )
        }

        val dialogo = AlertDialog.Builder(this)
            .setView(contenedor)
            .create()


        // Al pulsar la X se cierra la ventana emergente
        cerrar.setOnClickListener {
            dialogo.dismiss()
        }

        // Al pulsar el botón copia el código
        botonCopiar.setOnClickListener {

            // Copia el código en portapapeles
            val portapapeles = getSystemService(
                Context.CLIPBOARD_SERVICE
            ) as ClipboardManager

            // Prepara el código como texto y lo copia
            portapapeles.setPrimaryClip(
                ClipData.newPlainText(
                    "Código temporal CPSView",
                    codigo
                )
            )

            // Informa al usuario de que se ha copiado
            Toast.makeText(
                this,
                "Código copiado",
                Toast.LENGTH_SHORT
            ).show()
        }


        // Añade el botón de copiar debajo del código
        contenedor.addView(
            botonCopiar,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        )

        dialogo.setOnShowListener {

            // Hace transparente el fondo exterior del diálogo
            dialogo.window?.setBackgroundDrawableResource(
                android.R.color.transparent
            )

            // Calcula el ancho para que se adapte a la pantalla
            val ancho = minOf(
                resources.displayMetrics.widthPixels - dp(32),
                dp(360)
            )

            // Aplica el ancho calculado y ajusta la altura al contenido
            dialogo.window?.setLayout(
                ancho,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialogo.show()
    }


    // Convierte una medida dp a píxeles según la pantalla del dispositivo
    private fun dp(valor: Int): Int {
        return (
                valor * resources.displayMetrics.density
                ).toInt()
    }
}
