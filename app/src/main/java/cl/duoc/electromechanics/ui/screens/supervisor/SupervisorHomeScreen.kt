package cl.duoc.electromechanics.ui.screens.supervisor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.EstadoRevision
import cl.duoc.electromechanics.model.Informe
import cl.duoc.electromechanics.model.OrdenTrabajo
import cl.duoc.electromechanics.model.TipoMarcacion
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.ui.components.BarraSuperior
import cl.duoc.electromechanics.ui.components.EstadoBadge
import cl.duoc.electromechanics.ui.components.EstadoVacio
import cl.duoc.electromechanics.ui.components.FotoEvidencia
import cl.duoc.electromechanics.ui.components.PrioridadBadge
import cl.duoc.electromechanics.ui.components.RevisionBadge
import cl.duoc.electromechanics.ui.components.colorDeEstado
import cl.duoc.electromechanics.ui.screens.perfil.PerfilContenido
import cl.duoc.electromechanics.ui.theme.ColorCerrada
import cl.duoc.electromechanics.viewmodel.PerfilViewModel
import cl.duoc.electromechanics.viewmodel.SupervisorUiState
import cl.duoc.electromechanics.viewmodel.SupervisorViewModel

private enum class TabSupervisor(val etiqueta: String, val icono: ImageVector) {
    PANEL("Órdenes", Icons.AutoMirrored.Filled.Assignment),
    INFORMES("Informes", Icons.Filled.FactCheck),
    EQUIPO("Equipo", Icons.Filled.Groups),
    PERFIL("Perfil", Icons.Filled.Person)
}

/** Pantalla principal del rol SUPERVISOR. */
@Composable
fun SupervisorHomeScreen(
    viewModel: SupervisorViewModel,
    perfilViewModel: PerfilViewModel,
    usuario: Usuario,
    onNuevaOrden: () -> Unit,
    onEditarOrden: (Long) -> Unit,
    onPerfilGuardado: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    var tab by rememberSaveable { mutableStateOf(TabSupervisor.PANEL) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Panel de supervisión",
                subtitulo = usuario.nombre,
                acciones = {
                    IconButton(onClick = viewModel::cargarTodo) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                TabSupervisor.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = {
                            if (t == TabSupervisor.INFORMES && estado.informesPendientes > 0) {
                                BadgedBox(badge = { Badge { Text("${estado.informesPendientes}") } }) {
                                    Icon(t.icono, contentDescription = null)
                                }
                            } else {
                                Icon(t.icono, contentDescription = null)
                            }
                        },
                        label = { Text(t.etiqueta) }
                    )
                }
            }
        },
        floatingActionButton = {
            // El boton flotante solo aparece en la pestaña de ordenes (con animacion de escala)
            AnimatedVisibility(visible = tab == TabSupervisor.PANEL, enter = scaleIn(), exit = scaleOut()) {
                ExtendedFloatingActionButton(
                    onClick = onNuevaOrden,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nueva orden") },
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            AnimatedVisibility(visible = estado.cargando || estado.procesando) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            Crossfade(targetState = tab, animationSpec = tween(300), label = "tabs_supervisor") { actual ->
                when (actual) {
                    TabSupervisor.PANEL -> PanelOrdenes(estado, viewModel, onEditarOrden)
                    TabSupervisor.INFORMES -> InformesTab(estado, viewModel)
                    TabSupervisor.EQUIPO -> EquipoTab(estado)
                    TabSupervisor.PERFIL -> PerfilContenido(perfilViewModel, usuario, onPerfilGuardado, onCerrarSesion)
                }
            }
        }
    }
}

