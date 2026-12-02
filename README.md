# ⚙️ ElectroMechanics — App móvil Android

Aplicación móvil para **Electromechanics Ingeniería SpA**: gestiona las órdenes de mantención electromecánica en terreno.
El **supervisor** crea y asigna órdenes, revisa los informes y controla la asistencia; el **técnico** ejecuta las órdenes,
marca su jornada con GPS y envía informes con fotografía.

> Repositorio del backend (microservicios Spring Boot): https://github.com/maticolocolo/ElectromechanicsBackend

## Integrantes

| Nombre | Rol en el equipo |
|---|---|
| Matías [Apellido] | [completar: p. ej. backend + rol supervisor] |
| [Nombre compañero/a] | [completar: p. ej. app técnico + pruebas] |

Trello: [pegar enlace del tablero]

## Roles y privilegios

| Rol | Puede hacer |
|---|---|
| **Técnico** | Ver su hoja de ruta (también sin conexión), iniciar órdenes, enviar informe técnico con foto + GPS, marcar entrada/salida con GPS, ver el clima en terreno, editar su perfil |
| **Supervisor** | Crear, editar, eliminar y asignar órdenes (CRUD), filtrar por estado, aprobar o rechazar informes (con motivo), ver técnicos en jornada y sus marcaciones GPS, editar su perfil |

Los privilegios se modelan con herencia y polimorfismo: `Usuario` (clase sellada) → `Tecnico` / `Supervisor`, cada uno con su propio conjunto de `Permiso` (`model/Usuario.kt`).

**Cuentas de demostración** (las crea el backend la primera vez que se ejecuta):

| Rol | RUT | Contraseña |
|---|---|---|
| Supervisor | 11.111.111-1 | Super1234 |
| Técnico | 22.222.222-2 | Tecnico123 |
| Técnico | 33.333.333-3 | Tecnico123 |

Código para registrar una cuenta de supervisor: `SUP-2026`.

## Funcionalidades

- Inicio de sesión, registro (con elección de rol), recuperación de contraseña y modificación de perfil.
- Formularios validados con ícono, borde rojo y mensaje por campo; la validación está en `validation/Validadores.kt` (fuera de la UI) y la ejecuta el ViewModel.
- Ciclo de vida de la orden: `PENDIENTE → EN_PROCESO → FINALIZADA (en revisión) → CERRADA`; si el supervisor rechaza el informe vuelve a `EN_PROCESO` y el técnico ve el motivo.
- Animaciones: transiciones entre pantallas (NavHost), `Crossfade` entre pestañas, `AnimatedVisibility` en mensajes de error, `animateColorAsState` en las insignias de estado, `AnimatedContent` en el botón con carga y en la vista previa de la foto, `animateContentSize` en tarjetas, logo con rebote (`spring`).
- Recursos nativos: **cámara** (foto de evidencia), **GPS** (marcación de jornada y ubicación del informe), **vibración** al confirmar acciones, selector nativo de fecha/hora y apertura de Google Maps.
- Persistencia local con **Room**: caché de la hoja de ruta del técnico (funciona sin señal) y marcaciones pendientes de sincronizar. Sesión y URL del servidor en SharedPreferences.
- API externa **Open-Meteo** (clima actual y alertas de seguridad para el trabajo en terreno).

## Arquitectura (MVVM)

```
app/src/main/java/cl/duoc/electromechanics/
├── model/            Clases de dominio: Usuario (Tecnico/Supervisor), OrdenTrabajo, Informe, Marcacion, Clima, Resultado
├── validation/       Validadores y RutUtil (lógica de formularios, sin dependencias de Android)
├── data/
│   ├── local/        Room: entidades, DAO, AppDatabase + SesionStore (SharedPreferences)
│   ├── remote/       Retrofit: ElectroApi (microservicios propios), ClimaApi (API externa), DTO
│   └── repository/   BaseRepository (manejo de excepciones) y un repositorio por microservicio
├── viewmodel/        AuthViewModel, TecnicoViewModel, SupervisorViewModel, PerfilViewModel (StateFlow)
├── nativo/           CamaraHelper, UbicacionHelper, Vibrador
└── ui/
    ├── theme/        Colores y tipografía propios (Material 3)
    ├── components/   Composables reutilizables (CampoTexto, BotonCarga, insignias, selector...)
    ├── navigation/   AppNavigation (rutas por rol, transiciones)
    └── screens/      auth/, tecnico/, supervisor/, perfil/
```

Flujo: **Pantalla (Composable)** → llama funciones del **ViewModel** → el ViewModel usa el **Repository** → el Repository habla con **Room** (local) o **Retrofit** (remoto) → el ViewModel actualiza su `StateFlow` → la pantalla se recompone sola.

### Almacenamiento local vs externo

