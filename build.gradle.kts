plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kover) apply false
}

// ktlint and detekt run as plain programs resolved from the version catalog,
// not as Gradle plugins: the detekt 1.23.8 Gradle plugin calls
// ReportingExtension.file, which Gradle 9 deprecates, and
// org.gradle.warning.mode=fail turns that into a build failure.
fun toolClasspath(
    name: String,
    bundling: String,
): Configuration =
    configurations.create(name) {
        isCanBeConsumed = false
        attributes {
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(bundling))
        }
    }

// ktlint publishes a self-contained jar next to the plain one; use that.
val ktlint = toolClasspath("ktlint", Bundling.SHADOWED)
val detekt = toolClasspath("detekt", Bundling.EXTERNAL)

dependencies {
    ktlint(libs.ktlint.cli)
    detekt(libs.detekt.cli)
}

// `.editorconfig` holds ktlint's settings. The `fmt` gate step runs ktlintCheck.
// ktlint does not read .gitignore: worktrees are other checkouts, not this one.
val ktlintPatterns = listOf("**/*.kt", "**/*.kts", "!**/build/**", "!.gradle/**", "!.worktrees/**")

tasks.register<JavaExec>("ktlintCheck") {
    description = "Checks the formatting of every Kotlin source and build script with ktlint; writes nothing."
    group = "verification"
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args(ktlintPatterns)
}

tasks.register<JavaExec>("ktlintFormat") {
    description = "Rewrites every Kotlin source and build script to ktlint's formatting."
    group = "formatting"
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args(listOf("--format") + ktlintPatterns)
}

// detekt (spec K-09): the default rules plus config/detekt/detekt.yml, zero
// issues allowed. The `lint` gate step runs it over every source set of the
// app, so a new one (androidTest, a variant's) is analysed without an edit here.
tasks.register<JavaExec>("detekt") {
    description = "Runs detekt over the app's Kotlin sources; any issue fails the task."
    group = "verification"
    classpath = detekt
    mainClass = "io.gitlab.arturbosch.detekt.cli.Main"
    args(
        "--input",
        "app/src",
        "--config",
        "config/detekt/detekt.yml",
        "--build-upon-default-config",
        "--report",
        "html:build/reports/detekt/detekt.html",
    )
}
