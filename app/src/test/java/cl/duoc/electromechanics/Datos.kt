package cl.duoc.electromechanics

import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.EstadoRevision
import cl.duoc.electromechanics.model.Informe
import cl.duoc.electromechanics.model.OrdenTrabajo
import cl.duoc.electromechanics.model.Prioridad
import cl.duoc.electromechanics.model.Rol
import cl.duoc.electromechanics.model.Usuario

/** Datos de prueba reutilizables. */
object Datos {
    val tecnico: Usuario = Usuario.crear(2, "22222222-2", "Juan Pérez", "juan@mail.cl", "987654321", Rol.TECNICO, "Tableros")
    val supervisor: Usuario = Usuario.crear(1, "11111111-1", "Carolina Muñoz", "sup@mail.cl", null, Rol.SUPERVISOR, null)

    fun orden(id: Long = 10, estado: EstadoOrden = EstadoOrden.PENDIENTE) = OrdenTrabajo(
        id = id,
        titulo = "Mantención tablero",
        descripcion = "Revisión completa del tablero",
        sucursal = "Planta Norte",
        direccion = "Av. Industrial 1450",
        fechaProgramada = "2026-12-10 09:00",
        prioridad = Prioridad.ALTA,
        estado = estado,
        tecnicoId = 2,
        tecnicoNombre = "Juan Pérez"
    )

    fun informe(id: Long = 5, estado: EstadoRevision = EstadoRevision.PENDIENTE) = Informe(
        id = id, ordenId = 10, ordenTitulo = "Mantención tablero", tecnicoId = 2, tecnicoNombre = "Juan Pérez",
        trabajoRealizado = "Se reapretaron las conexiones", repuestos = "", observaciones = "",
        fotoBase64 = "aGVsbG8=", latitud = -33.4, longitud = -70.6, fecha = "2026-12-10 12:00",
        estadoRevision = estado, comentarioSupervisor = ""
    )
}
