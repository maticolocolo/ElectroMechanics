package cl.duoc.electromechanics.data.repository

import cl.duoc.electromechanics.data.remote.ElectroApi
import cl.duoc.electromechanics.data.remote.dto.InformeRequest
import cl.duoc.electromechanics.data.remote.dto.RevisionRequest
import cl.duoc.electromechanics.model.Informe
import cl.duoc.electromechanics.model.Resultado

/** Acceso al microservicio de informes tecnicos. */
class InformeRepository(
    private val api: () -> ElectroApi
) : BaseRepository() {

    suspend fun enviar(
        ordenId: Long,
        tecnicoId: Long,
        trabajoRealizado: String,
        repuestos: String,
        observaciones: String,
        fotoBase64: String,
        latitud: Double?,
        longitud: Double?
    ): Resultado<Informe> = ejecutar {
        api().crearInforme(
            InformeRequest(
                ordenId = ordenId,
                tecnicoId = tecnicoId,
                trabajoRealizado = trabajoRealizado.trim(),
                repuestos = repuestos.trim().ifBlank { null },
                observaciones = observaciones.trim().ifBlank { null },
                fotoBase64 = fotoBase64,
                latitud = latitud,
                longitud = longitud
            )
        ).aModelo()
    }

    suspend fun listar(tecnicoId: Long? = null): Resultado<List<Informe>> =
        ejecutar { api().listarInformes(tecnicoId).map { it.aModelo() } }

    suspend fun revisar(id: Long, aprobado: Boolean, comentario: String): Resultado<Informe> =
        ejecutar {
            api().revisarInforme(id, RevisionRequest(aprobado, comentario.trim().ifBlank { null })).aModelo()
        }
}
