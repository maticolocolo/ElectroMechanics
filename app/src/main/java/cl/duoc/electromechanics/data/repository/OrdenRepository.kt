package cl.duoc.electromechanics.data.repository

import cl.duoc.electromechanics.data.local.OrdenDao
import cl.duoc.electromechanics.data.local.OrdenEntity
import cl.duoc.electromechanics.data.remote.ElectroApi
import cl.duoc.electromechanics.data.remote.dto.CambioEstadoRequest
import cl.duoc.electromechanics.data.remote.dto.OrdenRequest
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.OrdenTrabajo
import cl.duoc.electromechanics.model.Prioridad
import cl.duoc.electromechanics.model.Resultado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Ordenes de trabajo.
 * - Fuente externa (verdad compartida): microservicio /api/ordenes.
 * - Fuente local (cache offline del tecnico): tabla "ordenes" de Room.
 */
class OrdenRepository(
    private val api: () -> ElectroApi,
    private val dao: OrdenDao
) : BaseRepository() {

    /** Lo que ve el tecnico sale siempre de Room; la red solo actualiza ese cache. */
    fun observarOrdenesTecnico(tecnicoId: Long): Flow<List<OrdenTrabajo>> =
        dao.observarPorTecnico(tecnicoId).map { lista -> lista.map { it.aModelo() } }

    suspend fun sincronizarOrdenesTecnico(tecnicoId: Long): Resultado<Int> {
        val resultado = ejecutar { api().listarOrdenes(tecnicoId).map { it.aModelo() } }
        return when (resultado) {
            is Resultado.Exito -> {
                dao.reemplazarCache(tecnicoId, resultado.datos.map { OrdenEntity.desde(it) })
                Resultado.Exito(resultado.datos.size)
            }
            is Resultado.Error -> resultado
        }
    }

    suspend fun listarTodas(): Resultado<List<OrdenTrabajo>> =
        ejecutar { api().listarOrdenes(null).map { it.aModelo() } }

    suspend fun crear(
        titulo: String, descripcion: String, sucursal: String, direccion: String,
        fecha: String, prioridad: Prioridad, tecnicoId: Long, supervisorId: Long
    ): Resultado<OrdenTrabajo> = ejecutar {
        api().crearOrden(
            OrdenRequest(titulo.trim(), descripcion.trim(), sucursal.trim(), direccion.trim(),
                fecha.trim(), prioridad.name, tecnicoId, supervisorId)
        ).aModelo()
    }

    suspend fun actualizar(
        id: Long, titulo: String, descripcion: String, sucursal: String, direccion: String,
        fecha: String, prioridad: Prioridad, tecnicoId: Long, supervisorId: Long
    ): Resultado<OrdenTrabajo> = ejecutar {
        api().actualizarOrden(
            id,
            OrdenRequest(titulo.trim(), descripcion.trim(), sucursal.trim(), direccion.trim(),
                fecha.trim(), prioridad.name, tecnicoId, supervisorId)
        ).aModelo()
    }

    /** Cambia el estado en el servidor y actualiza tambien el cache local. */
    suspend fun cambiarEstado(id: Long, estado: EstadoOrden): Resultado<OrdenTrabajo> {
        val resultado = ejecutar {
            api().cambiarEstadoOrden(id, CambioEstadoRequest(estado.name)).aModelo()
        }
        if (resultado is Resultado.Exito) dao.insertar(OrdenEntity.desde(resultado.datos))
        return resultado
    }

    suspend fun eliminar(id: Long): Resultado<Unit> = ejecutar {
        val respuesta = api().eliminarOrden(id)
        if (!respuesta.isSuccessful) throw retrofit2.HttpException(respuesta)
    }
}
