import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.scydebox.android.compose)
    alias(libs.plugins.scydebox.android.hilt)
}

// versionCode = commit count on main (PLAN.md §3.2); CI passes it, local builds use 1.
val ciVersionCode = providers.gradleProperty("scydebox.versionCode").map(String::toInt).orElse(1)
val ciVersionName = providers.gradleProperty("scydebox.versionName").orElse("0.0.0-dev")

// Release signing from GitHub Secrets (docs/RELEASING.md). Without them, release uses the debug key.
val keystorePath = providers.environmentVariable("SCYDEBOX_KEYSTORE_PATH")
val keystorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD")
val keyAliasEnv = providers.environmentVariable("ANDROID_KEY_ALIAS")
val keyPasswordEnv = providers.environmentVariable("ANDROID_KEY_PASSWORD")
val hasReleaseKey = keystorePath.isPresent && keystorePassword.isPresent && keyAliasEnv.isPresent && keyPasswordEnv.isPresent

extensions.configure<ApplicationExtension> {
    namespace = "scydebox.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        applicationId = "io.github.mmzlopasa.scydebox"
        minSdk = 30
        targetSdk = 36
        versionCode = ciVersionCode.get()
        versionName = ciVersionName.get()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = file(keystorePath.get())
                storePassword = keystorePassword.get()
                keyAlias = keyAliasEnv.get()
                keyPassword = keyPasswordEnv.get()
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }
    buildFeatures { buildConfig = true }
    lint {
        abortOnError = true
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:diagnostics"))
    implementation(project(":core:model"))
    implementation(project(":core:net"))
    implementation(project(":core:data"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.metrics.performance)
    testImplementation(libs.junit)
}
