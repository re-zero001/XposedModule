@file:Suppress("UnstableApiUsage")

import com.android.build.gradle.tasks.PackageAndroidArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.lsplugin.resopt)
    alias(libs.plugins.lsplugin.cmaker)
    alias(libs.plugins.lsparanoid)
}

lsparanoid {
    seed = 10721
    classFilter = { true }
    includeDependencies = false
    variantFilter = { variant ->
        variant.buildType != "debug"
    }
}

android {
    namespace = "org.irena.xposedmodule"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "org.irena.xposedmodule"
        minSdk = 27
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        setProperty("archivesBaseName", "xposedmodule")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            vcsInfo.include = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    // https://stackoverflow.com/a/77745844
    tasks.withType<PackageAndroidArtifact> {
        doFirst { appMetadata.asFile.orNull?.writeText("") }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        resources {
            merges += "META-INF/xposed/*"
            excludes += "**"
        }
    }

    androidResources {
        additionalParameters += arrayOf("--allow-reserved-package-id", "--package-id", "0x64")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.addAll(
            "-Xno-param-assertions",
            "-Xno-call-assertions",
            "-Xno-receiver-assertions"
        )
    }
}

dependencies {
    compileOnlyApi(project(":libxposed:api"))
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.documentfile)
    implementation(libs.ezxhelper.core)
    implementation(libs.ezxhelper.xposed.api)
}

afterEvaluate {
    tasks.register<Copy>("copyApkToReleaseDir") {
        dependsOn("assembleRelease")
        val releaseDir = File("${project.rootDir}/release")
        releaseDir.mkdirs()
        from(layout.buildDirectory.dir("outputs/apk/release")) {
            include("*.apk")
        }
        from(layout.buildDirectory.dir("outputs/apk/debug")) {
            include("*.apk")
        }
        into(releaseDir)
    }
    tasks.named("assembleRelease").configure {
        finalizedBy("copyApkToReleaseDir")
    }
    tasks.named("build") {
        dependsOn("copyApkToReleaseDir")
    }
}
