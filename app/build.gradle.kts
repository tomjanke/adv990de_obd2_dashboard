import org.gradle.testing.jacoco.plugins.JacocoPluginExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// Testabdeckung (nur auf Abruf, Ablauf in scripts/coverage.sh, Ergebnis in docs/qa/coverage.md): OHNE -PcoverageReport aendert sich am Build nichts —
// kein JaCoCo-Plugin, kein Agent, keine Instrumentierung, keine zusaetzlichen Artefakte (der Gate-Lauf und die Releases bleiben, wie sie waren).
val coverageEnabled = providers.gradleProperty("coverageReport").isPresent

android {
    namespace = "de.adv990de.obd2"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    val appVersionCode = 200
    val appVersionName = "1.60.0"

    fun prop(key: String) = (findProperty(key) ?: System.getenv(key))?.toString()

    // Ort des Keystores (B31): KEYSTORE_FILE (Property oder Umgebung, "~/" ist erlaubt) — empfohlen ausserhalb des
    // Projektbaums. Ohne die Angabe wie bisher keystore.jks im Projekt-Root.
    val configuredKeystore = prop("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
    val keystoreFile: File = configuredKeystore
        ?.let { File(if (it == "~" || it.startsWith("~/")) System.getProperty("user.home") + it.removePrefix("~") else it) }
        ?: rootProject.file("keystore.jks")

    signingConfigs {
        create("release") {
            storeFile     = keystoreFile
            storePassword = prop("KEYSTORE_PASSWORD")
            keyAlias      = prop("KEY_ALIAS")
            keyPassword   = prop("KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = "de.adv990de.obd2"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "de.adv990de.obd2.HiltTestRunner"
        // Testhilfe des ECU-Simulators (s. SimulatorFreeze): 0 = aus. Nur der Debug-Build liest -PsimFreezeAfterSeconds=N; ein Release-Build hat immer 0 (und ohnehin keinen Simulator).
        buildConfigField("int", "SIM_FREEZE_AFTER_SECONDS", "0")
    }

    buildTypes {
        debug {
            // Eigene applicationId: Debug- und Release-Build liegen dadurch parallel auf dem
            // Geraet, jeder mit eigenen Daten. Nur im Debug-Build erscheint der ECU-Simulator
            // in der Geraeteliste (siehe BluetoothDeviceScanner.bondedDevices).
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // Der Simulator friert N Sekunden nach der ersten Simulator-Verbindung des Prozesses ein (scripts/freeze_check.py); ohne die Property bleibt es 0 = aus.
            buildConfigField("int", "SIM_FREEZE_AFTER_SECONDS", (prop("simFreezeAfterSeconds")?.toIntOrNull()?.coerceAtLeast(0) ?: 0).toString())
            manifestPlaceholders["sentryDsn"] = prop("SENTRY_DSN") ?: ""
            manifestPlaceholders["buildEnvironment"] = "debug"
            // Nur mit -PcoverageReport (s. oben): Agent fuer die JVM-Tests und Instrumentierung fuer die Geraete-Tests.
            enableUnitTestCoverage = coverageEnabled
            enableAndroidTestCoverage = coverageEnabled
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // CI/dev builds without a keystore produce an unsigned APK rather than failing the build — but only when
            // NOTHING was configured. A KEYSTORE_FILE that points nowhere must not silently turn into an unsigned
            // release: with the signing config set, AGP's validateSigningRelease fails the release build loudly.
            signingConfig = if (configuredKeystore != null || keystoreFile.exists()) signingConfigs["release"] else null
            manifestPlaceholders["sentryDsn"] = prop("SENTRY_DSN") ?: ""
            manifestPlaceholders["buildEnvironment"] = "production"
        }
    }

    // Die Lizenztexte (docs/licenses) sind zugleich die Assets der Lizenzseite — eine Quelle fuer Repository und APK.
    sourceSets["main"].assets.directories.add(rootProject.file("docs/licenses").path)

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true; buildConfig = true }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            // Die JVM-Tests laufen unter de_DE, der Hauptsprache der App: Eine versteckte Abhaengigkeit von der
            // Maschinen-Locale (Dezimalpunkt statt -komma) faellt so sofort auf, statt nur auf einem deutschen
            // Rechner (B35). Tests, die eine Anzeigeformatierung pruefen, pinnen ihre Locale selbst
            // (`withDefaultLocale`) und pruefen beide.
            all {
                it.systemProperty("user.language", "de")
                it.systemProperty("user.country", "DE")
            }
        }
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/LICENSE.md",
                "META-INF/LICENSE-notice.md",
                "META-INF/NOTICE.md",
            )
        }
    }

    sourceSets {
        // Exposes the exported Room schema JSONs (app/schemas/…) as instrumentation-test
        // assets so androidx.room.testing.MigrationTestHelper can load them by version.
        getByName("androidTest") {
            assets.directories.add("schemas")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    // Room schema export — version history is tracked under app/schemas/
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.coroutines.android)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)
    implementation(libs.room.paging)
    // Die taegliche Wartungserinnerung (Logbuch, Phase B); der Worker erreicht Hilt ueber einen @EntryPoint, nicht ueber hilt-work.
    implementation(libs.work.runtime)
    implementation(libs.sentry.android.core)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.kotlin.test)
    // Shadows android.jar's org.json stub (see libs.versions.toml comment) so OpenMeteoApiTest
    // exercises real JSON parsing instead of silently-null stub methods.
    testImplementation(libs.json)
    // Real XmlPull parser for the GPX reader tests (Android provides kXML at run time; see libs.versions.toml).
    testImplementation(libs.kxml2)

    androidTestImplementation(libs.room.testing)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.mockk.android)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.espresso.core)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    constraints {
        // room-testing (androidTest-only) needs kotlinx-serialization-json 1.8.1 to deserialize
        // exported Room schema JSONs (MigrationTestHelper). androidx.lifecycle:lifecycle-viewmodel-
        // savedstate-android (main classpath, pulled in via compose/activity) depends on the older
        // kotlinx-serialization-core 1.7.3, and AGP's cross-variant "consistent resolution" then
        // forces that same 1.7.3 onto the androidTest classpath too — breaking Room's precompiled
        // SchemaBundle serializers (AbstractMethodError: GeneratedSerializer.typeParametersSerializers,
        // a method added in 1.7.x that Room's serializer classes, built against 1.8.1, implement but
        // an older loaded core interface does not declare). Forcing the newer, additive-only version
        // here resolves both classpaths to 1.8.1 consistently.
        implementation(libs.kotlinx.serialization.core)
    }
}

