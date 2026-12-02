package cl.duoc.electromechanics.data.remote

import cl.duoc.electromechanics.data.remote.dto.ActualizarPerfilRequest
import cl.duoc.electromechanics.data.remote.dto.CambioEstadoRequest
import cl.duoc.electromechanics.data.remote.dto.InformeDto
import cl.duoc.electromechanics.data.remote.dto.InformeRequest
import cl.duoc.electromechanics.data.remote.dto.LoginRequest
import cl.duoc.electromechanics.data.remote.dto.MarcacionDto
import cl.duoc.electromechanics.data.remote.dto.MarcacionRequest
import cl.duoc.electromechanics.data.remote.dto.MensajeDto
import cl.duoc.electromechanics.data.remote.dto.OrdenDto
import cl.duoc.electromechanics.data.remote.dto.OrdenRequest
import cl.duoc.electromechanics.data.remote.dto.RecuperarRequest
import cl.duoc.electromechanics.data.remote.dto.RegistroRequest
import cl.duoc.electromechanics.data.remote.dto.RevisionRequest
import cl.duoc.electromechanics.data.remote.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints de los microservicios propios (backend Spring Boot). */
interface ElectroApi {

    // ----- Microservicio de usuarios / autenticacion -----
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): UsuarioDto

    @POST("api/auth/registro")
    suspend fun registrar(@Body body: RegistroRequest): UsuarioDto

    @POST("api/auth/recuperar")
    suspend fun recuperarPassword(@Body body: RecuperarRequest): MensajeDto

    @GET("api/usuarios")
    suspend fun listarUsuarios(@Query("rol") rol: String?): List<UsuarioDto>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body body: ActualizarPerfilRequest): UsuarioDto

    // ----- Microservicio de ordenes de trabajo -----
    @GET("api/ordenes")
    suspend fun listarOrdenes(@Query("tecnicoId") tecnicoId: Long?): List<OrdenDto>

    @POST("api/ordenes")
    suspend fun crearOrden(@Body body: OrdenRequest): OrdenDto

    @PUT("api/ordenes/{id}")
    suspend fun actualizarOrden(@Path("id") id: Long, @Body body: OrdenRequest): OrdenDto

    @PUT("api/ordenes/{id}/estado")
    suspend fun cambiarEstadoOrden(@Path("id") id: Long, @Body body: CambioEstadoRequest): OrdenDto

    @DELETE("api/ordenes/{id}")
    suspend fun eliminarOrden(@Path("id") id: Long): Response<Unit>

    // ----- Microservicio de informes tecnicos -----
    @GET("api/informes")
    suspend fun listarInformes(@Query("tecnicoId") tecnicoId: Long?): List<InformeDto>

    @POST("api/informes")
    suspend fun crearInforme(@Body body: InformeRequest): InformeDto

    @PUT("api/informes/{id}/revision")
    suspend fun revisarInforme(@Path("id") id: Long, @Body body: RevisionRequest): InformeDto

    // ----- Microservicio de asistencia -----
    @GET("api/asistencias")
    suspend fun listarMarcaciones(@Query("tecnicoId") tecnicoId: Long?): List<MarcacionDto>

    @POST("api/asistencias")
    suspend fun registrarMarcacion(@Body body: MarcacionRequest): MarcacionDto
}
