package cl.duoc.electromechanics.model

/** Clima actual obtenido desde la API externa Open-Meteo. */
data class Clima(
    val temperatura: Double,
    val vientoKmH: Double,
    val codigo: Int
) {
    val descripcion: String get() = describir(codigo)

    /** Recomendacion de seguridad para el trabajo en terreno. */
    val alerta: String?
        get() = when {
            codigo in 95..99 -> "Tormenta eléctrica: suspende trabajos en exterior."
            vientoKmH >= 40 -> "Viento fuerte: evita trabajos en altura."
            codigo in 61..67 || codigo in 80..82 -> "Lluvia: verifica protección de tableros y equipos."
            temperatura >= 30 -> "Calor extremo: hidrátate y usa protección solar."
            else -> null
        }

    companion object {
        /** Codigos WMO que entrega Open-Meteo. */
        fun describir(codigo: Int): String = when (codigo) {
            0 -> "Despejado"
            1, 2 -> "Parcialmente nublado"
            3 -> "Nublado"
            45, 48 -> "Neblina"
            in 51..57 -> "Llovizna"
            in 61..67 -> "Lluvia"
            in 71..77 -> "Nieve"
            in 80..82 -> "Chubascos"
            in 95..99 -> "Tormenta eléctrica"
            else -> "Sin información"
        }
    }
}
