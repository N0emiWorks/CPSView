package com.example.cpsview

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cpsview.databinding.ActivityCuentaBinding
import com.google.firebase.auth.FirebaseAuth

class CuentaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCuentaBinding
    private lateinit var auth: FirebaseAuth
    private val repositorio = FirebaseRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCuentaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Mostrar el botón solo si hay una cuenta registrada.
        actualizarBotonCerrarSesion()

        binding.btnCerrarSesion.setOnClickListener {
            auth.signOut()

            Toast.makeText(
                this,
                "Sesión cerrada correctamente",
                Toast.LENGTH_SHORT
            ).show()

            finish()
        }


        // Recuperar los datos si ya hay una sesión iniciada.
        if (auth.currentUser != null && !auth.currentUser!!.isAnonymous) {
            cargarPerfil()
        }

        // Crear una cuenta nueva.
        binding.btnCrearCuenta.setOnClickListener {
            val correo = binding.etCorreoCuenta.text.toString().trim()
            val contrasena = binding.etContrasenaCuenta.text.toString()

            if (correo.isEmpty() || contrasena.isEmpty()) {
                mostrarMensaje("Introduce el correo y la contraseña")
            } else if (contrasena.length < 6) {
                mostrarMensaje("La contraseña debe tener al menos 6 caracteres")
            } else {
                auth.createUserWithEmailAndPassword(correo, contrasena)
                    .addOnCompleteListener(this) { tarea ->
                        if (tarea.isSuccessful) {
                            binding.etPerfilCorreo.setText(correo)
                            mostrarMensaje("Cuenta creada. Ya puedes guardar tus datos")
                        } else {
                            mostrarMensaje(
                                tarea.exception?.localizedMessage
                                    ?: "No se ha podido crear la cuenta"
                            )
                        }
                    }
            }
        }

        // Iniciar sesión con una cuenta existente.
        binding.btnIniciarSesion.setOnClickListener {
            val correo = binding.etCorreoCuenta.text.toString().trim()
            val contrasena = binding.etContrasenaCuenta.text.toString()

            if (correo.isEmpty() || contrasena.isEmpty()) {
                mostrarMensaje("Introduce el correo y la contraseña")
            } else {
                auth.signInWithEmailAndPassword(correo, contrasena)
                    .addOnCompleteListener(this) { tarea ->
                        if (tarea.isSuccessful) {
                            mostrarMensaje("Sesión iniciada correctamente")
                            cargarPerfil()
                        } else {
                            mostrarMensaje(
                                tarea.exception?.localizedMessage
                                    ?: "No se ha podido iniciar sesión"
                            )
                        }
                    }
            }
        }

        // Guardar los datos personales del usuario.
        binding.btnGuardarPerfil.setOnClickListener {
            guardarPerfil()
        }

        // Continuar sin cuenta.
        binding.btnSinCuenta.setOnClickListener {
            finish()
        }
    }

    private fun guardarPerfil() {
        val usuario = auth.currentUser

        if (usuario == null || usuario.isAnonymous) {
            mostrarMensaje("Crea una cuenta o inicia sesión primero")
            return
        }

        val datos = mapOf(
            "nombre" to binding.etPerfilNombre.text.toString().trim(),
            "telefono" to binding.etPerfilTelefono.text.toString().trim(),
            "correo" to binding.etPerfilCorreo.text.toString().trim(),
            "dni" to binding.etPerfilDni.text.toString().trim(),
            "direccionPostal" to binding.etPerfilDireccion.text.toString().trim(),
            "cuentaBancaria" to binding.etPerfilCuentaBancaria.text.toString().trim()
        )

        repositorio.guardarPerfil(datos) { correcto ->
            if (correcto) {
                mostrarMensaje("Datos personales guardados correctamente")
            } else {
                mostrarMensaje("No se han podido guardar los datos. Comprueba Firebase")
            }
        }
    }

    private fun cargarPerfil() {
        repositorio.obtenerPerfil { datos ->
            if (datos != null) {
                binding.etPerfilNombre.setText(datos["nombre"]?: "")
                binding.etPerfilTelefono.setText(datos["telefono"]?: "")
                binding.etPerfilCorreo.setText(datos["correo"]?: "")
                binding.etPerfilDni.setText(datos["dni"]?: "")
                binding.etPerfilDireccion.setText(datos["direccionPostal"]?: "")
                binding.etPerfilCuentaBancaria.setText(datos["cuentaBancaria"]?: "")
            } else {
                // Si todavía no hay perfil, mostrar el correo de la cuenta
                binding.etPerfilCorreo.setText(auth.currentUser?.email ?: "")
            }
        }
    }

    private fun mostrarMensaje(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }

    private fun actualizarBotonCerrarSesion() {
        val usuario = auth.currentUser

        binding.btnCerrarSesion.visibility =
            if (usuario != null && !usuario.isAnonymous) {
                android.view.View.VISIBLE
            } else {
                android.view.View.GONE
            }
    }

}
