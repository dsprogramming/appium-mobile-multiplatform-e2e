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

// One task drives one platform, so both can run in one build, one after the other or at the same time.
listOf("android", "ios").forEach { platform ->
    tasks.register<Test>("${platform}Test") {
        description = "Runs the scenarios on $platform."
        group = "verification"
        testClassesDirs = sourceSets.test.get().output.classesDirs
        classpath = sourceSets.test.get().runtimeClasspath
        systemProperty("platform", platform)
        reports.junitXml.outputLocation = layout.buildDirectory.dir("test-results/$platform")
        reports.html.outputLocation = layout.buildDirectory.dir("reports/$platform")
        addTestListener(PlatformReport(platform))
    }
}

// What an IDE starts for a single scenario: iOS, or the platform given with -Pplatform=android.
tasks.test {
    systemProperty("platform", providers.gradleProperty("platform").getOrElse("ios"))
}

tasks.withType<Test>().configureEach {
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

/** Names the platform in the output, where two platforms may be mixed. */
class PlatformReport(private val platform: String) : TestListener {
    override fun beforeSuite(suite: TestDescriptor) {}

    override fun beforeTest(test: TestDescriptor) {}

    override fun afterTest(test: TestDescriptor, result: TestResult) {
        if (result.resultType == TestResult.ResultType.FAILURE) println("Failed on $platform: ${test.className}.${test.name}")
    }

    override fun afterSuite(suite: TestDescriptor, result: TestResult) {
        if (suite.parent != null) return
        val seconds = (result.endTime - result.startTime) / 1000
        println("$platform: ${result.successfulTestCount} of ${result.testCount} scenarios passed in $seconds s")
    }
}
