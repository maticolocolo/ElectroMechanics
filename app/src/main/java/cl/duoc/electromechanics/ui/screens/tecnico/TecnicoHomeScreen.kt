package cl.duoc.electromechanics.ui.screens.tecnico

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.model.Clima
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.Marcacion
import cl.duoc.electromechanics.model.OrdenTrabajo
import cl.duoc.electromechanics.model.TipoMarcacion
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.nativo.Vibrador
import cl.duoc.electromechanics.ui.components.BarraSuperior
import cl.duoc.electromechanics.ui.components.BotonCarga
import cl.duoc.electromechanics.ui.components.EstadoBadge
import cl.duoc.electromechanics.ui.components.EstadoVacio
import cl.duoc.electromechanics.ui.components.MensajeBanner
import cl.duoc.electromechanics.ui.components.PrioridadBadge
import cl.duoc.electromechanics.ui.components.colorDeEstado
import cl.duoc.electromechanics.ui.components.rememberUbicacion
import cl.duoc.electromechanics.ui.screens.perfil.PerfilContenido
import cl.duoc.electromechanics.ui.theme.ColorCerrada
import cl.duoc.electromechanics.viewmodel.PerfilViewModel
import cl.duoc.electromechanics.viewmodel.TecnicoUiState
import cl.duoc.electromechanics.viewmodel.TecnicoViewModel

private enum class TabTecnico(val etiqueta: String, val icono: ImageVector) {
    ORDENES("Mis órdenes", Icons.AutoMirrored.Filled.Assignment),
    JORNADA("Jornada", Icons.Filled.Schedule),
    PERFIL("Perfil", Icons.Filled.Person)
}

/** Pantalla principal del rol TECNICO con navegacion inferior por pestañas. */
@Composable
fun TecnicoHomeScreen(
    viewModel: TecnicoViewModel,
    perfilViewModel: PerfilViewModel,
    usuario: Usuario,
    onAbrirOrden: (Long) -> Unit,
    onPerfilGuardado: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    var tab by rememberSaveable { mutableStateOf(TabTecnico.ORDENES) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            if (!estado.esError) Vibrador.confirmar(context)
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Hola, ${usuario.primerNombre}",
                subtitulo = usuario.descripcionRol(),
                acciones = {
                    IconButton(onClick = viewModel::sincronizar) {
                        Icon(Icons.Filled.Sync, contentDescription = "Sincronizar")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                TabTecnico.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icono, contentDescription = null) },
                        label = { Text(t.etiqueta) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        // Crossfade: transicion suave al cambiar de pestaña
        Crossfade(targetState = tab, animationSpec = tween(300), label = "tabs_tecnico", modifier = Modifier.padding(padding)) { actual ->
            when (actual) {
                TabTecnico.ORDENES -> OrdenesTab(estado, viewModel, onAbrirOrden)
                TabTecnico.JORNADA -> JornadaTab(estado, viewModel)
                TabTecnico.PERFIL -> PerfilContenido(perfilViewModel, usuario, onPerfilGuardado, onCerrarSesion)
            }
        }
    }
}

@Composable
private fun OrdenesTab(estado: TecnicoUiState, viewModel: TecnicoViewModel, onAbrirOrden: (Long) -> Unit) {
    val gps = rememberUbicacion(onFalla = viewModel::ubicacionNoDisponible)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            AnimatedVisibility(visible = estado.sincronizando) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        item {
            MensajeBanner(
                mensaje = if (estado.sinConexion) "Modo sin conexión: datos guardados en el teléfono (Room)" else null,
                esError = true
            )
        }
        item {
            ClimaCard(
                clima = estado.clima,
                cargando = estado.cargandoClima,
                error = estado.errorClima,
                onUsarUbicacion = { gps { lat, lng -> viewModel.cargarClima(lat, lng) } }
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ResumenChip("Pendientes", estado.contar(EstadoOrden.PENDIENTE), EstadoOrden.PENDIENTE, Modifier.weight(1f))
                ResumenChip("En proceso", estado.contar(EstadoOrden.EN_PROCESO), EstadoOrden.EN_PROCESO, Modifier.weight(1f))
                ResumenChip("En revisión", estado.contar(EstadoOrden.FINALIZADA), EstadoOrden.FINALIZADA, Modifier.weight(1f))
            }
        }
        item { Text("Hoja de ruta", style = MaterialTheme.typography.titleMedium) }
        if (estado.ordenes.isEmpty() && !estado.sincronizando) {
            item { EstadoVacio("No tienes órdenes asignadas", Icons.Filled.EventAvailable) }
        }
        items(estado.ordenes, key = { it.id }) { orden ->
            TarjetaOrden(orden = orden, onClick = { onAbrirOrden(orden.id) })
        }
    }
}

