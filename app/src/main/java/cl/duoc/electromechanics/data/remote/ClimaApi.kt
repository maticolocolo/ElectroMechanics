package cl.duoc.electromechanics.data.remote

import cl.duoc.electromechanics.data.remote.dto.ClimaResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API externa publica Open-Meteo (https://open-meteo.com). No requiere API key.
 * Ejemplo: https://api.open-meteo.com/v1/forecast?latitude=-33.45&longitude=-70.66&current=temperature_2m,weather_code,wind_speed_10m
 */
interface ClimaApi {

    @GET("v1/forecast")
    suspend fun climaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variables: String,
        @Query("timezone") zonaHoraria: String
    ): ClimaResponse
}
