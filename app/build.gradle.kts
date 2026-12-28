@file:Suppress("UnstableApiUsage")

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Properties
import javax.imageio.ImageIO

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.room)
    alias(libs.plugins.ktfmt.gradle)
    alias(libs.plugins.chaquopy)
}

val keystorePropertiesFile: File = rootProject.file("keystore.properties")

val splitApks = !project.hasProperty("noSplits")

val abiFilterList = (properties["ABI_FILTERS"] as String).split(';')

val abiCodes = mapOf("armeabi-v7a" to 1, "arm64-v8a" to 2, "x86" to 3, "x86_64" to 4)

val baseVersionName = currentVersion.name
val currentVersionCode = currentVersion.code.toInt()
val youtubedlAndroidRuntimeVersion = libs.versions.youtubedlAndroid.get()
val pythonRuntimeVersion = "3.11"

android {
    compileSdk = 37

    signingConfigs {
        create("kirinDebug") {
            keyAlias = "kirin-debug"
            keyPassword = "kirindebug"
            storeFile = file("keystore/kirin-debug.jks")
            storePassword = "kirindebug"
        }

        if (keystorePropertiesFile.exists()) {
            val keystoreProperties = Properties()
            keystoreProperties.load(FileInputStream(keystorePropertiesFile))
            create("githubPublish") {
                keyAlias = keystoreProperties["keyAlias"].toString()
                keyPassword = keystoreProperties["keyPassword"].toString()
                storeFile = file(keystoreProperties["storeFile"]!!)
                storePassword = keystoreProperties["storePassword"].toString()
            }
        }
    }

    buildFeatures { buildConfig = true }

    defaultConfig {
        applicationId = "com.kirin.downloader"
        minSdk = 26
        targetSdk = 37
        versionCode = 302_090_400
        check(versionCode == currentVersionCode)

        versionName = baseVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
        manifestPlaceholders["appLabel"] = "@string/app_name"
        buildConfigField(
            "String",
            "YOUTUBEDL_ANDROID_RUNTIME_VERSION",
            "\"$youtubedlAndroidRuntimeVersion\"",
        )
        buildConfigField("String", "PYTHON_RUNTIME_VERSION", "\"$pythonRuntimeVersion\"")

        ndk {
            abiFilters +=
                if (splitApks) {
                    listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
                } else {
                    abiFilterList
                }
        }

        if (splitApks) {
            splits {
                abi {
                    isEnable = true
                    reset()
                    include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
                    isUniversalApk = true
                }
            }
        }
    }

    room { schemaDirectory("$projectDir/schemas") }
    ksp { arg("room.incremental", "true") }

    androidComponents {
        onVariants { variant ->
            variant.outputs.forEach { output ->
                val name =
                    if (splitApks) {
                        output.filters
                            .find {
                                it.filterType ==
                                    com.android.build.api.variant.FilterConfiguration.FilterType.ABI
                            }
                            ?.identifier
                    } else {
                        abiFilterList.firstOrNull()
                    }

                val baseAbiCode = abiCodes[name]

                if (baseAbiCode != null) {
                    output.versionCode.set(baseAbiCode + (output.versionCode.get() ?: 0))
                }

                output.outputFileName.set("KirinDL-${baseVersionName}-${name ?: "universal"}.apk")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )

            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("githubPublish")
            }
        }

        debug {
            signingConfig = signingConfigs.getByName("kirinDebug")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    flavorDimensions += "publishChannel"

    productFlavors {
        create("generic") {
            dimension = "publishChannel"
            isDefault = true
        }
    }

    lint { disable.addAll(listOf("MissingTranslation", "ExtraTranslation", "MissingQuantity")) }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
        jniLibs { useLegacyPackaging = true }
    }
    androidResources {
        generateLocaleConfig = true
        noCompress += "onnx"
    }

    namespace = "com.junkfood.seal"

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Robolectric downloads Android SDK jars at test runtime. Use the
            // canonical Maven Central endpoint instead of repo1, which may rate-limit CI.
            it.systemProperty(
                "robolectric.dependency.repo.url",
                "https://maven-central-asia.storage-download.googleapis.com/maven2/",
            )
            it.systemProperty("robolectric.dependency.repo.id", "maven-central-google-asia")
            it.testLogging {
                events("passed", "failed", "skipped")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            }
            it.jvmArgs(
                "--add-opens=java.base/java.lang=ALL-UNNAMED",
                "--add-opens=java.base/java.util=ALL-UNNAMED",
                "--add-opens=java.base/java.io=ALL-UNNAMED",
                "--add-opens=java.base/java.net=ALL-UNNAMED",
                "--add-opens=java.base/java.security=ALL-UNNAMED",
                "--add-opens=java.base/java.text=ALL-UNNAMED",
                "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
                "--add-opens=java.desktop/java.awt.font=ALL-UNNAMED",
                "--add-opens=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED",
            )
        }
    }
}

