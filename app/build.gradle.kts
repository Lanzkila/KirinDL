@file:Suppress("UnstableApiUsage")

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.io.FileInputStream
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
        minSdk = 24
        targetSdk = 37
        versionCode = 302_080_400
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
    androidResources { generateLocaleConfig = true }

    namespace = "com.junkfood.seal"

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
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
val generatedLauncherIconResources =
    layout.buildDirectory.dir("generated/res/kirindlLauncherIcons")

android.sourceSets.getByName("main").res.directories.add(generatedLauncherIconResources.get().asFile.absolutePath)

val generateLauncherIconVariants =
    tasks.register("generateLauncherIconVariants") {
        val foregroundSource =
            layout.projectDirectory.file("src/main/res/drawable/ic_launcher_foreground.png")
        val densities = listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")
        val legacySources =
            densities.flatMap { density ->
                listOf(
                    layout.projectDirectory.file("src/main/res/mipmap-$density/ic_launcher.png"),
                    layout.projectDirectory.file("src/main/res/mipmap-$density/ic_launcher_round.png"),
                )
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

            fun recolour(
                sourceFile: File,
                outputFile: File,
                hueShiftDegrees: Float,
            ) {
                val source = loadImage(sourceFile)
                val output =
                    BufferedImage(
                        source.width,
                        source.height,
                        BufferedImage.TYPE_INT_ARGB,
                    )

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
                            val shiftedRgb =
                                Color.HSBtoRGB(hue, hsb[1], hsb[2]) and 0x00FFFFFF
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
                        """    <monochrome android:drawable="@drawable/ic_launcher_themed_monochrome"/>"""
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
                    File(outputRoot, "mipmap-anydpi-v26"),
                    "${iconName}_round",
                    foregroundName,
                    includeMonochrome = false,
                )
                writeAdaptiveIcon(
                    File(outputRoot, "mipmap-anydpi-v33"),
                    iconName,
                    foregroundName,
                    includeMonochrome = true,
                )
                writeAdaptiveIcon(
                    File(outputRoot, "mipmap-anydpi-v33"),
                    "${iconName}_round",
                    foregroundName,
                    includeMonochrome = true,
                )

                densities.forEach { density ->
                    val sourceIcon =
                        layout.projectDirectory
                            .file("src/main/res/mipmap-$density/ic_launcher.png")
                            .asFile
                    val sourceRoundIcon =
                        layout.projectDirectory
                            .file("src/main/res/mipmap-$density/ic_launcher_round.png")
                            .asFile
                    recolour(
                        sourceIcon,
                        File(outputRoot, "mipmap-$density/$iconName.png"),
                        hueShift,
                    )
                    recolour(
                        sourceRoundIcon,
                        File(outputRoot, "mipmap-$density/${iconName}_round.png"),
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

            // Build a single-colour alpha mask for Android 13+ themed app icons.
            // Luminance/chroma thresholding prevents dark opaque pixels from becoming a square.
            val source = loadImage(foregroundSource.asFile)
            val monochrome =
                BufferedImage(
                    source.width,
                    source.height,
                    BufferedImage.TYPE_INT_ARGB,
                )
            var visiblePixels = 0
            for (y in 0 until source.height) {
                for (x in 0 until source.width) {
                    val argb = source.getRGB(x, y)
                    val sourceAlpha = (argb ushr 24) and 0xFF
                    val red = (argb ushr 16) and 0xFF
                    val green = (argb ushr 8) and 0xFF
                    val blue = argb and 0xFF
                    val hsb = Color.RGBtoHSB(red, green, blue, null)
                    val luminance =
                        (0.2126f * red + 0.7152f * green + 0.0722f * blue) / 255f
                    val chromaSignal = hsb[1] * hsb[2]
                    val signal = maxOf(luminance, chromaSignal)
                    val coverage = ((signal - 0.12f) / 0.42f).coerceIn(0f, 1f)
                    val alpha = (sourceAlpha * coverage).toInt().coerceIn(0, 255)
                    if (alpha > 0) visiblePixels++
                    monochrome.setRGB(x, y, (alpha shl 24) or 0x00FFFFFF)
                }
            }
            if (visiblePixels < 100) {
                throw GradleException("Generated KirinDL monochrome icon mask is unexpectedly empty")
            }
            writeImage(
                monochrome,
                File(outputRoot, "drawable/ic_launcher_themed_monochrome.png"),
            )
        }
    }

tasks.named("preBuild").configure {
    dependsOn(generateLauncherIconVariants)
}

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
