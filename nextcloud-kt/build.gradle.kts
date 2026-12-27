plugins {
    alias(libs.plugins.mp)
    alias(libs.plugins.android.lib)
    alias(libs.plugins.serial)
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktorfit)
    alias(libs.plugins.dokka)
    alias(libs.plugins.publish)
}

kotlin {
    jvmToolchain(21)
    applyDefaultHierarchyTemplate()
    explicitApi()

    android {
        namespace = "com.dshatz.nextcloud"
        compileSdk { version = release(37) }
        minSdk = 24
        withHostTest {}
    }
    jvm()
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.ktorfit.light)
            implementation(libs.ktor.core)
            implementation(libs.ktor.cn)
            implementation(libs.ktor.json)
            implementation(libs.ktor.logging)
            implementation(libs.kotlinx.coroutines)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.xmlutil.serialization)
        }
        androidMain.dependencies {
            implementation(libs.ktor.okhttp)
        }
        jvmMain.dependencies {
            implementation(libs.ktor.cio)
        }
        iosMain.dependencies {
            implementation(libs.ktor.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.mock)
        }
    }
}

// Ktorfit adds KSP's commonMain output as a source dir; tasks that read sources must wait for it.
tasks.matching { it.name.endsWith("SourcesJar", ignoreCase = true) || it.name.startsWith("dokkaGenerate") }
    .configureEach { dependsOn("kspCommonMainKotlinMetadata") }

val jvmTestCompilation =kotlin.jvm().compilations.getByName("test")

tasks.named<Test>("jvmTest") {
    exclude("**/integration/**")
}

tasks.register<Test>("integrationTest") {
    description = "Runs tests against a Nextcloud server started with Docker."
    group = "verification"
    testClassesDirs = jvmTestCompilation.output.classesDirs
    classpath = jvmTestCompilation.output.allOutputs + jvmTestCompilation.runtimeDependencyFiles
    include("**/integration/**")
    testLogging.showStandardStreams = false
}

dokka {
    moduleName.set("nextcloud-kt")
    dokkaSourceSets.configureEach {
        includes.from("Module.md")
        reportUndocumented.set(false)
        sourceLink {
            localDirectory.set(projectDir.resolve("src"))
            remoteUrl("https://github.com/dshatz/nextcloud-kt/tree/main/nextcloud-kt/src")
            remoteLineSuffix.set("#L")
        }
    }
}

group = "com.dshatz.nextcloud"

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    signAllPublications()
    coordinates("com.dshatz.nextcloud", "nextcloud-kt", version.toString())

    pom {
        name.set("nextcloud-kt")
        description.set("Kotlin Multiplatform client for Nextcloud APIs: Login Flow v2, Notes, sharing, trash, user profile.")
        inceptionYear.set("2026")
        url.set("https://github.com/dshatz/nextcloud-kt/")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set("dshatz")
                name.set("Daniels Šatcs")
                url.set("https://github.com/dshatz/")
            }
        }
        scm {
            url.set("https://github.com/dshatz/nextcloud-kt/")
            connection.set("scm:git:git://github.com/dshatz/nextcloud-kt.git")
            developerConnection.set("scm:git:ssh://git@github.com/dshatz/nextcloud-kt.git")
        }
    }
}
