package cl.duoc.electromechanics.data.repository

import cl.duoc.electromechanics.data.local.SesionStore
import cl.duoc.electromechanics.data.remote.ElectroApi
import cl.duoc.electromechanics.data.remote.dto.ActualizarPerfilRequest
import cl.duoc.electromechanics.data.remote.dto.LoginRequest
import cl.duoc.electromechanics.data.remote.dto.RecuperarRequest
import cl.duoc.electromechanics.data.remote.dto.RegistroRequest
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.model.Rol
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.validation.RutUtil

/** Acceso al microservicio de usuarios + sesion local. */
class UsuarioRepository(
    private val api: () -> ElectroApi,
    private val sesion: SesionStore
) : BaseRepository() {

    fun usuarioActual(): Usuario? = sesion.usuarioActual()

    fun cerrarSesion() = sesion.cerrarSesion()

    fun urlServidor(): String = sesion.urlServidor()

    fun guardarUrlServidor(url: String) = sesion.guardarUrlServidor(url)

    suspend fun login(rut: String, password: String): Resultado<Usuario> {
        val resultado = ejecutar {
            api().login(LoginRequest(RutUtil.normalizar(rut), password)).aModelo()
        }
        if (resultado is Resultado.Exito) sesion.guardarUsuario(resultado.datos)
        return resultado
    }

    suspend fun registrar(
        rut: String,
        nombre: String,
        email: String,
        telefono: String,
        password: String,
        rol: Rol,
        especialidad: String,
        codigoSupervisor: String
    ): Resultado<Usuario> = ejecutar {
        api().registrar(
            RegistroRequest(
                rut = RutUtil.normalizar(rut),
                nombre = nombre.trim(),
                email = email.trim(),
                telefono = telefono.trim().ifBlank { null },
                password = password,
                rol = rol.name,
                especialidad = especialidad.trim().ifBlank { null },
                codigoSupervisor = codigoSupervisor.trim().ifBlank { null }
            )
        ).aModelo()
    }

    suspend fun recuperarPassword(rut: String, email: String, nuevaPassword: String): Resultado<String> =
        ejecutar {
            api().recuperarPassword(
                RecuperarRequest(RutUtil.normalizar(rut), email.trim(), nuevaPassword)
            ).mensaje ?: "Contraseña actualizada"
        }

    suspend fun actualizarPerfil(
        id: Long,
        nombre: String,
        email: String,
        telefono: String,
        especialidad: String,
        passwordActual: String,
        nuevaPassword: String
    ): Resultado<Usuario> {
        val resultado = ejecutar {
            api().actualizarPerfil(
                id,
                ActualizarPerfilRequest(
                    nombre = nombre.trim(),
                    email = email.trim(),
                    telefono = telefono.trim().ifBlank { null },
                    especialidad = especialidad.trim().ifBlank { null },
                    passwordActual = passwordActual.ifBlank { null },
                    nuevaPassword = nuevaPassword.ifBlank { null }
                )
            ).aModelo()
        }
        if (resultado is Resultado.Exito) sesion.guardarUsuario(resultado.datos)
        return resultado
    }

    suspend fun listarTecnicos(): Resultado<List<Usuario>> = ejecutar {
        api().listarUsuarios(Rol.TECNICO.name).map { it.aModelo() }
    }
}