// ======================= Pestaña ORDENES =======================
@Composable
private fun PanelOrdenes(
    estado: SupervisorUiState,
    viewModel: SupervisorViewModel,
    onEditarOrden: (Long) -> Unit
) {
    var porEliminar by remember { mutableStateOf<OrdenTrabajo?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Resumen (toca para filtrar)", style = MaterialTheme.typography.titleMedium)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FiltroTarjeta("Todas", estado.ordenes.size, null, estado.filtro == null) { viewModel.filtrar(null) }
                }
                items(EstadoOrden.entries) { e ->
                    FiltroTarjeta(e.etiqueta, estado.contar(e), e, estado.filtro == e) { viewModel.filtrar(e) }
                }
            }
        }
        if (estado.ordenesFiltradas.isEmpty() && !estado.cargando) {
            item { EstadoVacio("No hay órdenes para mostrar", Icons.Filled.Inbox) }
        }
        items(estado.ordenesFiltradas, key = { it.id }) { orden ->
            TarjetaOrdenSupervisor(
                orden = orden,
                onEditar = { onEditarOrden(orden.id) },
                onEliminar = { porEliminar = orden }
            )
        }
    }

    porEliminar?.let { orden ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Eliminar orden") },
            text = { Text("¿Eliminar \"${orden.titulo}\"? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarOrden(orden)
                        porEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FiltroTarjeta(texto: String, cantidad: Int, estado: EstadoOrden?, seleccionado: Boolean, onClick: () -> Unit) {
    val color = estado?.let { colorDeEstado(it) } ?: MaterialTheme.colorScheme.primary
    // Animacion: la tarjeta seleccionada crece levemente
    val escala by animateFloatAsState(if (seleccionado) 1.06f else 1f, label = "escala_filtro")
    OutlinedCard(
        onClick = onClick,
        border = BorderStroke(if (seleccionado) 2.dp else 1.dp, color),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (seleccionado) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.width((96 * escala).dp)
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$cantidad", style = MaterialTheme.typography.headlineSmall, color = color)
            Text(texto, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

@Composable
private fun TarjetaOrdenSupervisor(orden: OrdenTrabajo, onEditar: () -> Unit, onEliminar: () -> Unit) {
    ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(orden.titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                EstadoBadge(orden.estado)
            }
            Text("${orden.sucursal} · ${orden.fechaProgramada}", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Engineering, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(orden.tecnicoNombre, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                PrioridadBadge(orden.prioridad)
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onEditar, enabled = orden.estado.puedeEditarse) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Editar")
                }
                TextButton(
                    onClick = onEliminar,
                    enabled = orden.estado.puedeEliminarse,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar")
                }
            }
        }
    }
}

// ======================= Pestaña INFORMES =======================
@Composable
private fun InformesTab(estado: SupervisorUiState, viewModel: SupervisorViewModel) {
    var rechazando by remember { mutableStateOf<Informe?>(null) }
    var comentario by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                "${estado.informesPendientes} informe(s) por revisar",
                style = MaterialTheme.typography.titleMedium
            )
        }
        if (estado.informes.isEmpty() && !estado.cargando) {
            item { EstadoVacio("Aún no hay informes enviados", Icons.Filled.Description) }
        }
        items(estado.informes, key = { it.id }) { informe ->
            TarjetaInforme(
                informe = informe,
                procesando = estado.procesando,
                onAprobar = { viewModel.revisarInforme(informe, aprobado = true, comentario = "") },
                onRechazar = {
                    comentario = ""
                    rechazando = informe
                }
            )
        }
    }

    rechazando?.let { informe ->
        AlertDialog(
            onDismissRequest = { rechazando = null },
            title = { Text("Rechazar informe") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("La orden volverá al técnico para que la corrija.")
                    OutlinedTextField(
                        value = comentario,
                        onValueChange = { comentario = it },
                        label = { Text("Motivo del rechazo *") },
                        isError = comentario.isBlank(),
                        supportingText = { if (comentario.isBlank()) Text("El motivo es obligatorio") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = comentario.isNotBlank(),
                    onClick = {
                        viewModel.revisarInforme(informe, aprobado = false, comentario = comentario)
                        rechazando = null
                    }
                ) { Text("Rechazar") }
            },
            dismissButton = { TextButton(onClick = { rechazando = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun TarjetaInforme(
    informe: Informe,
    procesando: Boolean,
    onAprobar: () -> Unit,
    onRechazar: () -> Unit
) {
    var expandido by rememberSaveable(informe.id) { mutableStateOf(informe.estadoRevision == EstadoRevision.PENDIENTE) }
    val rotacion by animateFloatAsState(if (expandido) 180f else 0f, label = "flecha")

    ElevatedCard(
        onClick = { expandido = !expandido },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(informe.ordenTitulo, style = MaterialTheme.typography.titleMedium)
                    Text("${informe.tecnicoNombre} · ${informe.fecha}", style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotacion))
            }
            RevisionBadge(informe.estadoRevision)
            if (expandido) {
                Text("Trabajo realizado", fontWeight = FontWeight.SemiBold)
                Text(informe.trabajoRealizado)
                if (informe.repuestos.isNotBlank()) {
                    Text("Repuestos: ${informe.repuestos}", style = MaterialTheme.typography.bodyMedium)
                }
                if (informe.observaciones.isNotBlank()) {
                    Text("Observaciones: ${informe.observaciones}", style = MaterialTheme.typography.bodyMedium)
                }
                if (informe.latitud != null && informe.longitud != null) {
                    Text(
                        "GPS del trabajo: %.5f, %.5f".format(informe.latitud, informe.longitud),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                FotoEvidencia(informe.fotoBase64)
                if (informe.comentarioSupervisor.isNotBlank()) {
                    Text("Comentario: ${informe.comentarioSupervisor}", style = MaterialTheme.typography.bodyMedium)
                }
                if (informe.estadoRevision == EstadoRevision.PENDIENTE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onRechazar,
                            enabled = !procesando,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Rechazar")
                        }
                        Button(
                            onClick = onAprobar,
                            enabled = !procesando,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ColorCerrada)
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Aprobar")
                        }
                    }
                }
            }
        }
    }
}

// ======================= Pestaña EQUIPO =======================
@Composable
private fun EquipoTab(estado: SupervisorUiState) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { Text("Técnicos (${estado.tecnicos.size})", style = MaterialTheme.typography.titleMedium) }
        if (estado.tecnicos.isEmpty() && !estado.cargando) {
            item { EstadoVacio("No hay técnicos registrados", Icons.Filled.PersonOff) }
        }
        items(estado.tecnicos, key = { it.id }) { tecnico ->
            val ultima = estado.ultimaMarcacion(tecnico.id)
            val enJornada = ultima?.tipo == TipoMarcacion.ENTRADA
            val activas = estado.ordenes.count { it.tecnicoId == tecnico.id && it.estado == EstadoOrden.EN_PROCESO }
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Circle,
                        contentDescription = null,
                        tint = if (enJornada) ColorCerrada else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tecnico.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(tecnico.descripcionRol(), style = MaterialTheme.typography.bodySmall)
                        Text(
                            if (ultima == null) "Sin marcaciones"
                            else "${if (enJornada) "En jornada desde" else "Salió a las"} ${ultima.fechaHora}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text("$activas en curso", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        item { Text("Últimas marcaciones con GPS", style = MaterialTheme.typography.titleMedium) }
        if (estado.marcaciones.isEmpty() && !estado.cargando) {
            item { EstadoVacio("Sin marcaciones registradas", Icons.Filled.Schedule) }
        }
        items(estado.marcaciones.take(20), key = { "m-${it.id}" }) { m ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    if (m.tipo == TipoMarcacion.ENTRADA) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("${m.tecnicoNombre} · ${m.tipo.etiqueta} · ${m.fechaHora}", style = MaterialTheme.typography.bodyMedium)
                    Text("GPS: %.5f, %.5f".format(m.latitud, m.longitud), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
