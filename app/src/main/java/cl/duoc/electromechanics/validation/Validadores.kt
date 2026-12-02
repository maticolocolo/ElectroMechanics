package cl.duoc.electromechanics.validation

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Validaciones de formularios separadas de la interfaz.
 * Cada funcion devuelve null si el valor es valido o el mensaje de error a mostrar.
 * Al ser funciones puras se pueden probar con pruebas unitarias.
 */
object Validadores {

    val FORMATO_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val REGEX_EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val REGEX_TELEFONO = Regex("^(\\+?56)?9\\d{8}$")

    fun requerido(valor: String, campo: String): String? =
        if (valor.isBlank()) "$campo es obligatorio" else null

    fun longitud(valor: String, campo: String, min: Int, max: Int): String? {
        val largo = valor.trim().length
        return when {
            largo == 0 -> "$campo es obligatorio"
            largo < min -> "$campo debe tener al menos $min caracteres"
            largo > max -> "$campo no puede superar $max caracteres"
            else -> null
        }
    }

    fun maximo(valor: String, campo: String, max: Int): String? =
        if (valor.trim().length > max) "$campo no puede superar $max caracteres" else null

    fun rut(valor: String): String? = when {
        valor.isBlank() -> "El RUT es obligatorio"
        !RutUtil.formatoValido(valor) -> "Formato de RUT inválido (ej: 12.345.678-5)"
        !RutUtil.esValido(valor) -> "El dígito verificador no es correcto"
        else -> null
    }

    fun nombre(valor: String): String? = when {
        valor.isBlank() -> "El nombre es obligatorio"
        valor.trim().length < 3 -> "El nombre debe tener al menos 3 letras"
        valor.any { it.isDigit() } -> "El nombre no puede contener números"
        else -> null
    }

    fun email(valor: String): String? = when {
        valor.isBlank() -> "El correo es obligatorio"
        !REGEX_EMAIL.matches(valor.trim()) -> "Correo inválido (ej: nombre@empresa.cl)"
        else -> null
    }

    /** El telefono es opcional, pero si se escribe debe ser un celular chileno. */
    fun telefono(valor: String): String? {
        val limpio = valor.replace(" ", "")
        return if (limpio.isNotEmpty() && !REGEX_TELEFONO.matches(limpio)) {
            "Celular inválido (ej: 912345678)"
        } else {
            null
        }
    }

    fun password(valor: String): String? = when {
        valor.isEmpty() -> "La contraseña es obligatoria"
        valor.length < 8 -> "Mínimo 8 caracteres"
        valor.none { it.isUpperCase() } -> "Debe incluir al menos una mayúscula"
        valor.none { it.isDigit() } -> "Debe incluir al menos un número"
        else -> null
    }

    fun confirmarPassword(password: String, confirmacion: String): String? = when {
        confirmacion.isEmpty() -> "Repite la contraseña"
        password != confirmacion -> "Las contraseñas no coinciden"
        else -> null
    }

    fun fecha(valor: String): String? {
        if (valor.isBlank()) return "La fecha es obligatoria"
        return try {
            LocalDateTime.parse(valor.trim(), FORMATO_FECHA)
            null
        } catch (e: DateTimeParseException) {
            "Usa el formato AAAA-MM-DD HH:MM (ej: 2026-12-15 09:30)"
        }
    }

    fun seleccion(valor: Any?, campo: String): String? =
        if (valor == null) "Selecciona $campo" else null

    fun urlServidor(valor: String): String? {
        val url = valor.trim()
        return when {
            url.isEmpty() -> "La URL es obligatoria"
            !(url.startsWith("http://") || url.startsWith("https://")) -> "Debe comenzar con http://"
            !Regex("^https?://[A-Za-z0-9.-]+(:\\d{1,5})?/?$").matches(url) -> "Ej: http://192.168.1.10:8080/"
            else -> null
        }
    }

    fun normalizarUrl(valor: String): String {
        val url = valor.trim()
        return if (url.endsWith("/")) url else "$url/"
    }
}

/** Utilidades del RUT chileno (modulo 11). */
object RutUtil {

    fun normalizar(rut: String): String {
        val limpio = rut.replace(".", "").replace(" ", "").trim().uppercase()
        return if (!limpio.contains("-") && limpio.length > 1) {
            limpio.dropLast(1) + "-" + limpio.last()
        } else {
            limpio
        }
    }

    fun formatoValido(rut: String): Boolean =
        Regex("^\\d{7,8}-[\\dK]$").matches(normalizar(rut))

    fun esValido(rut: String): Boolean {
        if (!formatoValido(rut)) return false
        val normalizado = normalizar(rut)
        val cuerpo = normalizado.substringBefore('-')
        val dv = normalizado.last()
        return calcularDv(cuerpo) == dv
    }

    fun calcularDv(cuerpo: String): Char {
        var suma = 0
        var multiplicador = 2
        for (i in cuerpo.indices.reversed()) {
            suma += cuerpo[i].digitToInt() * multiplicador
            multiplicador = if (multiplicador == 7) 2 else multiplicador + 1
        }
        return when (val resto = 11 - (suma % 11)) {
            11 -> '0'
            10 -> 'K'
            else -> ('0' + resto)
        }
    }
}
