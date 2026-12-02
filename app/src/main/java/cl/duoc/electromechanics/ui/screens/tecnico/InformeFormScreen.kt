package cl.duoc.electromechanics.ui.screens.tecnico

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.nativo.CamaraHelper
import cl.duoc.electromechanics.ui.components.BotonCarga
import cl.duoc.electromechanics.ui.components.CampoTexto
import cl.duoc.electromechanics.ui.components.FotoEvidencia
import cl.duoc.electromechanics.ui.components.MensajeBanner
import cl.duoc.electromechanics.ui.components.PantallaFormulario
import cl.duoc.electromechanics.ui.components.rememberCamara
import cl.duoc.electromechanics.ui.components.rememberUbicacion
import cl.duoc.electromechanics.ui.theme.ColorCerrada
import cl.duoc.electromechanics.viewmodel.TecnicoViewModel

/** Formulario del informe tecnico: usa la camara y el GPS (recursos nativos). */
@Composable
fun InformeFormScreen(
    viewModel: TecnicoViewModel,
    ordenId: Long,
    onVolver: () -> Unit,
    onEnviado: () -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    val f = estado.informe
    val orden = estado.orden(ordenId)
    var errorNativo by remember { mutableStateOf<String?>(null) }

    val tomarFoto = rememberCamara(
        onFoto = { bitmap -> viewModel.onFotoCapturada(CamaraHelper.aBase64(bitmap)) },
        onFalla = { errorNativo = it }
    )
    val gps = rememberUbicacion(onFalla = { errorNativo = "No se pudo obtener la ubicación GPS (opcional)" })

    LaunchedEffect(ordenId) {
        viewModel.prepararInforme(ordenId)
        // Al abrir el formulario se registra automaticamente la ubicacion del trabajo
        gps { lat, lng -> viewModel.onUbicacionInforme(lat, lng) }
    }

    LaunchedEffect(f.enviado) {
        if (f.enviado) {
            viewModel.informeCerrado()
            onEnviado()
        }
    }

    PantallaFormulario(
        titulo = "Informe técnico",
        subtitulo = orden?.titulo,
        onVolver = onVolver
    ) {
        CampoTexto(
            campo = f.trabajo,
            onCambio = viewModel::onTrabajo,
            etiqueta = "Trabajo realizado *",
            icono = Icons.Filled.Build,
            lineas = 4,
            ayuda = "${f.trabajo.valor.trim().length}/1000 · mínimo 15 caracteres"
        )
        CampoTexto(f.repuestos, viewModel::onRepuestos, "Repuestos utilizados", Icons.Filled.Inventory2, lineas = 2)
        CampoTexto(f.observaciones, viewModel::onObservaciones, "Observaciones", Icons.AutoMirrored.Filled.Notes, lineas = 2)

        Text("Evidencia fotográfica *", style = MaterialTheme.typography.titleMedium)
        // AnimatedContent: cambia suavemente entre "sin foto" y la vista previa de la foto
        AnimatedContent(targetState = f.fotoBase64, label = "foto") { foto ->
            if (foto != null) {
                FotoEvidencia(foto)
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (f.errorFoto != null) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(36.dp))
                        Text(f.errorFoto ?: "Aún no hay fotografía", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        OutlinedButton(onClick = tomarFoto, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (f.fotoBase64 == null) "Tomar fotografía" else "Tomar otra fotografía")
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = if (f.latitud != null) ColorCerrada else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (f.latitud != null && f.longitud != null) "Ubicación: %.5f, %.5f".format(f.latitud, f.longitud)
                else "Obteniendo ubicación GPS...",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { gps { lat, lng -> viewModel.onUbicacionInforme(lat, lng) } }) { Text("Actualizar") }
        }

        MensajeBanner(errorNativo, esError = true)
        BotonCarga(
            texto = "Enviar informe y finalizar",
            cargando = f.enviando,
            onClick = viewModel::enviarInforme,
            icono = Icons.AutoMirrored.Filled.Send
        )
    }
}
