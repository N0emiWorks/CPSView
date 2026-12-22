package com.example.cpsview

import java.util.Date

data class DatosCompartidos(
    val nombre: String = "",
    val telefono: String = "",
    val correo: String = "",
    val dni: String = "",
    val direccionPostal: String = "",
    val cuentaBancaria: String = "",
    val fechaCaducidad: Date = Date(),

    //revocación
    val creadorUid: String = "",
    val revocado: Boolean = false
)
