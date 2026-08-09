import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Paso 10.1 — la API key de Google Maps se lee de local.properties (convención estándar de
// Android para secretos locales, NUNCA se commitea) en vez de gradle.properties.
val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}
val mapsApiKey: String = localProperties.getProperty("MAPS_API_KEY") ?: "REPLACE_ME"

android {
    namespace = "com.spotsapp.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.spotsapp.mobile"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-fase10"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Paso 10.1 — Google Maps SDK necesita una API key de un proyecto de Google Cloud
        // con "Maps SDK for Android" habilitado. Se lee de local.properties (MAPS_API_KEY),
        // que NO se commitea — ver mobile/README.md.
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey

        // La misma key (con "Places API" también habilitada en el mismo proyecto de Google
        // Cloud) se necesita en tiempo de ejecución para Places.initialize() (SpotsApplication),
        // por eso además de manifestPlaceholders también la exponemos como BuildConfig.
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
    }

    // BASE_URL por build type: en el emulador Android, 10.0.2.2 apunta al localhost
    // de la máquina host (donde corre `docker-compose up` de la Fase 8).
    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"http://52.204.103.205/\"")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Sin dominio propio (plan gratuito de AWS): apunta directo a la IP pública del EC2
            // por HTTP (ver network_security_config.xml y docs/arquitectura-nube.md). Reemplaza
            // el placeholder por la IP real una vez levantada la instancia; si más adelante hay
            // dominio + ALB con HTTPS, cambia esto a "https://tu-dominio/" y borra la excepción
            // de cleartext de esa IP en network_security_config.xml.
            buildConfigField("String", "BASE_URL", "\"http://REPLACE_WITH_EC2_PUBLIC_IP/\"")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // --- Compose ---
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.navigation:navigation-compose:2.8.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // --- AWS Amplify (Auth con Cognito — Paso 9.2) ---
    implementation("com.amplifyframework:core-kotlin:2.23.0")
    implementation("com.amplifyframework:aws-auth-cognito:2.23.0")

    // --- Almacenamiento seguro del JWT (Paso 9.3) ---
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // --- Retrofit + OkHttp (Paso 9.4) ---
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // --- Corrutinas ---
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    // .await() sobre Task<T> (FusedLocationProviderClient, PlacesClient) — usado por LocationRepository
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // --- Google Maps (Paso 10.1) ---
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.maps.android:maps-compose:6.2.1")
    implementation("androidx.compose.material:material-icons-extended:1.7.3")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // --- Google Places Autocomplete + ubicación actual (arreglo: dirección en Crear Spot) ---
    implementation("com.google.android.libraries.places:places:3.5.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // --- Desugaring (necesario para Amplify que usa APIs de Java 8+) ---
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")

    // --- Test ---
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.09.03"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
