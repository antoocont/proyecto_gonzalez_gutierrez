import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

// Llave de firma ACADÉMICA (DSY1105). Nunca usarla para publicar una app real.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore/keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.panalsuite.mobile"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.panalsuite.mobile"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val apiHost = providers.gradleProperty("panalsuite.apiHost").getOrElse("10.0.2.2")
        buildConfigField("String", "USER_SERVICE_URL", "\"http://$apiHost:8081/\"")
        buildConfigField("String", "TICKET_SERVICE_URL", "\"http://$apiHost:8082/\"")
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file(
                keystoreProperties.getProperty("storeFile", "keystore/panalsuite-academic.jks")
            )
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            optimization {
                enable = false
            }
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
// Cobertura de la lógica de la app (ViewModels, repositorios, red, dominio y utilidades).
// Se excluye la UI de Compose, el tema, la navegación, Room/DataStore (requieren Android)
// y las clases generadas o de configuración. Ver README, sección Pruebas.
val coverageIncludes = listOf(
    "com/panalsuite/mobile/data/repository/**",
    "com/panalsuite/mobile/data/remote/**",
    "com/panalsuite/mobile/domain/**",
    "com/panalsuite/mobile/util/**",
    "com/panalsuite/mobile/ui/**"
)
val coverageExcludes = listOf(
    "**/*Screen*.class",
    "**/ComposableSingletons*.class",
    "com/panalsuite/mobile/ui/components/**",
    "com/panalsuite/mobile/ui/theme/**",
    "com/panalsuite/mobile/ui/navigation/**",
    "com/panalsuite/mobile/data/remote/RetrofitFactory*.class"
)

val jacocoClasses = fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
    include(coverageIncludes)
    exclude(coverageExcludes)
}
val jacocoExecution = fileTree(layout.buildDirectory) {
    include("outputs/unit_test_code_coverage/debugUnitTest/*.exec")
}

tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Genera el informe de cobertura de las pruebas unitarias (HTML y XML)."
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(jacocoClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(jacocoExecution)
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}

tasks.register<JacocoCoverageVerification>("jacocoCoverageVerification") {
    group = "verification"
    description = "Falla si la cobertura de líneas de la lógica es menor al 80%."
    dependsOn("jacocoTestReport")
    classDirectories.setFrom(jacocoClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(jacocoExecution)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}