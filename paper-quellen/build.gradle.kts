// Gemeinsame Einstellungen fuer beide Plugins (techcore und kiezstory)

subprojects {
    apply(plugin = "java")

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }

    dependencies {
        // Gegen den aeltesten Paper-Build bauen, auf dem es laufen soll: Nitrado hat 26.3 Build 175 (Stand 13.12.2026),
        // der PC-Testserver 218. Was gegen 175 baut, laeuft auf beiden. Anderer Build: gradlew build -PpaperApi=<Version>
        "compileOnly"("io.papermc.paper:paper-api:" + (findProperty("paperApi") ?: "26.3.build.175-stable"))
    }

    extensions.configure<JavaPluginExtension> {
        // Paper 26.x braucht Java 25. Gradle sucht das JDK selbst, unabhaengig vom PATH.
        toolchain.languageVersion = JavaLanguageVersion.of(25)
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    tasks.named<ProcessResources>("processResources") {
        // Versionsnummer aus dem Skript in die plugin.yml schreiben
        val pluginVersion = project.version.toString()
        inputs.property("version", pluginVersion)
        filesMatching("plugin.yml") {
            expand("version" to pluginVersion)
        }
    }
}
