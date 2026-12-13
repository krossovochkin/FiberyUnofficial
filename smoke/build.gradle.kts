plugins {
    id("com.android.test")
}

android {
    namespace = "com.krossovochkin.fiberyunofficial.smoke"
    compileSdk = libs.versions.android.compile.sdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.min.sdk.get().toInt()
        targetSdk = libs.versions.android.target.sdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // black box tests: they only use the UI of the installed :app, none of its classes
    targetProjectPath = ":app"

    buildTypes {
        create("smoke") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            // the libraries of :app have no "smoke" build type
            matchingFallbacks += "release"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    testOptions {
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
}

kotlin {
    jvmToolchain(21)
}

// only the variant that tests the release-like build of the app is needed
androidComponents {
    beforeVariants { variantBuilder ->
        variantBuilder.enable = variantBuilder.buildType == "smoke"
    }
}

// :app has dependencies without versions, they get them from the Compose BOM of :app.
// A platform of a project is not applied when its dependencies are resolved from another project,
// so the BOM is added to the configuration that resolves the tested app.
configurations.configureEach {
    if (name.endsWith("TestedApks")) {
        // inside this block "dependencies" is the dependency set of the configuration, so use the project's
        project.dependencies.add(name, project.dependencies.platform(libs.compose.bom))
    }
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.uiautomator)
}
