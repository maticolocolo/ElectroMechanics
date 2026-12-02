package cl.duoc.electromechanics.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.electromechanics.model.Rol
import cl.duoc.electromechanics.ui.components.BotonCarga
import cl.duoc.electromechanics.ui.components.CampoTexto
import cl.duoc.electromechanics.ui.components.MensajeBanner
import cl.duoc.electromechanics.ui.components.PantallaFormulario
import cl.duoc.electromechanics.viewmodel.AuthViewModel

@Composable
fun RegistroScreen(viewModel: AuthViewModel, onVolver: () -> Unit) {
    val estado by viewModel.uiState.collectAsState()
    val f = estado.registro

    // Si el registro fue exitoso se vuelve al login (donde se muestra el mensaje)
    LaunchedEffect(estado.volverAlLogin) {
        if (estado.volverAlLogin) {
            viewModel.navegacionRealizada()
            onVolver()
        }
    }

    PantallaFormulario(
        titulo = "Crear cuenta",
        subtitulo = "Todos los campos con * son obligatorios",
        onVolver = {
            viewModel.limpiarFormularios()
            onVolver()
        }
    ) {
        Text("Tipo de cuenta", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Rol.entries.forEach { rol ->
                val seleccionado = f.rol == rol
                if (seleccionado) {
                    Button(onClick = { viewModel.onRegistroRol(rol) }, modifier = Modifier.weight(1f)) {
                        Icon(iconoRol(rol), contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(rol.etiqueta)
                    }
                } else {
                    OutlinedButton(onClick = { viewModel.onRegistroRol(rol) }, modifier = Modifier.weight(1f)) {
                        Icon(iconoRol(rol), contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(rol.etiqueta)
                    }
                }
            }
        }

        CampoTexto(f.rut, viewModel::onRegistroRut, "RUT *", Icons.Filled.Badge, ayuda = "Ej: 12.345.678-5")
        CampoTexto(f.nombre, viewModel::onRegistroNombre, "Nombre completo *", Icons.Filled.Person)
        CampoTexto(f.email, viewModel::onRegistroEmail, "Correo *", Icons.Filled.Email, tipoTeclado = KeyboardType.Email)
        CampoTexto(f.telefono, viewModel::onRegistroTelefono, "Celular", Icons.Filled.Phone, tipoTeclado = KeyboardType.Phone)

        // El campo cambia segun el rol elegido (animado)
        AnimatedVisibility(
            visible = f.rol == Rol.TECNICO,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            CampoTexto(f.especialidad, viewModel::onRegistroEspecialidad, "Especialidad", Icons.Filled.Build,
                ayuda = "Ej: Tableros eléctricos, motores, bombas")
        }
        AnimatedVisibility(
            visible = f.rol == Rol.SUPERVISOR,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            CampoTexto(f.codigoSupervisor, viewModel::onRegistroCodigo, "Código de supervisor *", Icons.Filled.Key,
                ayuda = "Lo entrega la empresa (demo: SUP-2026)")
        }

        CampoTexto(f.password, viewModel::onRegistroPassword, "Contraseña *", Icons.Filled.Lock, esPassword = true,
            ayuda = "Mínimo 8 caracteres, una mayúscula y un número")
        CampoTexto(f.confirmar, viewModel::onRegistroConfirmar, "Repetir contraseña *", Icons.Filled.Lock, esPassword = true)

        MensajeBanner(estado.error, esError = true)
        BotonCarga("Registrarme", estado.cargando, viewModel::registrar, icono = Icons.Filled.PersonAdd)
    }
}

private fun iconoRol(rol: Rol) = when (rol) {
    Rol.TECNICO -> Icons.Filled.Engineering
    Rol.SUPERVISOR -> Icons.Filled.SupervisorAccount
}
