plugins {
    java
}

group = "de.einfachgame"
version = "0.3.0"

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
    mavenCentral()
}

dependencies {
    // Paper-Server 26.3 (wird nur zum Bauen gebraucht, nicht mitgeliefert)
    compileOnly("io.papermc.paper:paper-api:26.3.build.273-stable")
    // TechCore-Plugin aus dem Ordner libs (wird nicht mitgeliefert, liegt auf dem Server)
    compileOnly(files("libs/techcore-plugin-1.1.0.jar"))
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.processResources {
    filteringCharset = "UTF-8"
    filesMatching("plugin.yml") { expand("version" to project.version) }
}

tasks.jar {
    archiveFileName.set("KiezStory-${project.version}.jar")
}
