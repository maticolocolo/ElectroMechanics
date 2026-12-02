package cl.duoc.electromechanics.data.repository

import cl.duoc.electromechanics.data.local.MarcacionDao
import cl.duoc.electromechanics.data.local.MarcacionEntity
import cl.duoc.electromechanics.data.remote.ElectroApi
import cl.duoc.electromechanics.data.remote.dto.MarcacionRequest
import cl.duoc.electromechanics.model.Marcacion
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.model.TipoMarcacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Marcaciones de jornada.
 * Primero se guardan en Room (para no perderlas sin senal) y luego se envian
 * al microservicio, que asigna la hora oficial del servidor.
 */
class AsistenciaRepository(
    private val api: () -> ElectroApi,
    private val dao: MarcacionDao,
    private val reloj: () -> Long = { System.currentTimeMillis() }
) : BaseRepository() {

    fun observarLocales(tecnicoId: Long): Flow<List<Marcacion>> =
        dao.observarPorTecnico(tecnicoId).map { lista -> lista.map { it.aModelo() } }

    suspend fun registrar(
        tecnicoId: Long,
        tipo: TipoMarcacion,
        latitud: Double,
        longitud: Double
    ): Resultado<Marcacion> {
        val horaLocal = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(reloj()))
        val local = MarcacionEntity(
            tecnicoId = tecnicoId,
            tipo = tipo.name,
            fechaHora = horaLocal,
            latitud = latitud,
            longitud = longitud,
            sincronizada = false
        )
        val idLocal = dao.insertar(local)
        return enviar(local.copy(idLocal = idLocal))
    }

    /** Reintenta enviar las marcaciones que quedaron guardadas sin conexion. */
    suspend fun sincronizarPendientes(tecnicoId: Long): Resultado<Int> {
        var enviadas = 0
        for (pendiente in dao.pendientes(tecnicoId)) {
            when (val r = enviar(pendiente)) {
                is Resultado.Exito -> enviadas++
                is Resultado.Error -> return r
            }
        }
        return Resultado.Exito(enviadas)
    }

    /** Historial oficial desde el servidor (lo usa el supervisor). */
    suspend fun listar(tecnicoId: Long? = null): Resultado<List<Marcacion>> =
        ejecutar { api().listarMarcaciones(tecnicoId).map { it.aModelo() } }

    private suspend fun enviar(local: MarcacionEntity): Resultado<Marcacion> {
        val resultado = ejecutar {
            api().registrarMarcacion(
                MarcacionRequest(local.tecnicoId, local.tipo, local.latitud, local.longitud)
            ).aModelo()
        }
        when (resultado) {
            is Resultado.Exito -> dao.actualizar(
                local.copy(
                    idServidor = resultado.datos.id,
                    fechaHora = resultado.datos.fechaHora.ifBlank { local.fechaHora },
                    sincronizada = true
                )
            )
            // Si el servidor rechazo la marcacion por una regla de negocio, se elimina el registro local
            is Resultado.Error -> if (!resultado.sinConexion) dao.eliminar(local)
        }
        return resultado
    }
}
