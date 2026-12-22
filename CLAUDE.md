# Mini-PC-Server (Stand 19.12.2026)

## Hardware & System
- Alter Mini-PC (30 €), AMD Ryzen 7000er mobil (DDR4), jetzt 32 GB RAM, Ubuntu Server 26.04.
- Zwei SSDs: Ubuntu auf der SATA-SSD (sda), zweite SSD (alte NVMe, Linux Mint gelöscht) eingebunden unter /mnt/daten als Speicher.
- Heimnetz: 192.168.178.190, SSH als `nils`.
- Dashboard im Heimnetz: http://192.168.178.190:8080, von außen: https://content.tail30372a.ts.net (Tailscale Funnel).
- Nextcloud von außen: https://content.tail30372a.ts.net:8443.

## Content-Agent (~/content-agent)
- `agent.py` lädt per yt-dlp YouTube-Videos + Twitch-VODs, erzeugt Untertitel mit faster-whisper, findet die besten Stellen mit Ollama (qwen3:8b, think:false) und schneidet Shorts mit ffmpeg (Hochformat, Untertitel). Läuft als systemd-Dienst + Timer stündlich.
- Nur die neuesten 7 Videos pro Kanal (einstellbar, 0 = alle), Config: `letzte_videos`.
- Shorts pro Video: fester Wert 1–12, oder 0 = Automatisch. Bei Automatisch entscheidet die KI frei, Grenze: `shorts_auto_pro_minute` (Standard 0,5 = max. 1 Short pro 2 Min Video).
- **WICHTIG:** Lange Streams werden vor dem Verarbeiten mit ffmpeg in 1-Stunden-Stücke zerlegt (`teil_%03d`). Jedes Stück wird wie ein eigenes Video behandelt, die KI wird zwischen Stücken aus dem Speicher geworfen (`keep_alive 0`). Das hat das RAM-Problem und die Ollama-HTTP-500-Abstürze bei Mehrstunden-Streams behoben.
- **`agent.py` wurde mehrfach direkt von Claude Code auf dem Mini-PC geändert (Shorts-Logik, Stundenstücke). NICHT durch eine Dashboard-ZIP überschreiben.**

## Dashboard (~/content-agent/dashboard)
- Python ThreadingHTTPServer (`dashboard.py`), Port 8080, `seite.html` als Frontend, Konten mit Einladungscodes (`konten.py`). Pro Nutzer eigener Content-Agent, eigene Minecraft-Server und eigene Webseiten, abgeschottet.
- Minecraft: Hauptserver + Gast-Server (eigener Linux-Nutzer je Server, Firewall per nftables sperrt Heimnetz/Mini-PC-Dienste), Plugins über Modrinth, Welten-Import, Backups.
- Bedrock pro Server per Klick (Geyser + Floodgate, eigener Port 19132+). Von außen nur über playit-Tunnel Typ „Minecraft Bedrock", nicht über Minekube (Java-only).
- BlueMap-3D-Karte pro Server (`/karte/<id>/`).
- Reiter Extras (nur Admin): Schnäppchen-Agent (mydealz-RSS: 16-GB-Laptop-RAM, Mini-PCs, Server-GPUs, Bambu A1 Mini), Statistik (yt-dlp), Backups auf /mnt/daten (nachts 4:30), eigene Cloud (Nextcloud), Nachtwartung (0–2 Uhr Agent-Pause, 0:15 KI-Fehlerbericht), Analyse-Feld (KI mit echten System-Daten).
- Browser-Terminal nur fürs Admin-Konto (von Claude Code gebaut, in `dashboard.py`/`seite.html`/`terminal.py`). **NICHT durch eine Dashboard-ZIP überschreiben.**

## Offen / Ideen
- Minecraft-Teil zurücksetzen: Kopie vom Server eines Kumpels, dessen LuckPerms mit seinem Nitrado-Server (Datenbank) verbunden war. LuckPerms-Config auf lokalen Speicher (H2) umstellen und seine DB-Zugangsdaten aus der Config löschen, dann Ränge/Rechte neu anlegen. (Kein kompletter Reset nötig.)
- Automatisches Re-Streaming eigener alter VODs auf Twitch per ffmpeg (Stream-Key nötig, geheim halten) – noch nicht gebaut.
- YouTube-Auto-Upload liegt auf Eis (Google akzeptierte die ts.net-Domain nicht).

## Arbeitsweise / Vorlieben
- Vollständige Dateien oder sauber anwendbare Patches.
- Phasenweise arbeiten, nach jeder Phase bauen.
- Genaue Ordner/Dateipfade nennen.
- Wenig Fachbegriffe.
- Keine erfundenen Tests.
- Funktionierende Teile nicht unnötig ändern.
