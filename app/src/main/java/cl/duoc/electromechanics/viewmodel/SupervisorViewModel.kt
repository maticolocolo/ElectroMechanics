package cl.duoc.electromechanics.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.electromechanics.data.repository.AsistenciaRepository
import cl.duoc.electromechanics.data.repository.InformeRepository
import cl.duoc.electromechanics.data.repository.OrdenRepository
import cl.duoc.electromechanics.data.repository.UsuarioRepository
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.EstadoRevision
import cl.duoc.electromechanics.model.Informe
import cl.duoc.electromechanics.model.Marcacion
import cl.duoc.electromechanics.model.OrdenTrabajo
import cl.duoc.electromechanics.model.Prioridad
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.validation.Campo
import cl.duoc.electromechanics.validation.Validadores
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrdenForm(
    val idEditando: Long? = null,
    val titulo: Campo = Campo(),
    val descripcion: Campo = Campo(),
    val sucursal: Campo = Campo(),
    val direccion: Campo = Campo(),
    val fecha: Campo = Campo(),
    val prioridad: Prioridad = Prioridad.MEDIA,
    val tecnicoId: Long? = null,
    val errorTecnico: String? = null,
    val guardando: Boolean = false,
    val guardada: Boolean = false
) {
    val esEdicion: Boolean get() = idEditando != null
}

data class SupervisorUiState(
    val ordenes: List<OrdenTrabajo> = emptyList(),
    val informes: List<Informe> = emptyList(),
    val marcaciones: List<Marcacion> = emptyList(),
    val tecnicos: List<Usuario> = emptyList(),
    val filtro: EstadoOrden? = null,
    val cargando: Boolean = false,
    val procesando: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false,
    val form: OrdenForm = OrdenForm()
) {
    val ordenesFiltradas: List<OrdenTrabajo>
        get() = filtro?.let { f -> ordenes.filter { it.estado == f } } ?: ordenes

    val informesPendientes: Int get() = informes.count { it.estadoRevision == EstadoRevision.PENDIENTE }

    fun contar(estado: EstadoOrden): Int = ordenes.count { it.estado == estado }

    /** Ultima marcacion de cada tecnico: permite saber quien esta en jornada. */
    fun ultimaMarcacion(tecnicoId: Long): Marcacion? = marcaciones.firstOrNull { it.tecnicoId == tecnicoId }
}

/**
 * ViewModel del rol SUPERVISOR: CRUD de ordenes, asignacion de tecnicos,
 * revision de informes (aprobar / rechazar) y control de asistencia del equipo.
 */
