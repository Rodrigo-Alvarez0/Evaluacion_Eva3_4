package com.example.evaluacionpenka

import android.content.Context
import cn.pedant.SweetAlert.SweetAlertDialog

/**
 * Funciones de validación y helpers de SweetAlertDialog reutilizados
 * en Login, Registro, Recuperar contraseña y Crear nueva contraseña.
 *
 * No hay conexión a base de datos ni API: toda la lógica es visual/simulada,
 * tal como pide la pauta para esta primera entrega.
 */
object Validaciones {

    // Formato básico de correo: algo@algo.algo
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    // Mínimo 8 caracteres, al menos 1 mayúscula, 1 minúscula, 1 número y 1 carácter especial
    private val PASSWORD_REGEX =
        Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$")

    // Solo letras (con tildes/ñ) y espacios simples entre palabras, sin quedar vacío
    private val NOMBRE_REGEX =
        Regex("^[A-Za-zÁÉÍÓÚáéíóúÑñÜü]+( [A-Za-zÁÉÍÓÚáéíóúÑñÜü]+)*$")

    // Referencia al único diálogo visible en un momento dado.
    // Evita que se apilen varios SweetAlertDialog si el usuario toca
    // el botón más de una vez antes de que aparezca la alerta.
    private var dialogoActual: SweetAlertDialog? = null

    fun esEmailValido(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun esClaveRobusta(clave: String): Boolean = PASSWORD_REGEX.matches(clave)

    fun esNombreValido(texto: String): Boolean = NOMBRE_REGEX.matches(texto.trim())

    /** Cierra cualquier diálogo previo antes de mostrar uno nuevo. */
    private fun cerrarDialogoPrevio() {
        dialogoActual?.let { previo ->
            if (previo.isShowing) {
                previo.dismiss()
            }
        }
        dialogoActual = null
    }

    /** Alerta naranja: campos obligatorios / faltantes */
    fun mostrarAdvertencia(
        context: Context,
        mensaje: String,
        titulo: String = "Campos obligatorios"
    ) {
        cerrarDialogoPrevio()
        val dialogo = SweetAlertDialog(context, SweetAlertDialog.WARNING_TYPE)
            .setTitleText(titulo)
            .setContentText(mensaje)
            .setConfirmText("Entendido")
        dialogo.setConfirmClickListener { d ->
            d.dismissWithAnimation()
            dialogoActual = null
        }
        dialogoActual = dialogo
        dialogo.show()
    }

    /** Alerta roja: formato inválido, contraseña débil, claves no coinciden, etc. */
    fun mostrarError(
        context: Context,
        mensaje: String,
        titulo: String = "Error"
    ) {
        cerrarDialogoPrevio()
        val dialogo = SweetAlertDialog(context, SweetAlertDialog.ERROR_TYPE)
            .setTitleText(titulo)
            .setContentText(mensaje)
            .setConfirmText("Cerrar")
        dialogo.setConfirmClickListener { d ->
            d.dismissWithAnimation()
            dialogoActual = null
        }
        dialogoActual = dialogo
        dialogo.show()
    }

    /** Alerta verde: operación exitosa. onConfirm se ejecuta al presionar Aceptar (ej: navegar). */
    fun mostrarExito(
        context: Context,
        mensaje: String,
        titulo: String = "¡Éxito!",
        onConfirm: (() -> Unit)? = null
    ) {
        cerrarDialogoPrevio()
        val dialogo = SweetAlertDialog(context, SweetAlertDialog.SUCCESS_TYPE)
            .setTitleText(titulo)
            .setContentText(mensaje)
            .setConfirmText("Aceptar")
        dialogo.setConfirmClickListener { d ->
            d.dismissWithAnimation()
            dialogoActual = null
            onConfirm?.invoke()
        }
        dialogoActual = dialogo
        dialogo.show()
    }

    /**
     * Alerta de confirmación (ej: antes de eliminar un usuario).
     * onConfirm se ejecuta solo si el usuario toca el botón de confirmar.
     */
    fun mostrarConfirmacion(
        context: Context,
        mensaje: String,
        titulo: String = "¿Estás seguro?",
        textoConfirmar: String = "Sí, eliminar",
        textoCancelar: String = "Cancelar",
        onConfirm: () -> Unit
    ) {
        cerrarDialogoPrevio()
        val dialogo = SweetAlertDialog(context, SweetAlertDialog.WARNING_TYPE)
            .setTitleText(titulo)
            .setContentText(mensaje)
            .setConfirmText(textoConfirmar)
            .setCancelText(textoCancelar)
            .showCancelButton(true)
        dialogo.setConfirmClickListener { d ->
            d.dismissWithAnimation()
            dialogoActual = null
            onConfirm.invoke()
        }
        dialogo.setCancelClickListener { d ->
            d.dismissWithAnimation()
            dialogoActual = null
        }
        dialogoActual = dialogo
        dialogo.show()
    }
}
