plugins {
    kotlin("jvm") version "1.9.24"
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":"))
    implementation(libs.kotlinx.serialization.json)
}

application {
    mainClass.set("com.example.holiday.examples.HolidayExampleKt")
}

kotlin {
    jvmToolchain(17)
}
