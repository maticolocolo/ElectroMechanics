package cl.duoc.electromechanics.model

enum class EstadoOrden(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    EN_PROCESO("En proceso"),
    FINALIZADA("En revisión"),
    CERRADA("Cerrada");

    /** Reglas de negocio que la UI usa para habilitar o deshabilitar botones. */
    val puedeIniciarse: Boolean get() = this == PENDIENTE
    val puedeInformarse: Boolean get() = this == EN_PROCESO
    val puedeEliminarse: Boolean get() = this == PENDIENTE
    val puedeEditarse: Boolean get() = this != CERRADA

    companion object {
        fun desde(valor: String?): EstadoOrden = entries.firstOrNull { it.name == valor } ?: PENDIENTE
    }
}

enum class Prioridad(val etiqueta: String) {
    BAJA("Baja"),
    MEDIA("Media"),
    ALTA("Alta");

    companion object {
        fun desde(valor: String?): Prioridad = entries.firstOrNull { it.name == valor } ?: MEDIA
    }
}

data class OrdenTrabajo(
    val id: Long,
    val titulo: String,
    val descripcion: String,
    val sucursal: String,
    val direccion: String,
    val fechaProgramada: String,
    val prioridad: Prioridad,
    val estado: EstadoOrden,
    val tecnicoId: Long,
    val tecnicoNombre: String
)
