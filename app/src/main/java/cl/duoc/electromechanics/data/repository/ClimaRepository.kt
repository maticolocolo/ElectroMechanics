package cl.duoc.electromechanics.data.repository

import cl.duoc.electromechanics.data.remote.ClimaApi
import cl.duoc.electromechanics.model.Clima
import cl.duoc.electromechanics.model.Resultado

/** Consumo de la API externa Open-Meteo (independiente de los microservicios propios). */
class ClimaRepository(
    private val api: ClimaApi
) : BaseRepository() {

    suspend fun climaActual(latitud: Double, longitud: Double): Resultado<Clima> {
        val resultado = ejecutar {
            api.climaActual(
                latitud = latitud,
                longitud = longitud,
                variables = "temperature_2m,weather_code,wind_speed_10m",
                zonaHoraria = "auto"
            ).current?.aModelo()
        }
        return when (resultado) {
            is Resultado.Exito -> resultado.datos?.let { Resultado.Exito(it) }
                ?: Resultado.Error("La API de clima no devolvió datos")
            is Resultado.Error -> resultado
        }
    }

    companion object {
        /** Santiago centro: se usa si aun no hay ubicacion GPS. */
        const val LATITUD_SANTIAGO = -33.4489
        const val LONGITUD_SANTIAGO = -70.6693
    }
}
