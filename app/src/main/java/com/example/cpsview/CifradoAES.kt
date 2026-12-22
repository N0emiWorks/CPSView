package com.example.cpsview

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import java.security.SecureRandom



class CifradoAES {

    //genera la clave AES
    fun generarClave(codigo: String): SecretKey {
    val bytesCodigo = Base64.decode(
        codigo,
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    )
        //bytes totales de Base64 divididos en dos 0-15 para el servidor y 16-48 para la generación de la clave AES
    val bytesClave = bytesCodigo.copyOfRange(16, 48)

    return SecretKeySpec(bytesClave, "AES")

}

    // Genera un IV aleatorio de 12 bytes
    fun generarIV(): ByteArray {
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)
        return iv
    }

    //CIFRAR
    @Throws(Exception::class)
    fun cifrar(texto: String, clave: SecretKey, iv: ByteArray): ByteArray {


        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(
            Cipher.ENCRYPT_MODE,
            clave,
            GCMParameterSpec(128, iv))

        return cipher.doFinal(texto.toByteArray(Charsets.UTF_8))
    }


    //DESCIFRAR
    @Throws(Exception::class)
    fun descifrar(datos: ByteArray, clave: SecretKey, iv: ByteArray): String {

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(
            Cipher.DECRYPT_MODE,
            clave,
            GCMParameterSpec(128, iv))

        val texto = cipher.doFinal(datos)
        return kotlin.text.String(texto, Charsets.UTF_8)
    }
}