package com.example.cpsview

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Base64
import java.security.SecureRandom

class FirebaseRepository {

    //Gestiona la autenticación de los usuarios en Firebase
    private val auth = FirebaseAuth.getInstance()

    //Accede a la base de datos Cloud Firestore
    private val db = FirebaseFirestore.getInstance()


    //Genera el código aleatorio para compartir los datos
    fun generarCodigo(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)

        return Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }


    //Inicia sesion anónima para permitir guardar datos sin resgistrarse
    fun iniciarSesionAnonima(alCompletar: (Boolean) -> Unit) {
        if (auth.currentUser != null) {
            alCompletar(true)
            return
        }

        //Solicitud a Firebase para iniciar sesión anónima.
        auth.signInAnonymously()
            .addOnSuccessListener {
                alCompletar(true)
            }
            .addOnFailureListener {
                alCompletar(false)
            }
    }

    //Guarda los datos que se quieren compartir en Firestore.
    fun guardarDatos(
        datos: DatosCompartidos,
        codigo: String,
        alCompletar: (Boolean) -> Unit
    ) {
        //comprueba que se ha podido iniciar la sesion
        iniciarSesionAnonima { autenticado ->
            if (!autenticado) {
                alCompletar(false)
                return@iniciarSesionAnonima
            }

            //selecciona la colección donde se almacenan los datos compartidos
            db.collection("datosCompartidos")
                .document(codigo)
                .set(datos)
                .addOnSuccessListener {
                    alCompletar(true) //los datos se han guardado correctamente
                }
                .addOnFailureListener {
                    alCompletar(false)//los datos no se han podido guardar
                }
        }
    }

    //Busca los datos compartidos a partir del código introducido
    fun consultarDatos(
        codigo: String,
        alCompletar: (DatosCompartidos?) -> Unit
    ) {
        //accede al documento correspondiente de datosCompartidos
        db.collection("datosCompartidos")
            .document(codigo.trim())
            .get()
            .addOnSuccessListener { documento ->
                //comprueba si existe un documento con ese código
                if (documento.exists()) {
                    val fecha = documento.getTimestamp("fechaCaducidad")?.toDate()

                    if (fecha != null && fecha.after(java.util.Date())) {
                        val datos = documento.toObject(DatosCompartidos::class.java)
                        alCompletar(datos)
                    } else {
                        alCompletar(null)
                    }
                } else {
                    alCompletar(null)
                }
            }
            .addOnFailureListener {
                alCompletar(null)
            }
    }

    // Guarda los datos personales del usuario conectado
    fun guardarPerfil(
        datos: Map<String, String>,
        alCompletar: (Boolean) -> Unit
    ) {
        val usuario = auth.currentUser

        // El perfil solo se guarda si hay una cuenta registrada
        if (usuario == null || usuario.isAnonymous) {
            alCompletar(false)
            return
        }

        db.collection("perfilesUsuarios")
            .document(usuario.uid)
            .set(datos)
            .addOnSuccessListener {
                alCompletar(true)
            }
            .addOnFailureListener {
                alCompletar(false)
            }
    }

    // Recuperar los datos personales del usuario
    fun obtenerPerfil(
        alCompletar: (Map<String, String>?) -> Unit
    ) {
        val usuario = auth.currentUser

        // Solo las cuentas registradas pueden recuperar su perfil
        if (usuario == null || usuario.isAnonymous) {
            alCompletar(null)
            return
        }

        db.collection("perfilesUsuarios")
            .document(usuario.uid)
            .get()
            .addOnSuccessListener { documento ->
                if (documento.exists()) {
                    val datos = documento.data
                        ?.mapNotNull { (clave, valor) ->
                            if (valor is String) {
                                clave to valor
                            } else {
                                null
                            }
                        }
                        ?.toMap()

                    alCompletar(datos)
                } else {
                    alCompletar(null)
                }
            }
            .addOnFailureListener {
                alCompletar(null)
            }
    }


}
