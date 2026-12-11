plugins {
    kotlin("jvm") version "2.0.21"
    application
}

group = "com.tallvik"
version = "3.2.0"

repositories { mavenCentral() }

dependencies {
    implementation("com.hierynomus:sshj:0.39.0")
    implementation("com.typesafe:config:1.4.3")
    implementation("org.slf4j:slf4j-simple:2.0.16")
    implementation("software.amazon.awssdk:s3:2.29.40")
    implementation("software.amazon.awssdk:sqs:2.29.40")
    testImplementation(kotlin("test"))
}

kotlin { jvmToolchain(21) }

application { mainClass.set("com.tallvik.bank.MainKt") }
