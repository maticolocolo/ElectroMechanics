package cl.duoc.electromechanics.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.electromechanics.data.repository.UsuarioRepository
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.model.Rol
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.validation.Campo
import cl.duoc.electromechanics.validation.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginForm(
    val rut: Campo = Campo(),
    val password: Campo = Campo()
)

data class RegistroForm(
    val rut: Campo = Campo(),
    val nombre: Campo = Campo(),
    val email: Campo = Campo(),
    val telefono: Campo = Campo(),
    val password: Campo = Campo(),
    val confirmar: Campo = Campo(),
    val especialidad: Campo = Campo(),
    val codigoSupervisor: Campo = Campo(),
    val rol: Rol = Rol.TECNICO
)

data class RecuperarForm(
    val rut: Campo = Campo(),
    val email: Campo = Campo(),
    val password: Campo = Campo(),
    val confirmar: Campo = Campo()
)

data class AuthUiState(
    val usuario: Usuario? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    val exito: String? = null,
    val login: LoginForm = LoginForm(),
    val registro: RegistroForm = RegistroForm(),
    val recuperar: RecuperarForm = RecuperarForm(),
    val urlServidor: String = "",
    val errorUrl: String? = null,
    /** true cuando el registro o la recuperacion terminaron bien (la pantalla vuelve al login). */
    val volverAlLogin: Boolean = false
)

/**
 * ViewModel de autenticacion: inicio de sesion, registro, recuperacion de contrasena
 * y configuracion de la URL del servidor. La UI solo observa [uiState] y llama funciones.
 */
