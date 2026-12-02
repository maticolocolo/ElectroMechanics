package cl.duoc.electromechanics.data.local

import android.content.Context
import cl.duoc.electromechanics.data.remote.RetrofitClient
import cl.duoc.electromechanics.model.Rol
import cl.duoc.electromechanics.model.Usuario

/**
 * Guarda la sesion del usuario y la URL del servidor.
 * Es una interfaz para poder reemplazarla por un mock en las pruebas unitarias.
 */
interface SesionStore {
    fun guardarUsuario(usuario: Usuario)
    fun usuarioActual(): Usuario?
    fun cerrarSesion()
    fun urlServidor(): String
    fun guardarUrlServidor(url: String)
}

/** Implementacion real con SharedPreferences (almacenamiento interno privado de la app). */
class PreferenciasSesion(context: Context) : SesionStore {

    private val prefs = context.applicationContext
        .getSharedPreferences("sesion_electromechanics", Context.MODE_PRIVATE)

    override fun guardarUsuario(usuario: Usuario) {
        prefs.edit()
            .putLong(K_ID, usuario.id)
            .putString(K_RUT, usuario.rut)
            .putString(K_NOMBRE, usuario.nombre)
            .putString(K_EMAIL, usuario.email)
            .putString(K_TELEFONO, usuario.telefono)
            .putString(K_ROL, usuario.rol.name)
            .putString(K_ESPECIALIDAD, usuario.especialidad)
            .apply()
    }

    override fun usuarioActual(): Usuario? {
        val id = prefs.getLong(K_ID, -1L)
        if (id <= 0L) return null
        return Usuario.crear(
            id = id,
            rut = prefs.getString(K_RUT, "").orEmpty(),
            nombre = prefs.getString(K_NOMBRE, "").orEmpty(),
            email = prefs.getString(K_EMAIL, "").orEmpty(),
            telefono = prefs.getString(K_TELEFONO, ""),
            rol = Rol.desde(prefs.getString(K_ROL, null)),
            especialidad = prefs.getString(K_ESPECIALIDAD, "")
        )
    }

    override fun cerrarSesion() {
        // Se borran solo los datos del usuario; la URL del servidor se conserva.
        prefs.edit()
            .remove(K_ID).remove(K_RUT).remove(K_NOMBRE).remove(K_EMAIL)
            .remove(K_TELEFONO).remove(K_ROL).remove(K_ESPECIALIDAD)
            .apply()
    }

    override fun urlServidor(): String =
        prefs.getString(K_URL, RetrofitClient.URL_POR_DEFECTO) ?: RetrofitClient.URL_POR_DEFECTO

    override fun guardarUrlServidor(url: String) {
        prefs.edit().putString(K_URL, url).apply()
    }

    private companion object {
        const val K_ID = "id"
        const val K_RUT = "rut"
        const val K_NOMBRE = "nombre"
        const val K_EMAIL = "email"
        const val K_TELEFONO = "telefono"
        const val K_ROL = "rol"
        const val K_ESPECIALIDAD = "especialidad"
        const val K_URL = "url_servidor"
    }
}
