import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.sql.delight)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_1_8)
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach {
        it.binaries.framework {
            baseName = "shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.bundles.ktor.client)
            api(libs.kotlinx.serializer)

            implementation(projects.domain)
            implementation(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.ksoup)
            implementation(libs.sql.delight)
            implementation(libs.sql.delight.coroutines)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.android)
            implementation(libs.kotlinx.coroutines.play.services)
            implementation(libs.ml.kit.translate)
            implementation(libs.sql.delight.android)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sql.delight.darwin)
        }
        commonTest.dependencies {
            implementation(libs.koin.test)
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation(libs.sql.delight.sqlite)
        }
    }
}

android {
    namespace = "com.team23.neuracrsrecipes"
    compileSdk = 37
    defaultConfig {
        minSdk = 23
    }
}


sqldelight {
    databases {
        create("AppDatabase") {
            packageName.set("data")
            version = 4
        }
    }
}
