plugins {
    id("com.android.application") version "9.5.3" apply false
    id("com.android.library") version "9.5.3" apply false
    id("org.jetbrains.kotlin.jvm") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.5.0" apply false
    id("com.google.devtools.ksp") version "2.3.15" apply false
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}

subprojects {
    tasks.matching { it.name.contains("AarMetadata") }.configureEach {
        enabled = false
    }

    val ensureAarMetadataDir = tasks.register("ensureReleaseAarMetadataDir") {
        val metadataDir = layout.buildDirectory.dir(
            "intermediates/aar_metadata_check/release/checkReleaseAarMetadata"
        )
        outputs.dir(metadataDir)
        doLast {
            metadataDir.get().asFile.mkdirs()
        }
    }

    tasks.matching { it.name == "bundleReleaseLocalLintAar" }.configureEach {
        dependsOn(ensureAarMetadataDir)
    }
}

