plugins {
    id("com.android.application")
    kotlin("android")
}

val gdxVersion = "1.14.2"
val natives by configurations.creating

android {
    namespace = "com.ripplegrove.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ripplegrove.livingrings"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
        }
    }

    val signingDirCandidates = listOf(
        rootProject.file("keystore"),
        File(System.getProperty("user.home"), "Library/Mobile Documents/com~apple~CloudDocs/Ripple Grove/Android Signing")
    )
    val activeSigningDir = signingDirCandidates.firstOrNull {
        File(it, "recovery.json").isFile && File(it, "RippleGrove-upload.keystore").isFile
    }

    signingConfigs {
        if (activeSigningDir != null) {
            create("upload") {
                val recoveryText = File(activeSigningDir, "recovery.json").readText()
                fun extractJsonString(key: String): String =
                    Regex("\"$key\"\\s*:\\s*\"([^\"]+)\"").find(recoveryText)?.groupValues?.get(1)
                        ?: error("Missing $key in recovery.json")

                storeFile = File(activeSigningDir, extractJsonString("keystoreFile"))
                storePassword = extractJsonString("storePassword")
                keyAlias = extractJsonString("alias")
                keyPassword = extractJsonString("keyPassword")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
        }
        create("internalTest") {
            initWith(getByName("debug"))
            matchingFallbacks += listOf("debug")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("upload")
        }
    }

    // Never produce a release signed with the development key or an unsigned release.
    tasks.matching {
        it.name in setOf("preReleaseBuild", "packageRelease", "packageReleaseBundle", "signReleaseBundle")
    }.configureEach {
        doFirst {
            check(activeSigningDir != null) {
                "Release requires RippleGrove-upload.keystore and recovery.json in keystore/ or the iCloud Android Signing directory."
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    packaging {
        jniLibs {
            // Mandatory for 16 KB memory page size compatibility on Android 15+ / API 36
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets {
        getByName("main") {
            assets.srcDirs("assets")
            jniLibs.srcDirs("libs")
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx:$gdxVersion")
    implementation("com.badlogicgames.gdx:gdx-backend-android:$gdxVersion")

    natives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-armeabi-v7a")
    natives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-arm64-v8a")
    natives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-x86")
    natives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-x86_64")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    testImplementation("junit:junit:4.13.2")
}

val copyAndroidNatives by tasks.registering {
    doLast {
        natives.files.forEach { jar ->
            val outputDir = when {
                jar.name.endsWith("natives-arm64-v8a.jar") -> file("libs/arm64-v8a")
                jar.name.endsWith("natives-armeabi-v7a.jar") -> file("libs/armeabi-v7a")
                jar.name.endsWith("natives-x86_64.jar") -> file("libs/x86_64")
                jar.name.endsWith("natives-x86.jar") -> file("libs/x86")
                else -> null
            }
            if (outputDir != null) {
                outputDir.mkdirs()
                copy {
                    from(zipTree(jar))
                    into(outputDir)
                    include("*.so")
                }
            }
        }
    }
}

tasks.matching { it.name.contains("merge") && it.name.contains("JniLibFolders") }.configureEach {
    dependsOn(copyAndroidNatives)
}
tasks.named("preBuild") {
    dependsOn(copyAndroidNatives)
}
