package cl.duoc.electromechanics.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val EsquemaClaro = lightColorScheme(
    primary = AzulElectro,
    onPrimary = Color.White,
    primaryContainer = AzulContenedor,
    onPrimaryContainer = AzulElectro,
    secondary = AmarilloSeguridad,
    onSecondary = Color(0xFF2B2000),
    secondaryContainer = AmarilloContenedor,
    onSecondaryContainer = Color(0xFF3D2E00),
    tertiary = AzulClaro,
    background = Fondo,
    onBackground = Color(0xFF1A1C1E),
    surface = Superficie,
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFE7ECF3),
    onSurfaceVariant = GrisTexto,
    error = RojoError
)

private val Tipografia = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
)

@Composable
fun ElectroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaClaro,
        typography = Tipografia,
        content = content
    )
}
