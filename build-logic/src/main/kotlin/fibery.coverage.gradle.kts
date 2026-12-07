// Root project: merged coverage report of unit tests of all modules (JVM and Robolectric).
// Modules register themselves, see configureKover(). Instrumented tests are not measured, they validate e2e.
plugins {
    id("org.jetbrains.kotlinx.kover")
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
