import java.util.Properties
import java.io.FileInputStream
import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Helper to load properties securely
fun getLocalProperty(key: String, rootDir: File): String {
    val properties = Properties()
    val localProperties = File(rootDir, "local.properties")
    if (localProperties.exists()) {
        properties.load(FileInputStream(localProperties))
    }
    return properties.getProperty(key) ?: System.getenv(key) ?: ""
}

val versionProps = Properties()
val versionPropsFile = rootProject.file("version.properties")
if (versionPropsFile.exists()) {
    versionProps.load(FileInputStream(versionPropsFile))
}

// Keys follow the central HereLiesAz/workflows version contract (versionMajor/Minor/Patch/Build);
// the legacy short keys are read only as a fallback.
fun versionKey(key: String, legacy: String): Int? =
    (versionProps.getProperty(key) ?: versionProps.getProperty(legacy))?.trim()?.toIntOrNull()
val major = versionKey("versionMajor", "major") ?: 1
val minor = versionKey("versionMinor", "minor") ?: 0
val patch = versionKey("versionPatch", "patch") ?: 0

// Build number. Central release workflows pass `-PversionBuild` (plus the overrides below). Local
// builds (CLI, Android Studio)
// auto-increment a counter on each artifact-producing task. The counter lives in the untracked
// `.local-build-number` — not version.properties — so builds never dirty a tracked file.
val versionBuildOverride = project.findProperty("versionBuild")?.toString()?.toIntOrNull()
val localBuildFile = rootProject.file(".local-build-number")
val committedBuild = versionKey("versionBuild", "build") ?: 0
var buildNumber = versionBuildOverride
    ?: maxOf(committedBuild, localBuildFile.takeIf { it.exists() }?.readText()?.trim()?.toIntOrNull() ?: 0)

val isBuildTask = gradle.startParameter.taskNames.any { taskName ->
    val name = taskName.substringAfterLast(':').lowercase()
    name.startsWith("assemble") || name.startsWith("bundle") ||
        name.startsWith("install") || name.startsWith("package") || name == "build"
}

// Only auto-increment locally; an explicit -PversionBuild override (CI) is used verbatim.
if (versionBuildOverride == null && isBuildTask) {
    buildNumber++
    localBuildFile.writeText(buildNumber.toString())
}

