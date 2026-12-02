package cl.duoc.electromechanics.validation

/** Estado de un campo de formulario: su valor y el error a mostrar (si existe). */
data class Campo(
    val valor: String = "",
    val error: String? = null
) {
    val esValido: Boolean get() = error == null
}
