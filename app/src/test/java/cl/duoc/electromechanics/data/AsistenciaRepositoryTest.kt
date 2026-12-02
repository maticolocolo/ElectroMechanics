package cl.duoc.electromechanics.data

import cl.duoc.electromechanics.data.local.MarcacionDao
import cl.duoc.electromechanics.data.remote.ElectroApi
import cl.duoc.electromechanics.data.remote.dto.MarcacionDto
import cl.duoc.electromechanics.data.repository.AsistenciaRepository
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.model.TipoMarcacion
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

/** La marcacion se guarda primero en Room y luego se sincroniza con el microservicio. */
class AsistenciaRepositoryTest {

    private val api: ElectroApi = mockk()
    private val dao: MarcacionDao = mockk(relaxUnitFun = true)
    private val repo = AsistenciaRepository({ api }, dao, reloj = { 0L })

    @Test
    fun marcacionExitosaQuedaSincronizadaConLaHoraDelServidor() = runTest {
        coEvery { dao.insertar(any()) } returns 7L
        coEvery { api.registrarMarcacion(any()) } returns
            MarcacionDto(99, 2, "Juan", "ENTRADA", "2026-12-10 08:01", -33.4, -70.6)

        val r = repo.registrar(2, TipoMarcacion.ENTRADA, -33.4, -70.6)

        assertTrue(r is Resultado.Exito)
        coVerify {
            dao.actualizar(match { it.idLocal == 7L && it.idServidor == 99L && it.sincronizada && it.fechaHora == "2026-12-10 08:01" })
        }
    }

    @Test
    fun sinConexionLaMarcacionQuedaGuardadaEnElTelefono() = runTest {
        coEvery { dao.insertar(any()) } returns 8L
        coEvery { api.registrarMarcacion(any()) } throws IOException("sin red")

        val r = repo.registrar(2, TipoMarcacion.ENTRADA, -33.4, -70.6)

        assertTrue(r is Resultado.Error && r.sinConexion)
        coVerify(exactly = 0) { dao.eliminar(any()) }
        coVerify(exactly = 0) { dao.actualizar(any()) }
    }

    @Test
    fun siElServidorRechazaLaMarcacionSeEliminaLaCopiaLocal() = runTest {
        coEvery { dao.insertar(any()) } returns 9L
        val cuerpo = ResponseBody.create(null, """{"mensaje":"Ahora corresponde marcar SALIDA"}""")
        coEvery { api.registrarMarcacion(any()) } throws HttpException(Response.error<Any>(409, cuerpo))

        val r = repo.registrar(2, TipoMarcacion.ENTRADA, -33.4, -70.6)

        assertEquals(Resultado.Error("Ahora corresponde marcar SALIDA"), r)
        coVerify { dao.eliminar(match { it.idLocal == 9L }) }
    }
}
