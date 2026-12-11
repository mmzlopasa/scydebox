plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.wire)
}

kotlin { jvmToolchain(17) }

// The protocol lives only in /proto (CLAUDE.md rule 11). Code is generated at build time.
wire {
    sourcePath {
        srcDir(rootProject.layout.projectDirectory.dir("../proto"))
    }
    kotlin {}
}

dependencies {
    api(libs.wire.runtime)
    testImplementation(libs.junit)
}