@Composable
private fun ResumenChip(texto: String, cantidad: Int, estado: EstadoOrden, modifier: Modifier) {
    val color = colorDeEstado(estado)
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$cantidad", style = MaterialTheme.typography.headlineSmall, color = color)
            Text(texto, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}

@Composable
fun TarjetaOrden(orden: OrdenTrabajo, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    orden.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                EstadoBadge(orden.estado)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Business, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(orden.sucursal, style = MaterialTheme.typography.bodyMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(orden.fechaProgramada, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                PrioridadBadge(orden.prioridad)
            }
        }
    }
}

/** Tarjeta de la API externa Open-Meteo: clima en el lugar de trabajo. */
@Composable
private fun ClimaCard(clima: Clima?, cargando: Boolean, error: String?, onUsarUbicacion: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Clima en terreno", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = onUsarUbicacion) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mi ubicación")
                }
            }
            when {
                cargando -> LinearProgressIndicator(Modifier.fillMaxWidth())
                clima != null -> {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${clima.temperatura.toInt()}°C", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(12.dp))
                        Text("${clima.descripcion} · viento ${clima.vientoKmH.toInt()} km/h", style = MaterialTheme.typography.bodyMedium)
                    }
                    clima.alerta?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text("Fuente: Open-Meteo (API pública)", style = MaterialTheme.typography.labelSmall)
                }
                error != null -> Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun JornadaTab(estado: TecnicoUiState, viewModel: TecnicoViewModel) {
    val gps = rememberUbicacion(onFalla = viewModel::ubicacionNoDisponible)
    val colorJornada by animateColorAsState(
        if (estado.enJornada) ColorCerrada else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(600),
        label = "color_jornada"
    )
    val proxima = estado.proximaMarcacion

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Circle, contentDescription = null, tint = colorJornada, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (estado.enJornada) "En jornada" else "Fuera de jornada",
                            style = MaterialTheme.typography.titleLarge,
                            color = colorJornada
                        )
                    }
                    Text(
                        "La marcación guarda tu ubicación GPS y la hora oficial la asigna el servidor.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    BotonCarga(
                        texto = "Marcar ${proxima.etiqueta.lowercase()}",
                        cargando = estado.marcando,
                        onClick = { gps { lat, lng -> viewModel.marcar(proxima, lat, lng) } },
                        icono = if (proxima == TipoMarcacion.ENTRADA) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout
                    )
                    if (estado.pendientesSincronizar > 0) {
                        OutlinedButton(onClick = viewModel::sincronizar, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Enviar ${estado.pendientesSincronizar} marcación(es) pendiente(s)")
                        }
                    }
                }
            }
        }
        item { Text("Historial (guardado en el teléfono)", style = MaterialTheme.typography.titleMedium) }
        if (estado.marcaciones.isEmpty()) {
            item { EstadoVacio("Aún no registras marcaciones", Icons.Filled.Schedule) }
        }
        items(estado.marcaciones, key = { "${it.id}-${it.fechaHora}-${it.tipo}" }) { m -> FilaMarcacion(m) }
    }
}

@Composable
private fun FilaMarcacion(m: Marcacion) {
    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (m.tipo == TipoMarcacion.ENTRADA) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${m.tipo.etiqueta} · ${m.fechaHora}", fontWeight = FontWeight.SemiBold)
                Text(
                    "GPS: %.5f, %.5f".format(m.latitud, m.longitud),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Icon(
                if (m.sincronizada) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                contentDescription = if (m.sincronizada) "Sincronizada" else "Pendiente",
                tint = if (m.sincronizada) ColorCerrada else MaterialTheme.colorScheme.error
            )
        }
    }
}
