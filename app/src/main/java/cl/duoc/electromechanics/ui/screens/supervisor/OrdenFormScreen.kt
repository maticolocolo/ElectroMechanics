package cl.duoc.electromechanics.ui.screens.supervisor

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.model.Prioridad
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.ui.components.BotonCarga
import cl.duoc.electromechanics.ui.components.CampoTexto
import cl.duoc.electromechanics.ui.components.PantallaFormulario
import cl.duoc.electromechanics.ui.components.SelectorDesplegable
import cl.duoc.electromechanics.viewmodel.SupervisorViewModel
import java.util.Calendar
import java.util.Locale

/** Formulario para crear (ordenId = 0) o editar una orden de trabajo. */
@Composable
fun OrdenFormScreen(
    viewModel: SupervisorViewModel,
    ordenId: Long,
    onVolver: () -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    val f = estado.form
    val context = LocalContext.current

    LaunchedEffect(ordenId) {
        if (ordenId == 0L) viewModel.nuevaOrden() else viewModel.editarOrden(ordenId)
    }

    LaunchedEffect(f.guardada) {
        if (f.guardada) {
            viewModel.formularioCerrado()
            onVolver()
        }
    }

    // Selector nativo de fecha y hora de Android
    fun elegirFechaHora() {
        val c = Calendar.getInstance()
        DatePickerDialog(context, { _, anio, mes, dia ->
            TimePickerDialog(context, { _, hora, minuto ->
                viewModel.onFecha(
                    String.format(Locale.US, "%04d-%02d-%02d %02d:%02d", anio, mes + 1, dia, hora, minuto)
                )
            }, 9, 0, true).show()
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }

    PantallaFormulario(
        titulo = if (ordenId == 0L) "Nueva orden de trabajo" else "Editar orden",
        subtitulo = "Los campos con * son obligatorios",
        onVolver = onVolver
    ) {
        CampoTexto(f.titulo, viewModel::onTitulo, "Título *", Icons.Filled.Title)
        CampoTexto(f.descripcion, viewModel::onDescripcion, "Descripción del trabajo *", Icons.Filled.Description, lineas = 3)
        CampoTexto(f.sucursal, viewModel::onSucursal, "Sucursal / cliente *", Icons.Filled.Business)
        CampoTexto(f.direccion, viewModel::onDireccion, "Dirección *", Icons.Filled.Place)

        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            CampoTexto(
                campo = f.fecha,
                onCambio = viewModel::onFecha,
                etiqueta = "Fecha y hora *",
                icono = Icons.Filled.Event,
                ayuda = "AAAA-MM-DD HH:MM",
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { elegirFechaHora() }) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = "Elegir fecha", tint = MaterialTheme.colorScheme.primary)
            }
        }

        SelectorDesplegable(
            etiqueta = "Prioridad *",
            opciones = Prioridad.entries.toList(),
            seleccionado = f.prioridad,
            textoDe = { it.etiqueta },
            onSeleccion = viewModel::onPrioridad,
            icono = Icons.Filled.PriorityHigh
        )

        val tecnicoSeleccionado: Usuario? = estado.tecnicos.firstOrNull { it.id == f.tecnicoId }
        SelectorDesplegable(
            etiqueta = "Técnico asignado *",
            opciones = estado.tecnicos,
            seleccionado = tecnicoSeleccionado,
            textoDe = { t -> if (t.especialidad.isBlank()) t.nombre else "${t.nombre} · ${t.especialidad}" },
            onSeleccion = { t -> viewModel.onTecnico(t.id) },
            icono = Icons.Filled.Engineering,
            error = f.errorTecnico
        )

        Spacer(Modifier.height(4.dp))
        BotonCarga(
            texto = if (f.esEdicion) "Guardar cambios" else "Crear y asignar orden",
            cargando = f.guardando,
            onClick = viewModel::guardarOrden,
            icono = Icons.Filled.Save
        )
    }
}
