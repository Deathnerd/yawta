import com.android.build.api.artifact.SingleArtifact
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kover)
}

// Version inputs (spec section 10). The release workflow passes them as
// -Pyawta.versionName=... and so on; a local build uses the defaults.
val yawtaVersionName: String = providers.gradleProperty("yawta.versionName").getOrElse("0.0.0-dev")
val yawtaVersionCode: String = providers.gradleProperty("yawta.versionCode").getOrElse("1")
val yawtaCommit: String = providers.gradleProperty("yawta.commit").getOrElse("dev")

require(yawtaVersionName.matches(Regex("[0-9A-Za-z.+-]+"))) {
    "yawta.versionName may hold only letters, digits, '.', '+', and '-', got '$yawtaVersionName'"
}
val versionCodeNumber: Int =
    requireNotNull(yawtaVersionCode.toIntOrNull()?.takeIf { it in 1..2_100_000_000 }) {
        "yawta.versionCode must be a whole number from 1 to 2100000000, got '$yawtaVersionCode'"
    }
require(yawtaCommit.matches(Regex("dev|[0-9a-f]{7,40}"))) {
    "yawta.commit must be 'dev' or a lowercase hex commit id of 7 to 40 characters, got '$yawtaCommit'"
}

// Signing inputs (spec section 10): environment variables only, never
// printed. All four or none; with none the release APK is built unsigned so
// the gate still exercises the minified build.
val signingVariableNames =
    listOf("YAWTA_KEYSTORE_FILE", "YAWTA_KEYSTORE_PASSWORD", "YAWTA_KEY_ALIAS", "YAWTA_KEY_PASSWORD")
val signingValues: Map<String, String?> =
    signingVariableNames.associateWith { name -> providers.environmentVariable(name).orNull?.takeIf { it.isNotEmpty() } }
val missingSigningVariables = signingValues.filterValues { it == null }.keys
require(missingSigningVariables.isEmpty() || missingSigningVariables.size == signingVariableNames.size) {
    "Release signing needs all of ${signingVariableNames.joinToString()}; not set: ${missingSigningVariables.joinToString()}"
}
val releaseSigned = missingSigningVariables.isEmpty()

