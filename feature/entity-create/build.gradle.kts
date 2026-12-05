plugins {
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    id("fibery.android.library")
}

android {
    resourcePrefix = "entity_create_"
    namespace = "com.krossovochkin.fiberyunofficial.entitycreate"
}

dependencies {
    api(libs.dagger)
    ksp(libs.dagger.compiler)
    api(libs.kotlinx.coroutines.core)
    api(project(":core:domain"))
    api(project(":core:presentation:ui:toolbar"))
    api(project(":feature:entity-create-domain"))

    implementation(project(":core:presentation:resources"))

    implementation(libs.compose.foundation)
    implementation(libs.compose.lifecycle.viewmodel)

    testImplementation(libs.junit.junit)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockito.kotlin)
    testImplementation(project(":test:core"))
    testImplementation(project(":test:domain"))
}
