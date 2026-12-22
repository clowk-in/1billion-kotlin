import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("com.android.library")
    id("maven-publish")
}

android {
    namespace = "clowk.onebillion.push"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    testOptions.unitTests.isIncludeAndroidResources = true

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

// Kotlin 2.0, so that an app with an older Kotlin, as many Tauri apps have, can read this library.
kotlin {
    explicitApi()
    coreLibrariesVersion = "2.0.21"

    compilerOptions {
        jvmTarget = JvmTarget.JVM_1_8
        languageVersion = KotlinVersion.KOTLIN_2_0
        apiVersion = KotlinVersion.KOTLIN_2_0
    }
}

dependencies {
    implementation("androidx.activity:activity:1.10.1")
    implementation("androidx.core:core:1.13.1")
    implementation("androidx.startup:startup-runtime:1.2.0")
    implementation("com.google.firebase:firebase-messaging:25.1.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
}

publishing {
    // The branch gh-pages, which GitHub Pages serves: publish.yml gives its folder.
    repositories {
        maven {
            name = "Pages"
            url = uri(providers.gradleProperty("pages").getOrElse(layout.buildDirectory.dir("pages").get().asFile.path))
        }
    }

    publications.register<MavenPublication>("release") {
        groupId = "in.clowk"
        artifactId = "onebillion-push"
        version = providers.gradleProperty("VERSION_NAME").get()

        afterEvaluate { from(components["release"]) }

        pom {
            name = "1billion push"
            description = "Push notifications on Android with 1billion: permission, device token, pushes and taps"
            url = "https://github.com/clowk-in/1billion-kotlin"

            licenses {
                license {
                    name = "MIT"
                    url = "https://github.com/clowk-in/1billion-kotlin/blob/main/LICENSE"
                }
            }
        }
    }
}
