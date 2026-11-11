package de.einfachgame.techcore.client.os;

import de.einfachgame.techcore.client.os.apps.BankApp;
import de.einfachgame.techcore.client.os.apps.BrowserApp;
import de.einfachgame.techcore.client.os.apps.FlappyApp;
import de.einfachgame.techcore.client.os.apps.HangmanApp;
import de.einfachgame.techcore.client.os.apps.MapApp;
import de.einfachgame.techcore.client.os.apps.PianoApp;
import de.einfachgame.techcore.client.os.apps.QuizApp;
import de.einfachgame.techcore.client.os.apps.SudokuApp;
import de.einfachgame.techcore.client.os.apps.TimerApp;
import de.einfachgame.techcore.client.os.apps.WebBuilderApp;
import de.einfachgame.techcore.client.os.apps.BlocksApp;
import de.einfachgame.techcore.client.os.apps.CalcApp;
import de.einfachgame.techcore.client.os.apps.ContractsApp;
import de.einfachgame.techcore.client.os.apps.ConverterApp;
import de.einfachgame.techcore.client.os.apps.DiceApp;
import de.einfachgame.techcore.client.os.apps.MemoryApp;
import de.einfachgame.techcore.client.os.apps.PongApp;
import de.einfachgame.techcore.client.os.apps.RatesApp;
import de.einfachgame.techcore.client.os.apps.ReactionApp;
import de.einfachgame.techcore.client.os.apps.TechBayApp;
import de.einfachgame.techcore.client.os.apps.CalendarApp;
import de.einfachgame.techcore.client.os.apps.EditorApp;
import de.einfachgame.techcore.client.os.apps.ExplorerApp;
import de.einfachgame.techcore.client.os.apps.GameApp2048;
import de.einfachgame.techcore.client.os.apps.GpsApp;
import de.einfachgame.techcore.client.os.apps.MessagesApp;
import de.einfachgame.techcore.client.os.apps.MinesweeperApp;
import de.einfachgame.techcore.client.os.apps.PaintApp;
import de.einfachgame.techcore.client.os.apps.SettingsApp;
import de.einfachgame.techcore.client.os.apps.SnakeApp;
import de.einfachgame.techcore.client.os.apps.StopwatchApp;
import de.einfachgame.techcore.client.os.apps.StoreApp;
import de.einfachgame.techcore.client.os.apps.TaskManagerApp;
import de.einfachgame.techcore.client.os.apps.TicTacToeApp;
import de.einfachgame.techcore.client.os.apps.WeatherApp;
import java.util.List;
import java.util.function.Supplier;

/**
 * Beschreibung einer App: Kennung, Name, Symbol (Farbe + Zeichen), Fenstergröße, ob sie fest eingebaut ist
 * (sonst aus dem App Store) und wie sie gestartet wird.
 */
