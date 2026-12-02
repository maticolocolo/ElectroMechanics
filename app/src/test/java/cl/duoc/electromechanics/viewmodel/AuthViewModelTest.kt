package cl.duoc.electromechanics.viewmodel

import cl.duoc.electromechanics.Datos
import cl.duoc.electromechanics.MainDispatcherRule
import cl.duoc.electromechanics.data.repository.UsuarioRepository
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.model.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas del AuthViewModel.
 * Se "mockea" UsuarioRepository con MockK: asi probamos solo la logica del ViewModel
 * (validaciones y cambios de estado) sin red ni base de datos.
 */
class AuthViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private lateinit var repo: UsuarioRepository
    private lateinit var vm: AuthViewModel

    @Before
    fun setUp() {
        repo = mockk(relaxUnitFun = true)
        every { repo.usuarioActual() } returns null
        every { repo.urlServidor() } returns "http://10.0.2.2:8080/"
        vm = AuthViewModel(repo)
    }

    @Test
    fun loginConCamposVaciosMuestraErroresYNoLlamaAlServidor() {
        vm.iniciarSesion()

        val login = vm.uiState.value.login
        assertEquals("El RUT es obligatorio", login.rut.error)
        assertEquals("La contraseña es obligatoria", login.password.error)
        coVerify(exactly = 0) { repo.login(any(), any()) }
    }

    @Test
    fun loginCorrectoGuardaElUsuarioEnElEstado() {
        coEvery { repo.login("22.222.222-2", "Tecnico123") } returns Resultado.Exito(Datos.tecnico)

        vm.onLoginRut("22.222.222-2")
        vm.onLoginPassword("Tecnico123")
        vm.iniciarSesion()

        val estado = vm.uiState.value
        assertEquals(Rol.TECNICO, estado.usuario?.rol)
        assertFalse(estado.cargando)
        assertNull(estado.error)
    }

    @Test
    fun loginIncorrectoMuestraElMensajeDelBackend() {
        coEvery { repo.login(any(), any()) } returns Resultado.Error("RUT o contrasena incorrectos")

        vm.onLoginRut("22.222.222-2")
        vm.onLoginPassword("mala")
        vm.iniciarSesion()

        assertNull(vm.uiState.value.usuario)
        assertEquals("RUT o contrasena incorrectos", vm.uiState.value.error)
    }

    @Test
    fun registroDeSupervisorExigeCodigo() {
        llenarRegistroValido()
        vm.onRegistroRol(Rol.SUPERVISOR)

        vm.registrar()

        assertNotNull(vm.uiState.value.registro.codigoSupervisor.error)
        coVerify(exactly = 0) { repo.registrar(any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun registroValidoVuelveAlLoginConElRutCargado() {
        coEvery { repo.registrar(any(), any(), any(), any(), any(), any(), any(), any()) } returns Resultado.Exito(Datos.tecnico)
        llenarRegistroValido()

        vm.registrar()

        val estado = vm.uiState.value
        assertTrue(estado.volverAlLogin)
        assertEquals("12.345.678-5", estado.login.rut.valor)
        assertNotNull(estado.exito)
    }

    @Test
    fun registroConPasswordsDistintasNoSeEnvia() {
        llenarRegistroValido()
        vm.onRegistroConfirmar("OtraClave99")

        vm.registrar()

        assertEquals("Las contraseñas no coinciden", vm.uiState.value.registro.confirmar.error)
        coVerify(exactly = 0) { repo.registrar(any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun recuperarPasswordExitoso() {
        coEvery { repo.recuperarPassword(any(), any(), any()) } returns Resultado.Exito("Contraseña actualizada")
        vm.onRecuperarRut("22.222.222-2")
        vm.onRecuperarEmail("juan@mail.cl")
        vm.onRecuperarPassword("NuevaClave1")
        vm.onRecuperarConfirmar("NuevaClave1")

        vm.recuperarPassword()

        assertTrue(vm.uiState.value.volverAlLogin)
        assertEquals("Contraseña actualizada", vm.uiState.value.exito)
    }

    @Test
    fun urlInvalidaNoSeGuarda() {
        vm.onUrlServidor("192.168.1.10")

        val guardada = vm.guardarUrlServidor()

        assertFalse(guardada)
        assertNotNull(vm.uiState.value.errorUrl)
        verify(exactly = 0) { repo.guardarUrlServidor(any()) }
    }

    @Test
    fun urlValidaSeNormalizaYSeGuarda() {
        vm.onUrlServidor("http://192.168.1.10:8080")

        assertTrue(vm.guardarUrlServidor())
        verify { repo.guardarUrlServidor("http://192.168.1.10:8080/") }
    }

    @Test
    fun cerrarSesionLimpiaElUsuario() {
        coEvery { repo.login(any(), any()) } returns Resultado.Exito(Datos.tecnico)
        vm.onLoginRut("22.222.222-2")
        vm.onLoginPassword("Tecnico123")
        vm.iniciarSesion()

        vm.cerrarSesion()

        assertNull(vm.uiState.value.usuario)
        verify { repo.cerrarSesion() }
    }

    private fun llenarRegistroValido() {
        vm.onRegistroRut("12.345.678-5")
        vm.onRegistroNombre("Pedro Soto")
        vm.onRegistroEmail("pedro@mail.cl")
        vm.onRegistroTelefono("912345678")
        vm.onRegistroPassword("Clave1234")
        vm.onRegistroConfirmar("Clave1234")
    }
}