/*
 * Launcher icon variants are generated from the canonical KirinDL dragon artwork.
 * This keeps the five colour choices pixel-aligned and avoids committing duplicate
 * raster files. Android 13+ receives a monochrome alpha mask generated from the same art.
 */
val generatedLauncherIconResources = layout.buildDirectory.dir("generated/res/kirindlLauncherIcons")

android.sourceSets
    .getByName("main")
    .res
    .directories
    .add(generatedLauncherIconResources.get().asFile.absolutePath)

val generateLauncherIconVariants =
    tasks.register("generateLauncherIconVariants") {
        val foregroundSource =
            layout.projectDirectory.file("src/main/res/drawable/ic_launcher_foreground.png")
        val densities = listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")
        val legacySources = densities.map { density ->
            layout.projectDirectory.file("src/main/res/mipmap-$density/ic_launcher.png")
        }

        inputs.file(foregroundSource)
        inputs.files(legacySources)
        outputs.dir(generatedLauncherIconResources)

        doLast {
            val outputRoot = generatedLauncherIconResources.get().asFile
            outputRoot.deleteRecursively()

            val variants =
                listOf(
                    "ocean" to 0f,
                    "emerald" to -80f,
                    "violet" to 65f,
                    "crimson" to 140f,
                    "amber" to 185f,
                )

            fun loadImage(file: File): BufferedImage {
                if (!file.isFile) {
                    throw GradleException("Missing KirinDL launcher icon source: ${file.path}")
                }
                return ImageIO.read(file)
                    ?: throw GradleException("Unsupported launcher icon image: ${file.path}")
            }

            fun writeImage(image: BufferedImage, file: File) {
                file.parentFile.mkdirs()
                if (!ImageIO.write(image, "png", file)) {
                    throw GradleException("Could not write launcher icon resource: ${file.path}")
                }
            }

            fun recolour(sourceFile: File, outputFile: File, hueShiftDegrees: Float) {
                val source = loadImage(sourceFile)
                val output = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_ARGB)

                for (y in 0 until source.height) {
                    for (x in 0 until source.width) {
                        val argb = source.getRGB(x, y)
                        val alpha = (argb ushr 24) and 0xFF
                        if (alpha == 0 || hueShiftDegrees == 0f) {
                            output.setRGB(x, y, argb)
                            continue
                        }

                        val red = (argb ushr 16) and 0xFF
                        val green = (argb ushr 8) and 0xFF
                        val blue = argb and 0xFF
                        val hsb = Color.RGBtoHSB(red, green, blue, null)

                        // Preserve white/silver detail and dark backgrounds; recolour only
                        // the saturated illuminated blue/cyan areas of the dragon artwork.
                        if (hsb[1] >= 0.14f && hsb[2] >= 0.22f) {
                            val shift = hueShiftDegrees / 360f
                            val hue = ((hsb[0] + shift) % 1f + 1f) % 1f
                            val shiftedRgb = Color.HSBtoRGB(hue, hsb[1], hsb[2]) and 0x00FFFFFF
                            output.setRGB(x, y, (alpha shl 24) or shiftedRgb)
                        } else {
                            output.setRGB(x, y, argb)
                        }
                    }
                }
                writeImage(output, outputFile)
            }

            fun writeAdaptiveIcon(
                directory: File,
                resourceName: String,
                foregroundName: String,
                includeMonochrome: Boolean,
            ) {
                directory.mkdirs()
                val monochromeLine =
                    if (includeMonochrome) {
                        """    <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>"""
                    } else {
                        ""
                    }
                val xml =
                    """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background"/>
    <foreground android:drawable="@drawable/$foregroundName"/>
$monochromeLine
</adaptive-icon>
"""
                File(directory, "$resourceName.xml").writeText(xml, Charsets.UTF_8)
            }

            variants.forEach { (variant, hueShift) ->
                val foregroundName = "ic_launcher_${variant}_foreground"
                recolour(
                    foregroundSource.asFile,
                    File(outputRoot, "drawable/$foregroundName.png"),
                    hueShift,
                )

                val iconName = "ic_launcher_${variant}"
                writeAdaptiveIcon(
                    File(outputRoot, "mipmap-anydpi-v26"),
                    iconName,
                    foregroundName,
                    includeMonochrome = false,
                )
                writeAdaptiveIcon(
                    File(outputRoot, "mipmap-anydpi-v33"),
                    iconName,
                    foregroundName,
                    includeMonochrome = true,
                )

                densities.forEach { density ->
                    val sourceIcon =
                        layout.projectDirectory
                            .file("src/main/res/mipmap-$density/ic_launcher.png")
                            .asFile
                    recolour(
                        sourceIcon,
                        File(outputRoot, "mipmap-$density/$iconName.png"),
                        hueShift,
                    )
                }

                // Compose previews use ordinary PNG resources, not AdaptiveIconDrawable XML.
                val previewSource =
                    layout.projectDirectory
                        .file("src/main/res/mipmap-xxxhdpi/ic_launcher.png")
                        .asFile
                recolour(
                    previewSource,
                    File(outputRoot, "drawable-nodpi/${iconName}_preview.png"),
                    hueShift,
                )
            }
        }
    }

