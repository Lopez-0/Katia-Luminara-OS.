plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Code on the Go can compile the JNI library with its on-device NDK add-on.
// If that add-on has already produced libkatia_native.so, package the prebuilt
// library and skip Gradle's externalNativeBuild. Desktop builds retain the
// original CMake/NDK path when the prebuilt library is absent.
val prebuiltNativeLibrary = file("src/main/jniLibs/arm64-v8a/libkatia_native.so")
val usePrebuiltNativeLibrary = prebuiltNativeLibrary.exists()

android {
    namespace = "com.katialuminara.os"
    compileSdk = 35
    if (!usePrebuiltNativeLibrary) {
        ndkVersion = "27.2.12479018"
    }

    defaultConfig {
        applicationId = "com.katialuminara.os"
        minSdk = 26
        targetSdk = 28
        versionCode = 4
        versionName = "0.3.2-offline-alpha"
        ndk { abiFilters += "arm64-v8a" }
        if (!usePrebuiltNativeLibrary) {
            externalNativeBuild {
                cmake {
                    cppFlags += listOf("-std=c++17")
                    arguments += listOf("-DANDROID_STL=c++_static")
                }
            }
        }
    }

    if (usePrebuiltNativeLibrary) {
        sourceSets.getByName("main").jniLibs.srcDir("src/main/jniLibs")
    } else {
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
                version = "3.22.1"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}
