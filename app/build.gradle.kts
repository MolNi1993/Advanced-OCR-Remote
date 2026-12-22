import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("io.github.takahirom.roborazzi")
}

fun properties(path: String): Properties? =
    rootProject.file(path).takeIf { it.isFile }?.let { f -> Properties().apply { f.inputStream().use { load(it.reader()) } } }

// Zwei wahlweise vorhandene, nur lokale Dateien (siehe .gitignore):
//  - private-flavor.properties ergänzt eine eigene Ausgabe der App mit anderem Namen,
//  - signing/signing.properties nennt die Schlüssel. Ohne sie bleibt das Release unsigniert.
val localFlavor = properties("private-flavor.properties")
val signing = properties("signing/signing.properties")

android {
    namespace = "app.advancedocrremote"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.advancedocrremote"
        minSdk = 26
        // 36: Zugriff aufs Heimnetz ohne eigene Berechtigung. Ab 37 ist ACCESS_LOCAL_NETWORK nötig.
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        listOfNotNull("github", localFlavor?.getProperty("flavorName")).forEach { name ->
            val store = signing?.getProperty("$name.storeFile") ?: return@forEach
            create(name) {
                storeFile = rootProject.file("signing/$store")
                storePassword = signing.getProperty("$name.storePassword")
                keyAlias = signing.getProperty("$name.keyAlias")
                keyPassword = signing.getProperty("$name.keyPassword")
            }
        }
    }
    flavorDimensions += "edition"
    productFlavors {
        fun edition(name: String, p: Properties) = create(name) {
            fun value(key: String, default: String) = p.getProperty(key, default)
            dimension = "edition"
            p.getProperty("applicationId")?.let { applicationId = it }
            resValue("string", "app_name", value("appName", "Advanced OCR Remote"))
            buildConfigField("String", "PC_APP_URL", "\"${value("pcAppUrl", "https://github.com/MolNi1993/Advanced-OCR/releases/latest")}\"")
            buildConfigField("String", "SOURCE_URL", "\"${value("sourceUrl", "https://github.com/MolNi1993/Advanced-OCR-Remote")}\"")
            buildConfigField("String", "SAVE_FOLDER", "\"${value("saveFolder", "Advanced OCR")}\"")
            buildConfigField("String", "DEFAULT_LANGUAGE", "\"${value("defaultLanguage", "en")}\"")
            buildConfigField("boolean", "ASK_LANGUAGE", value("askLanguage", "true"))
            manifestPlaceholders["pairScheme"] = value("pairScheme", "advancedocr-remote")
            signingConfig = signingConfigs.findByName(name)
        }
        edition("github", Properties())
        localFlavor?.let { edition(it.getProperty("flavorName"), it) }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true; resValues = true }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { it.maxHeapSize = "2g"; it.testLogging { showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
        }
    }
    packaging { resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "DebugProbesKt.bin", "kotlin-tooling-metadata.json") }
    androidResources { localeFilters += listOf("en", "de", "zh", "hi", "es", "fr", "ar", "bn", "pt", "ru", "ur") }
    bundle { language { enableSplit = false } }        // die Sprache wird in der App gewählt
    dependenciesInfo { includeInApk = false; includeInBundle = false }
    lint { disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "MissingTranslation") }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.12.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.android.gms:play-services-mlkit-document-scanner:16.0.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation(bom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.59.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.59.0")
}
