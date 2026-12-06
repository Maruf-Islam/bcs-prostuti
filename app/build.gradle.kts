import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val versionProps = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}

android {
    namespace = "com.maruf.bcsprostuti"
    // Compose 1.13 needs API 37.1+; platform "android-37.2" (stable minor release).
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.maruf.bcsprostuti"
        minSdk = 26
        targetSdk = 37
        versionCode = versionProps.getProperty("versionCode").toInt()
        versionName = versionProps.getProperty("versionName")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric migration tests (MigrationTestHelper reads the exported schemas from the debug assets)
        unitTests.isIncludeAndroidResources = true
    }


}

room {
    schemaDirectory("$projectDir/schemas")
}

// Copies every .json/.csv under content/ plus CHANGELOG.md into the APK's assets, so the app ships with
// all content that exists at build time (imported idempotently on first launch after install).
// (Line comments on purpose: a slash-star inside a block comment opens a NESTED comment in Kotlin.)
abstract class BundleContentTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val contentDir: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val changelog: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val out = outputDir.get().asFile
        out.deleteRecursively()
        val src = contentDir.get().asFile
        src.walkTopDown()
            .filter { it.isFile && (it.extension == "json" || it.extension == "csv" || it.extension == "html") }
            .filterNot { it.relativeTo(src).path.startsWith("_") }
            // personal data stays out of the APK (it lives in the phone's database; shared builds stay clean)
            .filterNot { it.relativeTo(src).path.startsWith("mistakes") }
            .forEach { f -> f.copyTo(File(out, "content/" + f.relativeTo(src).path), overwrite = true) }
        changelog.get().asFile.copyTo(File(out, "CHANGELOG.md"), overwrite = true)
    }
}

val bundleContent = tasks.register<BundleContentTask>("bundleContent") {
    contentDir.set(rootProject.layout.projectDirectory.dir("content"))
    changelog.set(rootProject.layout.projectDirectory.file("CHANGELOG.md"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(bundleContent, BundleContentTask::outputDir)
        // Room schemas for the Robolectric MigrationTest (unit tests only see the variant's merged assets); debug only
        if (variant.buildType == "debug") variant.sources.assets?.addStaticSourceDirectory("$projectDir/schemas")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.work.runtime.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.room.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
