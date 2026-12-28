plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

val releaseSigningEnv = listOf(
    "ANDROID_RELEASE_KEYSTORE_PATH",
    "ANDROID_RELEASE_KEYSTORE_PASSWORD",
    "ANDROID_RELEASE_KEY_PASSWORD",
    "ANDROID_RELEASE_KEY_ALIAS",
)
val missingReleaseSigningEnv = releaseSigningEnv.filter { providers.environmentVariable(it).orNull.isNullOrBlank() }

// The Dive edit screen ships on (FAH-457/FAH-493); `./gradlew assembleDebug -Pdivehub.editDiveScalars=false` opts out.
val editDiveScalars = providers.gradleProperty("divehub.editDiveScalars").orNull?.toBoolean() ?: true

// The scanner ships on (FAH-493); `./gradlew assembleDebug -Pdivehub.scannerEnabled=false` opts out.
val scannerEnabled = providers.gradleProperty("divehub.scannerEnabled").orNull?.toBoolean() ?: true

// The first-start sign-in default (FAH-537, ADR 0090). The official build points at Dive Hub Cloud; a self-hoster or
// F-Droid-style build overrides the whole value with -Pdivehub.defaultInstanceUrl=…, or a single build type with
// -Pdivehub.defaultInstanceUrl.<buildType>=…. A blank override means no default, so the address form shows first.
// The owner-confirmed cloud URL (FAH-543); it flips to https://divehub.app in a one-line change plus release once that
// domain is bought. Only first start sees it: a stored instance URL wins (ADR 0090).
val defaultInstanceUrl = providers.gradleProperty("divehub.defaultInstanceUrl").orNull
    ?: "https://divehub.privatenode.de"

fun defaultInstanceUrlFor(buildType: String): String =
    providers.gradleProperty("divehub.defaultInstanceUrl.$buildType").orNull ?: defaultInstanceUrl

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

fun envInt(name: String, fallback: Int): Int {
    val raw = providers.environmentVariable(name).orNull ?: return fallback
    return raw.toIntOrNull() ?: throw GradleException("$name must be an integer, got '$raw'")
}

android {
    namespace = "dev.divehub.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.fahrnerlabs.divehub"
        minSdk = 26
        targetSdk = 37
        versionCode = envInt("ANDROID_VERSION_CODE", 1)
        versionName = providers.environmentVariable("ANDROID_VERSION_NAME").orNull ?: "0.1.0-dev"
        buildConfigField("boolean", "SCANNER_ENABLED", scannerEnabled.toString())
        buildConfigField("boolean", "EDIT_DIVE_SCALARS", editDiveScalars.toString())
        buildConfigField("boolean", "PUSH_ENABLED", "true")
    }

    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (missingReleaseSigningEnv.isEmpty()) {
            create("release") {
                storeFile = file(providers.environmentVariable("ANDROID_RELEASE_KEYSTORE_PATH").get())
                storePassword = providers.environmentVariable("ANDROID_RELEASE_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_RELEASE_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_RELEASE_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        // Every build type gets its own default, so a future one is overridable without another declaration.
        all {
            buildConfigField("String", "DEFAULT_INSTANCE_URL", buildConfigString(defaultInstanceUrlFor(name)))
        }
        getByName("debug") {
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("debug")
            // The Firebase Android app is registered for com.fahrnerlabs.divehub only (FAH-853).
            buildConfigField("boolean", "PUSH_ENABLED", "false")
        }
        getByName("release") {
            if (missingReleaseSigningEnv.isEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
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

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    testOptions {
        unitTests {
            // Robolectric needs the app's resources and manifest for the Compose screenshot tests.
            isIncludeAndroidResources = true
        }
    }
}

roborazzi {
    outputDir.set(layout.projectDirectory.dir("src/test/screenshots"))
}

// The ~1,200 Robolectric screenshot tests share one JVM; Gradle's 512 MB default ran out in Roborazzi's image compare
// once the suite grew past ~1,190 tests (FAH-995; origin/main passed the same suite with 1,170).
tasks.withType<Test>().configureEach {
    maxHeapSize = "1g"
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        if (missingReleaseSigningEnv.isNotEmpty()) {
            throw GradleException("release signing env vars not set: ${missingReleaseSigningEnv.joinToString(", ")}")
        }
    }
}

dependencies {
    implementation(project(":shared"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.sqldelight.android.driver)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.zxing.core)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(platform(libs.google.firebase.bom))
    implementation(libs.google.firebase.messaging)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.sqldelight.sqlite.driver)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
}
