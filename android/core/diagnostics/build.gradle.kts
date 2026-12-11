plugins {
    alias(libs.plugins.scydebox.android.library)
    alias(libs.plugins.scydebox.android.compose)
}

android { namespace = "scydebox.core.diagnostics" }

dependencies {
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.metrics.performance)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
}
