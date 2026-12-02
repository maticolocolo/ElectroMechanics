package cl.duoc.electromechanics.nativo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.util.Base64

/** Recurso nativo: camara. Convierte la foto a Base64 para enviarla al microservicio. */
object CamaraHelper {

    const val PERMISO = Manifest.permission.CAMERA
    private const val LADO_MAXIMO = 800

    fun tienePermiso(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, PERMISO) == PackageManager.PERMISSION_GRANTED

    fun aBase64(bitmap: Bitmap): String {
        val escalado = escalar(bitmap)
        val salida = ByteArrayOutputStream()
        escalado.compress(Bitmap.CompressFormat.JPEG, 80, salida)
        return Base64.getEncoder().encodeToString(salida.toByteArray())
    }

    fun desdeBase64(base64: String?): Bitmap? = try {
        if (base64.isNullOrBlank()) {
            null
        } else {
            val bytes = Base64.getDecoder().decode(base64)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun escalar(bitmap: Bitmap): Bitmap {
        val mayor = maxOf(bitmap.width, bitmap.height)
        if (mayor <= LADO_MAXIMO) return bitmap
        val factor = LADO_MAXIMO.toFloat() / mayor
        return Bitmap.createScaledBitmap(
            bitmap, (bitmap.width * factor).toInt(), (bitmap.height * factor).toInt(), true
        )
    }
}
