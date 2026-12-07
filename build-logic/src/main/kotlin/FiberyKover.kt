import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

fun Project.configureKover() {
    extensions.configure<KoverProjectExtension> {
        currentProject {
            // the same variant name in all projects is what makes the merged report in the root work
            createVariant("main") {
                add("debug")
            }
        }
    }
}
