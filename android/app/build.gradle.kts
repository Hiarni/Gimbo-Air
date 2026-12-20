plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    // README-Screenshots, nur in Unit-Tests
    id("app.cash.paparazzi")
}

android {
    namespace = "dev.hiarni.gimbo.air"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "dev.hiarni.gimbo.air"
        minSdk = 26
        targetSdk = 35
        versionName = "1.3.4"
        // Aus der Version berechnet (0.4.7 -> 407): Android installiert nur höhere Nummern
        versionCode = versionName!!.split('.').map(String::toInt).let { (a, b, c) -> a * 10000 + b * 100 + c }
    }

    // Schlüssel nicht im Repo (lokal ~/.gradle/gradle.properties, bei GitHub als Secret); ohne ihn baut Gradle mit dem Debug-Schlüssel
    val gimboKey = providers.gradleProperty("gimboStoreFile").orNull
    signingConfigs {
        if (gimboKey != null) create("gimbo") {
            storeFile = file(gimboKey)
            storePassword = providers.gradleProperty("gimboStorePassword").get()
            keyAlias = "gimbo"
            keyPassword = storePassword
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.findByName("gimbo") ?: signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("gimbo") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        fatal += setOf("NewApi", "InlinedApi")
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

// Changelog in die App, damit jede Version offline lesbar bleibt (auf GitHub bleibt nur das neueste Release).
// AGP 9 verbietet Provider in sourceSets, darum über die Variant-API.
abstract class ChangelogAssets : DefaultTask() {
    @get:InputFile abstract val de: RegularFileProperty
    @get:InputFile abstract val en: RegularFileProperty
    @get:OutputDirectory abstract val out: DirectoryProperty

    @TaskAction fun copy() {
        val dir = out.get().asFile
        de.get().asFile.copyTo(dir.resolve("changelog.de.md"), overwrite = true)
        en.get().asFile.copyTo(dir.resolve("changelog.en.md"), overwrite = true)
    }
}
val changelog = tasks.register<ChangelogAssets>("changelog") {
    de.set(rootProject.layout.projectDirectory.file("../CHANGELOG.md"))
    en.set(rootProject.layout.projectDirectory.file("../CHANGELOG.en.md"))
}
androidComponents.onVariants { it.sources.assets?.addGeneratedSourceDirectory(changelog, ChangelogAssets::out) }

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20261213") // org.json gibt es auf dem Handy, in Unit-Tests nur als Attrappe
}

androidComponents {
    beforeVariants(selector().withBuildType("release")) { it.hostTests[com.android.build.api.variant.HostTestBuilder.UNIT_TEST_TYPE]?.enable = false }
}
// Das Zusammensetzen der README-Bilder braucht java.awt aus dem JDK, das Android sonst beim Kompilieren ausblendet
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    if (name.endsWith("UnitTestKotlin")) compilerOptions.noJdk.set(false)
}
tasks.withType<Test>().configureEach {
    file("src/test/snapshots").mkdirs()
    systemProperty("gimbo.docs", rootProject.layout.projectDirectory.dir("../docs").asFile.path)
    // Ende-zu-Ende gegen den PC (LiveTest): -Pgimbo.pc=<Adresse> -Pgimbo.pcdir=<Air-Ordner des PCs>
    listOf("gimbo.pc", "gimbo.pcdir", "gimbo.camdir", "gimbo.bench", "gimbo.rtt", "gimbo.quick").forEach { k -> project.findProperty(k)?.let { systemProperty(k, it.toString()) } }
    jvmArgs("-Dfile.encoding=UTF-8")
    outputs.upToDateWhen { false }
    testLogging { events("failed", "skipped"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
