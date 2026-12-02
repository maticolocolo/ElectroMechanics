package cl.duoc.electromechanics.model

enum class TipoMarcacion(val etiqueta: String) {
    ENTRADA("Entrada"),
    SALIDA("Salida");

    /** La siguiente marcacion siempre es la contraria (regla del negocio). */
    fun siguiente(): TipoMarcacion = if (this == ENTRADA) SALIDA else ENTRADA

    companion object {
        fun desde(valor: String?): TipoMarcacion = entries.firstOrNull { it.name == valor } ?: ENTRADA
    }
}

data class Marcacion(
    val id: Long,
    val tecnicoId: Long,
    val tecnicoNombre: String,
    val tipo: TipoMarcacion,
    val fechaHora: String,
    val latitud: Double,
    val longitud: Double,
    val sincronizada: Boolean = true
)
