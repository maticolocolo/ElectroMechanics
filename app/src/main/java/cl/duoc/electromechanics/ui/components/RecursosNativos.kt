package cl.duoc.electromechanics.ui.components

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import cl.duoc.electromechanics.nativo.CamaraHelper
import cl.duoc.electromechanics.nativo.UbicacionHelper
import kotlinx.coroutines.launch

/**
 * Pide el permiso de ubicacion (solo si aun no se concedio) y luego lee el GPS.
 * Uso:  val gps = rememberUbicacion(onFalla = {...});  gps { lat, lng -> ... }
 */
@Composable
fun rememberUbicacion(onFalla: () -> Unit): ((Double, Double) -> Unit) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val falla by rememberUpdatedState(onFalla)
    var pendiente by remember { mutableStateOf<((Double, Double) -> Unit)?>(null) }

    val leerGps: ((Double, Double) -> Unit) -> Unit = remember {
        { alObtener ->
            scope.launch {
                val ubicacion = UbicacionHelper.obtenerUbicacion(context)
                if (ubicacion != null) alObtener(ubicacion.latitude, ubicacion.longitude) else falla()
            }
        }
    }

    val permisos = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        val accion = pendiente
        pendiente = null
        if (resultado.values.any { it } && accion != null) leerGps(accion) else falla()
    }

    return remember {
        { alObtener ->
            if (UbicacionHelper.tienePermiso(context)) {
                leerGps(alObtener)
            } else {
                pendiente = alObtener
                permisos.launch(UbicacionHelper.PERMISOS)
            }
        }
    }
}

/**
 * Pide el permiso CAMERA en tiempo de ejecucion y abre la camara del telefono.
 * Devuelve una funcion que se llama desde el boton "Tomar fotografia".
 */
@Composable
fun rememberCamara(onFoto: (Bitmap) -> Unit, onFalla: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val foto by rememberUpdatedState(onFoto)
    val falla by rememberUpdatedState(onFalla)

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) foto(bitmap) else falla("No se tomó la fotografía")
    }

    fun abrirCamara() {
        try {
            camara.launch(null)
        } catch (e: ActivityNotFoundException) {
            falla("El dispositivo no tiene una aplicación de cámara")
        }
    }

    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) abrirCamara() else falla("Debes permitir el uso de la cámara para adjuntar evidencia")
    }

    return {
        if (CamaraHelper.tienePermiso(context)) abrirCamara() else permiso.launch(CamaraHelper.PERMISO)
    }
}
