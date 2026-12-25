plugins {
    java
}

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    testImplementation("io.appium:java-client:11.1.0")
    // The Appium client brings the same library; here it reads the list of simulators.
    testImplementation("com.google.code.gson:gson:2.15.0")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("org.slf4j:slf4j-nop:2.0.17")
}

tasks.test {
    // One run drives one platform, and each platform keeps its own report.
    val platform = providers.gradleProperty("platform").getOrElse("ios")
    systemProperty("platform", platform)
    reports.junitXml.outputLocation = layout.buildDirectory.dir("test-results/$platform")
    reports.html.outputLocation = layout.buildDirectory.dir("reports/$platform")

    useJUnitPlatform()
    // The result depends on a device and an app that Gradle does not know about, so it is never up to date.
    outputs.upToDateWhen { false }
    testLogging {
        // run.sh runs Gradle quietly, so a failure and a repeated tap have to be logged at that level.
        quiet {
            events("failed", "standardError")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            showStackTraces = false
        }
    }
}