class SupervisorViewModel(
    private val supervisor: Usuario,
    private val ordenRepository: OrdenRepository,
    private val informeRepository: InformeRepository,
    private val asistenciaRepository: AsistenciaRepository,
    private val usuarioRepository: UsuarioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupervisorUiState())
    val uiState: StateFlow<SupervisorUiState> = _uiState.asStateFlow()

    init {
        cargarTodo()
    }

    /** Carga en paralelo ordenes, informes, tecnicos y marcaciones desde los microservicios. */
    fun cargarTodo() {
        _uiState.update { it.copy(cargando = true) }
        viewModelScope.launch {
            val ordenes = async { ordenRepository.listarTodas() }
            val informes = async { informeRepository.listar() }
            val tecnicos = async { usuarioRepository.listarTecnicos() }
            val marcaciones = async { asistenciaRepository.listar() }

            val rOrdenes = ordenes.await()
            val rInformes = informes.await()
            val rTecnicos = tecnicos.await()
            val rMarcaciones = marcaciones.await()

            val error = listOf(rOrdenes, rInformes, rTecnicos, rMarcaciones)
                .filterIsInstance<Resultado.Error>()
                .firstOrNull()

            _uiState.update {
                it.copy(
                    cargando = false,
                    ordenes = (rOrdenes as? Resultado.Exito)?.datos ?: it.ordenes,
                    informes = (rInformes as? Resultado.Exito)?.datos ?: it.informes,
                    tecnicos = (rTecnicos as? Resultado.Exito)?.datos ?: it.tecnicos,
                    marcaciones = (rMarcaciones as? Resultado.Exito)?.datos ?: it.marcaciones,
                    mensaje = error?.mensaje ?: it.mensaje,
                    esError = error != null || it.esError
                )
            }
        }
    }

    fun filtrar(estado: EstadoOrden?) = _uiState.update { it.copy(filtro = estado) }

    // ---------------- Formulario de orden (crear / editar) ----------------
    fun nuevaOrden() = _uiState.update { it.copy(form = OrdenForm()) }

    fun editarOrden(id: Long) {
        val orden = _uiState.value.ordenes.firstOrNull { it.id == id } ?: return
        _uiState.update {
            it.copy(
                form = OrdenForm(
                    idEditando = orden.id,
                    titulo = Campo(orden.titulo),
                    descripcion = Campo(orden.descripcion),
                    sucursal = Campo(orden.sucursal),
                    direccion = Campo(orden.direccion),
                    fecha = Campo(orden.fechaProgramada),
                    prioridad = orden.prioridad,
                    tecnicoId = orden.tecnicoId
                )
            )
        }
    }

    fun formularioCerrado() = actualizarForm { it.copy(guardada = false) }

    fun onTitulo(v: String) = actualizarForm { it.copy(titulo = Campo(v, Validadores.longitud(v, "El título", 5, 100))) }
    fun onDescripcion(v: String) = actualizarForm { it.copy(descripcion = Campo(v, Validadores.longitud(v, "La descripción", 10, 500))) }
    fun onSucursal(v: String) = actualizarForm { it.copy(sucursal = Campo(v, Validadores.longitud(v, "La sucursal", 3, 100))) }
    fun onDireccion(v: String) = actualizarForm { it.copy(direccion = Campo(v, Validadores.longitud(v, "La dirección", 5, 150))) }
    fun onFecha(v: String) = actualizarForm { it.copy(fecha = Campo(v, Validadores.fecha(v))) }
    fun onPrioridad(p: Prioridad) = actualizarForm { it.copy(prioridad = p) }
    fun onTecnico(id: Long) = actualizarForm { it.copy(tecnicoId = id, errorTecnico = null) }

    private fun actualizarForm(cambio: (OrdenForm) -> OrdenForm) =
        _uiState.update { it.copy(form = cambio(it.form)) }

    fun guardarOrden() {
        val f = _uiState.value.form
        val validado = f.copy(
            titulo = f.titulo.copy(error = Validadores.longitud(f.titulo.valor, "El título", 5, 100)),
            descripcion = f.descripcion.copy(error = Validadores.longitud(f.descripcion.valor, "La descripción", 10, 500)),
            sucursal = f.sucursal.copy(error = Validadores.longitud(f.sucursal.valor, "La sucursal", 3, 100)),
            direccion = f.direccion.copy(error = Validadores.longitud(f.direccion.valor, "La dirección", 5, 150)),
            fecha = f.fecha.copy(error = Validadores.fecha(f.fecha.valor)),
            errorTecnico = Validadores.seleccion(f.tecnicoId, "un técnico")
        )
        _uiState.update { it.copy(form = validado) }
        val campos = listOf(validado.titulo, validado.descripcion, validado.sucursal, validado.direccion, validado.fecha)
        if (campos.any { !it.esValido } || validado.errorTecnico != null) return
        val tecnicoId = validado.tecnicoId ?: return

        actualizarForm { it.copy(guardando = true) }
        viewModelScope.launch {
            val r = if (validado.idEditando == null) {
                ordenRepository.crear(
                    validado.titulo.valor, validado.descripcion.valor, validado.sucursal.valor,
                    validado.direccion.valor, validado.fecha.valor, validado.prioridad, tecnicoId, supervisor.id
                )
            } else {
                ordenRepository.actualizar(
                    validado.idEditando, validado.titulo.valor, validado.descripcion.valor, validado.sucursal.valor,
                    validado.direccion.valor, validado.fecha.valor, validado.prioridad, tecnicoId, supervisor.id
                )
            }
            when (r) {
                is Resultado.Exito -> {
                    _uiState.update { estado ->
                        val lista = if (validado.idEditando == null) {
                            estado.ordenes + r.datos
                        } else {
                            estado.ordenes.map { if (it.id == r.datos.id) r.datos else it }
                        }
                        estado.copy(
                            ordenes = lista.sortedBy { it.fechaProgramada },
                            form = estado.form.copy(guardando = false, guardada = true),
                            mensaje = if (validado.idEditando == null) "Orden creada y asignada a ${r.datos.tecnicoNombre}"
                            else "Orden actualizada",
                            esError = false
                        )
                    }
                }
                is Resultado.Error -> _uiState.update {
                    it.copy(form = it.form.copy(guardando = false), mensaje = r.mensaje, esError = true)
                }
            }
        }
    }

    fun eliminarOrden(orden: OrdenTrabajo) {
        if (!orden.estado.puedeEliminarse) {
            mostrar("Solo se pueden eliminar órdenes pendientes", true)
            return
        }
        _uiState.update { it.copy(procesando = true) }
        viewModelScope.launch {
            when (val r = ordenRepository.eliminar(orden.id)) {
                is Resultado.Exito -> _uiState.update { estado ->
                    estado.copy(
                        procesando = false,
                        ordenes = estado.ordenes.filterNot { it.id == orden.id },
                        mensaje = "Orden eliminada",
                        esError = false
                    )
                }
                is Resultado.Error -> _uiState.update { it.copy(procesando = false, mensaje = r.mensaje, esError = true) }
            }
        }
    }

    // ---------------- Revision de informes ----------------
    fun revisarInforme(informe: Informe, aprobado: Boolean, comentario: String) {
        if (!aprobado && comentario.isBlank()) {
            mostrar("Para rechazar debes escribir el motivo", true)
            return
        }
        _uiState.update { it.copy(procesando = true) }
        viewModelScope.launch {
            when (val r = informeRepository.revisar(informe.id, aprobado, comentario)) {
                is Resultado.Exito -> {
                    _uiState.update { estado ->
                        estado.copy(
                            procesando = false,
                            informes = estado.informes.map { if (it.id == r.datos.id) r.datos else it },
                            mensaje = if (aprobado) "Informe aprobado: orden cerrada" else "Informe rechazado: la orden vuelve al técnico",
                            esError = false
                        )
                    }
                    // El estado de la orden cambio en el servidor: se recargan las ordenes
                    val ordenes = ordenRepository.listarTodas()
                    if (ordenes is Resultado.Exito) _uiState.update { it.copy(ordenes = ordenes.datos) }
                }
                is Resultado.Error -> _uiState.update { it.copy(procesando = false, mensaje = r.mensaje, esError = true) }
            }
        }
    }

    private fun mostrar(mensaje: String, esError: Boolean) =
        _uiState.update { it.copy(mensaje = mensaje, esError = esError) }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null, esError = false) }
}
