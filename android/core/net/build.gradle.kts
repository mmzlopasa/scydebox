plugins {
    alias(libs.plugins.scydebox.android.library)
}

android { namespace = "scydebox.core.net" }

dependencies {
    api(project(":core:proto"))
    implementation(project(":core:model"))
}
