package cl.duoc.electromechanics.model

/** Roles de la aplicacion. Cada rol tiene privilegios diferentes. */
enum class Rol(val etiqueta: String) {
    TECNICO("Técnico"),
    SUPERVISOR("Supervisor");

    companion object {
        fun desde(valor: String?): Rol = entries.firstOrNull { it.name == valor } ?: TECNICO
    }
}

/** Acciones que un usuario puede o no realizar segun su rol. */
enum class Permiso {
    VER_MIS_ORDENES,
    INICIAR_ORDEN,
    ENVIAR_INFORME,
    MARCAR_JORNADA,
    CREAR_ORDEN,
    EDITAR_ORDEN,
    ELIMINAR_ORDEN,
    REVISAR_INFORMES,
    VER_ASISTENCIA_EQUIPO
}

/**
 * Clase base (herencia). Tecnico y Supervisor heredan los datos comunes y
 * cada uno define sus propios permisos (polimorfismo).
 */
sealed class Usuario(
    val id: Long,
    val rut: String,
    val nombre: String,
    val email: String,
    val telefono: String,
    val especialidad: String
) {
    abstract val rol: Rol
    abstract val permisos: Set<Permiso>

    fun puede(permiso: Permiso): Boolean = permiso in permisos

    val primerNombre: String
        get() = nombre.trim().substringBefore(' ')

    abstract fun descripcionRol(): String

    companion object {
        /** Fabrica: crea la subclase correcta segun el rol que envia el backend. */
        fun crear(
            id: Long,
            rut: String,
            nombre: String,
            email: String,
            telefono: String?,
            rol: Rol,
            especialidad: String?
        ): Usuario = when (rol) {
            Rol.TECNICO -> Tecnico(id, rut, nombre, email, telefono.orEmpty(), especialidad.orEmpty())
            Rol.SUPERVISOR -> Supervisor(id, rut, nombre, email, telefono.orEmpty(), especialidad.orEmpty())
        }
    }
}

class Tecnico(
    id: Long, rut: String, nombre: String, email: String, telefono: String, especialidad: String
) : Usuario(id, rut, nombre, email, telefono, especialidad) {

    override val rol = Rol.TECNICO

    override val permisos = setOf(
        Permiso.VER_MIS_ORDENES,
        Permiso.INICIAR_ORDEN,
        Permiso.ENVIAR_INFORME,
        Permiso.MARCAR_JORNADA
    )

    override fun descripcionRol(): String =
        if (especialidad.isBlank()) "Técnico en terreno" else "Técnico · $especialidad"
}

class Supervisor(
    id: Long, rut: String, nombre: String, email: String, telefono: String, especialidad: String
) : Usuario(id, rut, nombre, email, telefono, especialidad) {

    override val rol = Rol.SUPERVISOR

    override val permisos = setOf(
        Permiso.CREAR_ORDEN,
        Permiso.EDITAR_ORDEN,
        Permiso.ELIMINAR_ORDEN,
        Permiso.REVISAR_INFORMES,
        Permiso.VER_ASISTENCIA_EQUIPO
    )

    override fun descripcionRol(): String = "Supervisor de mantención"
}