tasks.named("preBuild").configure { dependsOn(generateLauncherIconVariants) }

chaquopy {
    defaultConfig {
        version = pythonRuntimeVersion
        pip {
            install("requests==2.32.5")
            // install("instaloader==4.15") // disabled; Gallery-DL handles Instagram extraction
        }
    }
}

ktfmt { kotlinLangStyle() }

kotlin {
    jvmToolchain(21)

    compilerOptions { freeCompilerArgs.add("-opt-in=kotlin.RequiresOptIn") }
}

dependencies {
    implementation(project(":color"))
    implementation(libs.bundles.core)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.androidxCompose)
    implementation(libs.coil.kt.compose)
    implementation(libs.coil.kt.network.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.okhttp)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")
    implementation(libs.bundles.youtubedlAndroid)
    implementation(libs.mmkv)
    implementation(libs.androidx.documentfile)
    implementation("androidx.webkit:webkit:1.16.0")
    testImplementation(libs.junit4)
    testImplementation("org.robolectric:robolectric:4.17")
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.test.espresso.core)
    implementation(libs.androidx.compose.ui.tooling)
}

/*
 * The Demucs graph is generated build input rather than a Git binary.
 * Pin the exact model checksum so a changed or incomplete download cannot enter a release APK.
 */
val demucsGeneratedAssets = layout.buildDirectory.dir("generated/assets/demucsModel")

android.sourceSets
    .getByName("main")
    .assets
    .directories
    .add(demucsGeneratedAssets.get().asFile.absolutePath)

