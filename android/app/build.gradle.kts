plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "org.tenda.launcher"
    compileSdk = 36
    ndkVersion = "28.2.13676358"
    defaultConfig {
        applicationId = "org.tenda.launcher"
        minSdk = 29
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0-dev"
        ndk { abiFilters += listOf("arm64-v8a", "x86_64", "armeabi-v7a") }
    }
    buildTypes {
        release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    sourceSets["main"].jniLibs.srcDir(layout.buildDirectory.dir("generated/tendaJni"))
}
kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}
// Native engine is built by scripts/build-native.* before Gradle. Never ship a silently missing engine.
val verifyNative by tasks.registering {
    doLast {
        for (abi in listOf("arm64-v8a", "x86_64", "armeabi-v7a")) {
            check(layout.buildDirectory.file("generated/tendaJni/$abi/libtenda_android.so").get().asFile.isFile) {
                "Missing native library for $abi. Run scripts/build-native.ps1 or scripts/build-native.sh first."
            }
        }
    }
}
tasks.named("preBuild").configure { dependsOn(verifyNative) }
dependencies { testImplementation("junit:junit:4.13.2") }
