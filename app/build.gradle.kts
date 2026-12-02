plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "cl.duoc.electromechanics"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.electromechanics"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // ===== Firma del APK =====
    // El archivo .jks esta en la carpeta /keystore de la raiz del proyecto.
    signingConfigs {
        create("release") {
            storeFile = file("../keystore/electromechanics.jks")
            storePassword = "electro2026"
            keyAlias = "electromechanics"
            keyPassword = "electro2026"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            // Sin ofuscacion: Retrofit + Gson leen los nombres de los campos por reflexion.
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        // Permite usar clases de Android (Log, etc.) en las pruebas unitarias sin fallar
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // MVVM: ViewModel para Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")

    // Navegacion entre pantallas
    implementation("androidx.navigation:navigation-compose:2.9.0")

    // Persistencia local: Room (SQLite)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Consumo de APIs: Retrofit + Gson (microservicios propios y API externa Open-Meteo)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Recurso nativo: GPS (Fused Location Provider)
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Pruebas unitarias: JUnit 4 + MockK + corrutinas
    testImplementation(libs.junit)
    testImplementation("io.mockk:mockk:1.14.6")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