android {
    namespace = "com.hereliesaz.logkitty"
    compileSdk = 37

    // On-demand feature modules. Delivered individually on Google Play; fused into the universal /
    // standalone APK (see each module's <dist:fusing>) for the sideloaded GitHub build.
    dynamicFeatures += setOf(":feature:stats")

    // The in-app About/Help reader (InfoScreen) displays the project's own docs. They're copied from
    // the canonical README + docs/ into a generated assets directory at build time, so there's a
    // single source of truth and no committed duplicates. Wired via the Variant API below
    // (androidComponents.onVariants) so the task dependency reaches every consumer (merge + lint).

    defaultConfig {
        applicationId = "com.hereliesaz.logkitty"
        minSdk = 30
        targetSdk = 37
        // Give buildNumber its own 5-digit slot so a commit-count buildNumber (up to 99_999) can't
        // overflow into the patch/minor/major digits and collide. Stays well under Android's
        // 2_100_000_000 versionCode cap (envelope: major <= 2, minor/patch <= 99, build <= 99_999).
        // The shared HereLiesAz/workflows android-release.yml decides the published pair (one above
        // Play's highest code) and passes exactly -PversionCode / -PversionName; those always win.
        // (-PversionCodeOverride / -PversionNameOverride are the older central workflows' names.)
        fun prop(vararg names: String) = names.firstNotNullOfOrNull { project.findProperty(it)?.toString()?.takeIf(String::isNotBlank) }
        versionCode = prop("versionCode", "versionCodeOverride")?.toIntOrNull()
            ?: ((major * 10000 + minor * 100 + patch) * 100000 + buildNumber)
        versionName = prop("versionName", "versionNameOverride")
            ?: "$major.$minor.$patch.$buildNumber"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        // Inject API Key
        val apiKey = getLocalProperty("FONTS_API_KEY", rootProject.projectDir)
        buildConfigField("String", "FONTS_API_KEY", "\"$apiKey\"")
        manifestPlaceholders["FONTS_API_KEY"] = apiKey
        if (apiKey.isBlank()) {
            logger.warn("FONTS_API_KEY is not set (local.properties or env); downloadable code fonts may not load.")
        }



    }

    signingConfigs {
        create("release") {
            val keystoreFile = System.getenv("KEYSTORE_FILE")
            if (keystoreFile != null) {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }

    buildTypes {
        debug {
            // signingConfig = signingConfigs.getByName("debug")
        }
        release {
            // Without KEYSTORE_FILE the release config has no store; fall back to the debug key
            // (what the release workflow's warning promises) instead of failing validation.
            signingConfig = if (System.getenv("KEYSTORE_FILE") != null) signingConfigs.getByName("release")
                else signingConfigs.getByName("debug")
            isMinifyEnabled = true
            // Strip unused resources alongside R8 code shrinking. Resources referenced only across
            // module boundaries (the dynamic-feature dist:title strings) are protected by
            // res/raw/keep.xml. Verify on a release build that nothing needed was removed.
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

        }
    }
    lint {
        baseline = file("lint-baseline.xml")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin {
        jvmToolchain(21)
    }
    buildFeatures {
        compose = true
        buildConfig = true
        aidl = true
    }

    packaging {
        jniLibs.useLegacyPackaging = true
        resources {
            excludes.add("META-INF/DEPENDENCIES")
            excludes.add("META-INF/LICENSE")
            excludes.add("META-INF/NOTICE")
            excludes.add("META-INF/INDEX.LIST")
            excludes.add("mime.types")
            excludes.add("META-INF/THIRD-PARTY.txt")
            excludes.add("META-INF/ASL2.0")
            excludes.add("META-INF/plexus/components.xml")
            excludes.add("plugin.properties")
            pickFirsts.add("META-INF/sisu/javax.inject.Named")
            pickFirsts.add("**/*.jnilib")
            pickFirsts.add("**/*.kotlin_builtins")
            pickFirsts.add("**/*.kotlin_module")
            pickFirsts.add("misc/registry.properties")
            pickFirsts.add("**/libjnidispatch.so")
        }
    }
}

// Copies the canonical README + user-facing docs into a generated assets directory for the in-app
// About/Help reader (InfoScreen). A typed task with a declared output directory lets the Variant API
// (below) carry the task dependency to every consumer automatically.
abstract class CopyInAppDocsTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val docFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val root = outputDir.get().asFile
        root.deleteRecursively()
        val docs = File(root, "docs").apply { mkdirs() }
        docFiles.files.forEach { src ->
            if (src.exists()) src.copyTo(File(docs, src.name), overwrite = true)
        }
    }
}

val copyInAppDocs = tasks.register<CopyInAppDocsTask>("copyInAppDocs") {
    description = "Bundles README + user-facing docs into assets for the in-app About/Help reader."
    docFiles.from(
        rootProject.file("README.md"),
        rootProject.file("docs/PRIVACY_POLICY.md"),
        rootProject.file("docs/PERMISSIONS.md"),
        rootProject.file("docs/conduct.md"),
    )
    outputDir.set(layout.buildDirectory.dir("generated/inAppDocs"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyInAppDocs, CopyInAppDocsTask::outputDir)
    }
}

configurations.all {
    exclude(group = "com.intellij", module = "annotations")
    resolutionStrategy {
        eachDependency {
            val g = requested.group
            val n = requested.name
            when {
                g == "commons-logging" && n == "commons-logging" -> {
                    useTarget("org.slf4j:jcl-over-slf4j:2.0.20")
                    because("Avoids duplicate classes with jcl-over-slf4j")
                }
                g == "com.google.guava" && n == "guava" -> {
                    // App module runs on Android, so default to the -android flavor unless the
                    // dependency explicitly asked for -jre.
                    val suffix = if (requested.version?.endsWith("-jre") == true) "-jre" else "-android"
                    useVersion("33.3.1$suffix")
                    because("Security fixes: CVE-2023-2976 & CVE-2020-8908 (insecure temp-dir use / info disclosure)")
                }
                g == "com.google.protobuf" && n == "protobuf-kotlin" -> {
                    useVersion("3.25.5")
                    because("Security fix")
                }
                // Netty artifacts are versioned together; force the whole family (except the
                // separately-versioned tcnative natives) to the latest 4.1 security release.
                g == "io.netty" && !n.startsWith("netty-tcnative") -> {
                    useVersion("4.1.121.Final")
                    because("Build-tooling transitive only (never shipped); pin Netty to the latest 4.1.x security release")
                }
                g == "org.bouncycastle" && n.endsWith("-jdk18on") -> {
                    useVersion("1.84")
                    because("Security fixes: CVE-2026-0636 (LDAP), covert timing channel, broken crypto")
                }
                g == "org.apache.commons" && n == "commons-lang3" -> {
                    useVersion("3.18.0")
                    because("Security fix: CVE-2025-48924 uncontrolled recursion")
                }
                g == "org.apache.httpcomponents" && n == "httpclient" -> {
                    useVersion("4.5.14")
                    because("Security fix: cross-site scripting (CVE-2020-13956)")
                }
                g == "org.jdom" && n == "jdom2" -> {
                    useVersion("2.0.6.1")
                    because("Security fix: XXE injection")
                }
                g == "org.bitbucket.b_c" && n == "jose4j" -> {
                    useVersion("0.9.6")
                    because("Security fix: DoS via compressed JWE content")
                }
                // Some Play/GMS transitives still drag in an old Fragment (1.x), which makes the
                // InvalidFragmentVersionForActivityResult lint fatal for our
                // registerForActivityResult calls. Force a version >= 1.3.0.
                g == "androidx.fragment" && n == "fragment" -> {
                    useVersion("1.6.2")
                    because("registerForActivityResult lint requires androidx.fragment >= 1.3.0")
                }
            }
        }
    }
}

dependencies {
    // Shared interfaces/constants for dynamic feature modules. `api` so feature modules, which
    // depend on :app, can compile against :core types (provided by the base at runtime).
    api(project(":core"))

    // WorkManager: used for log cleanup and background tasks.
    implementation(libs.androidx.work.runtime.ktx)
    // WorkManager expects AbstractResolvableFuture; explicitly bundle it to fix
    // java.lang.ClassNotFoundException: androidx.concurrent.futures.AbstractResolvableFuture.
    implementation(libs.androidx.concurrent.futures)
    implementation(libs.androidx.concurrent.futures.ktx)

    // Play Feature Delivery: install/observe on-demand modules at runtime via SplitInstallManager.
    implementation(libs.play.feature.delivery)
    implementation(libs.play.feature.delivery.ktx)

    // Play in-app updates (flexible) — prompts Play users to update without leaving the app.
    implementation(libs.play.app.update)
    implementation("com.github.HereLiesAz.AzNavRail:aznavrail-updates-compat:e7f970f591f14ec9fa332da2ee2408a1d2fbcaa4")
    implementation("com.github.HereLiesAz.AzNavRail:aznavrail-updates-play-compat:e7f970f591f14ec9fa332da2ee2408a1d2fbcaa4")

    // Keep libraries needed for UI and logging
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation("androidx.compose.ui:ui-text-google-fonts:1.11.1")

    // Custom UI components we kept
    implementation(libs.dokar3.sheets.m3)
    implementation(libs.aznavrail)
    // Shizuku: ADB-level shell without root, used to self-grant READ_LOGS / DUMP / usage access.
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    // Coroutines
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    // Tests
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
