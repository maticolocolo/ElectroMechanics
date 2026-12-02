package cl.duoc.electromechanics.ui.screens.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.model.Rol
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.ui.components.BotonCarga
import cl.duoc.electromechanics.ui.components.CampoTexto
import cl.duoc.electromechanics.ui.components.MensajeBanner
import cl.duoc.electromechanics.viewmodel.PerfilViewModel

/** Modificacion de perfil (comun para ambos roles) + cierre de sesion. */
@Composable
fun PerfilContenido(
    viewModel: PerfilViewModel,
    usuario: Usuario,
    onGuardado: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val estado by viewModel.uiState.collectAsState()
    var confirmarSalida by remember { mutableStateOf(false) }

    LaunchedEffect(estado.guardado) {
        if (estado.guardado) onGuardado()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        usuario.nombre.split(" ").filter { it.isNotBlank() }.take(2)
                            .joinToString("") { it.first().uppercase() },
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(usuario.nombre, style = MaterialTheme.typography.titleMedium)
                    Text("RUT ${usuario.rut}", style = MaterialTheme.typography.bodySmall)
                    Text(usuario.descripcionRol(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Text("Datos personales", style = MaterialTheme.typography.titleMedium)
        CampoTexto(estado.nombre, viewModel::onNombre, "Nombre completo", Icons.Filled.Person)
        CampoTexto(estado.email, viewModel::onEmail, "Correo", Icons.Filled.Email, tipoTeclado = KeyboardType.Email)
        CampoTexto(estado.telefono, viewModel::onTelefono, "Celular", Icons.Filled.Phone, tipoTeclado = KeyboardType.Phone)
        if (usuario.rol == Rol.TECNICO) {
            CampoTexto(estado.especialidad, viewModel::onEspecialidad, "Especialidad", Icons.Filled.Build)
        }

        Text("Cambiar contraseña (opcional)", style = MaterialTheme.typography.titleMedium)
        CampoTexto(estado.passwordActual, viewModel::onPasswordActual, "Contraseña actual", Icons.Filled.Lock, esPassword = true)
        CampoTexto(estado.nuevaPassword, viewModel::onNuevaPassword, "Nueva contraseña", Icons.Filled.LockReset, esPassword = true)

        MensajeBanner(estado.mensaje, estado.esError)
        BotonCarga("Guardar cambios", estado.guardando, viewModel::guardar, icono = Icons.Filled.Save)
        OutlinedButton(
            onClick = { confirmarSalida = true },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Cerrar sesión")
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Seguro que quieres salir de ElectroMechanics?") },
            confirmButton = {
                Button(onClick = {
                    confirmarSalida = false
                    onCerrarSesion()
                }) { Text("Salir") }
            },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } }
        )
    }
}
