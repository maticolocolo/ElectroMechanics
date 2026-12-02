package cl.duoc.electromechanics.model

enum class EstadoRevision(val etiqueta: String) {
    PENDIENTE("Pendiente de revisión"),
    APROBADO("Aprobado"),
    RECHAZADO("Rechazado");

    companion object {
        fun desde(valor: String?): EstadoRevision = entries.firstOrNull { it.name == valor } ?: PENDIENTE
    }
}

data class Informe(
    val id: Long,
    val ordenId: Long,
    val ordenTitulo: String,
    val tecnicoId: Long,
    val tecnicoNombre: String,
    val trabajoRealizado: String,
    val repuestos: String,
    val observaciones: String,
    val fotoBase64: String?,
    val latitud: Double?,
    val longitud: Double?,
    val fecha: String,
    val estadoRevision: EstadoRevision,
    val comentarioSupervisor: String
)
