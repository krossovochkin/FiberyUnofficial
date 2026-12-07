import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension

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
val measuredProjects = subprojects.filter { it.buildFile.exists() }

measuredProjects.forEach { measured ->
    measured.pluginManager.apply("org.jetbrains.kotlinx.kover")
    measured.extensions.configure<KoverProjectExtension> {
        currentProject {
            // the same variant name in all projects is what makes the merged report work
            createVariant("main") {
                add("debug", optional = true)
                add("jvm", optional = true)
            }
        }
    }
    dependencies.add("kover", measured)
}

// In the composable tests job only app tests are needed: skip tests of all other modules,
// the merged report task depends on them.
if (providers.gradleProperty("composableTests").orNull == "only") {
    measuredProjects.filter { it.path != ":app" }.forEach { measured ->
        measured.tasks.withType<Test>().configureEach { enabled = false }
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
