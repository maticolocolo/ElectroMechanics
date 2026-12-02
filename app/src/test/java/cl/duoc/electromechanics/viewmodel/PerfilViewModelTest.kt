package cl.duoc.electromechanics.viewmodel

import cl.duoc.electromechanics.Datos
import cl.duoc.electromechanics.MainDispatcherRule
import cl.duoc.electromechanics.data.repository.UsuarioRepository
import cl.duoc.electromechanics.model.Resultado
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PerfilViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repo: UsuarioRepository = mockk()
    private lateinit var vm: PerfilViewModel

    @Before
    fun setUp() {
        every { repo.usuarioActual() } returns Datos.tecnico
        vm = PerfilViewModel(repo)
    }

    @Test
    fun cargaLosDatosDelUsuarioEnSesion() {
        assertEquals("Juan Pérez", vm.uiState.value.nombre.valor)
        assertEquals("juan@mail.cl", vm.uiState.value.email.valor)
    }

    @Test
    fun cambiarPasswordExigeLaActual() {
        vm.onNuevaPassword("NuevaClave1")

        vm.guardar()

        assertEquals("Ingresa tu contraseña actual", vm.uiState.value.passwordActual.error)
        coVerify(exactly = 0) { repo.actualizarPerfil(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun guardarPerfilValido() {
        coEvery { repo.actualizarPerfil(2, "Juan P. Soto", any(), any(), any(), any(), any()) } returns Resultado.Exito(Datos.tecnico)
        vm.onNombre("Juan P. Soto")

        vm.guardar()

        assertTrue(vm.uiState.value.guardado)
    }
}
