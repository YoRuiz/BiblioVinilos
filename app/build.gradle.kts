import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.secrets)
}

/**
 * ADR-006: el token de Discogs de secrets.properties es solo de desarrollo. Se lee aquí para
 * meterlo únicamente en la versión de depuración; el Secrets Gradle Plugin lo ignora.
 */
val devDiscogsToken: String = rootProject.file("secrets.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }.getProperty("DISCOGS_TOKEN")
}.orEmpty().trim()

/**
 * T-03: firma de release. La clave vive fuera del repositorio (plan técnico §7) y su contraseña no
 * se guarda en ningún archivo: la pide scripts/release.ps1 y llega solo por variables de entorno
 * durante esa compilación. Sin ellas el APK de release sale sin firmar: compila, pero no se instala.
 */
val releaseKeystore: String? = providers.environmentVariable("BIBLIOVINILOS_KEYSTORE").orNull
val releaseKeystorePassword: String? = providers.environmentVariable("BIBLIOVINILOS_KEYSTORE_PASSWORD").orNull

android {
    namespace = "com.bibliovinilo"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.bibliovinilo"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseKeystore != null && releaseKeystorePassword != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = releaseKeystorePassword
                keyAlias = "bibliovinilos"
                // PKCS12 (lo que crea keytool): la clave usa la misma contraseña que el almacén.
                keyPassword = releaseKeystorePassword
            }
        }
    }

    buildTypes {
        debug {
            // Convive con la versión de uso instalada (plan técnico §7).
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // Propuesto en la bienvenida y usado por los tests en vivo (ADR-006).
            buildConfigField("String", "DEV_DISCOGS_TOKEN", "\"$devDiscogsToken\"")
        }
        release {
            // El APK que se reparte nunca lleva token (P-08, ADR-006).
            buildConfigField("String", "DEV_DISCOGS_TOKEN", "\"\"")
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

android.sourceSets {
    // Los tests de migración leen los esquemas exportados como assets (RNF-11).
    getByName("androidTest").assets.srcDir("$projectDir/schemas")
    // Las pruebas de pantalla reutilizan las respuestas reales de Discogs de los tests unitarios.
    getByName("androidTest").assets.srcDir("$projectDir/src/test/resources/discogs")
}

room {
    // Esquemas exportados y versionados para testear migraciones (RNF-11).
    schemaDirectory("$projectDir/schemas")
}

secrets {
    // T-01 / P-08: secrets.properties (ignorado) con valores por defecto versionados.
    propertiesFileName = "secrets.properties"
    defaultPropertiesFileName = "secrets.defaults.properties"
    // Solo de desarrollo: va como DEV_DISCOGS_TOKEN y únicamente en depuración (arriba).
    ignoreList.add("DISCOGS_TOKEN")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.lifecycle.viewmodel.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.sceneview)

    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.camera.mlkit.vision)
    implementation(libs.mlkit.barcode.scanning)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}

/** ADR-006 / P-08: el APK que se reparte no lleva ningún token. Nunca imprime el valor. */
val verifyReleaseWithoutToken by tasks.registering {
    description = "Comprueba que el BuildConfig de release no lleva token de Discogs (ADR-006)."
    dependsOn("generateReleaseBuildConfig")
    val generated = layout.buildDirectory.dir("generated/source/buildConfig/release")
    doLast {
        val buildConfig = generated.get().asFile.walk().first { it.name == "BuildConfig.java" }
        val tokenLines = buildConfig.readLines().filter { "DISCOGS_TOKEN" in it }
        check(tokenLines.size == 1 && tokenLines.single().trim().endsWith("DEV_DISCOGS_TOKEN = \"\";")) {
            "El BuildConfig de release lleva un token de Discogs"
        }
    }
}
tasks.named("check") { dependsOn(verifyReleaseWithoutToken) }
