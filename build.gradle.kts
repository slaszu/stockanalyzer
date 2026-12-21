plugins {
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("io.sentry.jvm.gradle") version "6.28.0"
    kotlin("jvm") version "2.4.0"
    kotlin("plugin.spring") version "2.4.0"
    id("org.graalvm.buildtools.native") version "1.1.19"
}

group = "pl.slaszu"
version = "4.2.4"
tasks.bootJar {
    this.archiveFileName.set("${project.name}.jar")
}

kotlin {
    jvmToolchain(21)
}

springBoot {
    buildInfo()
}

repositories {
    mavenCentral()
    maven("https://jitpack.io")
    maven("https://packages.jetbrains.team/maven/p/kds/kotlin-ds-maven")
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-data-mongodb")
    implementation("org.springframework.boot:spring-boot-starter-restclient")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.3.0")
    implementation("org.springframework.boot:spring-boot-starter-mustache")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.0")
    implementation("io.github.oshai:kotlin-logging-jvm:5.1.0")
    implementation("io.github.redouane59.twitter:twittered:2.23")
    implementation("com.twitter.twittertext:twitter-text:3.1.0")
    implementation("io.qdrant:client:1.9.1")
    implementation("com.google.protobuf:protobuf-java:3.24.0")

    implementation("org.jetbrains.bio:viktor:1.2.0")
    implementation("org.jetbrains.kotlinx:kandy-lets-plot:0.7.0")
    implementation("org.jetbrains.kotlinx:kotlin-statistics-jvm:0.3.0")

    implementation("com.google.apis:google-api-services-blogger:v3-rev20221220-2.0.0")
    implementation("com.google.api-client:google-api-client:2.0.0")
    implementation("com.google.oauth-client:google-oauth-client-jetty:1.34.1")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:testcontainers:1.21.4")
    testImplementation("org.testcontainers:junit-jupiter:1.21.4")
    testImplementation("org.testcontainers:mongodb:1.21.4")
    testImplementation("com.tngtech.archunit:archunit:1.3.0")
    testImplementation("com.ninja-squad:springmockk:4.0.2")
    testImplementation("org.springframework.boot:spring-boot-starter-data-mongodb-test")

}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.matching { it.name.contains("TestAot", ignoreCase = true) }.configureEach {
    enabled = false
}

graalvmNative {
    binaries {
        named("main") {
            verbose.set(true)

            buildArgs.add("--enable-native-access=ALL-UNNAMED")
            buildArgs.add("-Djava.awt.headless=true")

//            buildArgs.add("-H:+InstallExitHandlers")
//            buildArgs.add("-H:+ReportUnsupportedElementsAtRuntime")
            buildArgs.add("-H:+ReportExceptionStackTraces")
            buildArgs.add("-H:+AddAllCharsets")
            buildArgs.add("--enable-url-protocols=http,https")
            //buildArgs.add("-J-Xmx8g")
//            buildArgs.add("-H:NumberOfThreads=2")
            buildArgs.add("-H:+AllowIncompleteClasspath")

            imageName.set("stockanalyzer")
        }
    }
    binaries.all {
        resources.autodetect()
    }
    toolchainDetection.set(true)
    metadataRepository {
        enabled = true
        excludedModules = mutableListOf("org.springdoc:springdoc-openapi-starter-webmvc-ui")
    }
}