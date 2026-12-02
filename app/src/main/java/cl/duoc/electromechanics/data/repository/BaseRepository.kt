package cl.duoc.electromechanics.data.repository

import cl.duoc.electromechanics.data.remote.dto.ApiErrorDto
import cl.duoc.electromechanics.model.Resultado
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Clase base de todos los repositorios (herencia).
 * Centraliza el manejo de excepciones de red para que ningun error cierre la app:
 * cada error se transforma en un Resultado.Error con un mensaje claro para el usuario.
 */
abstract class BaseRepository {

    protected suspend fun <T> ejecutar(llamada: suspend () -> T): Resultado<T> =
        try {
            Resultado.Exito(llamada())
        } catch (e: CancellationException) {
            throw e // nunca se debe ocultar la cancelacion de una corrutina
        } catch (e: HttpException) {
            Resultado.Error(mensajeDeError(e))
        } catch (e: IOException) {
            Resultado.Error(
                "No se pudo conectar con el servidor. Verifica que el backend esté encendido y la URL configurada.",
                sinConexion = true
            )
        } catch (e: Exception) {
            Resultado.Error("Error inesperado: ${e.message ?: e.javaClass.simpleName}")
        }

    /** Lee el campo "mensaje" que envia el GlobalExceptionHandler del backend. */
    private fun mensajeDeError(e: HttpException): String {
        val cuerpo = try {
            e.response()?.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        val mensaje = try {
            cuerpo?.let { Gson().fromJson(it, ApiErrorDto::class.java)?.mensaje }
        } catch (_: Exception) {
            null
        }
        return mensaje ?: when (e.code()) {
            400 -> "Datos inválidos"
            401 -> "Credenciales incorrectas"
            404 -> "Recurso no encontrado"
            409 -> "La operación no cumple las reglas del negocio"
            else -> "Error del servidor (${e.code()})"
        }
    }
}
