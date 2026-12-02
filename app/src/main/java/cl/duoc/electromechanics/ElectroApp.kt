package cl.duoc.electromechanics

import android.app.Application
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.electromechanics.data.local.AppDatabase
import cl.duoc.electromechanics.data.local.PreferenciasSesion
import cl.duoc.electromechanics.data.local.SesionStore
import cl.duoc.electromechanics.data.remote.ElectroApi
import cl.duoc.electromechanics.data.remote.RetrofitClient
import cl.duoc.electromechanics.data.repository.AsistenciaRepository
import cl.duoc.electromechanics.data.repository.ClimaRepository
import cl.duoc.electromechanics.data.repository.InformeRepository
import cl.duoc.electromechanics.data.repository.OrdenRepository
import cl.duoc.electromechanics.data.repository.UsuarioRepository
import cl.duoc.electromechanics.model.Usuario
import cl.duoc.electromechanics.viewmodel.AuthViewModel
import cl.duoc.electromechanics.viewmodel.PerfilViewModel
import cl.duoc.electromechanics.viewmodel.SupervisorViewModel
import cl.duoc.electromechanics.viewmodel.TecnicoViewModel

/**
 * Contenedor de dependencias de la app (inyeccion manual).
 * Aqui se crean una sola vez la base de datos, los clientes Retrofit y los repositorios.
 */
class ElectroApp : Application() {

    val sesion: SesionStore by lazy { PreferenciasSesion(this) }
    private val database by lazy { AppDatabase.obtener(this) }

    /** Cada llamada usa la URL configurada en ese momento (se puede cambiar en el login). */
    private val api: () -> ElectroApi = { RetrofitClient.electroApi(sesion.urlServidor()) }

    val usuarioRepository by lazy { UsuarioRepository(api, sesion) }
    val ordenRepository by lazy { OrdenRepository(api, database.ordenDao()) }
    val informeRepository by lazy { InformeRepository(api) }
    val asistenciaRepository by lazy { AsistenciaRepository(api, database.marcacionDao()) }
    val climaRepository by lazy { ClimaRepository(RetrofitClient.climaApi) }

    // ----- Fabricas de ViewModels -----
    val authFactory by lazy {
        viewModelFactory { initializer { AuthViewModel(usuarioRepository) } }
    }

    val perfilFactory by lazy {
        viewModelFactory { initializer { PerfilViewModel(usuarioRepository) } }
    }

    fun tecnicoFactory(tecnico: Usuario) = viewModelFactory {
        initializer {
            TecnicoViewModel(tecnico, ordenRepository, informeRepository, asistenciaRepository, climaRepository)
        }
    }

    fun supervisorFactory(supervisor: Usuario) = viewModelFactory {
        initializer {
            SupervisorViewModel(supervisor, ordenRepository, informeRepository, asistenciaRepository, usuarioRepository)
        }
    }
}
