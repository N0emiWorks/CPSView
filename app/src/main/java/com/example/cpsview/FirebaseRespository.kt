package com.example.cpsview

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Base64
import java.security.SecureRandom

class FirebaseRepository {

    //autenticación de los usuarios en Firebase
    private val auth = FirebaseAuth.getInstance()

    //accede a la base de datos Cloud Firestore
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


    //inicia sesion anónima para permitir guardar datos sin resgistrarse
    fun iniciarSesionAnonima(alCompletar: (Boolean) -> Unit) {
        if (auth.currentUser != null) {
            alCompletar(true)
            return
        }

        //solicitud a Firebase para iniciar sesión anónima.
        auth.signInAnonymously()
            .addOnSuccessListener {
                alCompletar(true)
            }
            .addOnFailureListener {
                alCompletar(false)
            }
    }

    //guarda los datos que se quieren compartir en Firestore
    fun guardarDatos(
        datos: DatosCompartidos,
        codigo: String,
        alCompletar: (Boolean) -> Unit
    ) {
        //comprueba que se ha podido iniciar la sesion como anonimo
        iniciarSesionAnonima { autenticado ->
            if (!autenticado) {
                alCompletar(false)
                return@iniciarSesionAnonima
            }

            //selecciona la base de datos donde se almacenan los datos compartidos
            db.collection("datosCompartidos")
                .document(codigo)
                .set(datos)
                .addOnSuccessListener {
                    alCompletar(true) //los datos se han guardado bien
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
    )
    {
        //accede a la base de datos correspondiente de datosCompartidos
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

    // guarda los datos personales del usuario conectado
    fun guardarPerfil(
        datos: Map<String, String>,
        alCompletar: (Boolean) -> Unit
    ) {
        val usuario = auth.currentUser

        // el perfil solo se guarda si hay una cuenta registrada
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

    // recupera los datos personales del usuario
    fun obtenerPerfil(
        alCompletar: (Map<String, String>?) -> Unit
    ) {
        val usuario = auth.currentUser

        // solo las cuentas registradas pueden recuperar su perfil con sus datos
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
