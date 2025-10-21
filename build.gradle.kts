plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    `java-library`
    `maven-publish`
}

group = "com.example.holiday"
version = "0.1.0-SNAPSHOT"
description = "Kotlin library to query Google Calendar public holiday calendars"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(17)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
    compilerOptions.freeCompilerArgs.addAll(listOf("-Xjsr305=strict"))
}

java {
    withJavadocJar()
    withSourcesJar()
}

dependencies {
    api(libs.kotlin.stdlib)
    implementation(libs.coroutines.core)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.java)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.google.auth.library.oauth2.http)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)

    detektPlugins(libs.detekt.formatting)
}

tasks.test {
    useJUnitPlatform()
}

ktlint {
    android.set(false)
    ignoreFailures.set(false)
    filter {
        exclude("**/generated/**")
    }
}

detekt {
    buildUponDefaultConfig = true
    autoCorrect = true
    val detektConfigFile = rootProject.file("config/detekt/detekt.yml")
    if (detektConfigFile.exists()) {
        config.setFrom(detektConfigFile)
    }
}

tasks.named("check") {
    dependsOn("ktlintCheck", "detekt")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            groupId = group.toString()
            artifactId = "google-calendar-holidays"
            version = project.version.toString()
            pom {
                name.set("Google Calendar Holidays")
                description.set(project.description)
                url.set("https://github.com/example/google-calendar-holidays")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("solo-poc")
                        name.set("SOLO PoC Team")
                    }
                }
                scm {
                    url.set("https://github.com/example/google-calendar-holidays")
                }
            }
        }
    }
    repositories {
        // Configure publication repositories in later tasks.
    }
}
