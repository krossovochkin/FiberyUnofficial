plugins {
    id("fibery.android.application")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

// Inside the suite block project(...) is not a dependency, so they are created here
val composeBom = dependencies.platform(libs.compose.bom)
val screenshotProjects = listOf(
    ":core:domain",
    ":feature:app-list",
    ":feature:entity-type-list",
    ":feature:entity-list",
    ":feature:file-list",
    ":feature:login",
    ":feature:picker-entity",
    ":feature:comment-list",
    ":feature:entity-create",
    ":feature:entity-details",
    ":feature:picker-filter",
    ":feature:picker-multi-select",
    ":feature:picker-single-select",
    ":feature:picker-sort",
    ":core:presentation:resources",
    ":core:presentation:ui:list",
    ":core:presentation:ui:toolbar",
    ":test:domain"
).map { dependencies.project(mapOf("path" to it)) }

android {
    namespace = "com.krossovochkin.fiberyunofficial"
    testBuildType = "debug"

    defaultConfig {
        applicationId = "com.krossovochkin.fiberyunofficial"
        testInstrumentationRunner = "com.krossovochkin.fiberyunofficial.FiberyTestRunner"
        testInstrumentationRunnerArguments["clearPackageData"] = "true"
    }

    signingConfigs {
        register("release") {
            storeFile = file("$rootDir/release-keystore-fibery-unofficial.jks")
            storePassword = System.getenv()["RELEASE_STORE_PASSWORD"]
            keyAlias = System.getenv()["RELEASE_KEY_ALIAS"]
            keyPassword = System.getenv()["RELEASE_KEY_PASSWORD"]
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    kotlin {
        jvmToolchain(21)
    }

    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.androidx.compose.runtime.get()
    }

    testOptions {
        execution = "ANDROIDX_TEST_ORCHESTRATOR"

        unitTests {
            // Robolectric needs merged resources and manifest to render composables
            isIncludeAndroidResources = true
        }

        // Reference images are in src/screenshotTestDefaultDebug/reference. They have to be made
        // on CI (see .github/workflows/screenshots.yml): rendering differs between machines.
        screenshotTests.create("screenshotTest") {
            engineVersion = libs.versions.screenshot.get()
            targetVariants.add("debug")

            dependencies {
                implementation(composeBom)
                implementation(libs.compose.material3)
                implementation(libs.io.noties.markwon.core)
                implementation(libs.compose.ui.tooling.preview)
                implementation(libs.compose.ui.tooling)
                implementation(libs.screenshot.validation.api)
                screenshotProjects.forEach { implementation(it) }
            }
        }

        managedDevices {
            localDevices {
                create("pixel2api30") {
                    device = "Pixel 2"
                    apiLevel = 30
                    systemImageSource = "aosp-atd"
                }
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/versions/9/previous-compilation-data.bin"
        }
    }
}

dependencies {
    implementation(project(":core:data:api"))
    implementation(project(":core:data:auth"))
    implementation(project(":core:data:serialization"))
    implementation(project(":core:domain"))
    implementation(project(":core:presentation:ui:toolbar"))

    implementation(project(":feature:login"))
    implementation(project(":feature:app-list"))
    implementation(project(":feature:entity-type-list"))
    implementation(project(":feature:entity-list"))
    implementation(project(":feature:entity-details"))
    implementation(project(":feature:entity-create"))
    implementation(project(":feature:entity-create-domain"))
    implementation(project(":feature:picker-entity"))
    implementation(project(":feature:picker-single-select"))
    implementation(project(":feature:picker-multi-select"))
    implementation(project(":feature:picker-filter"))
    implementation(project(":feature:picker-sort"))
    implementation(project(":feature:file-list"))
    implementation(project(":feature:comment-list"))

    implementation(libs.io.noties.markwon.core)
    implementation(libs.paging.compose)
    implementation(libs.dagger)
    ksp(libs.dagger.compiler)
    implementation(libs.converter.kotlinx.serialization)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.navigation3.ui)
    implementation(libs.navigation3.runtime)
    implementation(libs.lifecycle.viewmodel.navigation3)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.foundation)
    implementation(libs.compose.activity)
    implementation(libs.compose.lifecycle.runtime)
    implementation(libs.compose.lifecycle.viewmodel)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.core.ktx)

    implementation(libs.core.splashscreen)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.android.compiler)
    androidTestUtil(libs.androidx.test.orchestrator)

    testImplementation(libs.junit.junit)
    testImplementation(libs.truth)
    testImplementation(libs.mockito.kotlin)
    testImplementation(project(":test:core"))
    testImplementation(project(":test:domain"))
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    // declares the activity that createComposeRule starts
    debugImplementation(libs.compose.ui.test.manifest)
}

// Composable tests on Robolectric run as a separate CI job (see .github/workflows/main.yml).
// -PcomposableTests=only runs just them, -PcomposableTests=exclude runs everything else.
val composableTestsPattern = "com.krossovochkin.fiberyunofficial.screens.*"
tasks.withType<Test>().configureEach {
    when (providers.gradleProperty("composableTests").orNull) {
        "only" -> filter.includeTestsMatching(composableTestsPattern)
        "exclude" -> filter.excludeTestsMatching(composableTestsPattern)
    }
}

// Generated screenshot task names are long and include variant names, so these are stable aliases
tasks.register("updateScreenshots") {
    group = "verification"
    description = "Makes reference images of screenshot tests"
    dependsOn(
        tasks.matching { it.name.startsWith("update") && it.name.endsWith("ScreenshotTestDefaultTestSuite") }
    )
}

tasks.register("verifyScreenshots") {
    group = "verification"
    description = "Compares screenshot tests with reference images"
    dependsOn(
        tasks.matching { it.name.startsWith("test") && it.name.endsWith("ScreenshotTestDefaultTestSuite") }
    )
}