public record AppInfo(String id, String name, String description, int color, String glyph, int width, int height,
                      boolean builtin, Supplier<OsApp> factory) {

    public static final List<AppInfo> ALL = List.of(
            new AppInfo("explorer", "Dateien", "Dateien ansehen, öffnen, umbenennen, löschen", 0xFFE8B83A, "▤", 230, 150, true, ExplorerApp::new),
            new AppInfo("editor", "Editor", "Textdateien schreiben", 0xFF4A90E2, "✎", 260, 170, true, () -> new EditorApp(null)),
            new AppInfo("calc", "Rechner", "Taschenrechner", 0xFF6C7A89, "±", 150, 178, true, CalcApp::new),
            new AppInfo("messages", "Nachrichten", "Nachrichten an andere Spieler", 0xFF2ECC71, "✉", 250, 170, true, MessagesApp::new),
            new AppInfo("store", "App Store", "Neue Apps installieren", 0xFF1E88E5, "⬇", 250, 180, true, StoreApp::new),
            new AppInfo("settings", "Einstellungen", "Name, Hintergrund, Farben, Infos", 0xFF8E8E93, "⚙", 230, 160, true, SettingsApp::new),
            new AppInfo("bank", "Bank", "Kontostand in Groschen, Kontoauszug, Überweisungen", 0xFF14A06F, "G", 220, 200, true, BankApp::new),
            new AppInfo("techbay", "TechBay", "Marktplatz: Sachen kaufen und verkaufen", 0xFFE67E22, "$", 240, 210, true, TechBayApp::new),
            new AppInfo("browser", "Browser", "Webseiten im TechNet besuchen", 0xFF1E6FD9, "◎", 280, 220, true, BrowserApp::new),
            new AppInfo("webbuilder", "Web-Baukasten", "Eigene Webseiten bauen und bearbeiten", 0xFF16A085, "✎", 280, 230, true, WebBuilderApp::new),
            new AppInfo("taskmgr", "Task-Manager", "Offene Programme und Leistung", 0xFF34495E, "☰", 230, 150, true, TaskManagerApp::new),
            // ----- App Store -----
            new AppInfo("paint", "Paint", "Malen auf 24x16 Pixeln, als Datei speichern", 0xFFE74C3C, "✿", 260, 190, false, PaintApp::new),
            new AppInfo("snake", "Snake", "Klassiker: Schlange steuern, Äpfel essen (Pfeiltasten)", 0xFF27AE60, "§", 200, 190, false, SnakeApp::new),
            new AppInfo("mines", "Minesweeper", "Minen finden (Rechtsklick = Fahne)", 0xFF95A5A6, "✹", 180, 190, false, MinesweeperApp::new),
            new AppInfo("2048", "2048", "Zahlen schieben und verbinden (Pfeiltasten)", 0xFFF39C12, "2", 180, 200, false, GameApp2048::new),
            new AppInfo("tictactoe", "Tic-Tac-Toe", "Gegen den Computer spielen", 0xFF9B59B6, "#", 160, 180, false, TicTacToeApp::new),
            new AppInfo("weather", "Wetter", "Wetter, Uhrzeit und Mondphase in deiner Welt", 0xFF00BCD4, "☀", 200, 140, false, WeatherApp::new),
            new AppInfo("gps", "GPS", "Position, Richtung, Höhe und Biom", 0xFF16A085, "⌖", 200, 140, false, GpsApp::new),
            new AppInfo("stopwatch", "Stoppuhr", "Stoppuhr mit Rundenzeiten", 0xFFD35400, "◷", 170, 160, false, StopwatchApp::new),
            new AppInfo("contracts", "Verträge", "Strom- und Wasserverträge, Verbrauch und Kosten", 0xFF2C3E50, "⚡", 230, 190, false, ContractsApp::new),
            new AppInfo("rates", "Erzkurse", "Was der Bankautomat für Erze zahlt", 0xFFB7950B, "◆", 230, 200, false, RatesApp::new),
            new AppInfo("pong", "Pong", "Tischtennis gegen den Computer", 0xFF34495E, "●", 220, 150, false, PongApp::new),
            new AppInfo("memory", "Memory", "Paare finden", 0xFF2E86C1, "♥", 170, 190, false, MemoryApp::new),
            new AppInfo("blocks", "Blöcke", "Fallende Formen stapeln, Reihen füllen", 0xFF8E44AD, "▚", 170, 200, false, BlocksApp::new),
            new AppInfo("dice", "Würfel", "Ein oder zwei Würfel werfen", 0xFF1E8449, "⚀", 170, 130, false, DiceApp::new),
            new AppInfo("reaction", "Reaktion", "Wie schnell bist du?", 0xFFC0392B, "!", 180, 140, false, ReactionApp::new),
            new AppInfo("converter", "Umrechner", "Stapel, Kisten, Ticks, Strom und Eimer umrechnen", 0xFF5D6D7E, "≈", 200, 160, false, ConverterApp::new),
            new AppInfo("map", "Karte", "Karte der Umgebung mit Markierungen", 0xFF6D8B3A, "⌘", 200, 230, false, MapApp::new),
            new AppInfo("flappy", "Flappy Vogel", "Flattern und durch die Lücken fliegen", 0xFF29B6F6, "»", 180, 210, false, FlappyApp::new),
            new AppInfo("sudoku", "Sudoku", "Zahlenrätsel in drei Stufen", 0xFF8E44AD, "9", 190, 220, false, SudokuApp::new),
            new AppInfo("timer", "Wecker", "Kurzzeitmesser und Wecker für die Spielzeit", 0xFFFF7043, "◔", 190, 170, false, TimerApp::new),
            new AppInfo("piano", "Klavier", "Notenblock-Klavier mit Aufnahme", 0xFFE91E63, "♫", 240, 150, false, PianoApp::new),
            new AppInfo("quiz", "Quiz", "Minecraft-Wissensquiz", 0xFF3949AB, "?", 200, 200, false, QuizApp::new),
            new AppInfo("hangman", "Galgenraten", "Minecraft-Wörter erraten", 0xFF8D6E63, "A", 200, 150, false, HangmanApp::new),
            new AppInfo("calendar", "Kalender", "Spieltage und Mondkalender", 0xFFC0392B, "▦", 200, 170, false, CalendarApp::new)
    );

    public static AppInfo byId(String id) {
        for (AppInfo info : ALL) {
            if (info.id().equals(id)) {
                return info;
            }
        }
        return null;
    }
}
