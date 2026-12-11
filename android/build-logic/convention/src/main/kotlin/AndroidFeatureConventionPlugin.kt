import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** A feature module: Android library + Compose + the design system. */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("scydebox.android.library")
        pluginManager.apply("scydebox.android.compose")
        dependencies {
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:model"))
        }
    }
}
