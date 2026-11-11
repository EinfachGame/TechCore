package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

/** Taschenrechner mit + − × ÷, %, ±, Wurzel. Auch mit der Tastatur bedienbar. */
public class CalcApp extends OsApp {

    private static final String[][] KEYS = {
            {"C", "±", "%", "÷"},
            {"7", "8", "9", "×"},
            {"4", "5", "6", "−"},
            {"1", "2", "3", "+"},
            {"√", "0", ",", "="}
    };

    private String display = "0";
    private BigDecimal stored;
    private String op;
    private boolean fresh = true;
    private String history = "";

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF202833);
        OsUi.text(ctx, OsUi.font().plainSubstrByWidth(history, w - 8), x + w - 4 - OsUi.font().width(
                OsUi.font().plainSubstrByWidth(history, w - 8)), y + 3, 0xFF9AA6B4);
        String d = OsUi.font().plainSubstrByWidth(display, w - 8);
        OsUi.text(ctx, d, x + w - 4 - OsUi.font().width(d), y + 15, 0xFFFFFFFF);
        int top = y + 28;
        int bw = (w - 10) / 4;
        int bh = (h - 32) / 5;
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 4; c++) {
                int bx = x + 2 + c * (bw + 2);
                int by = top + r * (bh + 1);
                String k = KEYS[r][c];
                boolean hover = OsUi.inside(mx, my, bx, by, bw, bh);
                int col = c == 3 ? os.accent() : (r == 0 ? 0xFF4A5868 : 0xFF333F4D);
                ctx.fill(bx, by, bx + bw, by + bh - 1, hover ? OsUi.darker(col) : col);
                OsUi.centered(ctx, k, bx + bw / 2, by + (bh - 8) / 2, 0xFFFFFFFF);
            }
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int h = window.contentHeight();
        int bw = (w - 10) / 4;
        int bh = (h - 32) / 5;
        if (y < 28) {
            return true;
        }
        int c = (x - 2) / (bw + 2);
        int r = (y - 28) / (bh + 1);
        if (r >= 0 && r < 5 && c >= 0 && c < 4) {
            press(KEYS[r][c]);
        }
        return true;
    }

    private BigDecimal value() {
        try {
            return new BigDecimal(display.replace(',', '.'));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private void show(BigDecimal v) {
        BigDecimal r = v.round(new MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros();
        String s = r.abs().compareTo(new BigDecimal("1e12")) >= 0 ? r.toString() : r.toPlainString();
        display = s.replace('.', ',');
    }

    private void press(String k) {
        if (display.equals("Fehler") && !k.equals("C")) {
            display = "0";
        }
        switch (k) {
            case "C" -> {
                display = "0";
                stored = null;
                op = null;
                fresh = true;
                history = "";
            }
            case "±" -> {
                if (!display.equals("0")) {
                    display = display.startsWith("-") ? display.substring(1) : "-" + display;
                }
            }
            case "%" -> {
                show(value().divide(BigDecimal.valueOf(100)));
                fresh = true;
            }
            case "√" -> {
                BigDecimal v = value();
                if (v.signum() < 0) {
                    display = "Fehler";
                } else {
                    show(v.sqrt(MathContext.DECIMAL64));
                }
                fresh = true;
            }
            case "+", "−", "×", "÷" -> {
                if (op != null && !fresh) {
                    calculate();
                } else {
                    stored = value();
                }
                op = k;
                history = display + " " + k;
                fresh = true;
            }
            case "=" -> {
                if (op != null) {
                    history = history + " " + display + " =";
                    calculate();
                    op = null;
                }
                fresh = true;
            }
            case "," -> {
                if (fresh) {
                    display = "0,";
                    fresh = false;
                } else if (!display.contains(",")) {
                    display += ",";
                }
            }
            default -> {
                if (fresh || display.equals("0")) {
                    display = k;
                    fresh = false;
                } else if (display.length() < 15) {
                    display += k;
                }
            }
        }
    }

    private void calculate() {
        BigDecimal a = stored == null ? BigDecimal.ZERO : stored;
        BigDecimal b = value();
        BigDecimal r;
        switch (op) {
            case "+" -> r = a.add(b);
            case "−" -> r = a.subtract(b);
            case "×" -> r = a.multiply(b);
            default -> {
                if (b.signum() == 0) {
                    display = "Fehler";
                    stored = null;
                    return;
                }
                r = a.divide(b, MathContext.DECIMAL64);
            }
        }
        stored = r;
        show(r);
    }

    @Override
    public boolean key(KeyEvent input) {
        int k = input.key();
        if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) {
            press("=");
            return true;
        }
        if (k == InputConstants.KEY_BACKSPACE) {
            if (!fresh && display.length() > 1) {
                display = display.substring(0, display.length() - 1);
            } else {
                display = "0";
            }
            return true;
        }
        if (k == InputConstants.KEY_DELETE) {
            press("C");
            return true;
        }
        return false;
    }

    @Override
    public boolean chr(CharacterEvent input) {
        String s = input.codepointAsString();
        switch (s) {
            case "0", "1", "2", "3", "4", "5", "6", "7", "8", "9" -> press(s);
            case "+" -> press("+");
            case "-" -> press("−");
            case "*", "x" -> press("×");
            case "/", ":" -> press("÷");
            case ",", "." -> press(",");
            case "=" -> press("=");
            case "%" -> press("%");
            default -> {
                return false;
            }
        }
        return true;
    }
}
