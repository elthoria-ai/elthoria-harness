plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val sdxVulkanAar = providers.gradleProperty("sdxVulkanAar")
    .orElse(providers.environmentVariable("SDX_VULKAN_AAR"))
    .orElse(layout.projectDirectory.file("libs/vulkan/sdx-runtime-android-arm64-vulkan.aar").asFile.absolutePath)
val sdxHexagonAar = providers.gradleProperty("sdxHexagonAar")
    .orElse(providers.environmentVariable("SDX_HEXAGON_AAR"))
    .orElse(layout.projectDirectory.file("libs/hexagon/sdx-runtime-android-arm64-hexagon.aar").asFile.absolutePath)
val sdxTensorG3Aar = providers.gradleProperty("sdxTensorG3Aar")
    .orElse(providers.environmentVariable("SDX_TENSOR_G3_AAR"))
    .orElse(layout.projectDirectory.file("libs/tensor-g3/sdx-runtime-android-arm64-tensor-g3.aar").asFile.absolutePath)
val sdxTensorG5Aar = providers.gradleProperty("sdxTensorG5Aar")
    .orElse(providers.environmentVariable("SDX_TENSOR_G5_AAR"))
    .orElse(layout.projectDirectory.file("libs/tensor-g5/sdx-chat-runtime-android-arm64-google-tensor-g5.aar").asFile.absolutePath)

android {
    namespace = "ai.elthoria.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "ai.elthoria.mobile"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    flavorDimensions += "accelerator"
    productFlavors {
        create("vulkan") {
            dimension = "accelerator"
            applicationIdSuffix = ".vulkan"
            versionNameSuffix = "-vulkan"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"vulkan-gpu\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"android-arm64-vulkan\"")
            buildConfigField("boolean", "DEVICE_ONLY", "true")
        }
        create("hexagon") {
            dimension = "accelerator"
            applicationIdSuffix = ".hexagon"
            versionNameSuffix = "-hexagon"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"hexagon-htp\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"android-arm64-hexagon-htp\"")
            buildConfigField("boolean", "DEVICE_ONLY", "true")
        }
        create("tensorG3") {
            dimension = "accelerator"
            minSdk = 31
            applicationIdSuffix = ".tensorg3"
            versionNameSuffix = "-tensor-g3-nnapi"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"google-tensor-g3-nnapi\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"android-arm64-nnapi-accelerator\"")
            buildConfigField("boolean", "DEVICE_ONLY", "true")
        }
        create("tensorG5") {
            dimension = "accelerator"
            applicationIdSuffix = ".tensorg5"
            versionNameSuffix = "-tensor-g5"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"google-tensor-g5\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"android-arm64-google-tensor-g5\"")
            buildConfigField("boolean", "DEVICE_ONLY", "true")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "META-INF/native-image/**"
        }
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += setOf("**/*.so")
            pickFirsts += "**/libomp.so"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.2")

    val composeBom = platform("androidx.compose:compose-bom:2024.11.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Optional hardware-specific SDX runtime AARs (when staged by stage-native-libs.sh or CI)
    file(sdxVulkanAar.get()).takeIf { it.isFile }?.let { add("vulkanImplementation", files(it)) }
    file(sdxHexagonAar.get()).takeIf { it.isFile }?.let { add("hexagonImplementation", files(it)) }
    file(sdxTensorG3Aar.get()).takeIf { it.isFile }?.let { add("tensorG3Implementation", files(it)) }
    file(sdxTensorG5Aar.get()).takeIf { it.isFile }?.let { add("tensorG5Implementation", files(it)) }

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
