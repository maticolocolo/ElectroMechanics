package cl.duoc.electromechanics.viewmodel

import cl.duoc.electromechanics.Datos
import cl.duoc.electromechanics.MainDispatcherRule
import cl.duoc.electromechanics.data.repository.AsistenciaRepository
import cl.duoc.electromechanics.data.repository.InformeRepository
import cl.duoc.electromechanics.data.repository.OrdenRepository
import cl.duoc.electromechanics.data.repository.UsuarioRepository
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.EstadoRevision
import cl.duoc.electromechanics.model.Prioridad
import cl.duoc.electromechanics.model.Resultado
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Pruebas del SupervisorViewModel (CRUD de ordenes y revision de informes). */
class SupervisorViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val ordenRepo: OrdenRepository = mockk()
    private val informeRepo: InformeRepository = mockk()
    private val asistenciaRepo: AsistenciaRepository = mockk()
    private val usuarioRepo: UsuarioRepository = mockk()
    private lateinit var vm: SupervisorViewModel

    @Before
    fun setUp() {
        coEvery { ordenRepo.listarTodas() } returns Resultado.Exito(
            listOf(Datos.orden(10, EstadoOrden.PENDIENTE), Datos.orden(11, EstadoOrden.FINALIZADA))
        )
        coEvery { informeRepo.listar(null) } returns Resultado.Exito(listOf(Datos.informe()))
        coEvery { usuarioRepo.listarTecnicos() } returns Resultado.Exito(listOf(Datos.tecnico))
        coEvery { asistenciaRepo.listar(null) } returns Resultado.Exito(emptyList())
        vm = SupervisorViewModel(Datos.supervisor, ordenRepo, informeRepo, asistenciaRepo, usuarioRepo)
    }

    @Test
    fun cargaInicialTraeOrdenesInformesYTecnicos() {
        val estado = vm.uiState.value
        assertEquals(2, estado.ordenes.size)
        assertEquals(1, estado.tecnicos.size)
        assertEquals(1, estado.informesPendientes)
        assertFalse(estado.cargando)
    }

    @Test
    fun filtrarPorEstado() {
        vm.filtrar(EstadoOrden.FINALIZADA)

        assertEquals(listOf(11L), vm.uiState.value.ordenesFiltradas.map { it.id })
    }

    @Test
    fun ordenSinTecnicoNiDatosNoSeGuarda() {
        vm.nuevaOrden()
        vm.guardarOrden()

        val form = vm.uiState.value.form
        assertNotNull(form.titulo.error)
        assertNotNull(form.fecha.error)
        assertEquals("Selecciona un técnico", form.errorTecnico)
        coVerify(exactly = 0) { ordenRepo.crear(any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun crearOrdenValidaLaAgregaALaLista() {
        val nueva = Datos.orden(12, EstadoOrden.PENDIENTE)
        coEvery { ordenRepo.crear(any(), any(), any(), any(), "2026-12-20 10:00", Prioridad.ALTA, 2, 1) } returns Resultado.Exito(nueva)

        vm.nuevaOrden()
        vm.onTitulo("Cambio de luminarias")
        vm.onDescripcion("Reemplazo de 20 luminarias LED en bodega")
        vm.onSucursal("Bodega Sur")
        vm.onDireccion("Camino Lo Boza 230")
        vm.onFecha("2026-12-20 10:00")
        vm.onPrioridad(Prioridad.ALTA)
        vm.onTecnico(2)
        vm.guardarOrden()

        assertTrue(vm.uiState.value.form.guardada)
        assertEquals(3, vm.uiState.value.ordenes.size)
    }

    @Test
    fun noSeEliminaUnaOrdenQueNoEstaPendiente() {
        vm.eliminarOrden(Datos.orden(11, EstadoOrden.FINALIZADA))

        assertTrue(vm.uiState.value.esError)
        coVerify(exactly = 0) { ordenRepo.eliminar(any()) }
    }

    @Test
    fun eliminarOrdenPendienteLaQuitaDeLaLista() {
        coEvery { ordenRepo.eliminar(10) } returns Resultado.Exito(Unit)

        vm.eliminarOrden(Datos.orden(10, EstadoOrden.PENDIENTE))

        assertEquals(listOf(11L), vm.uiState.value.ordenes.map { it.id })
    }

    @Test
    fun rechazarSinMotivoNoLlamaAlServidor() {
        vm.revisarInforme(Datos.informe(), aprobado = false, comentario = "  ")

        assertTrue(vm.uiState.value.esError)
        coVerify(exactly = 0) { informeRepo.revisar(any(), any(), any()) }
    }

    @Test
    fun aprobarInformeActualizaSuEstado() {
        coEvery { informeRepo.revisar(5, true, "") } returns Resultado.Exito(Datos.informe(5, EstadoRevision.APROBADO))

        vm.revisarInforme(Datos.informe(), aprobado = true, comentario = "")

        assertEquals(EstadoRevision.APROBADO, vm.uiState.value.informes.first().estadoRevision)
        assertEquals(0, vm.uiState.value.informesPendientes)
    }
}
