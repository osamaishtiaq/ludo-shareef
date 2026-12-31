import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    js {
        outputModuleName.set("ludo-core")
        nodejs {
            // The simulation plays hundreds of games; Mocha's default limit is 2 seconds.
            testTask { useMocha { timeout = "60s" } }
        }
        useEsModules()
        binaries.library()
    }
    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

// Java has no sources here, but Gradle checks that both compilers agree on a target.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

/** Puts the browser build of the engine where `web/` imports it from. */
tasks.register<Sync>("syncWebEngine") {
    from(tasks.named("jsNodeProductionLibraryDistribution"))
    include("*.mjs")
    into(rootProject.layout.projectDirectory.dir("web/engine"))
}
