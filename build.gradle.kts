plugins {
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
}

buildscript {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        classpath(libs.gradle.plugin.android)
        classpath(libs.gradle.plugin.kotlin)
        classpath(libs.gradle.plugin.ksp)
        classpath(libs.gradle.plugin.kotlin.serialization)
        classpath(libs.gradle.plugin.compose.compiler)
        classpath(libs.gradle.navigation.safe.args)
        classpath(libs.gradle.hilt)
        classpath(libs.gradle.plugin.detekt)
        classpath(libs.kover)
    }
}

dependencies {
    "detektPlugins"(libs.detekt.formatting)
}

// Coverage of unit tests of all modules (JVM and Robolectric), merged into one report:
//   ./gradlew :koverHtmlReportMain :koverXmlReportMain
// Instrumented (on-device) tests are not measured, they validate e2e.
// Kover is applied to every module by the fibery.android.* convention plugins, merge them here
subprojects {
    val measured = this
    plugins.withId("org.jetbrains.kotlinx.kover") {
        rootProject.dependencies.add("kover", measured)
    }
}

kover {
    currentProject {
        createVariant("main") {
            add("debug", optional = true)
            add("jvm", optional = true)
        }
    }
    reports {
        filters {
            excludes {
                classes(
                    "*.R",
                    "*.R\$*",
                    "*.BuildConfig",
                    "*ComposableSingletons*",
                    "*\$\$serializer",
                    "*\$Creator",
                    "*_Factory",
                    "*_Factory\$*",
                    "*_HiltModules*",
                    "*_MembersInjector",
                    "*_AssistedFactory*",
                    "*Hilt_*",
                    "*_GeneratedInjector",
                    "*_HiltComponents*",
                    "*_Provide*Factory",
                    "hilt_aggregated_deps.*",
                    "dagger.hilt.internal.aggregatedroot.codegen.*"
                )
            }
        }
    }
}

tasks.register<io.gitlab.arturbosch.detekt.Detekt>("detektAll") {
    allRules = true
    parallel = true
    setSource(files(projectDir))
    include("**/*.kt")
    include("**/*.kts")
    exclude("**/resources/**")
    exclude("**/build/**")
    buildUponDefaultConfig = true
    config.from(files("$rootDir/quality/detekt.yml"))
    autoCorrect = true
    reports {
        html.required.set(false)
        xml.required.set(false)
        txt.required.set(false)
    }
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
