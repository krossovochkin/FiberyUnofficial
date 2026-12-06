plugins {
    id("fibery.android.library")
}

android {
    namespace = "com.krossovochkin.fiberyunofficial.ui.paging"
}

dependencies {
    api(libs.paging.runtime.ktx)
    api(project(":core:presentation:ui:list"))

    testImplementation(libs.junit.junit)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.paging.testing)
    testImplementation(project(":test:core"))
}
