package de.einfachgame.techcore.lift;

/**
 * Die Steuerung einer Motorwinde oder eines Laufwagens: welcher Befehl gilt gerade (hoch, runter, anhalten,
 * zu einem Haltepunkt fahren), welche Haltepunkte gibt es und wie wirkt ein Endanschlag. Die Klasse rechnet nur mit
 * Zahlen und kann deshalb getrennt getestet werden. Die "Position" ist bei der Winde die Seillänge und beim
 * Laufwagen die Stelle am Kranarm. Richtung -1 verkleinert die Position (Winde: heben, Wagen: zurück),
 * Richtung +1 vergrößert sie (Winde: senken, Wagen: vor).
 */
public final class LiftController {

    public static final int CMD_IDLE = 0;
    public static final int CMD_MINUS = 1;
    public static final int CMD_PLUS = 2;
    public static final int CMD_GOTO = 3;

    /** Tasten der Oberfläche. */
    public static final int BUTTON_MINUS = 0;
    public static final int BUTTON_PLUS = 1;
    public static final int BUTTON_STOP = 2;
    public static final int BUTTON_SAVE = 3;
    public static final int BUTTON_CLEAR = 4;
    /** Tasten 5 bis 8 fahren zum Haltepunkt 1 bis 4. */
    public static final int BUTTON_GOTO_FIRST = 5;

    /** Was eine Taste bewirkt hat (für die Meldung an den Spieler). */
    public enum Result {
        DONE, SAVED, STOPS_FULL, ALREADY_SAVED, STOPS_CLEARED, NO_SUCH_STOP, NO_STOPS, ALREADY_THERE
    }

    private int command = CMD_IDLE;
    private int target = StopList.NONE;
    private int pingDirection = 1;
    private int limit = 0;
    private boolean arrived = false;
    private final StopList stops = new StopList();

    // ---------- Zustand lesen ----------

    public int command() {
        return command;
    }

    /** Ziel einer Fahrt zum Haltepunkt (NONE, wenn es keins gibt). */
    public int target() {
        return target;
    }

    public int pingDirection() {
        return pingDirection;
    }

    public int limit() {
        return limit;
    }

    /** Wahr, wenn die letzte Fahrt zu einem Haltepunkt dort angekommen ist (bis zum nächsten Befehl). */
    public boolean arrived() {
        return arrived;
    }

    public StopList stops() {
        return stops;
    }

    public boolean isActive() {
        return command != CMD_IDLE;
    }

    /** Stellt gespeicherte Werte wieder her (beim Laden aus der Welt). */
    public void restore(int command, int target, int pingDirection, int limit) {
        this.command = command >= CMD_IDLE && command <= CMD_GOTO ? command : CMD_IDLE;
        this.target = target;
        this.pingDirection = pingDirection >= 0 ? 1 : -1;
        this.limit = Integer.signum(limit);
        this.arrived = false;
        if (this.command == CMD_GOTO && this.target == StopList.NONE) {
            this.command = CMD_IDLE;
        }
    }

    /** Übernimmt alles von einer anderen Steuerung (wenn ein Block mit seiner Winde weiterwandert). */
    public void copyFrom(LiftController other) {
        this.command = other.command;
        this.target = other.target;
        this.pingDirection = other.pingDirection;
        this.limit = other.limit;
        this.arrived = other.arrived;
        this.stops.copyFrom(other.stops);
    }

    // ---------- Bedienung ----------

    /** Eine Taste wurde gedrückt. "position" ist die aktuelle Position. */
    public Result handleButton(int id, int position) {
        switch (id) {
            case BUTTON_MINUS -> {
                begin(CMD_MINUS);
                return Result.DONE;
            }
            case BUTTON_PLUS -> {
                begin(CMD_PLUS);
                return Result.DONE;
            }
            case BUTTON_STOP -> {
                stop();
                return Result.DONE;
            }
            case BUTTON_SAVE -> {
                if (stops.contains(position)) {
                    return Result.ALREADY_SAVED;
                }
                return stops.add(position) ? Result.SAVED : Result.STOPS_FULL;
            }
            case BUTTON_CLEAR -> {
                stops.clear();
                return Result.STOPS_CLEARED;
            }
            default -> {
                int index = id - BUTTON_GOTO_FIRST;
                if (index < 0 || index >= StopList.MAX) {
                    return Result.NO_SUCH_STOP;
                }
                int value = stops.get(index);
                if (value == StopList.NONE) {
                    return Result.NO_SUCH_STOP;
                }
                if (value == position) {
                    stop();
                    arrived = true;
                    return Result.ALREADY_THERE;
                }
                begin(CMD_GOTO);
                target = value;
                return Result.DONE;
            }
        }
    }

    /**
     * Ruf des Aufzugs (Redstone-Signal oder Rechtsklick auf den Haken): fährt zum nächsten Haltepunkt, in
     * Fahrtrichtung. Am Ende kehrt die Fahrt um.
     */
    public Result callNextStop(int position) {
        if (stops.count() == 0) {
            return Result.NO_STOPS;
        }
        StopList.Next next = stops.next(position, pingDirection);
        if (next == null) {
            return Result.ALREADY_THERE;
        }
        begin(CMD_GOTO);
        target = next.target();
        pingDirection = next.direction();
        return Result.DONE;
    }

    /** Hält an und vergisst das Ziel. */
    public void stop() {
        command = CMD_IDLE;
        target = StopList.NONE;
    }

    private void begin(int newCommand) {
        command = newCommand;
        target = StopList.NONE;
        arrived = false;
    }

    // ---------- Schritte ----------

    /**
     * In welche Richtung soll der nächste Schritt gehen? -1, +1 oder 0 (nichts zu tun). Ist das Ziel einer Fahrt
     * zum Haltepunkt erreicht, wird angehalten und "arrived" gesetzt.
     */
    public int direction(int position) {
        return switch (command) {
            case CMD_MINUS -> -1;
            case CMD_PLUS -> 1;
            case CMD_GOTO -> {
                if (target == StopList.NONE || target == position) {
                    boolean reached = target == position;
                    stop();
                    arrived = reached;
                    yield 0;
                }
                yield target > position ? 1 : -1;
            }
            default -> 0;
        };
    }

    /** Vor einem Schritt: Steht der Haken nicht mehr am Endanschlag, entfällt die Sperre. Gibt zurück, ob gefahren werden darf. */
    public boolean mayMove(int sign, boolean atStopNow) {
        limit = LimitGate.refresh(limit, atStopNow);
        return LimitGate.allows(limit, sign);
    }

    /**
     * Nach einem gelungenen Schritt. "atStop" sagt, ob der Haken jetzt an einem Endanschlag steht. Dann ist die
     * Fahrtrichtung gesperrt und der Befehl endet. Gibt true zurück, wenn der Endanschlag erreicht wurde.
     */
    public boolean afterMove(int sign, int newPosition, boolean atStop) {
        limit = LimitGate.afterMove(atStop, sign);
        if (atStop) {
            stop();
            return true;
        }
        if (command == CMD_GOTO && newPosition == target) {
            stop();
            arrived = true;
        }
        return false;
    }
}
