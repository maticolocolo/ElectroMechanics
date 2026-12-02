package cl.duoc.electromechanics.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea los clientes Retrofit.
 * - ElectroApi: microservicios propios. La URL se puede cambiar desde la pantalla de login
 *   (emulador: http://10.0.2.2:8080/ · celular fisico: http://IP_DEL_PC:8080/).
 * - ClimaApi: API externa Open-Meteo (URL fija).
 */
object RetrofitClient {

    const val URL_POR_DEFECTO = "http://10.0.2.2:8080/"
    private const val URL_CLIMA = "https://api.open-meteo.com/"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private var urlActual: String? = null
    private var electroApi: ElectroApi? = null

    @Synchronized
    fun electroApi(baseUrl: String): ElectroApi {
        val existente = electroApi
        if (existente != null && urlActual == baseUrl) return existente
        val nueva = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ElectroApi::class.java)
        electroApi = nueva
        urlActual = baseUrl
        return nueva
    }

    val climaApi: ClimaApi by lazy {
        Retrofit.Builder()
            .baseUrl(URL_CLIMA)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApi::class.java)
    }
}
