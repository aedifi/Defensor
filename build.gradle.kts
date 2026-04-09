plugins {
    java
}

group = "aedifi"
version = "1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
    withSourcesJar()
}

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("aedifi:bene-api:${property("beneApiVersion")}")
    compileOnly("io.papermc.paper:paper-api:${property("paperApiVersion")}")

    testRuntimeOnly("aedifi:bene-api:${property("beneApiVersion")}")
    testCompileOnly("io.papermc.paper:paper-api:${property("paperApiVersion")}")
    testRuntimeOnly("io.papermc.paper:paper-api:${property("paperApiVersion")}")
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

tasks.test {
    useJUnitPlatform()
}
