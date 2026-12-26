plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val m2Root = File(System.getProperty("user.home"), ".m2/repository")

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

val elthoriaJniLibsDir = providers.gradleProperty("elthoriaJniLibsDir")
    .orElse(providers.environmentVariable("ELTHORIA_JNI_LIBS_DIR"))
val apkVersionCode = providers.gradleProperty("apkVersionCode").map { it.toInt() }.orElse(1)
val apkBuildId = providers.gradleProperty("apkBuildId").orElse("local")
val sdxAarKind = providers.gradleProperty("sdxAarKind").orElse("unspecified")
val defaultModelStagingUrl = providers.gradleProperty("modelStagingUrl").orElse("")

fun resolveOptionalAar(primaryPath: String, m2FallbackRelPath: String): File? {
    val primary = file(primaryPath)
    if (primary.isFile) return primary
    val fallback = File(m2Root, m2FallbackRelPath)
    return fallback.takeIf { it.isFile }
}

android {
    namespace = "ai.elthoria.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "ai.elthoria.mobile"
        minSdk = 28
        targetSdk = 35
        versionCode = apkVersionCode.get()
        versionName = "0.1.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }

        buildConfigField("String", "APK_BUILD_ID", "\"${apkBuildId.get()}\"")
        buildConfigField("String", "SDX_AAR_KIND", "\"${sdxAarKind.get()}\"")
        buildConfigField("String", "MODEL_STAGING_URL", "\"${defaultModelStagingUrl.get()}\"")

        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    flavorDimensions += "accelerator"
    productFlavors {
        // Small remote-only APK: ZERO bundled SDX / accelerator native binaries.
        create("remote") {
            dimension = "accelerator"
            applicationIdSuffix = ".remote"
            versionNameSuffix = "-remote"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"remote\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"remote\"")
            buildConfigField("boolean", "DEVICE_ONLY", "false")
            buildConfigField("boolean", "REMOTE_ONLY", "true")
            buildConfigField("boolean", "LOCAL_MODEL_ENABLED", "false")
        }
        create("vulkan") {
            dimension = "accelerator"
            applicationIdSuffix = ".vulkan"
            versionNameSuffix = "-vulkan"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"vulkan-gpu\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"android-arm64-vulkan\"")
            buildConfigField("boolean", "DEVICE_ONLY", "true")
            buildConfigField("boolean", "REMOTE_ONLY", "false")
            buildConfigField("boolean", "LOCAL_MODEL_ENABLED", "true")
        }
        create("hexagon") {
            dimension = "accelerator"
            applicationIdSuffix = ".hexagon"
            versionNameSuffix = "-hexagon"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"hexagon-htp\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"android-arm64-hexagon-htp\"")
            buildConfigField("boolean", "DEVICE_ONLY", "true")
            buildConfigField("boolean", "REMOTE_ONLY", "false")
            buildConfigField("boolean", "LOCAL_MODEL_ENABLED", "true")
        }
        create("tensorG3") {
            dimension = "accelerator"
            minSdk = 31
            applicationIdSuffix = ".tensorg3"
            versionNameSuffix = "-tensor-g3-nnapi"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"google-tensor-g3-nnapi\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"android-arm64-nnapi-accelerator\"")
            buildConfigField("boolean", "DEVICE_ONLY", "true")
            buildConfigField("boolean", "REMOTE_ONLY", "false")
            buildConfigField("boolean", "LOCAL_MODEL_ENABLED", "true")
        }
        create("tensorG5") {
            dimension = "accelerator"
            applicationIdSuffix = ".tensorg5"
            versionNameSuffix = "-tensor-g5"
            buildConfigField("String", "ACCELERATOR_PROVIDER", "\"google-tensor-g5\"")
            buildConfigField("String", "SDX_TARGET_PROFILE", "\"android-arm64-google-tensor-g5\"")
            buildConfigField("boolean", "DEVICE_ONLY", "true")
            buildConfigField("boolean", "REMOTE_ONLY", "false")
            buildConfigField("boolean", "LOCAL_MODEL_ENABLED", "true")
        }
    }

    sourceSets {
        // Keep `main` jniLibs empty unless explicitly wired to accelerator flavors, so `remote`
        // NEVER accidentally pulls in local SDX/harness .so binaries.
        getByName("main").jniLibs.setSrcDirs(emptyList<String>())
        val accelJniDir = elthoriaJniLibsDir.orNull?.takeIf { it.isNotBlank() }
            ?: "src/main/jniLibs"
        listOf("vulkan", "hexagon", "tensorG3", "tensorG5").forEach { flavor ->
            getByName(flavor).jniLibs.setSrcDirs(listOf(accelJniDir))
        }
        getByName("remote").jniLibs.setSrcDirs(listOf("src/remote/jniLibs"))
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
            excludes += "META-INF/services/org.slf4j.spi.SLF4JServiceProvider"
            excludes += "LICENSE.*"
            excludes += "NOTICE.*"
            excludes += "*.txt"
            excludes += "*.blob"
            excludes += "META-INF/git.properties"
            excludes += "META-INF/*.kotlin_module"
            excludes += "META-INF/native-image/**"
            pickFirsts += "META-INF/**"
        }
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += setOf("**/*.so")
            pickFirsts += "**/libomp.so"
            pickFirsts += "**/libc++_shared.so"
            pickFirsts += "**/libjnitokenizers.so"
            pickFirsts += "**/libtokenizers_ffi.so"
            pickFirsts += "**/libtokenizers_wrapper.so"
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

    // Hardware-specific SDX provider AARs (resolved from -Psdx*Aar, SDX_*_AAR, app/libs/, or ~/.m2).
    // `remote` intentionally receives NONE of these so it remains lightweight.
    resolveOptionalAar(
        sdxVulkanAar.get(),
        "org/eclipse/deeplearning4j/nd4j-sdx/1.0.0-SNAPSHOT/nd4j-sdx-1.0.0-SNAPSHOT-android-arm64-vulkan.aar",
    )?.let { add("vulkanImplementation", files(it)) }

    resolveOptionalAar(
        sdxHexagonAar.get(),
        "org/eclipse/deeplearning4j/nd4j-sdx/1.0.0-SNAPSHOT/nd4j-sdx-1.0.0-SNAPSHOT-android-arm64-hexagon.aar",
    )?.let { add("hexagonImplementation", files(it)) }

    resolveOptionalAar(
        sdxTensorG3Aar.get(),
        "org/eclipse/deeplearning4j/nd4j-sdx/1.0.0-SNAPSHOT/nd4j-sdx-1.0.0-SNAPSHOT-android-arm64-tensor-g3.aar",
    )?.let { add("tensorG3Implementation", files(it)) }

    resolveOptionalAar(
        sdxTensorG5Aar.get(),
        "org/eclipse/deeplearning4j/nd4j-sdx-litertlm/1.0.0-SNAPSHOT/nd4j-sdx-litertlm-1.0.0-SNAPSHOT-android-arm64-google-tensor-g5.aar",
    )?.let { add("tensorG5Implementation", files(it)) }

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
