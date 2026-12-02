package cl.duoc.electromechanics.data.remote.dto

import cl.duoc.electromechanics.model.Clima
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.EstadoRevision
import cl.duoc.electromechanics.model.Informe
import cl.duoc.electromechanics.model.Marcacion
import cl.duoc.electromechanics.model.OrdenTrabajo
import cl.duoc.electromechanics.model.Prioridad
import cl.duoc.electromechanics.model.Rol
import cl.duoc.electromechanics.model.TipoMarcacion
import cl.duoc.electromechanics.model.Usuario
import com.google.gson.annotations.SerializedName

/*
 * DTO = objetos con la misma forma que el JSON del backend.
 * Los campos son "nullable" porque Gson puede dejarlos en null si el JSON no los trae.
 * Cada DTO tiene una funcion aModelo() que lo convierte en un modelo de la app.
 */

// ---------- Usuarios / Auth ----------
data class LoginRequest(val rut: String, val password: String)

data class RegistroRequest(
    val rut: String,
    val nombre: String,
    val email: String,
    val telefono: String?,
    val password: String,
    val rol: String,
    val especialidad: String?,
    val codigoSupervisor: String?
)

data class RecuperarRequest(val rut: String, val email: String, val nuevaPassword: String)

data class ActualizarPerfilRequest(
    val nombre: String,
    val email: String,
    val telefono: String?,
    val especialidad: String?,
    val passwordActual: String?,
    val nuevaPassword: String?
)

data class UsuarioDto(
    val id: Long?,
    val rut: String?,
    val nombre: String?,
    val email: String?,
    val telefono: String?,
    val rol: String?,
    val especialidad: String?
) {
    fun aModelo(): Usuario = Usuario.crear(
        id = id ?: 0,
        rut = rut.orEmpty(),
        nombre = nombre.orEmpty(),
        email = email.orEmpty(),
        telefono = telefono,
        rol = Rol.desde(rol),
        especialidad = especialidad
    )
}

data class MensajeDto(val mensaje: String?)

/** Cuerpo de error que devuelve el GlobalExceptionHandler del backend. */
data class ApiErrorDto(val status: Int?, val mensaje: String?, val errores: Map<String, String>?)

// ---------- Ordenes ----------
data class OrdenRequest(
    val titulo: String,
    val descripcion: String,
    val sucursal: String,
    val direccion: String,
    val fechaProgramada: String,
    val prioridad: String,
    val tecnicoId: Long,
    val supervisorId: Long?
)

data class CambioEstadoRequest(val estado: String)

data class OrdenDto(
    val id: Long?,
    val titulo: String?,
    val descripcion: String?,
    val sucursal: String?,
    val direccion: String?,
    val fechaProgramada: String?,
    val prioridad: String?,
    val estado: String?,
    val tecnicoId: Long?,
    val tecnicoNombre: String?
) {
    fun aModelo() = OrdenTrabajo(
        id = id ?: 0,
        titulo = titulo.orEmpty(),
        descripcion = descripcion.orEmpty(),
        sucursal = sucursal.orEmpty(),
        direccion = direccion.orEmpty(),
        fechaProgramada = fechaProgramada.orEmpty(),
        prioridad = Prioridad.desde(prioridad),
        estado = EstadoOrden.desde(estado),
        tecnicoId = tecnicoId ?: 0,
        tecnicoNombre = tecnicoNombre ?: "Sin asignar"
    )
}

// ---------- Informes ----------
data class InformeRequest(
    val ordenId: Long,
    val tecnicoId: Long,
    val trabajoRealizado: String,
    val repuestos: String?,
    val observaciones: String?,
    val fotoBase64: String,
    val latitud: Double?,
    val longitud: Double?
)

data class RevisionRequest(val aprobado: Boolean, val comentario: String?)

data class InformeDto(
    val id: Long?,
    val ordenId: Long?,
    val ordenTitulo: String?,
    val tecnicoId: Long?,
    val tecnicoNombre: String?,
    val trabajoRealizado: String?,
    val repuestos: String?,
    val observaciones: String?,
    val fotoBase64: String?,
    val latitud: Double?,
    val longitud: Double?,
    val fecha: String?,
    val estadoRevision: String?,
    val comentarioSupervisor: String?
) {
    fun aModelo() = Informe(
        id = id ?: 0,
        ordenId = ordenId ?: 0,
        ordenTitulo = ordenTitulo.orEmpty(),
        tecnicoId = tecnicoId ?: 0,
        tecnicoNombre = tecnicoNombre.orEmpty(),
        trabajoRealizado = trabajoRealizado.orEmpty(),
        repuestos = repuestos.orEmpty(),
        observaciones = observaciones.orEmpty(),
        fotoBase64 = fotoBase64,
        latitud = latitud,
        longitud = longitud,
        fecha = fecha.orEmpty(),
        estadoRevision = EstadoRevision.desde(estadoRevision),
        comentarioSupervisor = comentarioSupervisor.orEmpty()
    )
}

// ---------- Asistencia ----------
data class MarcacionRequest(
    val tecnicoId: Long,
    val tipo: String,
    val latitud: Double,
    val longitud: Double
)

data class MarcacionDto(
    val id: Long?,
    val tecnicoId: Long?,
    val tecnicoNombre: String?,
    val tipo: String?,
    val fechaHora: String?,
    val latitud: Double?,
    val longitud: Double?
) {
    fun aModelo() = Marcacion(
        id = id ?: 0,
        tecnicoId = tecnicoId ?: 0,
        tecnicoNombre = tecnicoNombre.orEmpty(),
        tipo = TipoMarcacion.desde(tipo),
        fechaHora = fechaHora.orEmpty(),
        latitud = latitud ?: 0.0,
        longitud = longitud ?: 0.0,
        sincronizada = true
    )
}

// ---------- API externa: Open-Meteo ----------
data class ClimaResponse(val current: ClimaActualDto?)

data class ClimaActualDto(
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("weather_code") val codigo: Int?,
    @SerializedName("wind_speed_10m") val viento: Double?
) {
    fun aModelo() = Clima(
        temperatura = temperatura ?: 0.0,
        vientoKmH = viento ?: 0.0,
        codigo = codigo ?: -1
    )
}
