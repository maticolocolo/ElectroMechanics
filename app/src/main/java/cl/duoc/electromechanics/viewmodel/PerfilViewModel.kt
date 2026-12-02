package cl.duoc.electromechanics.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.electromechanics.data.repository.UsuarioRepository
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.validation.Campo
import cl.duoc.electromechanics.validation.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val nombre: Campo = Campo(),
    val email: Campo = Campo(),
    val telefono: Campo = Campo(),
    val especialidad: Campo = Campo(),
    val passwordActual: Campo = Campo(),
    val nuevaPassword: Campo = Campo(),
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false,
    val guardado: Boolean = false
)

/** ViewModel de modificacion de perfil (comun para tecnico y supervisor). */
class PerfilViewModel(
    private val repository: UsuarioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        val u = repository.usuarioActual() ?: return
        _uiState.value = PerfilUiState(
            nombre = Campo(u.nombre),
            email = Campo(u.email),
            telefono = Campo(u.telefono),
            especialidad = Campo(u.especialidad)
        )
    }

    fun onNombre(v: String) = _uiState.update { it.copy(nombre = Campo(v, Validadores.nombre(v))) }
    fun onEmail(v: String) = _uiState.update { it.copy(email = Campo(v, Validadores.email(v))) }
    fun onTelefono(v: String) = _uiState.update { it.copy(telefono = Campo(v, Validadores.telefono(v))) }
    fun onEspecialidad(v: String) = _uiState.update {
        it.copy(especialidad = Campo(v, Validadores.maximo(v, "La especialidad", 80)))
    }
    fun onPasswordActual(v: String) = _uiState.update { it.copy(passwordActual = Campo(v, null)) }
    fun onNuevaPassword(v: String) = _uiState.update {
        it.copy(nuevaPassword = Campo(v, if (v.isEmpty()) null else Validadores.password(v)))
    }

    fun guardar() {
        val u = repository.usuarioActual() ?: return
        val s = _uiState.value
        val cambiaPassword = s.nuevaPassword.valor.isNotEmpty()
        val validado = s.copy(
            nombre = s.nombre.copy(error = Validadores.nombre(s.nombre.valor)),
            email = s.email.copy(error = Validadores.email(s.email.valor)),
            telefono = s.telefono.copy(error = Validadores.telefono(s.telefono.valor)),
            nuevaPassword = s.nuevaPassword.copy(error = if (cambiaPassword) Validadores.password(s.nuevaPassword.valor) else null),
            passwordActual = s.passwordActual.copy(
                error = if (cambiaPassword && s.passwordActual.valor.isEmpty()) "Ingresa tu contraseña actual" else null
            )
        )
        _uiState.value = validado
        val campos = listOf(validado.nombre, validado.email, validado.telefono, validado.especialidad,
            validado.nuevaPassword, validado.passwordActual)
        if (campos.any { !it.esValido }) return

        _uiState.update { it.copy(guardando = true, guardado = false) }
        viewModelScope.launch {
            val r = repository.actualizarPerfil(
                id = u.id,
                nombre = validado.nombre.valor,
                email = validado.email.valor,
                telefono = validado.telefono.valor,
                especialidad = validado.especialidad.valor,
                passwordActual = validado.passwordActual.valor,
                nuevaPassword = validado.nuevaPassword.valor
            )
            when (r) {
                is Resultado.Exito -> _uiState.update {
                    it.copy(
                        guardando = false,
                        guardado = true,
                        passwordActual = Campo(),
                        nuevaPassword = Campo(),
                        mensaje = "Perfil actualizado correctamente",
                        esError = false
                    )
                }
                is Resultado.Error -> _uiState.update { it.copy(guardando = false, mensaje = r.mensaje, esError = true) }
            }
        }
    }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null, guardado = false) }
}
