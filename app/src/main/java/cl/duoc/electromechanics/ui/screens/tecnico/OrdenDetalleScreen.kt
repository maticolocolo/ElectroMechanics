package cl.duoc.electromechanics.ui.screens.tecnico

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.ui.components.BotonCarga
import cl.duoc.electromechanics.ui.components.EstadoBadge
import cl.duoc.electromechanics.ui.components.EstadoVacio
import cl.duoc.electromechanics.ui.components.MensajeBanner
import cl.duoc.electromechanics.ui.components.PantallaFormulario
import cl.duoc.electromechanics.ui.components.PrioridadBadge
import cl.duoc.electromechanics.viewmodel.TecnicoViewModel

@Composable
fun OrdenDetalleScreen(
    viewModel: TecnicoViewModel,
    ordenId: Long,
    onVolver: () -> Unit,
    onRegistrarInforme: (Long) -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    val orden = estado.orden(ordenId)
    val context = LocalContext.current

    PantallaFormulario(titulo = "Detalle de orden", subtitulo = orden?.let { "OT-${it.id}" }, onVolver = onVolver) {
        if (orden == null) {
            EstadoVacio("No se encontró la orden", Icons.Filled.SearchOff)
            return@PantallaFormulario
        }
        Text(orden.titulo, style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EstadoBadge(orden.estado)
            PrioridadBadge(orden.prioridad)
        }

        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DatoFila(Icons.Filled.Business, "Sucursal", orden.sucursal)
                DatoFila(Icons.Filled.Place, "Dirección", orden.direccion)
                DatoFila(Icons.Filled.Event, "Fecha programada", orden.fechaProgramada)
                DatoFila(Icons.Filled.Description, "Trabajo solicitado", orden.descripcion)
            }
        }

        OutlinedButton(
            onClick = {
                // Abre Google Maps con la direccion de la sucursal
                val uri = Uri.parse("geo:0,0?q=" + Uri.encode("${orden.direccion}, ${orden.sucursal}"))
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                } catch (_: Exception) {
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Directions, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Cómo llegar")
        }

        // Motivo del rechazo del supervisor (si el informe anterior fue rechazado)
        val rechazo = estado.rechazoDe(orden.id)
        MensajeBanner(
            mensaje = if (orden.estado == EstadoOrden.EN_PROCESO && rechazo != null)
                "Informe rechazado: ${rechazo.comentarioSupervisor}" else null,
            esError = true
        )

        // Los botones aparecen segun el estado (regla de negocio en EstadoOrden)
        AnimatedVisibility(visible = orden.estado.puedeIniciarse) {
            BotonCarga("Iniciar orden", cargando = false, onClick = { viewModel.iniciarOrden(orden) }, icono = Icons.Filled.PlayArrow)
        }
        AnimatedVisibility(visible = orden.estado.puedeInformarse) {
            BotonCarga("Registrar informe técnico", cargando = false, onClick = { onRegistrarInforme(orden.id) }, icono = Icons.Filled.EditNote)
        }
        when (orden.estado) {
            EstadoOrden.FINALIZADA -> MensajeBanner("Informe enviado. Esperando revisión del supervisor.", esError = false)
            EstadoOrden.CERRADA -> MensajeBanner("Orden cerrada: el supervisor aprobó el informe.", esError = false)
            else -> {}
        }
    }
}

@Composable
fun DatoFila(icono: ImageVector, etiqueta: String, valor: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