val prepareDemucsModel =
    tasks.register("prepareDemucsModel") {
        val modelOutput = demucsGeneratedAssets.map { it.file("demucs/htdemucs.onnx") }
        val sidecarOutput = demucsGeneratedAssets.map { it.file("demucs/htdemucs.json") }
        outputs.files(modelOutput, sidecarOutput)

        doLast {
            val modelFile = modelOutput.get().asFile
            val sidecarFile = sidecarOutput.get().asFile
            modelFile.parentFile.mkdirs()

            val expectedSha256 = "abaac48bc8fd55fa672268c8f13228b9b00f52f0c4cd10945048982eca4643bc"
            val modelUrl = "https://huggingface.co/HRSadeghi/demucs-onnx/resolve/main/htdemucs.onnx"

            fun sha256(file: File): String {
                val digest = MessageDigest.getInstance("SHA-256")
                file.inputStream().buffered().use { input ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (count > 0) digest.update(buffer, 0, count)
                    }
                }
                return digest.digest().joinToString("") { byte ->
                    "%02x".format(byte.toInt() and 0xff)
                }
            }

            if (
                modelFile.isFile &&
                    modelFile.length() > 150L * 1024L * 1024L &&
                    sha256(modelFile) == expectedSha256
            ) {
                println("Verified cached Demucs htdemucs model (${modelFile.length()} bytes)")
            } else {
                modelFile.delete()
                val partialFile = File(modelFile.parentFile, modelFile.name + ".part")
                var failure: Exception? = null
                for (attempt in 1..3) {
                    try {
                        partialFile.delete()
                        val connection = URL(modelUrl).openConnection() as HttpURLConnection
                        connection.instanceFollowRedirects = true
                        connection.connectTimeout = 30_000
                        connection.readTimeout = 120_000
                        connection.setRequestProperty("User-Agent", "KirinDL-Android-Build")
                        connection.inputStream.use { input ->
                            partialFile.outputStream().buffered().use { output ->
                                val buffer = ByteArray(1024 * 1024)
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    if (count > 0) output.write(buffer, 0, count)
                                }
                            }
                        }
                        connection.disconnect()
                        val actualSha256 = sha256(partialFile)
                        if (actualSha256 != expectedSha256) {
                            throw GradleException(
                                "Demucs model SHA-256 mismatch: expected $expectedSha256, got $actualSha256"
                            )
                        }
                        if (!partialFile.renameTo(modelFile)) {
                            throw GradleException("Unable to stage the verified Demucs model")
                        }
                        failure = null
                        break
                    } catch (error: Exception) {
                        failure = error
                        partialFile.delete()
                        if (attempt < 3) {
                            println(
                                "Demucs model download attempt $attempt failed; retrying: ${error.message}"
                            )
                        }
                    }
                }
                if (failure != null || !modelFile.isFile) {
                    throw GradleException("Unable to download and verify the Demucs model", failure)
                }
                println(
                    "Downloaded and verified Demucs htdemucs model (${modelFile.length()} bytes)"
                )
            }

            sidecarFile.writeText(
                """
                {
                  "name": "htdemucs",
                  "sources": ["drums", "bass", "other", "vocals"],
                  "samplerate": 44100,
                  "audio_channels": 2,
                  "segment_samples": 343980,
                  "nfft": 4096,
                  "hop": 1024,
                  "freq_bins": 2048,
                  "frames": 336,
                  "cac": true,
                  "dynamic_batch": true
                }
                """
                    .trimIndent(),
                Charsets.UTF_8,
            )
        }
    }

val demucsDependentTaskNames =
    setOf(
        "mergeGenericDebugAssets",
        "mergeGenericReleaseAssets",
        "generateGenericDebugLintVitalReportModel",
        "generateGenericReleaseLintVitalReportModel",
        "lintVitalAnalyzeGenericDebug",
        "lintVitalAnalyzeGenericRelease",
    )

tasks.configureEach {
    if (name in demucsDependentTaskNames) {
        dependsOn(prepareDemucsModel)
    }
}
