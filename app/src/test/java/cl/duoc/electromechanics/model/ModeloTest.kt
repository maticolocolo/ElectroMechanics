package cl.duoc.electromechanics.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de las reglas de negocio del modelo (herencia, polimorfismo y estados). */
class ModeloTest {

    @Test
    fun fabricaCreaLaSubclaseSegunElRol() {
        val tecnico = Usuario.crear(1, "1-9", "Ana Rojas", "a@a.cl", null, Rol.TECNICO, "Bombas")
        val supervisor = Usuario.crear(2, "2-7", "Carla Soto", "c@c.cl", null, Rol.SUPERVISOR, null)
        assertTrue(tecnico is Tecnico)
        assertTrue(supervisor is Supervisor)
        assertEquals("Ana", tecnico.primerNombre)
    }

    @Test
    fun cadaRolTienePrivilegiosDiferenciados() {
        val tecnico = Usuario.crear(1, "1-9", "Ana", "a@a.cl", null, Rol.TECNICO, null)
        val supervisor = Usuario.crear(2, "2-7", "Carla", "c@c.cl", null, Rol.SUPERVISOR, null)

        assertTrue(tecnico.puede(Permiso.ENVIAR_INFORME))
        assertTrue(tecnico.puede(Permiso.MARCAR_JORNADA))
        assertFalse(tecnico.puede(Permiso.CREAR_ORDEN))

        assertTrue(supervisor.puede(Permiso.CREAR_ORDEN))
        assertTrue(supervisor.puede(Permiso.REVISAR_INFORMES))
        assertFalse(supervisor.puede(Permiso.MARCAR_JORNADA))
    }

    @Test
    fun descripcionDelRolEsPolimorfica() {
        val tecnico = Usuario.crear(1, "1-9", "Ana", "a@a.cl", null, Rol.TECNICO, "Bombas")
        val supervisor = Usuario.crear(2, "2-7", "Carla", "c@c.cl", null, Rol.SUPERVISOR, null)
        assertEquals("Técnico · Bombas", tecnico.descripcionRol())
        assertEquals("Supervisor de mantención", supervisor.descripcionRol())
    }

    @Test
    fun reglasDeEstadoDeLaOrden() {
        assertTrue(EstadoOrden.PENDIENTE.puedeIniciarse)
        assertFalse(EstadoOrden.EN_PROCESO.puedeIniciarse)
        assertTrue(EstadoOrden.EN_PROCESO.puedeInformarse)
        assertTrue(EstadoOrden.PENDIENTE.puedeEliminarse)
        assertFalse(EstadoOrden.FINALIZADA.puedeEliminarse)
        assertFalse(EstadoOrden.CERRADA.puedeEditarse)
        assertEquals(EstadoOrden.PENDIENTE, EstadoOrden.desde("VALOR_DESCONOCIDO"))
    }

    @Test
    fun marcacionesSeAlternan() {
        assertEquals(TipoMarcacion.SALIDA, TipoMarcacion.ENTRADA.siguiente())
        assertEquals(TipoMarcacion.ENTRADA, TipoMarcacion.SALIDA.siguiente())
    }

    @Test
    fun climaDescribeCodigosYGeneraAlertas() {
        assertEquals("Despejado", Clima.describir(0))
        assertEquals("Tormenta eléctrica", Clima.describir(95))
        assertNull(Clima(18.0, 10.0, 0).alerta)
        assertTrue(Clima(15.0, 10.0, 95).alerta!!.contains("Tormenta"))
        assertTrue(Clima(15.0, 55.0, 1).alerta!!.contains("Viento"))
    }
}
