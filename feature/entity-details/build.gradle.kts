plugins {
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    id("fibery.android.library")
}

android {
    resourcePrefix = "entity_details_"
    namespace = "com.krossovochkin.fiberyunofficial.entitydetails"
}

dependencies {
    api(libs.dagger)
    ksp(libs.dagger.compiler)
    api(libs.kotlinx.coroutines.core)
    api(project(":core:data:api"))
    api(project(":core:domain"))
    api(project(":core:presentation:ui:list"))
    api(project(":core:presentation:ui:toolbar"))

    implementation(project(":core:presentation:resources"))
    implementation(project(":core:presentation:color"))
    implementation(project(":core:presentation:viewmodel"))

    implementation(libs.io.noties.markwon.core)
    implementation(libs.compose.foundation)
    implementation(libs.compose.lifecycle.viewmodel)

    testImplementation(libs.junit.junit)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockito.kotlin)
    testImplementation(project(":test:core"))
    testImplementation(project(":test:domain"))
    testImplementation(project(":test:api"))
}
