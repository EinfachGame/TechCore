package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Minecraft-Quiz: 10 zufällige Fragen, je 4 Antworten. Rekord wird gespeichert. */
public class QuizApp extends OsApp {

    /** Frage, richtige Antwort, dann drei falsche. */
    private static final String[][] QUESTIONS = {
            {"Wie viele Blöcke passen in einen Stapel?", "64", "16", "32", "100"},
            {"Was braucht man, um Diamanten abzubauen?", "Eisenspitzhacke", "Steinspitzhacke", "Holzspitzhacke", "Schaufel"},
            {"Woraus baut man ein Netherportal?", "Obsidian", "Bruchstein", "Netherrack", "Glas"},
            {"Wie lange dauert ein Minecraft-Tag?", "20 Minuten", "10 Minuten", "60 Minuten", "5 Minuten"},
            {"Was lässt Creeper explodieren?", "Sie kommen nah", "Wasser", "Sonnenlicht", "Musik"},
            {"Welches Erz gibt Redstone?", "Redstone-Erz", "Kupfererz", "Lapis-Erz", "Kohleerz"},
            {"Was frisst ein Schaf?", "Gras", "Fleisch", "Steine", "Blumen"},
            {"Womit zähmt man einen Wolf?", "Knochen", "Fisch", "Weizen", "Karotte"},
            {"Was braucht ein Zaubertisch?", "Bücherregale", "Truhen", "Öfen", "Fackeln"},
            {"Wie viel Herz hat ein Spieler?", "10", "20", "5", "15"},
            {"Was droppt eine Spinne?", "Faden", "Knochen", "Leder", "Federn"},
            {"Woraus craftet man Glas?", "Sand im Ofen", "Eis", "Kies", "Quarz"},
            {"In welcher Dimension lebt der Enderdrache?", "Das Ende", "Nether", "Oberwelt", "Höhlen"},
            {"Was macht ein Leuchtfeuer?", "Gibt Effekte", "Explodiert", "Heilt Werkzeug", "Spawnt Mobs"},
            {"Wie viele Eisenbarren für einen Amboss?", "31", "9", "24", "12"},
            {"Was braucht eine Pflanze zum Wachsen?", "Licht", "Lava", "Schnee", "Kies"},
            {"Wie heißt die Währung in TechCore?", "Groschen", "Taler", "Coins", "Smaragde"},
            {"Was braucht ein PC in TechCore für Netz?", "Funkmast", "Kabeltrommel", "Akku", "Motor"},
            {"Wie viele Webseiten hält ein Webserver?", "3", "1", "10", "unendlich"},
            {"Was braucht jedes selbst gebaute Handy?", "Prozessor", "Lautsprecher", "LED", "Kamera"},
            {"Welcher Mob schleicht lautlos?", "Creeper", "Zombie", "Skelett", "Spinne"},
            {"Was schützt vor Fallschaden?", "Wasser", "Kies", "Sand", "Erde"}};

    private final Random random = new Random();
    private final List<Integer> order = new ArrayList<>();
    private List<String> answers = new ArrayList<>();
    private int index;
    private int score;
    private int chosen = -1;
    private int wait;
    private boolean finished;

    @Override
    protected void onOpen() {
        start();
    }

    private void start() {
        order.clear();
        for (int i = 0; i < QUESTIONS.length; i++) {
            order.add(i);
        }
        Collections.shuffle(order, random);
        index = 0;
        score = 0;
        finished = false;
        prepare();
    }

    private void prepare() {
        String[] q = QUESTIONS[order.get(index)];
        answers = new ArrayList<>(List.of(q[1], q[2], q[3], q[4]));
        Collections.shuffle(answers, random);
        chosen = -1;
    }

    @Override
    public void tick() {
        if (wait > 0 && --wait == 0) {
            index++;
            if (index >= 10) {
                finished = true;
                if (score > os.storage().getInt("quiz", 0)) {
                    os.storage().putInt("quiz", score);
                    os.save();
                }
            } else {
                prepare();
            }
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fillGradient(x, y, x + w, y + h, 0xFF3949AB, 0xFF1A237E);
        if (finished) {
            OsUi.centered(ctx, "Fertig!", x + w / 2, y + 20, 0xFFFFFFFF);
            ctx.pose().pushMatrix();
            ctx.pose().translate(x + w / 2f, y + 36f);
            ctx.pose().scale(3f, 3f);
            OsUi.centered(ctx, score + "/10", 0, 0, 0xFFFFD54F);
            ctx.pose().popMatrix();
            OsUi.centered(ctx, "Rekord: " + os.storage().getInt("quiz", 0) + "/10", x + w / 2, y + 70, 0xFFC5CAE9);
            OsUi.button(ctx, x + w / 2 - 40, y + 90, 80, 16, "Nochmal", OsUi.inside(mx, my, x + w / 2 - 40, y + 90, 80, 16),
                    0xFFFFB300);
            return;
        }
        String[] q = QUESTIONS[order.get(index)];
        OsUi.text(ctx, "Frage " + (index + 1) + "/10", x + 6, y + 4, 0xFFC5CAE9);
        String pts = score + " Punkte";
        OsUi.text(ctx, pts, x + w - 6 - OsUi.font().width(pts), y + 4, 0xFFFFD54F);
        int qh = OsUi.wrapped(ctx, q[0], x + 8, y + 18, w - 16, 0xFFFFFFFF);
        int ay = y + 24 + qh;
        int ah = Math.max(16, Math.min(24, (y + h - ay - 4) / 4 - 4));
        for (int i = 0; i < 4; i++) {
            int by = ay + i * (ah + 4);
            boolean hover = OsUi.inside(mx, my, x + 8, by, w - 16, ah);
            int c = 0xFF5C6BC0;
            if (chosen >= 0) {
                if (answers.get(i).equals(q[1])) {
                    c = 0xFF43A047;
                } else if (i == chosen) {
                    c = 0xFFE53935;
                }
            } else if (hover) {
                c = 0xFF7986CB;
            }
            OsUi.roundRect(ctx, x + 8, by, w - 16, ah, 6, c);
            OsUi.centered(ctx, OsUi.font().plainSubstrByWidth(answers.get(i), w - 24), x + w / 2, by + (ah - 8) / 2,
                    0xFFFFFFFF);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int h = window.contentHeight();
        if (finished) {
            if (OsUi.inside(x, y, w / 2 - 40, 90, 80, 16)) {
                start();
            }
            return true;
        }
        if (chosen >= 0) {
            return true;
        }
        String[] q = QUESTIONS[order.get(index)];
        int qh = OsUi.font().split(net.minecraft.network.chat.Component.literal(q[0]), Math.max(10, w - 16)).size() * 10;
        int ay = 24 + qh;
        int ah = Math.max(16, Math.min(24, (h - ay - 4) / 4 - 4));
        for (int i = 0; i < 4; i++) {
            if (OsUi.inside(x, y, 8, ay + i * (ah + 4), w - 16, ah)) {
                chosen = i;
                if (answers.get(i).equals(q[1])) {
                    score++;
                }
                os.clickSound();
                wait = 25;
                return true;
            }
        }
        return true;
    }
}
