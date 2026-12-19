// KiezStory von EinfachGame (Original 0.3.0), KiezCraft-Fassung. Braucht TechCore.

version = "0.3.0-kc.1"

repositories {
    maven("https://repo.extendedclip.com/releases/") // PlaceholderAPI (fuer TAB), wie in CraftKiez
}

dependencies {
    "compileOnly"(project(":techcore"))
    "compileOnly"("me.clip:placeholderapi:2.11.6")
}

tasks.jar {
    archiveFileName = "KiezStory-${project.version}.jar"
}
