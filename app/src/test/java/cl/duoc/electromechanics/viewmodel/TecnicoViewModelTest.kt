package cl.duoc.electromechanics.viewmodel

import cl.duoc.electromechanics.Datos
import cl.duoc.electromechanics.MainDispatcherRule
import cl.duoc.electromechanics.data.repository.AsistenciaRepository
import cl.duoc.electromechanics.data.repository.ClimaRepository
import cl.duoc.electromechanics.data.repository.InformeRepository
import cl.duoc.electromechanics.data.repository.OrdenRepository
import cl.duoc.electromechanics.model.Clima
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.Marcacion
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.model.TipoMarcacion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Pruebas del TecnicoViewModel con los cuatro repositorios mockeados. */
class TecnicoViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val ordenRepo: OrdenRepository = mockk()
    private val informeRepo: InformeRepository = mockk()
    private val asistenciaRepo: AsistenciaRepository = mockk()
    private val climaRepo: ClimaRepository = mockk()
    private val ordenesLocales = MutableStateFlow(listOf(Datos.orden(10, EstadoOrden.PENDIENTE), Datos.orden(11, EstadoOrden.EN_PROCESO)))

    private lateinit var vm: TecnicoViewModel

    @Before
    fun setUp() {
        every { ordenRepo.observarOrdenesTecnico(2) } returns ordenesLocales
        every { asistenciaRepo.observarLocales(2) } returns flowOf(emptyList())
        coEvery { ordenRepo.sincronizarOrdenesTecnico(2) } returns Resultado.Exito(2)
        coEvery { informeRepo.listar(2) } returns Resultado.Exito(emptyList())
        coEvery { asistenciaRepo.sincronizarPendientes(2) } returns Resultado.Exito(0)
        coEvery { climaRepo.climaActual(any(), any()) } returns Resultado.Exito(Clima(21.0, 8.0, 0))
        vm = TecnicoViewModel(Datos.tecnico, ordenRepo, informeRepo, asistenciaRepo, climaRepo)
    }

    @Test
    fun alIniciarCargaOrdenesDesdeRoomYClimaDeLaApiExterna() {
        val estado = vm.uiState.value
        assertEquals(2, estado.ordenes.size)
        assertEquals(1, estado.contar(EstadoOrden.PENDIENTE))
        assertEquals(21.0, estado.clima!!.temperatura, 0.0)
    }

    @Test
    fun sinConexionSeMuestranLasOrdenesGuardadas() {
        coEvery { ordenRepo.sincronizarOrdenesTecnico(2) } returns Resultado.Error("sin red", sinConexion = true)

        vm.sincronizar()

        assertTrue(vm.uiState.value.sinConexion)
        assertEquals(2, vm.uiState.value.ordenes.size) // siguen visibles desde Room
    }

    @Test
    fun noSePuedeIniciarUnaOrdenQueYaEstaEnProceso() {
        vm.iniciarOrden(Datos.orden(11, EstadoOrden.EN_PROCESO))

        assertTrue(vm.uiState.value.esError)
        coVerify(exactly = 0) { ordenRepo.cambiarEstado(any(), any()) }
    }

    @Test
    fun iniciarOrdenPendienteLlamaAlMicroservicio() {
        coEvery { ordenRepo.cambiarEstado(10, EstadoOrden.EN_PROCESO) } returns
            Resultado.Exito(Datos.orden(10, EstadoOrden.EN_PROCESO))

        vm.iniciarOrden(Datos.orden(10, EstadoOrden.PENDIENTE))

        coVerify { ordenRepo.cambiarEstado(10, EstadoOrden.EN_PROCESO) }
        assertFalse(vm.uiState.value.esError)
    }

    @Test
    fun informeSinFotoNoSeEnvia() {
        vm.prepararInforme(11)
        vm.onTrabajo("Se cambió el contactor principal del tablero")

        vm.enviarInforme()

        assertNotNull(vm.uiState.value.informe.errorFoto)
        coVerify(exactly = 0) { informeRepo.enviar(any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun informeConTrabajoMuyCortoMuestraError() {
        vm.prepararInforme(11)
        vm.onTrabajo("corto")
        vm.onFotoCapturada("aGVsbG8=")

        vm.enviarInforme()

        assertEquals("El trabajo realizado debe tener al menos 15 caracteres", vm.uiState.value.informe.trabajo.error)
    }

    @Test
    fun informeCompletoSeEnviaConFotoYGps() {
        coEvery { informeRepo.enviar(11, 2, any(), any(), any(), "aGVsbG8=", -33.4, -70.6) } returns
            Resultado.Exito(Datos.informe())
        vm.prepararInforme(11)
        vm.onTrabajo("Se cambió el contactor principal del tablero")
        vm.onFotoCapturada("aGVsbG8=")
        vm.onUbicacionInforme(-33.4, -70.6)

        vm.enviarInforme()

        assertTrue(vm.uiState.value.informe.enviado)
        coVerify { informeRepo.enviar(11, 2, any(), any(), any(), "aGVsbG8=", -33.4, -70.6) }
    }

    @Test
    fun noSePermiteMarcarSalidaSinEntrada() {
        vm.marcar(TipoMarcacion.SALIDA, -33.4, -70.6)

        assertTrue(vm.uiState.value.esError)
        coVerify(exactly = 0) { asistenciaRepo.registrar(any(), any(), any(), any()) }
    }

    @Test
    fun marcarEntradaConGps() {
        val marcacion = Marcacion(1, 2, "Juan", TipoMarcacion.ENTRADA, "2026-12-10 08:00", -33.4, -70.6)
        coEvery { asistenciaRepo.registrar(2, TipoMarcacion.ENTRADA, -33.4, -70.6) } returns Resultado.Exito(marcacion)

        vm.marcar(TipoMarcacion.ENTRADA, -33.4, -70.6)

        coVerify { asistenciaRepo.registrar(2, TipoMarcacion.ENTRADA, -33.4, -70.6) }
        assertFalse(vm.uiState.value.marcando)
        assertTrue(vm.uiState.value.mensaje!!.contains("08:00"))
    }
}
