package de.einfachgame.techcoreplugin.dev;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ProgramVm {
   public static final int MAX_BLOCKS = 300;
   public static final int MAX_VARS = 64;
   public static final int MAX_VALUE = 256;
   public static final int MAX_LOOP = 1000;
   public static final int MAX_CONSOLE = 14;
   private final String name;
   private final List<String[]> code = new ArrayList();
   private int[] jump;
   private final Map<String, String> vars = new LinkedHashMap();
   private final Deque<int[]> loops = new ArrayDeque();
   private final List<String> console = new ArrayList();
   private int pc;
   private int wait;
   private boolean running;
   private String error;
   private long steps;

   private ProgramVm(String name) {
      this.name = name;
   }

   public static ProgramVm compile(String name, String json) {
      ProgramVm vm = new ProgramVm(name);
      JsonObject o = JsonParser.parseString(json).getAsJsonObject();
      JsonArray b = o.getAsJsonArray("b");
      if (b != null && !b.isEmpty()) {
         if (b.size() > 300) {
            throw new IllegalArgumentException("Zu viele Bausteine (höchstens 300).");
         } else {
            for(JsonElement e : b) {
               JsonArray a = e.getAsJsonArray();
               String[] s = new String[a.size()];

               for(int i = 0; i < s.length; ++i) {
                  String v = a.get(i).getAsString();
                  s[i] = v.length() > 256 ? v.substring(0, 256) : v;
               }

               if (s.length == 0 || !ProgramVm.Blocks.known(s[0])) {
                  throw new IllegalArgumentException("Unbekannter Baustein: " + (s.length == 0 ? "?" : s[0]));
               }

               vm.code.add(s);
            }

            if (!((String[])vm.code.get(0))[0].equals("start")) {
               throw new IllegalArgumentException("Ein Programm beginnt mit dem Baustein \"Start\".");
            } else {
               vm.jump = new int[vm.code.size()];
               Deque<Integer> open = new ArrayDeque();

               for(int i = 0; i < vm.code.size(); ++i) {
                  switch (((String[])vm.code.get(i))[0]) {
                     case "if":
                     case "repeat":
                        open.push(i);
                        break;
                     case "else":
                        if (open.isEmpty() || !((String[])vm.code.get((Integer)open.peek()))[0].equals("if")) {
                           throw new IllegalArgumentException("\"Sonst\" ohne passendes \"Wenn\" (Baustein " + (i + 1) + ").");
                        }

                        vm.jump[(Integer)open.pop()] = i;
                        open.push(i);
                        break;
                     case "end":
                        if (open.isEmpty()) {
                           throw new IllegalArgumentException("\"Ende\" ohne Anfang (Baustein " + (i + 1) + ").");
                        }

                        int start = (Integer)open.pop();
                        vm.jump[start] = i;
                        vm.jump[i] = start;
                  }
               }

               if (!open.isEmpty()) {
                  int var10002 = (Integer)open.peek();
                  throw new IllegalArgumentException("Es fehlt ein \"Ende\" für Baustein " + (var10002 + 1) + ".");
               } else {
                  return vm;
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Das Programm ist leer.");
      }
   }

   public void start() {
      this.pc = 0;
      this.wait = 0;
      this.loops.clear();
      this.vars.clear();
      this.error = null;
      this.running = true;
      this.steps = 0L;
      this.log("▶ " + this.name + " gestartet");
   }

   public void stop(String why) {
      if (this.running) {
         this.running = false;
         this.log("■ " + why);
      }

   }

   public boolean running() {
      return this.running;
   }

   public String name() {
      return this.name;
   }

   public String error() {
      return this.error;
   }

   public long steps() {
      return this.steps;
   }

   public List<String> console() {
      return this.console;
   }

   public Map<String, String> vars() {
      return this.vars;
   }

   public void log(String line) {
      this.console.add(line.length() > 80 ? line.substring(0, 80) : line);

      while(this.console.size() > 14) {
         this.console.remove(0);
      }

   }

   /** KiezCraft: gibt zurück, wie viele Schritte gelaufen sind (für die Rechengrenze je Spieler, siehe DevNet). */
   public int tick(int opsPerTick, Host host) {
      int ops = 0;
      if (this.running) {
         if (this.wait > 0) {
            --this.wait;
         } else {
            for(; ops < opsPerTick && this.running; ++ops) {
               if (this.pc >= this.code.size()) {
                  this.stop("fertig");
                  return ops;
               }

               String[] c = (String[])this.code.get(this.pc);
               ++this.steps;

               try {
                  if (!this.step(c, host)) {
                     return ops + 1;
                  }
               } catch (RuntimeException e) {
                  int var10001 = this.pc + 1;
                  this.error = "Baustein " + var10001 + ": " + e.getMessage();
                  this.stop("Fehler – " + this.error);
                  return ops + 1;
               }
            }

         }
      }

      return ops;
   }

   private boolean step(String[] c, Host host) {
      switch (c[0]) {
         case "start":
         case "else_marker": {
            ++this.pc;
            break;
         }
         case "stop": {
            this.stop("beendet (Stopp)");
            break;
         }
         case "wait": {
            this.wait = (int)Math.max((double)1.0F, Math.min((double)72000.0F, num(this.arg(c, 1))));
            ++this.pc;
            return false;
         }
         case "repeat": {
            int n = (int)num(this.arg(c, 1));
            int count = n <= 0 ? -1 : Math.min(1000, n);
            this.loops.push(new int[]{this.pc, count});
            ++this.pc;
            break;
         }
         case "if": {
            boolean ok = compare(this.arg(c, 1), raw(c, 2), this.arg(c, 3));
            this.pc = ok ? this.pc + 1 : this.jump[this.pc] + 1;
            break;
         }
         case "else": {
            this.pc = this.jump[this.pc] + 1;
            break;
         }
         case "end": {
            int start = this.jump[this.pc];
            if (((String[])this.code.get(start))[0].equals("repeat") && !this.loops.isEmpty() && ((int[])this.loops.peek())[0] == start) {
               int[] l = (int[])this.loops.peek();
               if (l[1] < 0 || --l[1] > 0) {
                  this.pc = start + 1;
                  return true;
               }

               this.loops.pop();
            }

            ++this.pc;
            break;
         }
         case "set": {
            String var = varName(raw(c, 1));
            String op = raw(c, 2);
            String v = this.arg(c, 3);
            String old = (String)this.vars.getOrDefault(var, "0");
            String var10000;
            switch (op) {
               case "+":
                  var10000 = fmt(num(old) + num(v));
                  break;
               case "-":
                  var10000 = fmt(num(old) - num(v));
                  break;
               case "*":
                  var10000 = fmt(num(old) * num(v));
                  break;
               case "/":
                  double d = num(v);
                  if (d == (double)0.0F) {
                     throw new IllegalArgumentException("Teilen durch 0");
                  }

                  var10000 = fmt(num(old) / d);
                  break;
               case "%":
                  var10000 = fmt(num(v) == (double)0.0F ? (double)0.0F : num(old) % num(v));
                  break;
               case "&":
                  var10000 = old + v;
                  break;
               default:
                  var10000 = v;
            }

            String result = var10000;
            this.setVar(var, result);
            ++this.pc;
            break;
         }
         case "number": {
            this.setVar(varName(raw(c, 1)), fmt(num(this.arg(c, 2))));
            ++this.pc;
            break;
         }
         case "text": {
            this.setVar(varName(raw(c, 1)), this.arg(c, 2));
            ++this.pc;
            break;
         }
         case "bool": {
            String v = this.arg(c, 2).toLowerCase();
            this.setVar(varName(raw(c, 1)), !v.equals("wahr") && !v.equals("true") && !v.equals("1") ? "falsch" : "wahr");
            ++this.pc;
            break;
         }
         case "random": {
            int lo = (int)num(this.arg(c, 2));
            int hi = (int)num(this.arg(c, 3));
            if (hi < lo) {
               int t = lo;
               lo = hi;
               hi = t;
            }

            this.setVar(varName(raw(c, 1)), String.valueOf(lo + (int)(Math.random() * (double)(hi - lo + 1))));
            ++this.pc;
            break;
         }
         case "print": {
            this.log(this.arg(c, 1));
            ++this.pc;
            break;
         }
         default: {
            String[] args = new String[Math.max(0, c.length - 1)];

            for(int i = 1; i < c.length; ++i) {
               args[i - 1] = ProgramVm.Blocks.isVarSlot(c[0], i) ? raw(c, i) : this.arg(c, i);
            }

            String r = host.action(this, c[0], args);
            if ("WAIT".equals(r)) {
               return false;
            }

            if (r != null) {
               throw new IllegalArgumentException(r);
            }

            ++this.pc;
            return !ProgramVm.Blocks.slow(c[0]);
         }
      }

      return true;
   }

   private static String raw(String[] c, int i) {
      return i < c.length ? c[i] : "";
   }

   private String arg(String[] c, int i) {
      return this.value(raw(c, i));
   }

   public String value(String s) {
      if (s.startsWith("$") && s.indexOf(36, 1) < 0 && s.indexOf(32) < 0) {
         return (String)this.vars.getOrDefault(s.substring(1), "0");
      } else if (s.indexOf(123) < 0) {
         return s;
      } else {
         StringBuilder out = new StringBuilder();

         int b;
         for(int i = 0; i < s.length(); i = b + 1) {
            int a = s.indexOf(123, i);
            b = a < 0 ? -1 : s.indexOf(125, a);
            if (a < 0 || b < 0) {
               out.append(s, i, s.length());
               break;
            }

            out.append(s, i, a).append((String)this.vars.getOrDefault(s.substring(a + 1, b), ""));
         }

         return out.length() > 256 ? out.substring(0, 256) : out.toString();
      }
   }

   public void setVar(String name, String value) {
      if (name.isEmpty()) {
         throw new IllegalArgumentException("Variable ohne Namen");
      } else if (!this.vars.containsKey(name) && this.vars.size() >= 64) {
         throw new IllegalArgumentException("Zu viele Variablen (höchstens 64)");
      } else {
         this.vars.put(name, value.length() > 256 ? value.substring(0, 256) : value);
      }
   }

   public static String varName(String s) {
      String n = s.startsWith("$") ? s.substring(1) : s;
      n = n.replaceAll("[^A-Za-z0-9_äöüÄÖÜß]", "");
      return n.length() > 24 ? n.substring(0, 24) : n;
   }

   public static double num(String s) {
      try {
         return Double.parseDouble(s.trim().replace(',', '.'));
      } catch (NumberFormatException var2) {
         return !s.equalsIgnoreCase("wahr") && !s.equalsIgnoreCase("true") ? (double)0.0F : (double)1.0F;
      }
   }

   private static boolean isNum(String s) {
      try {
         Double.parseDouble(s.trim().replace(',', '.'));
         return true;
      } catch (NumberFormatException var2) {
         return false;
      }
   }

   public static String fmt(double d) {
      if (!Double.isNaN(d) && !Double.isInfinite(d)) {
         return d == Math.rint(d) && Math.abs(d) < 1.0E15 ? String.valueOf((long)d) : String.format(Locale.ROOT, "%.3f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
      } else {
         return "0";
      }
   }

   static boolean compare(String a, String op, String b) {
      if (isNum(a) && isNum(b)) {
         double x = num(a);
         double y = num(b);
         boolean var9;
         switch (op) {
            case "!=":
            case "≠":
               var9 = x != y;
               break;
            case "<":
               var9 = x < y;
               break;
            case ">":
               var9 = x > y;
               break;
            case "<=":
            case "≤":
               var9 = x <= y;
               break;
            case ">=":
            case "≥":
               var9 = x >= y;
               break;
            default:
               var9 = x == y;
         }

         return var9;
      } else {
         boolean var10000;
         switch (op) {
            case "!=":
            case "≠":
               var10000 = !a.equalsIgnoreCase(b);
               break;
            case "enthält":
            case "contains":
               var10000 = a.toLowerCase().contains(b.toLowerCase());
               break;
            case "<":
               var10000 = a.compareToIgnoreCase(b) < 0;
               break;
            case ">":
               var10000 = a.compareToIgnoreCase(b) > 0;
               break;
            default:
               var10000 = a.equalsIgnoreCase(b);
         }

         return var10000;
      }
   }

   public static final class Blocks {
      public static final Map<String, String[]> ALL = new LinkedHashMap();

      private Blocks() {
      }

      private static void def(String type, String... fields) {
         ALL.put(type, fields);
      }

      public static boolean known(String type) {
         return ALL.containsKey(type);
      }

      static boolean isVarSlot(String type, int index) {
         String[] f = (String[])ALL.get(type);
         return f != null && index - 1 < f.length && f[index - 1].startsWith("*");
      }

      static boolean slow(String type) {
         return !type.equals("redstone_in") && !type.equals("receive") && !type.equals("user");
      }

      static {
         def("start");
         def("stop");
         def("wait", "Ticks");
         def("repeat", "Anzahl (0 = endlos)");
         def("if", "Wert", "Vergleich", "Wert");
         def("else");
         def("end");
         def("set", "*Variable", "Rechnung (= + - * / % &)", "Wert");
         def("number", "*Variable", "Zahl");
         def("text", "*Variable", "Text");
         def("bool", "*Variable", "wahr/falsch");
         def("random", "*Variable", "von", "bis");
         def("print", "Text");
         def("machine", "X", "Y", "Z", "an/aus");
         def("read_energy", "X", "Y", "Z", "*Variable");
         def("transfer_energy", "Zähler X", "Y", "Z", "Abgabe je Tick");
         def("read_tank", "X", "Y", "Z", "*Variable");
         def("transfer_fluid", "von (nord/süd/ost/west/oben/unten)", "nach", "mB");
         def("detect_item", "X", "Y", "Z", "Gegenstand", "*Variable");
         def("read_inventory", "X", "Y", "Z", "*Variable");
         def("conveyor", "X", "Y", "Z", "an/aus");
         def("redstone_out", "Hebel X", "Y", "Z", "an/aus");
         def("redstone_in", "X", "Y", "Z", "*Variable");
         def("monitor", "Monitor-Kanal", "Text");
         def("send", "Kanal", "Wert");
         def("receive", "Kanal", "*Variable");
         def("connect", "Server (Adresse)", "*Variable");
         def("site", "Adresse", "*Variable");
         def("db_get", "Datenbank", "Schlüssel", "*Variable");
         def("db_set", "Datenbank", "Schlüssel", "Wert");
         def("user", "*Variable");
         def("message", "Spieler", "Text");
      }
   }

   public interface Host {
      String action(ProgramVm var1, String var2, String[] var3);
   }
}