class AuthViewModel(
    private val repository: UsuarioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            usuario = repository.usuarioActual(),
            urlServidor = repository.urlServidor()
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // ---------------- Login ----------------
    fun onLoginRut(valor: String) = _uiState.update {
        it.copy(login = it.login.copy(rut = Campo(valor, Validadores.rut(valor))), error = null)
    }

    fun onLoginPassword(valor: String) = _uiState.update {
        val error = if (valor.isEmpty()) "La contraseña es obligatoria" else null
        it.copy(login = it.login.copy(password = Campo(valor, error)), error = null)
    }

    fun iniciarSesion() {
        val form = _uiState.value.login
        val validado = form.copy(
            rut = form.rut.copy(error = Validadores.rut(form.rut.valor)),
            password = form.password.copy(
                error = if (form.password.valor.isEmpty()) "La contraseña es obligatoria" else null
            )
        )
        _uiState.update { it.copy(login = validado) }
        if (!validado.rut.esValido || !validado.password.esValido) return

        _uiState.update { it.copy(cargando = true, error = null, exito = null) }
        viewModelScope.launch {
            when (val r = repository.login(validado.rut.valor, validado.password.valor)) {
                is Resultado.Exito -> _uiState.update {
                    it.copy(cargando = false, usuario = r.datos, login = LoginForm())
                }
                is Resultado.Error -> _uiState.update { it.copy(cargando = false, error = r.mensaje) }
            }
        }
    }

    fun cerrarSesion() {
        repository.cerrarSesion()
        _uiState.update { AuthUiState(urlServidor = it.urlServidor) }
    }

    /** Se llama despues de editar el perfil para refrescar el nombre en pantalla. */
    fun refrescarUsuario() = _uiState.update { it.copy(usuario = repository.usuarioActual()) }

    // ---------------- Registro ----------------
    fun onRegistroRut(v: String) = actualizarRegistro { it.copy(rut = Campo(v, Validadores.rut(v))) }
    fun onRegistroNombre(v: String) = actualizarRegistro { it.copy(nombre = Campo(v, Validadores.nombre(v))) }
    fun onRegistroEmail(v: String) = actualizarRegistro { it.copy(email = Campo(v, Validadores.email(v))) }
    fun onRegistroTelefono(v: String) = actualizarRegistro { it.copy(telefono = Campo(v, Validadores.telefono(v))) }
    fun onRegistroEspecialidad(v: String) = actualizarRegistro {
        it.copy(especialidad = Campo(v, Validadores.maximo(v, "La especialidad", 80)))
    }
    fun onRegistroCodigo(v: String) = actualizarRegistro { it.copy(codigoSupervisor = Campo(v, null)) }
    fun onRegistroRol(rol: Rol) = actualizarRegistro { it.copy(rol = rol) }

    fun onRegistroPassword(v: String) = actualizarRegistro {
        it.copy(
            password = Campo(v, Validadores.password(v)),
            confirmar = if (it.confirmar.valor.isEmpty()) it.confirmar
            else it.confirmar.copy(error = Validadores.confirmarPassword(v, it.confirmar.valor))
        )
    }

    fun onRegistroConfirmar(v: String) = actualizarRegistro {
        it.copy(confirmar = Campo(v, Validadores.confirmarPassword(it.password.valor, v)))
    }

    private fun actualizarRegistro(cambio: (RegistroForm) -> RegistroForm) =
        _uiState.update { it.copy(registro = cambio(it.registro), error = null) }

    fun registrar() {
        val f = _uiState.value.registro
        val validado = f.copy(
            rut = f.rut.copy(error = Validadores.rut(f.rut.valor)),
            nombre = f.nombre.copy(error = Validadores.nombre(f.nombre.valor)),
            email = f.email.copy(error = Validadores.email(f.email.valor)),
            telefono = f.telefono.copy(error = Validadores.telefono(f.telefono.valor)),
            password = f.password.copy(error = Validadores.password(f.password.valor)),
            confirmar = f.confirmar.copy(error = Validadores.confirmarPassword(f.password.valor, f.confirmar.valor)),
            codigoSupervisor = f.codigoSupervisor.copy(
                error = if (f.rol == Rol.SUPERVISOR) {
                    Validadores.requerido(f.codigoSupervisor.valor, "El código de supervisor")
                } else null
            )
        )
        _uiState.update { it.copy(registro = validado) }
        val campos = listOf(validado.rut, validado.nombre, validado.email, validado.telefono,
            validado.password, validado.confirmar, validado.codigoSupervisor, validado.especialidad)
        if (campos.any { !it.esValido }) return

        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val r = repository.registrar(
                rut = validado.rut.valor,
                nombre = validado.nombre.valor,
                email = validado.email.valor,
                telefono = validado.telefono.valor,
                password = validado.password.valor,
                rol = validado.rol,
                especialidad = validado.especialidad.valor,
                codigoSupervisor = validado.codigoSupervisor.valor
            )
            when (r) {
                is Resultado.Exito -> _uiState.update {
                    it.copy(
                        cargando = false,
                        registro = RegistroForm(),
                        login = LoginForm(rut = Campo(validado.rut.valor)),
                        exito = "Cuenta de ${r.datos.rol.etiqueta.lowercase()} creada. Inicia sesión.",
                        volverAlLogin = true
                    )
                }
                is Resultado.Error -> _uiState.update { it.copy(cargando = false, error = r.mensaje) }
            }
        }
    }

    // ---------------- Recuperar contrasena ----------------
    fun onRecuperarRut(v: String) = actualizarRecuperar { it.copy(rut = Campo(v, Validadores.rut(v))) }
    fun onRecuperarEmail(v: String) = actualizarRecuperar { it.copy(email = Campo(v, Validadores.email(v))) }
    fun onRecuperarPassword(v: String) = actualizarRecuperar { it.copy(password = Campo(v, Validadores.password(v))) }
    fun onRecuperarConfirmar(v: String) = actualizarRecuperar {
        it.copy(confirmar = Campo(v, Validadores.confirmarPassword(it.password.valor, v)))
    }

    private fun actualizarRecuperar(cambio: (RecuperarForm) -> RecuperarForm) =
        _uiState.update { it.copy(recuperar = cambio(it.recuperar), error = null) }

    fun recuperarPassword() {
        val f = _uiState.value.recuperar
        val validado = f.copy(
            rut = f.rut.copy(error = Validadores.rut(f.rut.valor)),
            email = f.email.copy(error = Validadores.email(f.email.valor)),
            password = f.password.copy(error = Validadores.password(f.password.valor)),
            confirmar = f.confirmar.copy(error = Validadores.confirmarPassword(f.password.valor, f.confirmar.valor))
        )
        _uiState.update { it.copy(recuperar = validado) }
        if (listOf(validado.rut, validado.email, validado.password, validado.confirmar).any { !it.esValido }) return

        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            when (val r = repository.recuperarPassword(validado.rut.valor, validado.email.valor, validado.password.valor)) {
                is Resultado.Exito -> _uiState.update {
                    it.copy(
                        cargando = false,
                        recuperar = RecuperarForm(),
                        login = LoginForm(rut = Campo(validado.rut.valor)),
                        exito = r.datos,
                        volverAlLogin = true
                    )
                }
                is Resultado.Error -> _uiState.update { it.copy(cargando = false, error = r.mensaje) }
            }
        }
    }

    // ---------------- Servidor ----------------
    fun onUrlServidor(v: String) = _uiState.update {
        it.copy(urlServidor = v, errorUrl = Validadores.urlServidor(v))
    }

    /** Devuelve true si la URL era valida y se guardo. */
    fun guardarUrlServidor(): Boolean {
        val url = _uiState.value.urlServidor
        val error = Validadores.urlServidor(url)
        if (error != null) {
            _uiState.update { it.copy(errorUrl = error) }
            return false
        }
        val normalizada = Validadores.normalizarUrl(url)
        repository.guardarUrlServidor(normalizada)
        _uiState.update { it.copy(urlServidor = normalizada, errorUrl = null, exito = "Servidor: $normalizada") }
        return true
    }

    fun limpiarFormularios() = _uiState.update {
        it.copy(registro = RegistroForm(), recuperar = RecuperarForm(), error = null)
    }

    fun navegacionRealizada() = _uiState.update { it.copy(volverAlLogin = false) }

    fun mensajesMostrados() = _uiState.update { it.copy(error = null, exito = null, volverAlLogin = false) }
}
