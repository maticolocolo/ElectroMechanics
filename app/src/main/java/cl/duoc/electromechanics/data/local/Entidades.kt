package cl.duoc.electromechanics.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.Marcacion
import cl.duoc.electromechanics.model.OrdenTrabajo
import cl.duoc.electromechanics.model.Prioridad
import cl.duoc.electromechanics.model.TipoMarcacion

/**
 * Copia local (cache) de las ordenes del tecnico.
 * Permite ver la hoja de ruta aunque no haya conexion en terreno.
 */
@Entity(tableName = "ordenes")
data class OrdenEntity(
    @PrimaryKey val id: Long,
    val titulo: String,
    val descripcion: String,
    val sucursal: String,
    val direccion: String,
    val fechaProgramada: String,
    val prioridad: String,
    val estado: String,
    val tecnicoId: Long,
    val tecnicoNombre: String,
    val actualizadoEn: Long = System.currentTimeMillis()
) {
    fun aModelo() = OrdenTrabajo(
        id = id,
        titulo = titulo,
        descripcion = descripcion,
        sucursal = sucursal,
        direccion = direccion,
        fechaProgramada = fechaProgramada,
        prioridad = Prioridad.desde(prioridad),
        estado = EstadoOrden.desde(estado),
        tecnicoId = tecnicoId,
        tecnicoNombre = tecnicoNombre
    )

    companion object {
        fun desde(orden: OrdenTrabajo) = OrdenEntity(
            id = orden.id,
            titulo = orden.titulo,
            descripcion = orden.descripcion,
            sucursal = orden.sucursal,
            direccion = orden.direccion,
            fechaProgramada = orden.fechaProgramada,
            prioridad = orden.prioridad.name,
            estado = orden.estado.name,
            tecnicoId = orden.tecnicoId,
            tecnicoNombre = orden.tecnicoNombre
        )
    }
}

/**
 * Historial local de marcaciones con GPS.
 * Si no hay conexion la marcacion queda guardada con sincronizada = false
 * y se envia mas tarde al microservicio de asistencia.
 */
@Entity(tableName = "marcaciones")
data class MarcacionEntity(
    @PrimaryKey(autoGenerate = true) val idLocal: Long = 0,
    val idServidor: Long? = null,
    val tecnicoId: Long,
    val tipo: String,
    val fechaHora: String,
    val latitud: Double,
    val longitud: Double,
    val sincronizada: Boolean
) {
    fun aModelo() = Marcacion(
        id = idServidor ?: idLocal,
        tecnicoId = tecnicoId,
        tecnicoNombre = "",
        tipo = TipoMarcacion.desde(tipo),
        fechaHora = fechaHora,
        latitud = latitud,
        longitud = longitud,
        sincronizada = sincronizada
    )
}
