package cl.duoc.electromechanics.model

/**
 * Resultado de una operacion del repositorio. Obliga a la UI a manejar
 * tanto el exito como el error (no se pierden excepciones silenciosamente).
 */
sealed class Resultado<out T> {
    data class Exito<out T>(val datos: T) : Resultado<T>()
    data class Error(val mensaje: String, val sinConexion: Boolean = false) : Resultado<Nothing>()
}
