// Top-level build file. Los plugins se declaran aquí con `apply false` y se
// aplican en app/build.gradle.kts — así solo hay una fuente de verdad para versiones.
plugins {
    id("com.android.application") version "8.6.0" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.20" apply false
}
