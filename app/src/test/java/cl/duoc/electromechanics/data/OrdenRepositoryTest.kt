package cl.duoc.electromechanics.data

import cl.duoc.electromechanics.data.local.OrdenDao
import cl.duoc.electromechanics.data.remote.ElectroApi
import cl.duoc.electromechanics.data.remote.dto.OrdenDto
import cl.duoc.electromechanics.data.repository.OrdenRepository
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.Resultado
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas del repositorio de ordenes.
 * Se mockean la API Retrofit (microservicio) y el DAO de Room.
 */
class OrdenRepositoryTest {

    private val api: ElectroApi = mockk()
    private val dao: OrdenDao = mockk(relaxUnitFun = true)
    private val repo = OrdenRepository({ api }, dao)

    private fun dto(id: Long, estado: String) = OrdenDto(
        id, "Mantención", "Revisión completa", "Norte", "Calle 1", "2026-12-10 09:00", "ALTA", estado, 2, "Juan"
    )

    @Test
    fun sincronizarGuardaLasOrdenesEnRoom() = runTest {
        coEvery { api.listarOrdenes(2) } returns listOf(dto(1, "PENDIENTE"), dto(2, "EN_PROCESO"))

        val r = repo.sincronizarOrdenesTecnico(2)

        assertEquals(Resultado.Exito(2), r)
        coVerify { dao.reemplazarCache(2, match { it.size == 2 && it[1].estado == "EN_PROCESO" }) }
    }

    @Test
    fun sinConexionDevuelveErrorYNoBorraElCache() = runTest {
        coEvery { api.listarOrdenes(2) } throws IOException("sin red")

        val r = repo.sincronizarOrdenesTecnico(2)

        assertTrue(r is Resultado.Error && r.sinConexion)
        coVerify(exactly = 0) { dao.reemplazarCache(any(), any()) }
    }

    @Test
    fun errorDeNegocioMuestraElMensajeDelBackend() = runTest {
        val cuerpo = ResponseBody.create(null, """{"status":409,"mensaje":"No se puede pasar de PENDIENTE a CERRADA"}""")
        coEvery { api.cambiarEstadoOrden(1, any()) } throws HttpException(Response.error<Any>(409, cuerpo))

        val r = repo.cambiarEstado(1, EstadoOrden.CERRADA)

        assertEquals(Resultado.Error("No se puede pasar de PENDIENTE a CERRADA"), r)
    }

    @Test
    fun cambiarEstadoActualizaTambienElCacheLocal() = runTest {
        coEvery { api.cambiarEstadoOrden(1, any()) } returns dto(1, "EN_PROCESO")

        val r = repo.cambiarEstado(1, EstadoOrden.EN_PROCESO)

        assertTrue(r is Resultado.Exito && r.datos.estado == EstadoOrden.EN_PROCESO)
        coVerify { dao.insertar(match { it.id == 1L && it.estado == "EN_PROCESO" }) }
    }

    @Test
    fun eliminarConRespuesta204() = runTest {
        coEvery { api.eliminarOrden(1) } returns Response.success(204, Unit)

        assertEquals(Resultado.Exito(Unit), repo.eliminar(1))
    }
}
