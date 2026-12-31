import com.android.build.api.variant.VariantOutputConfiguration

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room3)
}

kotlin {
    jvmToolchain(25)
    compilerOptions.freeCompilerArgs.apply {
        add("-Xreturn-value-checker=full")
        add("-Xname-based-destructuring=complete")
        add("-Xcompanion-blocks-and-extensions")
        add("-Xwarning-level=NOTHING_TO_INLINE:disabled")
        add("-opt-in=kotlin.contracts.ExperimentalContracts")
        add("-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi")
    }
}

android {
    namespace = "com.github.yuriybudiyev.sketches"

    buildToolsVersion = "37.0.0"

    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.github.yuriybudiyev.sketches.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 196
        versionName = "1.8.16"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("**")
            }
        }
        create("preview") {
            initWith(getByName("release"))
            signingConfig = getByName("debug").signingConfig
            applicationIdSuffix = ".preview"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    dependenciesInfo {
        includeInApk = true
        includeInBundle = true
    }

    packaging {
        resources {
            excludes.add("/META-INF/**")
        }
    }
}

dependencies {
    implementation(libs.bundles.kotlin)
    implementation(libs.bundles.androidx.annotation)
    implementation(libs.bundles.androidx.core)
    implementation(libs.bundles.androidx.arch.core)
    implementation(libs.bundles.androidx.collection)
    implementation(libs.bundles.androidx.concurrent)
    implementation(libs.bundles.androidx.lifecycle)
    implementation(libs.bundles.androidx.savedstate)
    implementation(libs.bundles.androidx.activity)
    implementation(libs.bundles.androidx.vectordrawable)
    implementation(libs.bundles.androidx.graphics)
    implementation(libs.bundles.androidx.compose)
    implementation(libs.bundles.androidx.navigation3)
    implementation(libs.bundles.androidx.navigationevent)
    implementation(libs.bundles.androidx.dynamicanimation)
    implementation(libs.bundles.androidx.window)
    implementation(libs.bundles.androidx.work)
    implementation(libs.bundles.androidx.media3)
    implementation(libs.bundles.androidx.room3)
    implementation(libs.bundles.androidx.tracing)
    implementation(libs.bundles.hilt)
    implementation(libs.bundles.coil)
    implementation(libs.accompanist.drawablepainter)
    implementation(libs.androidsvg)
    implementation(libs.guava)
    implementation(libs.okio)
    ksp(libs.kotlin.metadata.jvm)
    ksp(libs.bundles.hilt.compiler)
    ksp(libs.androidx.room3.compiler)
    debugImplementation(libs.bundles.androidx.compose.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    kspTest(libs.kotlin.metadata.jvm)
    kspTest(libs.bundles.hilt.compiler)
    testImplementation(libs.bundles.kotlin.test)
    testImplementation(libs.bundles.androidx.test)
    testImplementation(libs.hilt.test)
    kspAndroidTest(libs.kotlin.metadata.jvm)
    kspAndroidTest(libs.bundles.hilt.compiler)
    androidTestImplementation(libs.bundles.kotlin.test)
    androidTestImplementation(libs.bundles.androidx.test.instrumented)
    androidTestImplementation(libs.androidx.compose.ui.test.junit)
    androidTestImplementation(libs.hilt.test)
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        val output = variant.outputs.single { output ->
            output.outputType == VariantOutputConfiguration.OutputType.SINGLE
        }
        @Suppress("UnstableApiUsage")
        output.outputFileName = "${rootProject.name}-v${output.versionName.get()}.apk"
    }
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose_compiler")
    metricsDestination = layout.buildDirectory.dir("compose_compiler")
    stabilityConfigurationFiles =
        listOf(rootProject.layout.projectDirectory.file("compose_stability_config.conf"))
}

room3 {
    schemaDirectory(project.layout.projectDirectory.dir("schemas"))
}

tasks.named<Delete>("clean") {
    delete("release")
}
