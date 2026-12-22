// KiezStory 0.4.0 von EinfachGame: fehlerbereinigte KiezCraft-Fassung 0.3.0-kc.1 + alle Bausteine + eigene Welt pro Spieler. Braucht TechCore.

version = "0.4.0"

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
