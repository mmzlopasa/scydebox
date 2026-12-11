plugins {
    alias(libs.plugins.scydebox.android.library)
}

android { namespace = "scydebox.core.data" }

dependencies {
    implementation(project(":core:model"))
}
