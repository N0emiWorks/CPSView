package com.example.cpsview

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKey

class FirebaseRepository {

    //autenticación de los usuarios en Firebase
    private val auth = FirebaseAuth.getInstance()

    //accede a la base de datos Cloud Firestore
    private val db = FirebaseFirestore.getInstance()

    private val cifrado = CifradoAES()

    //Genera el código aleatorio para compartir los datos
    fun generarCodigo(): String {
        val bytes = ByteArray(48)
        SecureRandom().nextBytes(bytes)

        return Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }


    // Obtiene los primeros 16 bytes del código de 48 bytes para la base de datos de firebase
    private fun obtenerIdDocumento(codigo: String): String {
        val bytes = Base64.decode(
            codigo,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        require(bytes.size == 48)
        val bytesId = bytes.copyOfRange(0, 16)


        return Base64.encodeToString(
            bytesId,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }


    //inicia sesion anónima para permitir guardar datos sin registrarse
    fun iniciarSesionAnonima(alCompletar: (Boolean) -> Unit) {
        if (auth.currentUser != null) {
            alCompletar(true)
            return
        }

        //solicitud a Firebase para iniciar sesión anónima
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
        iniciarSesionAnonima { autenticado ->
            if (!autenticado) {
                alCompletar(false)
                return@iniciarSesionAnonima
            }
            val creadorUid = auth.currentUser?.uid ?: run {
                alCompletar(false)
                return@iniciarSesionAnonima
            }

            try {
                // Obtiene la clave AES de CifradoAES atraves de la variable cifrado
                val clave = cifrado.generarClave(codigo)

                // cifra cada campo con la clave
                val (nombreCifrado, ivNombre) = cifrarCampo(datos.nombre, clave)
                val (telefonoCifrado, ivTelefono) = cifrarCampo(datos.telefono, clave)
                val (correoCifrado, ivCorreo) = cifrarCampo(datos.correo, clave)
                val (dniCifrado, ivDni) = cifrarCampo(datos.dni, clave)
                val (direccionCifrada, ivDireccion) = cifrarCampo(datos.direccionPostal, clave)
                val (cuentaCifrada, ivCuenta) = cifrarCampo(datos.cuentaBancaria, clave)

                // crea el objeto con los datos cifrados
                val datosCifrados = DatosCifrados(
                    nombre = nombreCifrado,
                    ivNombre = ivNombre,
                    telefono = telefonoCifrado,
                    ivTelefono = ivTelefono,
                    correo = correoCifrado,
                    ivCorreo = ivCorreo,
                    dni = dniCifrado,
                    ivDni = ivDni,
                    direccionPostal = direccionCifrada,
                    ivDireccionPostal = ivDireccion,
                    cuentaBancaria = cuentaCifrada,
                    ivCuentaBancaria = ivCuenta,
                    fechaCaducidad = datos.fechaCaducidad,
                    //nueva parte para revocación REVISAR
                    creadorUid = creadorUid,
                    revocado = false
                )

                // y guarda los datos cifrados en Firebase
                db.collection("datosCompartidos")
                    .document(obtenerIdDocumento(codigo))
                    .set(datosCifrados)
                    .addOnSuccessListener {
                        alCompletar(true)
                    }
                    .addOnFailureListener {
                        alCompletar(false)
                    }

                } catch (e: Exception) {
                    alCompletar(false)
            }
        }
    }

    // cifra un campo y devuelve su contenido y su IV
    //guardamos en Pair dos valores; el contenido cifrado y el IV para cifrarlo
    private fun cifrarCampo(valor: String, clave: SecretKey): Pair<String, String> {
        val iv = cifrado.generarIV()
        val contenido = cifrado.cifrar(valor, clave, iv)

        return Pair(
            Base64.encodeToString(contenido, Base64.NO_WRAP),
            Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    // metodo decifrar el campo utilizando su contenido de cifrado y su IV
    private fun descifrarCampo(
        contenido: String,
        iv: String,
        clave: SecretKey
    ): String {
        val bytesContenido = Base64.decode(contenido, Base64.NO_WRAP)
        val bytesIV = Base64.decode(iv, Base64.NO_WRAP)

        return cifrado.descifrar(bytesContenido, clave, bytesIV)
    }



    //Busca los datos compartidos a partir del código introducido
    fun consultarDatos(
        codigo: String,
        alCompletar: (DatosCompartidos?) -> Unit
    ) {

        val codigoLimpio = codigo

        // Si el código no tiene el formato correcto no se consulta nada y sale
        val idDocumento = try {
            obtenerIdDocumento(codigoLimpio)
        } catch (e: IllegalArgumentException) {
            alCompletar(null)
            return
        }
        // Accede al documento de la base de datos en Firebase
        db.collection("datosCompartidos")
            .document(obtenerIdDocumento(codigo))
            .get()
            .addOnSuccessListener { documento ->

                // comprueba si existe el documento
                if (!documento.exists()) {
                    alCompletar(null)
                    return@addOnSuccessListener
                }

                //no permite consultar si se revoca un envio REVISAR
                if (documento.getBoolean("revocado") == true) {
                    alCompletar(null)
                    return@addOnSuccessListener
                }

                // comprueba si los datos han caducado
                val fecha = documento.getTimestamp("fechaCaducidad")?.toDate()

                if (fecha == null || !fecha.after(java.util.Date())) {
                    alCompletar(null)
                    return@addOnSuccessListener
                }



                try {
                    // recupera el objeto con los datos cifrados
                    val datosCifrados =
                        documento.toObject(DatosCifrados::class.java)

                    if (datosCifrados == null) {
                        alCompletar(null)
                        return@addOnSuccessListener
                    }

                    // obtiene la clave AES a partir del código introducido
                    val clave = cifrado.generarClave(codigoLimpio)

                    // descifra cada campo
                    val datos = DatosCompartidos(
                        nombre = descifrarCampo(datosCifrados.nombre, datosCifrados.ivNombre, clave),
                        telefono = descifrarCampo(datosCifrados.telefono, datosCifrados.ivTelefono, clave),
                        correo = descifrarCampo(datosCifrados.correo, datosCifrados.ivCorreo, clave),
                        dni = descifrarCampo(datosCifrados.dni, datosCifrados.ivDni, clave),
                        direccionPostal = descifrarCampo(datosCifrados.direccionPostal, datosCifrados.ivDireccionPostal, clave),
                        cuentaBancaria = descifrarCampo(datosCifrados.cuentaBancaria, datosCifrados.ivCuentaBancaria, clave),
                        fechaCaducidad = fecha
                    )

                    // devuelve los datos ya descifrados
                    alCompletar(datos)

                } catch (e: Exception) {
                    alCompletar(null)//si hay algún error al descifrar devuelve null
                }
            }
            .addOnFailureListener {
                alCompletar(null) //sin conexión o sin permiso
            }
    }

    fun revocacionEnvio(
        codigo: String,
        alCompletar: (Boolean) -> Unit
    ){
        //recoge el ud del documento
        val idDocumento = obtenerIdDocumento(codigo)

        //Elimina completamente el archivo de la base de datos una vez se pulse la revocación
        db.collection("datosCompartidos")
            .document(idDocumento)
            .delete()
            .addOnSuccessListener {
                alCompletar(true)
            }
            .addOnFailureListener {
                alCompletar(false)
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
