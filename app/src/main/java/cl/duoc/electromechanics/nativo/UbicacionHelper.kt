package cl.duoc.electromechanics.nativo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Recurso nativo: GPS mediante Fused Location Provider de Google Play Services. */
object UbicacionHelper {

    val PERMISOS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun tienePermiso(context: Context): Boolean =
        PERMISOS.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    /** Devuelve la ubicacion actual o null si el GPS esta apagado / no hay permiso. */
    @SuppressLint("MissingPermission")
    suspend fun obtenerUbicacion(context: Context): Location? {
        if (!tienePermiso(context)) return null
        val cliente = LocationServices.getFusedLocationProviderClient(context)
        val actual = suspendCancellableCoroutine<Location?> { continuacion ->
            val token = CancellationTokenSource()
            try {
                cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token)
                    .addOnSuccessListener { continuacion.resume(it) }
                    .addOnFailureListener { continuacion.resume(null) }
            } catch (e: SecurityException) {
                continuacion.resume(null)
            }
            continuacion.invokeOnCancellation { token.cancel() }
        }
        if (actual != null) return actual
        // Si no se obtuvo una lectura nueva, se usa la ultima conocida
        return suspendCancellableCoroutine { continuacion ->
            try {
                cliente.lastLocation
                    .addOnSuccessListener { continuacion.resume(it) }
                    .addOnFailureListener { continuacion.resume(null) }
            } catch (e: SecurityException) {
                continuacion.resume(null)
            }
        }
    }
}
