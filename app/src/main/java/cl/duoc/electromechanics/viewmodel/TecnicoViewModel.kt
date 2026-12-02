package cl.duoc.electromechanics.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.electromechanics.data.repository.AsistenciaRepository
import cl.duoc.electromechanics.data.repository.ClimaRepository
import cl.duoc.electromechanics.data.repository.InformeRepository
import cl.duoc.electromechanics.data.repository.OrdenRepository
import cl.duoc.electromechanics.model.Clima
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.EstadoRevision
import cl.duoc.electromechanics.model.Informe
import cl.duoc.electromechanics.model.Marcacion
import cl.duoc.electromechanics.model.OrdenTrabajo
import cl.duoc.electromechanics.model.Resultado
import cl.duoc.electromechanics.model.TipoMarcacion
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.validation.Campo
import cl.duoc.electromechanics.validation.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InformeForm(
    val ordenId: Long = 0,
    val trabajo: Campo = Campo(),
    val repuestos: Campo = Campo(),
    val observaciones: Campo = Campo(),
    val fotoBase64: String? = null,
    val errorFoto: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val enviando: Boolean = false,
    val enviado: Boolean = false
)

data class TecnicoUiState(
    val ordenes: List<OrdenTrabajo> = emptyList(),
    val marcaciones: List<Marcacion> = emptyList(),
    val informes: List<Informe> = emptyList(),
    val sincronizando: Boolean = false,
    val sinConexion: Boolean = false,
    val clima: Clima? = null,
    val cargandoClima: Boolean = false,
    val errorClima: String? = null,
    val marcando: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false,
    val informe: InformeForm = InformeForm()
) {
    /** La proxima marcacion es la contraria a la ultima registrada. */
    val proximaMarcacion: TipoMarcacion
        get() = marcaciones.firstOrNull()?.tipo?.siguiente() ?: TipoMarcacion.ENTRADA

    val enJornada: Boolean get() = marcaciones.firstOrNull()?.tipo == TipoMarcacion.ENTRADA

    val pendientesSincronizar: Int get() = marcaciones.count { !it.sincronizada }

    fun contar(estado: EstadoOrden): Int = ordenes.count { it.estado == estado }

    fun orden(id: Long): OrdenTrabajo? = ordenes.firstOrNull { it.id == id }

    /** Ultimo informe rechazado de una orden (para mostrar el motivo al tecnico). */
    fun rechazoDe(ordenId: Long): Informe? =
        informes.firstOrNull { it.ordenId == ordenId && it.estadoRevision == EstadoRevision.RECHAZADO }
}

/**
 * ViewModel del rol TECNICO: hoja de ruta (Room + microservicio), inicio de ordenes,
 * informe con foto y GPS, marcacion de jornada y clima en terreno (API externa).
 */
