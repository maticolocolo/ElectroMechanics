package cl.duoc.electromechanics.ui.screens.auth

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.KeyboardType
import cl.duoc.electromechanics.ui.components.BotonCarga
import cl.duoc.electromechanics.ui.components.CampoTexto
import cl.duoc.electromechanics.ui.components.MensajeBanner
import cl.duoc.electromechanics.ui.components.PantallaFormulario
import cl.duoc.electromechanics.viewmodel.AuthViewModel

@Composable
fun RecuperarScreen(viewModel: AuthViewModel, onVolver: () -> Unit) {
    val estado by viewModel.uiState.collectAsState()
    val f = estado.recuperar

    LaunchedEffect(estado.volverAlLogin) {
        if (estado.volverAlLogin) {
            viewModel.navegacionRealizada()
            onVolver()
        }
    }

    PantallaFormulario(
        titulo = "Recuperar contraseña",
        onVolver = {
            viewModel.limpiarFormularios()
            onVolver()
        }
    ) {
        Text(
            "Ingresa tu RUT y el correo registrado para definir una nueva contraseña.",
            style = MaterialTheme.typography.bodyMedium
        )
        CampoTexto(f.rut, viewModel::onRecuperarRut, "RUT", Icons.Filled.Badge)
        CampoTexto(f.email, viewModel::onRecuperarEmail, "Correo registrado", Icons.Filled.Email, tipoTeclado = KeyboardType.Email)
        CampoTexto(f.password, viewModel::onRecuperarPassword, "Nueva contraseña", Icons.Filled.Lock, esPassword = true,
            ayuda = "Mínimo 8 caracteres, una mayúscula y un número")
        CampoTexto(f.confirmar, viewModel::onRecuperarConfirmar, "Repetir nueva contraseña", Icons.Filled.Lock, esPassword = true)
        MensajeBanner(estado.error, esError = true)
        BotonCarga("Cambiar contraseña", estado.cargando, viewModel::recuperarPassword, icono = Icons.Filled.LockReset)
    }
}
