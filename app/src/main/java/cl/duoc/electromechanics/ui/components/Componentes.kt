package cl.duoc.electromechanics.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.model.EstadoOrden
import cl.duoc.electromechanics.model.EstadoRevision
import cl.duoc.electromechanics.model.Prioridad
import cl.duoc.electromechanics.nativo.CamaraHelper
import cl.duoc.electromechanics.ui.theme.ColorCerrada
import cl.duoc.electromechanics.ui.theme.ColorEnProceso
import cl.duoc.electromechanics.ui.theme.ColorPendiente
import cl.duoc.electromechanics.ui.theme.ColorRechazado
import cl.duoc.electromechanics.ui.theme.ColorRevision
import cl.duoc.electromechanics.validation.Campo

/**
 * Campo de texto validado: muestra icono de error, borde rojo y el mensaje
 * debajo del campo (con animacion) cuando [campo].error no es null.
 */
@Composable
fun CampoTexto(
    campo: Campo,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    esPassword: Boolean = false,
    lineas: Int = 1,
    ayuda: String? = null,
    habilitado: Boolean = true
) {
    var mostrarPassword by remember { mutableStateOf(false) }
    val hayError = campo.error != null

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = campo.valor,
            onValueChange = onCambio,
            label = { Text(etiqueta) },
            leadingIcon = { Icon(icono, contentDescription = null) },
            trailingIcon = {
                when {
                    esPassword -> IconButton(onClick = { mostrarPassword = !mostrarPassword }) {
                        Icon(
                            if (mostrarPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (mostrarPassword) "Ocultar contraseña" else "Mostrar contraseña",
                            tint = if (hayError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    hayError -> Icon(Icons.Filled.Error, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                    campo.valor.isNotEmpty() -> Icon(Icons.Filled.CheckCircle, contentDescription = "Correcto", tint = ColorCerrada)
                }
            },
            isError = hayError,
            singleLine = lineas == 1,
            minLines = lineas,
            enabled = habilitado,
            visualTransformation = if (esPassword && !mostrarPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (esPassword) KeyboardType.Password else tipoTeclado),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        AnimatedVisibility(
            visible = hayError || ayuda != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = campo.error ?: ayuda.orEmpty(),
                color = if (hayError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

/** Boton que se transforma en un indicador de carga mientras espera al servidor. */
@Composable
fun BotonCarga(
    texto: String,
    cargando: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = habilitado && !cargando,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().height(54.dp)
    ) {
        AnimatedContent(
            targetState = cargando,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "boton_carga"
        ) { estaCargando ->
            if (estaCargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icono != null) {
                        Icon(icono, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(texto)
                }
            }
        }
    }
}

/** Mensaje de exito / error que aparece y desaparece con animacion. */
@Composable
fun MensajeBanner(mensaje: String?, esError: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = mensaje != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val fondo = if (esError) MaterialTheme.colorScheme.errorContainer else Color(0xFFDFF3E3)
        val texto = if (esError) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF1B5E20)
        Surface(color = fondo, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (esError) Icons.Filled.Error else Icons.Filled.CheckCircle, contentDescription = null, tint = texto)
                Spacer(Modifier.width(10.dp))
                Text(mensaje.orEmpty(), color = texto, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

fun colorDeEstado(estado: EstadoOrden): Color = when (estado) {
    EstadoOrden.PENDIENTE -> ColorPendiente
    EstadoOrden.EN_PROCESO -> ColorEnProceso
    EstadoOrden.FINALIZADA -> ColorRevision
    EstadoOrden.CERRADA -> ColorCerrada
}

/** Insignia de estado. El color cambia con animacion cuando el estado cambia. */
@Composable
fun EstadoBadge(estado: EstadoOrden) {
    val color by animateColorAsState(colorDeEstado(estado), animationSpec = tween(500), label = "color_estado")
    Insignia(texto = estado.etiqueta, color = color)
}

@Composable
fun RevisionBadge(estado: EstadoRevision) {
    val destino = when (estado) {
        EstadoRevision.PENDIENTE -> ColorRevision
        EstadoRevision.APROBADO -> ColorCerrada
        EstadoRevision.RECHAZADO -> ColorRechazado
    }
    val color by animateColorAsState(destino, animationSpec = tween(500), label = "color_revision")
    Insignia(texto = estado.etiqueta, color = color)
}

@Composable
fun PrioridadBadge(prioridad: Prioridad) {
    val color = when (prioridad) {
        Prioridad.ALTA -> ColorRechazado
        Prioridad.MEDIA -> ColorPendiente
        Prioridad.BAJA -> ColorCerrada
    }
    Insignia(texto = "Prioridad ${prioridad.etiqueta.lowercase()}", color = color)
}

@Composable
fun Insignia(texto: String, color: Color) {
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
        Text(
            text = texto,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Selector desplegable generico (se usa para tecnico, prioridad y rol). */
@Composable
fun <T> SelectorDesplegable(
    etiqueta: String,
    opciones: List<T>,
    seleccionado: T?,
    textoDe: (T) -> String,
    onSeleccion: (T) -> Unit,
    icono: ImageVector,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    var abierto by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Box {
            OutlinedTextField(
                value = seleccionado?.let(textoDe).orEmpty(),
                onValueChange = {},
                readOnly = true,
                label = { Text(etiqueta) },
                leadingIcon = { Icon(icono, contentDescription = null) },
                trailingIcon = {
                    Icon(
                        if (error != null) Icons.Filled.Error else Icons.Filled.ArrowDropDown,
                        contentDescription = null,
                        tint = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                isError = error != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            // Capa transparente que abre el menu al tocar el campo
            Box(
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { abierto = true }
            )
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                if (opciones.isEmpty()) {
                    DropdownMenuItem(text = { Text("Sin opciones disponibles") }, onClick = { abierto = false })
                }
                opciones.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(textoDe(opcion)) },
                        onClick = {
                            onSeleccion(opcion)
                            abierto = false
                        }
                    )
                }
            }
        }
        AnimatedVisibility(visible = error != null) {
            Text(
                error.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

/** Muestra la fotografia de evidencia con bordes redondeados. */
@Composable
fun FotoEvidencia(base64: String?, modifier: Modifier = Modifier) {
    val bitmap = remember(base64) { CamaraHelper.desdeBase64(base64) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Fotografía de evidencia",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
        )
    }
}

/** Mensaje centrado para listas vacias. */
@Composable
fun EstadoVacio(texto: String, icono: ImageVector = Icons.Filled.Info, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
        Text(texto, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Indicador de carga de pantalla completa. */
@Composable
fun CargandoPantalla(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