// Der gemeinsame Bericht aus JVM- und Geraete-Tests (nur mit -PcoverageReport, aufgerufen von scripts/coverage.sh). Gemessen wird der Debug-Build; der erzeugte Code (Hilt, Dagger,
// Room, R, BuildConfig) bleibt aussen vor, sonst verzerrt er die Zahl. Compose-Lambdas (ComposableSingletons) bleiben DRIN: ihre Rumpfe sind echter Quelltext der Bildschirme.
// Mit -PcoverageJvmOnly zaehlen nur die JVM-Tests (eine Untergrenze: die Oberflaeche laeuft fast nur ueber die Geraete-Tests).
if (coverageEnabled) {
    apply(plugin = "jacoco")
    extensions.configure<JacocoPluginExtension> { toolVersion = android.testCoverage.jacocoVersion }
    val jvmOnly = providers.gradleProperty("coverageJvmOnly").isPresent
    val generatedCode = listOf(
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        "**/*_Factory.class", "**/*_Factory$*.class", "**/*_MembersInjector.class", "**/Hilt_*.class",
        "**/*_HiltModules*", "**/*_HiltComponents*", "**/*_GeneratedInjector*", "**/*_ComponentTreeDeps*",
        "**/Dagger*.class", "hilt_aggregated_deps/**", "dagger/**",
        "**/*_Impl.class", "**/*_Impl$*.class",
    )
    tasks.register<JacocoReport>("coverageReport") {
        group = "verification"
        description = "Testabdeckung aus JVM- und Geraete-Tests (nur mit -PcoverageReport, s. scripts/coverage.sh)"
        classDirectories.setFrom(
            listOf(
                "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes",
                "intermediates/javac/debug/compileDebugJavaWithJavac/classes",
            ).map { dir -> fileTree(layout.buildDirectory.dir(dir)) { exclude(generatedCode) } },
        )
        sourceDirectories.setFrom(files("src/main/java"))
        executionData.setFrom(
            fileTree(layout.buildDirectory.dir("outputs/unit_test_code_coverage")) { include("**/*.exec") },
            if (jvmOnly) files() else fileTree(layout.buildDirectory.dir("outputs/code_coverage")) { include("**/*.ec") },
        )
        reports {
            xml.required.set(true)
            html.required.set(true)
            csv.required.set(false)
        }
        mustRunAfter("testDebugUnitTest", "connectedDebugAndroidTest")
    }
}
