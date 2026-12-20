plugins {
    id("com.android.test")
}

val catalog = project.extensions.getByType<VersionCatalogsExtension>().named("libs")

android {
    // must differ from the tested app package (its id + ".smoke"), else INSTALL_FAILED_VERSION_DOWNGRADE
    namespace = "com.krossovochkin.fiberyunofficial.uitest"
    compileSdk {
        version = release(catalog.findVersion("android-compile-sdk").get().requiredVersion.toInt()) {
            minorApiLevel = catalog.findVersion("android-compile-sdk-minor").get().requiredVersion.toInt()
        }
    }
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
                create("pixel2api34") {
                    device = "Pixel 2"
                    apiLevel = 34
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

// Only the APK of :app is needed to test it, not the dependencies of :app.
// Resolving them as well fails on dependencies that get their versions from a BOM of :app.
configurations.configureEach {
    if (name.endsWith("TestedApks")) {
        isTransitive = false
    }
}

// The check demands shrinking of the test project when the tested app is shrunk. It is meant for tests
// that call classes of the app, these tests only use its UI.
tasks.matching { it.name.startsWith("checkTestedAppObfuscation") }.configureEach {
    enabled = false
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.uiautomator)
}