| Dónde | Qué se guarda | Por qué |
|---|---|---|
| Room (teléfono) | Hoja de ruta del técnico, marcaciones pendientes | El técnico trabaja en plantas sin señal; no debe perder la ruta ni sus marcaciones |
| SharedPreferences | Sesión iniciada, URL del servidor | Abrir la app sin volver a iniciar sesión |
| Base de datos del backend (H2 / Oracle) | Usuarios, órdenes, informes, marcaciones | Fuente oficial compartida entre técnicos y supervisores |

## Endpoints utilizados

**Microservicios propios** (backend Spring Boot, puerto 8080):

| Método | Endpoint | Uso en la app |
|---|---|---|
| POST | `/api/auth/login` | Inicio de sesión |
| POST | `/api/auth/registro` | Registro de usuario |
| POST | `/api/auth/recuperar` | Recuperar contraseña |
| GET | `/api/usuarios?rol=TECNICO` | Lista de técnicos (supervisor) |
| PUT | `/api/usuarios/{id}` | Modificar perfil |
| GET | `/api/ordenes?tecnicoId=` | Hoja de ruta / panel del supervisor |
| POST | `/api/ordenes` | Crear orden |
| PUT | `/api/ordenes/{id}` | Editar orden |
| PUT | `/api/ordenes/{id}/estado` | Iniciar orden |
| DELETE | `/api/ordenes/{id}` | Eliminar orden pendiente |
| GET | `/api/informes` | Informes (supervisor y técnico) |
| POST | `/api/informes` | Enviar informe con foto y GPS |
| PUT | `/api/informes/{id}/revision` | Aprobar / rechazar informe |
| GET | `/api/asistencias` | Marcaciones del equipo |
| POST | `/api/asistencias` | Marcar entrada / salida |

**API externa:** `GET https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,weather_code,wind_speed_10m&timezone=auto` (sin API key).

## Cómo ejecutar

1. **Backend primero:** clonar `ElectromechanicsBackend` y ejecutar `mvnw.cmd spring-boot:run` (ver su README). Comprobar en el navegador `http://localhost:8080/`.
2. Abrir esta carpeta en **Android Studio** (la que contiene `settings.gradle.kts`) y esperar la sincronización de Gradle.
3. Ejecutar en el **emulador**: la app usa por defecto `http://10.0.2.2:8080/` (el PC visto desde el emulador).
4. En un **teléfono físico**: PC y teléfono en la misma red Wi-Fi; en la pantalla de login tocar ⚙️ y escribir `http://IP_DEL_PC:8080/` (la IP se ve con `ipconfig`). Si no conecta, permitir Java en el Firewall de Windows.
5. En el emulador, para probar el GPS: `...` (Extended controls) → **Location** → **Send**.

## Pruebas unitarias

Ubicadas en `app/src/test/java/cl/duoc/electromechanics/` (JUnit 4 + MockK + kotlinx-coroutines-test):

| Clase | Qué prueba | Qué se mockea |
|---|---|---|
| `ValidadoresTest` | RUT (dígito verificador), correo, celular, contraseña, fecha, URL | — (funciones puras) |
| `ModeloTest` | Permisos por rol (polimorfismo), reglas de estado, clima | — |
| `AuthViewModelTest` | Login, registro, recuperación, URL del servidor | `UsuarioRepository` |
| `TecnicoViewModelTest` | Hoja de ruta, iniciar orden, informe con foto/GPS, marcación | 4 repositorios |
| `SupervisorViewModelTest` | CRUD de órdenes, filtros, revisión de informes | 4 repositorios |
| `PerfilViewModelTest` | Edición de perfil y cambio de contraseña | `UsuarioRepository` |
| `OrdenRepositoryTest` | Sincronización con Room, errores de red y de negocio | `ElectroApi` (Retrofit) y `OrdenDao` (Room) |
| `AsistenciaRepositoryTest` | Marcación offline y sincronización | `ElectroApi` y `MarcacionDao` |

Ejecutar: clic derecho sobre la carpeta `test` → **Run 'Tests in ...'**, o `gradlew.bat testDebugUnitTest`.

## APK firmado

- Keystore: **`keystore/electromechanics.jks`** (alias `electromechanics`, contraseña `electro2026`).
- La firma está configurada en `app/build.gradle.kts` (`signingConfigs.release`).
- Generar: `gradlew.bat assembleRelease` o **Build → Generate Signed App Bundle / APK → APK → release**.
- APK resultante: `app/build/outputs/apk/release/app-release.apk` → copiar a la carpeta **`apk/`** de este repositorio.

> El keystore se publica solo porque la pauta lo exige para la evaluación. En una app real nunca se sube al repositorio.

## Tecnologías

Kotlin · Jetpack Compose · Material 3 · MVVM · StateFlow · Navigation Compose · Room · Retrofit + Gson · Fused Location Provider · JUnit 4 · MockK
