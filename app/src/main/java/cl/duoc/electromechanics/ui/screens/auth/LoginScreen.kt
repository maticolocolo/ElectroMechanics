package cl.duoc.electromechanics.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.R
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.ui.components.BotonCarga
import cl.duoc.electromechanics.ui.components.CampoTexto
import cl.duoc.electromechanics.ui.components.MensajeBanner
import cl.duoc.electromechanics.validation.Campo
import cl.duoc.electromechanics.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onIngresar: (Usuario) -> Unit,
    onRegistro: () -> Unit,
    onRecuperar: () -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    var mostrarServidor by remember { mutableStateOf(false) }

    // Cuando el login es exitoso el estado trae al usuario y se navega segun su rol
    LaunchedEffect(estado.usuario) {
        estado.usuario?.let(onIngresar)
    }

    // Animacion de entrada: el logo "rebota" al aparecer
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val escalaLogo by animateFloatAsState(
        targetValue = if (visible) 1f else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "logo"
    )

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { mostrarServidor = true }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Configurar servidor")
                }
            }
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(escalaLogo)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "Logo ElectroMechanics",
                    modifier = Modifier.size(150.dp)
                )
            }
            AnimatedVisibility(visible = visible, enter = fadeIn() + slideInVertically { it / 2 }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ElectroMechanics", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Gestión de mantenciones en terreno",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            CampoTexto(
                campo = estado.login.rut,
                onCambio = viewModel::onLoginRut,
                etiqueta = "RUT",
                icono = Icons.Filled.Badge,
                ayuda = "Ej: 22.222.222-2"
            )
            CampoTexto(
                campo = estado.login.password,
                onCambio = viewModel::onLoginPassword,
                etiqueta = "Contraseña",
                icono = Icons.Filled.Lock,
                esPassword = true
            )

            MensajeBanner(mensaje = estado.error, esError = true)
            MensajeBanner(mensaje = estado.exito, esError = false)

            BotonCarga(
                texto = "Ingresar",
                cargando = estado.cargando,
                onClick = viewModel::iniciarSesion,
                icono = Icons.AutoMirrored.Filled.Login
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onRecuperar) { Text("¿Olvidaste tu contraseña?") }
                TextButton(onClick = onRegistro) { Text("Crear cuenta", fontWeight = FontWeight.Bold) }
            }

            CuentasDemo()
        }
    }

    if (mostrarServidor) {
        DialogoServidor(
            url = Campo(estado.urlServidor, estado.errorUrl),
            onCambio = viewModel::onUrlServidor,
            onGuardar = { if (viewModel.guardarUrlServidor()) mostrarServidor = false },
            onCerrar = { mostrarServidor = false }
        )
    }
}

@Composable
private fun CuentasDemo() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Cuentas de demostración", style = MaterialTheme.typography.titleMedium)
            Text("Supervisor: 11.111.111-1 · Super1234", style = MaterialTheme.typography.bodySmall)
            Text("Técnico: 22.222.222-2 · Tecnico123", style = MaterialTheme.typography.bodySmall)
            Text("Técnico: 33.333.333-3 · Tecnico123", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Permite cambiar la IP del backend sin recompilar (util en el laboratorio). */
@Composable
private fun DialogoServidor(
    url: Campo,
    onCambio: (String) -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        icon = { Icon(Icons.Filled.Dns, contentDescription = null) },
        title = { Text("Servidor backend") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Emulador: http://10.0.2.2:8080/\nCelular: http://IP_DE_TU_PC:8080/",
                    style = MaterialTheme.typography.bodySmall
                )
                CampoTexto(
                    campo = url,
                    onCambio = onCambio,
                    etiqueta = "URL del servidor",
                    icono = Icons.Filled.Link,
                    tipoTeclado = KeyboardType.Uri
                )
            }
        },
        confirmButton = { Button(onClick = onGuardar) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}
