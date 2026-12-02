package cl.duoc.electromechanics.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.electromechanics.ElectroApp
import cl.duoc.electromechanics.model.Rol
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.ui.components.CargandoPantalla
import cl.duoc.electromechanics.ui.screens.auth.LoginScreen
import cl.duoc.electromechanics.ui.screens.auth.RecuperarScreen
import cl.duoc.electromechanics.ui.screens.auth.RegistroScreen
import cl.duoc.electromechanics.ui.screens.supervisor.OrdenFormScreen
import cl.duoc.electromechanics.ui.screens.supervisor.SupervisorHomeScreen
import cl.duoc.electromechanics.ui.screens.tecnico.InformeFormScreen
import cl.duoc.electromechanics.ui.screens.tecnico.OrdenDetalleScreen
import cl.duoc.electromechanics.ui.screens.tecnico.TecnicoHomeScreen
import cl.duoc.electromechanics.viewmodel.AuthViewModel
import cl.duoc.electromechanics.viewmodel.PerfilViewModel
import cl.duoc.electromechanics.viewmodel.SupervisorViewModel
import cl.duoc.electromechanics.viewmodel.TecnicoViewModel

/** Rutas de la app. La navegacion es jerarquica: inicio del rol -> detalle -> formulario. */
object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"

    const val TECNICO = "tecnico"
    const val TECNICO_ORDEN = "tecnico/orden/{id}"
    const val TECNICO_INFORME = "tecnico/informe/{id}"

    const val SUPERVISOR = "supervisor"
    const val SUPERVISOR_ORDEN = "supervisor/orden/{id}"

    fun inicioDe(usuario: Usuario?): String = when (usuario?.rol) {
        Rol.TECNICO -> TECNICO
        Rol.SUPERVISOR -> SUPERVISOR
        null -> LOGIN
    }
}

@Composable
fun AppNavigation(app: ElectroApp) {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel(factory = app.authFactory)
    val auth by authViewModel.uiState.collectAsState()

    // Si ya habia una sesion guardada, la app abre directo en el inicio del rol
    val inicio = remember { Rutas.inicioDe(auth.usuario) }

    val cerrarSesion: () -> Unit = {
        authViewModel.cerrarSesion()
        navController.navigate(Rutas.LOGIN) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = inicio,
        // Transiciones animadas entre pantallas
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(350)) + fadeIn(tween(350))
        },
        exitTransition = { fadeOut(tween(250)) },
        popEnterTransition = { fadeIn(tween(300)) },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(350)) + fadeOut(tween(350))
        }
    ) {
        // ---------------- Autenticacion ----------------
        composable(Rutas.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onIngresar = { usuario ->
                    navController.navigate(Rutas.inicioDe(usuario)) {
                        popUpTo(Rutas.LOGIN) { inclusive = true }
                    }
                },
                onRegistro = { navController.navigate(Rutas.REGISTRO) },
                onRecuperar = { navController.navigate(Rutas.RECUPERAR) }
            )
        }
        composable(Rutas.REGISTRO) {
            RegistroScreen(authViewModel, onVolver = { navController.popBackStack() })
        }
        composable(Rutas.RECUPERAR) {
            RecuperarScreen(authViewModel, onVolver = { navController.popBackStack() })
        }

        // ---------------- Rol TECNICO ----------------
        composable(Rutas.TECNICO) { entry ->
            // Mientras se cierra la sesion (animacion de salida) se muestra un indicador
            val usuario = auth.usuario ?: run {
                CargandoPantalla()
                return@composable
            }
            TecnicoHomeScreen(
                viewModel = tecnicoViewModel(app, usuario, entry),
                perfilViewModel = viewModel(viewModelStoreOwner = entry, key = "perfil-${usuario.id}", factory = app.perfilFactory),
                usuario = usuario,
                onAbrirOrden = { id -> navController.navigate("tecnico/orden/$id") },
                onPerfilGuardado = authViewModel::refrescarUsuario,
                onCerrarSesion = cerrarSesion
            )
        }
        composable(
            Rutas.TECNICO_ORDEN,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val usuario = auth.usuario ?: return@composable
            val padre = rememberPadre(navController, entry, Rutas.TECNICO)
            OrdenDetalleScreen(
                viewModel = tecnicoViewModel(app, usuario, padre),
                ordenId = entry.arguments?.getLong("id") ?: 0L,
                onVolver = { navController.popBackStack() },
                onRegistrarInforme = { id -> navController.navigate("tecnico/informe/$id") }
            )
        }
        composable(
            Rutas.TECNICO_INFORME,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val usuario = auth.usuario ?: return@composable
            val padre = rememberPadre(navController, entry, Rutas.TECNICO)
            InformeFormScreen(
                viewModel = tecnicoViewModel(app, usuario, padre),
                ordenId = entry.arguments?.getLong("id") ?: 0L,
                onVolver = { navController.popBackStack() },
                onEnviado = { navController.popBackStack(Rutas.TECNICO, inclusive = false) }
            )
        }

        // ---------------- Rol SUPERVISOR ----------------
        composable(Rutas.SUPERVISOR) { entry ->
            // Mientras se cierra la sesion (animacion de salida) se muestra un indicador
            val usuario = auth.usuario ?: run {
                CargandoPantalla()
                return@composable
            }
            SupervisorHomeScreen(
                viewModel = supervisorViewModel(app, usuario, entry),
                perfilViewModel = viewModel(viewModelStoreOwner = entry, key = "perfil-${usuario.id}", factory = app.perfilFactory),
                usuario = usuario,
                onNuevaOrden = { navController.navigate("supervisor/orden/0") },
                onEditarOrden = { id -> navController.navigate("supervisor/orden/$id") },
                onPerfilGuardado = authViewModel::refrescarUsuario,
                onCerrarSesion = cerrarSesion
            )
        }
        composable(
            Rutas.SUPERVISOR_ORDEN,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val usuario = auth.usuario ?: return@composable
            val padre = rememberPadre(navController, entry, Rutas.SUPERVISOR)
            OrdenFormScreen(
                viewModel = supervisorViewModel(app, usuario, padre),
                ordenId = entry.arguments?.getLong("id") ?: 0L,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}

/**
 * Las pantallas de detalle comparten el ViewModel de la pantalla de inicio del rol
 * (se guarda en la entrada "padre" de la pila de navegacion).
 */
@Composable
private fun rememberPadre(navController: NavHostController, entry: NavBackStackEntry, ruta: String): NavBackStackEntry =
    remember(entry) { navController.getBackStackEntry(ruta) }

@Composable
private fun tecnicoViewModel(app: ElectroApp, usuario: Usuario, owner: NavBackStackEntry): TecnicoViewModel =
    viewModel(viewModelStoreOwner = owner, key = "tecnico-${usuario.id}", factory = app.tecnicoFactory(usuario))

@Composable
private fun supervisorViewModel(app: ElectroApp, usuario: Usuario, owner: NavBackStackEntry): SupervisorViewModel =
    viewModel(viewModelStoreOwner = owner, key = "supervisor-${usuario.id}", factory = app.supervisorFactory(usuario))