android {
    namespace = "com.infiniteroomlabs.yawta"
    // The SDK packages `mise run sdk` installs (scripts/android-sdk.sh); the
    // build never downloads its own (android.builder.sdkDownload=false).
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.infiniteroomlabs.yawta"
        minSdk { version = release(26) }
        targetSdk { version = release(37) }
        versionCode = versionCodeNumber
        versionName = yawtaVersionName
        buildConfigField("String", "COMMIT", "\"$yawtaCommit\"")
    }

    signingConfigs {
        if (releaseSigned) {
            create("release") {
                storeFile = file(signingValues.getValue("YAWTA_KEYSTORE_FILE")!!)
                storePassword = signingValues.getValue("YAWTA_KEYSTORE_PASSWORD")
                keyAlias = signingValues.getValue("YAWTA_KEY_ALIAS")
                keyPassword = signingValues.getValue("YAWTA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8 code and resource shrinking. Keep rules, once one is needed,
            // go in src/main/keepRules/*.keep.
            optimization { enable = true }
            if (releaseSigned) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            // A prebuilt library from androidx.graphics (via Compose). Stripping
            // it needs the NDK, which this project does not install; keeping
            // it as shipped is what the build would do anyway, minus the warning.
            keepDebugSymbols += "**/libandroidx.graphics.path.so"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    // Warnings are errors and there is no baseline file (spec section 10, K-09).
    lint {
        warningsAsErrors = true
        abortOnError = true
        checkReleaseBuilds = true
        // The one exception: "a newer version exists" checks still print in
        // the report but do not fail the gate. Their result changes whenever
        // an upstream project publishes, not when this code changes, and
        // versions are bumped by hand inside a phase (spec K-22).
        informational += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.compose.ui.test.junit4)
}

// Robolectric runs the JVM tests against an instrumented Android framework
// jar. Gradle resolves it like any other pinned dependency (checksummed and
// cached), and Robolectric reads it offline instead of downloading it into
// the user's Maven repository at test time.
val robolectricRuntime: Configuration =
    configurations.create("robolectricRuntime") {
        isCanBeConsumed = false
        isTransitive = false
    }

dependencies {
    robolectricRuntime(libs.robolectric.android.all)
}

val robolectricJarDir: Provider<Directory> = layout.buildDirectory.dir("robolectric-jars")
val syncRobolectricJars =
    tasks.register<Sync>("syncRobolectricJars") {
        from(robolectricRuntime)
        into(robolectricJarDir)
    }

/** Points Robolectric at the jars Gradle resolved, in offline mode. */
class RobolectricOfflineArguments(
    @get:Internal val jarDir: Provider<Directory>,
) : CommandLineArgumentProvider {
    override fun asArguments(): List<String> =
        listOf(
            "-Drobolectric.offline=true",
            "-Drobolectric.dependency.dir=${jarDir.get().asFile.absolutePath}",
        )
}

tasks.withType<Test>().configureEach {
    inputs
        .files(syncRobolectricJars)
        .withPropertyName("robolectricJars")
        .withPathSensitivity(PathSensitivity.NAME_ONLY)
    jvmArgumentProviders += RobolectricOfflineArguments(robolectricJarDir)
    // Robolectric's native runtime loads a native library; the JDK requires
    // that grant and warns, then will refuse, without it.
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    // A failing test prints its assertion message, so a CI log is enough.
    testLogging {
        events(TestLogEvent.FAILED)
        exceptionFormat = TestExceptionFormat.FULL
    }
}

// Coverage floors (spec section 11). The exclusions are the whole list; each
// has its reason, and the list stays tiny.
kover {
    currentProject {
        // `domain` is measured on its own, from the debug unit tests.
        createVariant("domain") {
            add("debug")
        }
    }
    reports {
        filters {
            excludes {
                // Generated by the Android Gradle plugin from build inputs.
                classes("com.infiniteroomlabs.yawta.BuildConfig")
                // Compose UI is covered by UI tests, not by the line floor (spec section 11).
                annotatedBy("androidx.compose.runtime.Composable")
                // Generated by the Compose compiler to hold composable lambdas.
                classes("*.ComposableSingletons*")
            }
        }
        variant("debug") {
            verify {
                rule("whole app, excluding UI composables and generated code") {
                    minBound(85, CoverageUnit.LINE)
                }
            }
        }
        variant("domain") {
            // Replaces the filters above: only the domain packages count here.
            filters {
                includes {
                    packages("com.infiniteroomlabs.yawta.domain")
                }
            }
            verify {
                rule("domain") {
                    minBound(95, CoverageUnit.LINE)
                    minBound(90, CoverageUnit.BRANCH)
                }
            }
        }
    }
}

/**
 * Fails when the merged manifest requests a permission outside spec section 7,
 * or `INTERNET` at all. The `build` gate step runs it for every variant.
 */
abstract class CheckManifestPermissions : DefaultTask() {
    /** The merged manifest of one variant. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    /** The permissions the manifest requested, one per line, written when the check passes. */
    @get:OutputFile
    abstract val report: RegularFileProperty

    /** Parses the manifest and compares its permission requests with spec section 7. */
    @TaskAction
    fun check() {
        val androidNs = "http://schemas.android.com/apk/res/android"
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        val document = factory.newDocumentBuilder().parse(mergedManifest.get().asFile)

        val requested = mutableListOf<Pair<String, String>>()
        for (tag in listOf("uses-permission", "uses-permission-sdk-23")) {
            val nodes = document.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val element = nodes.item(i) as org.w3c.dom.Element
                requested += element.getAttributeNS(androidNs, "name") to element.getAttributeNS(androidNs, "maxSdkVersion")
            }
        }

        val problems =
            requested.mapNotNull { (name, maxSdk) ->
                when {
                    name == "android.permission.INTERNET" -> {
                        "$name: the app is offline and declares no INTERNET permission (spec C-2)"
                    }

                    name !in ALLOWED_PERMISSIONS -> {
                        "$name: not in the permission table of spec section 7"
                    }

                    name == "android.permission.SCHEDULE_EXACT_ALARM" && maxSdk != "32" -> {
                        "$name: must carry android:maxSdkVersion=\"32\" (spec section 7), has '$maxSdk'"
                    }

                    else -> {
                        null
                    }
                }
            }
        if (problems.isNotEmpty()) {
            throw GradleException(
                "Merged manifest ${mergedManifest.get().asFile.name} requests a forbidden permission:\n" +
                    problems.joinToString("\n") { "  - $it" },
            )
        }
        report.get().asFile.writeText(requested.joinToString("") { "${it.first}\n" })
    }

    private companion object {
        /** The permission table of spec section 7. */
        val ALLOWED_PERMISSIONS =
            setOf(
                "android.permission.POST_NOTIFICATIONS",
                "android.permission.USE_EXACT_ALARM",
                "android.permission.SCHEDULE_EXACT_ALARM",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                "android.permission.VIBRATE",
            )
    }
}

val checkManifestPermissions =
    tasks.register("checkManifestPermissions") {
        description = "Checks the merged manifest of every variant against spec section 7."
        group = "verification"
    }

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val task =
            tasks.register<CheckManifestPermissions>("check${name}ManifestPermissions") {
                mergedManifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
                report = layout.buildDirectory.file("reports/manifest-permissions/${variant.name}.txt")
            }
        checkManifestPermissions.configure { dependsOn(task) }
    }
}
