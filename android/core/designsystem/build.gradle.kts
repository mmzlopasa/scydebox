plugins {
    alias(libs.plugins.scydebox.android.library)
    alias(libs.plugins.scydebox.android.compose)
}

android { namespace = "scydebox.core.designsystem" }

dependencies {
    implementation(libs.androidx.core.ktx)
}
