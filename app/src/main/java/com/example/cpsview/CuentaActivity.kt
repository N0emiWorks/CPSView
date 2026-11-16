package com.example.cpsview

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.cpsview.databinding.ActivityCuentaBinding
import com.google.firebase.auth.FirebaseAuth
import android.graphics.Color
import androidx.appcompat.app.AlertDialog
import android.text.Editable
import android.text.TextWatcher

class CuentaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCuentaBinding
    private lateinit var auth: FirebaseAuth
    private val repositorio = FirebaseRepository()

    //Mensaje pop up
    private fun mostrarPopup(mensaje: String) {

        val azul = Color.rgb(36, 87, 197)

        val dialogo = AlertDialog.Builder(this)
            .setTitle("CPSView")
            .setMessage(mensaje)
            .setPositiveButton("Aceptar", null)
            .create()

        dialogo.setOnShowListener {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(azul)
        }

        dialogo.show()
    }




    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCuentaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        configurarCuentaBancaria()

        auth = FirebaseAuth.getInstance()

        // Mostrar el botón de cerrar sesión solo si hay una cuenta registrada
        actualizarBotonCerrarSesion()

        //para cerrar sesión
        binding.btnCerrarSesion.setOnClickListener {
            auth.signOut()
            finish()
        }


        // Recuperar los datos si ya hay una sesión iniciada
        if (auth.currentUser != null && !auth.currentUser!!.isAnonymous) {
            cargarPerfil()
        }

        // Crear una cuenta nueva
        binding.btnCrearCuenta.setOnClickListener {
            val correo = binding.etCorreoCuenta.text.toString().trim()
            val contraseña = binding.etContrasenaCuenta.text.toString()

            if (correo.isEmpty() || contraseña.isEmpty()) {
                mostrarPopup("Introduce el correo y la contraseña")
            } else if (contraseña.length < 6) {
                mostrarPopup("La contraseña debe tener al menos 6 caracteres")
            } else {
                auth.createUserWithEmailAndPassword(correo, contraseña)
                    .addOnCompleteListener(this) { tarea ->
                        if (tarea.isSuccessful) {
                            binding.etPerfilCorreo.setText(correo)
                            mostrarPopup("Cuenta creada. ¡Ya puedes guardar tus datos!")
                        } else {
                            mostrarPopup(
                                tarea.exception?.localizedMessage ?: "No se ha podido crear la cuenta"
                            )
                        }
                    }
            }
        }

        // Iniciar sesión con una cuenta existente
        binding.btnIniciarSesion.setOnClickListener {
            val correo = binding.etCorreoCuenta.text.toString().trim()
            val contraseña = binding.etContrasenaCuenta.text.toString()

            if (correo.isEmpty() || contraseña.isEmpty()) {
                mostrarPopup("Introduce el correo y la contraseña")
            } else {
                auth.signInWithEmailAndPassword(correo, contraseña)
                    .addOnCompleteListener(this) { tarea ->
                        if (tarea.isSuccessful) {
                            mostrarPopup("Sesión iniciada correctamente")
                            cargarPerfil()
                        } else {
                            mostrarPopup(
                                tarea.exception?.localizedMessage ?: "No se ha podido iniciar sesión"
                            )
                        }
                    }
            }
        }

        // guardar los datos personales del usuario
        binding.btnGuardarPerfil.setOnClickListener {
            guardarPerfil()
        }

        // Continuar sin cuenta
        binding.btnSinCuenta.setOnClickListener {
            finish()
        }
    }






    //función para que cuando el usuario escriba su cuenta bancaria aparezca automáticamente ES
    private fun configurarCuentaBancaria() {

        //controlador para los cambios del campo de texto de cuenta bancaria
        binding.etPerfilCuentaBancaria.addTextChangedListener(object : TextWatcher {
            private var modificando = false//evita modificaciones repetidas cuando detecte que el texto ha cambiado

            //metodos para recoger el primer dato que el usuario escriba y poner inmediatamente ES
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {

                //evita que el código se repita
                if (modificando)
                    return
                //reocge la cuenta del usuario
                val texto = s.toString()

                //añade ES automáticamente
                if (texto.isNotEmpty() && !texto.startsWith("ES")) {
                    modificando = true
                    binding.etPerfilCuentaBancaria.setText("ES" + texto)
                    binding.etPerfilCuentaBancaria.setSelection (binding.etPerfilCuentaBancaria.text.length)
                    modificando = false

                    //evita que el usuario borre ES
                } else if (texto.startsWith("ES") &&
                    binding.etPerfilCuentaBancaria.selectionStart < 2) {

                    binding.etPerfilCuentaBancaria.setSelection(2)
                }
            }
        }
        )
    }

    //guarda el perfil
    private fun guardarPerfil() {
        val usuario = auth.currentUser

        if (usuario == null || usuario.isAnonymous) {
            mostrarPopup("Crea una cuenta o inicia sesión primero")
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
                mostrarPopup("Datos personales guardados correctamente")
            } else {
                mostrarPopup("No se han podido guardar los datos")
            }
        }
    }


    //carga el perfil con los datos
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
                // Si todavía no hay perfil mostrar el correo de la cuenta
                binding.etPerfilCorreo.setText(auth.currentUser?.email ?: "")
            }
        }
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