class TecnicoViewModel(
    private val tecnico: Usuario,
    private val ordenRepository: OrdenRepository,
    private val informeRepository: InformeRepository,
    private val asistenciaRepository: AsistenciaRepository,
    private val climaRepository: ClimaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TecnicoUiState())
    val uiState: StateFlow<TecnicoUiState> = _uiState.asStateFlow()

    init {
        // Room emite cada cambio de la tabla y la pantalla se actualiza sola
        viewModelScope.launch {
            ordenRepository.observarOrdenesTecnico(tecnico.id).collect { lista ->
                _uiState.update { it.copy(ordenes = lista) }
            }
        }
        viewModelScope.launch {
            asistenciaRepository.observarLocales(tecnico.id).collect { lista ->
                _uiState.update { it.copy(marcaciones = lista) }
            }
        }
        sincronizar()
        cargarClima(ClimaRepository.LATITUD_SANTIAGO, ClimaRepository.LONGITUD_SANTIAGO)
    }

    /** Descarga las ordenes del servidor y las guarda en Room. */
    fun sincronizar() {
        _uiState.update { it.copy(sincronizando = true) }
        viewModelScope.launch {
            val r = ordenRepository.sincronizarOrdenesTecnico(tecnico.id)
            val informes = informeRepository.listar(tecnico.id)
            if (r is Resultado.Exito) asistenciaRepository.sincronizarPendientes(tecnico.id)
            _uiState.update {
                when (r) {
                    is Resultado.Exito -> it.copy(
                        sincronizando = false,
                        sinConexion = false,
                        informes = (informes as? Resultado.Exito)?.datos ?: it.informes
                    )
                    is Resultado.Error -> it.copy(
                        sincronizando = false,
                        sinConexion = r.sinConexion,
                        mensaje = if (r.sinConexion) "Sin conexión: mostrando órdenes guardadas en el teléfono" else r.mensaje,
                        esError = true
                    )
                }
            }
        }
    }

    fun iniciarOrden(orden: OrdenTrabajo) {
        if (!orden.estado.puedeIniciarse) {
            mostrar("Solo puedes iniciar órdenes pendientes", true)
            return
        }
        viewModelScope.launch {
            when (val r = ordenRepository.cambiarEstado(orden.id, EstadoOrden.EN_PROCESO)) {
                is Resultado.Exito -> mostrar("Orden \"${r.datos.titulo}\" iniciada", false)
                is Resultado.Error -> mostrar(r.mensaje, true)
            }
        }
    }

    // ---------------- Informe tecnico ----------------
    fun prepararInforme(ordenId: Long) {
        if (_uiState.value.informe.ordenId != ordenId || _uiState.value.informe.enviado) {
            _uiState.update { it.copy(informe = InformeForm(ordenId = ordenId)) }
        }
    }

    /** Se llama despues de navegar fuera del formulario enviado. */
    fun informeCerrado() = _uiState.update { it.copy(informe = InformeForm()) }

    fun onTrabajo(v: String) = actualizarInforme {
        it.copy(trabajo = Campo(v, Validadores.longitud(v, "El trabajo realizado", 15, 1000)))
    }

    fun onRepuestos(v: String) = actualizarInforme {
        it.copy(repuestos = Campo(v, Validadores.maximo(v, "Repuestos", 300)))
    }

    fun onObservaciones(v: String) = actualizarInforme {
        it.copy(observaciones = Campo(v, Validadores.maximo(v, "Observaciones", 500)))
    }

    fun onFotoCapturada(base64: String) = actualizarInforme { it.copy(fotoBase64 = base64, errorFoto = null) }

    fun onUbicacionInforme(latitud: Double, longitud: Double) =
        actualizarInforme { it.copy(latitud = latitud, longitud = longitud) }

    private fun actualizarInforme(cambio: (InformeForm) -> InformeForm) =
        _uiState.update { it.copy(informe = cambio(it.informe)) }

    fun enviarInforme() {
        val f = _uiState.value.informe
        val validado = f.copy(
            trabajo = f.trabajo.copy(error = Validadores.longitud(f.trabajo.valor, "El trabajo realizado", 15, 1000)),
            repuestos = f.repuestos.copy(error = Validadores.maximo(f.repuestos.valor, "Repuestos", 300)),
            observaciones = f.observaciones.copy(error = Validadores.maximo(f.observaciones.valor, "Observaciones", 500)),
            errorFoto = if (f.fotoBase64 == null) "La fotografía de evidencia es obligatoria" else null
        )
        _uiState.update { it.copy(informe = validado) }
        val valido = validado.trabajo.esValido && validado.repuestos.esValido &&
            validado.observaciones.esValido && validado.errorFoto == null
        if (!valido) return

        val orden = _uiState.value.orden(f.ordenId)
        if (orden != null && !orden.estado.puedeInformarse) {
            mostrar("Debes iniciar la orden antes de enviar el informe", true)
            return
        }

        actualizarInforme { it.copy(enviando = true) }
        viewModelScope.launch {
            val r = informeRepository.enviar(
                ordenId = validado.ordenId,
                tecnicoId = tecnico.id,
                trabajoRealizado = validado.trabajo.valor,
                repuestos = validado.repuestos.valor,
                observaciones = validado.observaciones.valor,
                fotoBase64 = validado.fotoBase64 ?: "",
                latitud = validado.latitud,
                longitud = validado.longitud
            )
            when (r) {
                is Resultado.Exito -> {
                    _uiState.update {
                        it.copy(
                            informe = it.informe.copy(enviando = false, enviado = true),
                            mensaje = "Informe enviado. La orden quedó en revisión del supervisor.",
                            esError = false
                        )
                    }
                    sincronizar()
                }
                is Resultado.Error -> _uiState.update {
                    it.copy(informe = it.informe.copy(enviando = false), mensaje = r.mensaje, esError = true)
                }
            }
        }
    }

    // ---------------- Jornada (GPS) ----------------
    fun marcar(tipo: TipoMarcacion, latitud: Double, longitud: Double) {
        if (tipo != _uiState.value.proximaMarcacion) {
            mostrar("Ahora corresponde marcar ${_uiState.value.proximaMarcacion.etiqueta.lowercase()}", true)
            return
        }
        _uiState.update { it.copy(marcando = true) }
        viewModelScope.launch {
            val r = asistenciaRepository.registrar(tecnico.id, tipo, latitud, longitud)
            _uiState.update {
                when (r) {
                    is Resultado.Exito -> it.copy(
                        marcando = false,
                        mensaje = "${tipo.etiqueta} registrada a las ${r.datos.fechaHora.takeLast(5)} (hora del servidor)",
                        esError = false
                    )
                    is Resultado.Error -> it.copy(
                        marcando = false,
                        mensaje = if (r.sinConexion) "Sin conexión: la marcación quedó guardada y se enviará al sincronizar" else r.mensaje,
                        esError = !r.sinConexion
                    )
                }
            }
        }
        cargarClima(latitud, longitud)
    }

    fun ubicacionNoDisponible() =
        mostrar("No se pudo obtener la ubicación. Activa el GPS y concede el permiso.", true)

    // ---------------- Clima (API externa) ----------------
    fun cargarClima(latitud: Double, longitud: Double) {
        _uiState.update { it.copy(cargandoClima = true, errorClima = null) }
        viewModelScope.launch {
            when (val r = climaRepository.climaActual(latitud, longitud)) {
                is Resultado.Exito -> _uiState.update { it.copy(cargandoClima = false, clima = r.datos) }
                is Resultado.Error -> _uiState.update { it.copy(cargandoClima = false, errorClima = r.mensaje) }
            }
        }
    }

    // ---------------- Mensajes ----------------
    private fun mostrar(mensaje: String, esError: Boolean) =
        _uiState.update { it.copy(mensaje = mensaje, esError = esError) }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }
}
