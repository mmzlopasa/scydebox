import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

internal object Sdk {
    // Compose 1.13 needs compileSdk 37.1+ (ADR-0005). targetSdk stays 36 per PLAN.md.
    const val COMPILE = 37
    const val COMPILE_MINOR = 2
    const val TARGET = 36
    const val MIN = 30
}

/** Shared Android settings for application and library modules. */
internal fun Project.configureAndroidCommon(ext: CommonExtension) {
    ext.compileSdk {
        version = release(Sdk.COMPILE) { minorApiLevel = Sdk.COMPILE_MINOR }
    }
    ext.defaultConfig.minSdk = Sdk.MIN
    ext.compileOptions.sourceCompatibility = JavaVersion.VERSION_17
    ext.compileOptions.targetCompatibility = JavaVersion.VERSION_17
    ext.lint.warningsAsErrors = false
    ext.lint.abortOnError = true
    ext.lint.checkDependencies = false
    // Dependency freshness is Dependabot's job, not lint's.
    ext.lint.disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }
}
