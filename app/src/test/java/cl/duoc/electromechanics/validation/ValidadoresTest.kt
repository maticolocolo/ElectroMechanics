package cl.duoc.electromechanics.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la logica de validacion de formularios (separada de la UI). */
class ValidadoresTest {

    @Test
    fun rutValidoConYSinPuntos() {
        assertNull(Validadores.rut("12.345.678-5"))
        assertNull(Validadores.rut("12345678-5"))
        assertNull(Validadores.rut("11.111.111-1"))
    }

    @Test
    fun rutConDigitoVerificadorIncorrecto() {
        assertEquals("El dígito verificador no es correcto", Validadores.rut("12.345.678-9"))
    }

    @Test
    fun rutVacioOConFormatoInvalido() {
        assertEquals("El RUT es obligatorio", Validadores.rut(""))
        assertNotNull(Validadores.rut("abc"))
    }

    @Test
    fun calculoDigitoVerificadorK() {
        assertEquals('K', RutUtil.calcularDv("10000013"))
        assertNull(Validadores.rut("10.000.013-k"))
        assertEquals("12345678-5", RutUtil.normalizar("12.345.678-5"))
        assertEquals("12345678-5", RutUtil.normalizar("123456785"))
    }

    @Test
    fun emailValidoEInvalido() {
        assertNull(Validadores.email("tecnico@electromechanics.cl"))
        assertNotNull(Validadores.email("tecnico@"))
        assertNotNull(Validadores.email(""))
    }

    @Test
    fun telefonoEsOpcionalPeroDebeSerCelularChileno() {
        assertNull(Validadores.telefono(""))
        assertNull(Validadores.telefono("912345678"))
        assertNull(Validadores.telefono("+56912345678"))
        assertNotNull(Validadores.telefono("12345"))
    }

    @Test
    fun passwordExigeLargoMayusculaYNumero() {
        assertEquals("Mínimo 8 caracteres", Validadores.password("Ab1"))
        assertEquals("Debe incluir al menos una mayúscula", Validadores.password("clave1234"))
        assertEquals("Debe incluir al menos un número", Validadores.password("ClaveSegura"))
        assertNull(Validadores.password("Clave1234"))
    }

    @Test
    fun confirmacionDePassword() {
        assertEquals("Las contraseñas no coinciden", Validadores.confirmarPassword("Clave1234", "Clave12345"))
        assertNull(Validadores.confirmarPassword("Clave1234", "Clave1234"))
    }

    @Test
    fun fechaConFormatoCorrecto() {
        assertNull(Validadores.fecha("2026-12-15 09:30"))
        assertNotNull(Validadores.fecha("15/12/2026"))
        assertNotNull(Validadores.fecha("2026-13-40 25:00"))
    }

    @Test
    fun longitudMinimaYMaxima() {
        assertEquals("El título debe tener al menos 5 caracteres", Validadores.longitud("abc", "El título", 5, 100))
        assertNull(Validadores.longitud("Mantención", "El título", 5, 100))
        assertNotNull(Validadores.longitud("x".repeat(101), "El título", 5, 100))
    }

    @Test
    fun urlDelServidor() {
        assertNull(Validadores.urlServidor("http://192.168.1.10:8080/"))
        assertNull(Validadores.urlServidor("http://10.0.2.2:8080"))
        assertNotNull(Validadores.urlServidor("192.168.1.10:8080"))
        assertEquals("http://10.0.2.2:8080/", Validadores.normalizarUrl("http://10.0.2.2:8080"))
    }

    @Test
    fun campoSabeSiEsValido() {
        assertTrue(Campo("hola").esValido)
        assertFalse(Campo("", "error").esValido)
    }
}
