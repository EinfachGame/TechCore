package de.einfachgame.techcore.reactor;

import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.logistics.SimpleInventoryBlockEntity;
import de.einfachgame.techcore.oil.MonitorTerminalBlock;
import de.einfachgame.techcore.registry.ModReactor;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Das Gehirn des Kernreaktors (rein fiktive Spielmechanik).
 *
 * <p>Wärme: Jeder Kern macht 40 Wärme je Tick, gebremst durch die Steuerstäbe (Einfahrtiefe 0-100 %; ein Stab regelt
 * einen Kern – mit weniger Stäben als Kernen lässt sich der Reaktor nie ganz abschalten). Kühlung: Kerne 2,
 * Kühlrohre 8, Wärmetauscher 16 Wärme je Tick, aber nur, wenn Kühlwasser da ist und das Wasser heiß genug zum
 * Verdampfen ist (ab etwa 100 °C, voll ab 240 °C). 1 Wärme verbraucht 0,25 mB Wasser und macht 2 mB Dampf; der
 * Dampf geht über die Dampf-Auslässe zu den Reaktorturbinen (Strom). Ist der Dampfspeicher voll, kühlt nichts mehr.
 *
 * <p>Sicherheit: ab 800 °C Alarm, ab 1000 °C automatische Notabschaltung (abschaltbar), ab 1200 °C Störfall:
 * Explosion, Kerne und Teile werden zu Reaktorschutt, der Reaktor muss neu aufgebaut werden. Brennstoff:
 * Reaktor-Brennelemente in den 4 Plätzen (auch per Trichter), sie brennen langsam ab.
 */
public class ReactorControllerBlockEntity extends SimpleInventoryBlockEntity implements MonitorTerminalBlock.Reporter {

    public static final int WARN = 800;
    public static final int SCRAM_TEMP = 1000;
    public static final int MELTDOWN = 1200;
    public static final int HEAT_PER_CORE = 40;
    public static final int FUEL_HEAT_PER_POINT = 20_000;
    public static final int PROPERTY_COUNT = 20;

    public static final int BUTTON_START = 0;
    public static final int BUTTON_SCRAM = 1;
    public static final int BUTTON_RODS_DOWN10 = 2;
    public static final int BUTTON_RODS_UP10 = 3;
    public static final int BUTTON_AUTO = 4;
    public static final int BUTTON_CHECK = 5;

    private final FluidTank water = new FluidTank(32_000, FluidType.WATER);
    private final FluidTank steam = new FluidTank(64_000, FluidType.STEAM);
    private ReactorStructure structure;
    private double temperature = 20;
    private int rods = 100;
    private boolean running;
    private boolean autoScram = true;
    private boolean damaged;
    private int heatGen;
    private int heatOut;
    private long totalHeat;
    private int fuelAcc;
    private int status; // 0 aus, 1 läuft, 2 Aufbau fehlerhaft, 3 kein Brennstoff, 4 Notabschaltung, 5 zerstört
    private int lastSteamPerSec;
    private int steamAcc;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            ReactorStructure s = structure;
            BlockPos e = s == null ? BlockPos.ZERO : s.errorAt.subtract(worldPosition);
            return switch (i) {
                case 0 -> (int) Math.round(temperature);
                case 1 -> rods;
                case 2 -> water.amount();
                case 3 -> steam.amount() / 2;
                case 4 -> heatGen;
                case 5 -> heatOut;
                case 6 -> status;
                case 7 -> s == null ? ReactorStructure.ERR_NOT_CLOSED : s.error;
                case 8 -> e.getX();
                case 9 -> e.getY();
                case 10 -> e.getZ();
                case 11 -> s == null ? 0 : s.cores;
                case 12 -> s == null ? 0 : s.rods;
                case 13 -> s == null ? 0 : s.tubes;
                case 14 -> s == null ? 0 : s.exchangers;
                case 15 -> autoScram ? 1 : 0;
                case 16 -> running ? 1 : 0;
                case 17 -> lastSteamPerSec / 10;
                case 18 -> (int) Math.min(30000, totalHeat * 5 / 1_000_000); // Energie in Mio. (ca.)
                case 19 -> fuelLeft();
                default -> 0;
            };
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return PROPERTY_COUNT;
        }
    };

    public ReactorControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModReactor.CONTROLLER_ENTITY, pos, state, 4, "block.techcore.reactor_controller");
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(ModReactor.FUEL_CELL);
    }

    /** Auch vom Kontrollterminal aus (bis 24 Blöcke) bedienbar. */
    @Override
    public boolean stillValid(Player player) {
        return !isRemoved() && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5) <= 24 * 24;
    }

    private int fuelLeft() {
        int sum = 0;
        for (ItemStack s : items) {
            if (s.is(ModReactor.FUEL_CELL)) {
                sum += s.getMaxDamage() - s.getDamageValue();
            }
        }
        return sum;
    }

    FluidTank water() {
        return water;
    }

    FluidTank steam() {
        return steam;
    }

    public void recheck() {
        if (level == null) {
            return;
        }
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        structure = ReactorStructure.check(level, worldPosition, facing);
        if (structure.valid()) {
            for (BlockPos p : structure.inlets) {
                if (level.getBlockEntity(p) instanceof ReactorPortBlockEntity port) {
                    port.link(worldPosition);
                }
            }
            for (BlockPos p : structure.outlets) {
                if (level.getBlockEntity(p) instanceof ReactorPortBlockEntity port) {
                    port.link(worldPosition);
                }
            }
            if (damaged) {
                damaged = false; // neu aufgebaut: repariert
            }
        }
    }

    public void handleButton(Player player, int id) {
        switch (id) {
            case BUTTON_START -> {
                if (!running) {
                    recheck();
                }
                running = !running && !damaged && structure != null && structure.valid();
                if (running) {
                    rods = Math.min(rods, 50);   // beim Start Stäbe halb herausfahren, sonst entsteht keine Wärme
                }
            }
            case BUTTON_SCRAM -> scram();
            case BUTTON_RODS_DOWN10 -> rods = Math.max(0, rods - 10);
            case BUTTON_RODS_UP10 -> rods = Math.min(100, rods + 10);
            case BUTTON_AUTO -> autoScram = !autoScram;
            case BUTTON_CHECK -> recheck();
            default -> {
            }
        }
        setChanged();
    }

    public void scram() {
        rods = 100;
        running = false;
        status = 4;
        setChanged();
    }

    /** Not-Aus: alle Reaktoren im Umkreis von 12 Blöcken abschalten. */
    public static void scramNear(ServerLevel level, BlockPos pos, Player player) {
        int found = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-12, -8, -12), pos.offset(12, 8, 12))) {
            if (level.getBlockEntity(p) instanceof ReactorControllerBlockEntity c) {
                c.scram();
                found++;
            }
        }
        level.playSound(null, pos, ModReactor.ALARM_SOUND, SoundSource.BLOCKS, 1.0f, 0.8f);
        if (player != null) {
            player.sendOverlayMessage(Component.translatable("message.techcore.reactor.scram", found)
                    .withStyle(ChatFormatting.RED));
        }
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ReactorControllerBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        if (be.structure == null || (world.getGameTime() + pos.asLong()) % 40 == 0) {
            be.recheck();
        }
        ReactorStructure s = be.structure;
        boolean valid = s != null && s.valid();
        // Wärmeerzeugung
        be.heatGen = 0;
        if (be.damaged) {
            be.status = 5;
            be.running = false;
        } else if (!valid) {
            be.status = 2;
            be.running = false;
        } else if (be.running) {
            ItemStack fuel = be.firstFuel();
            if (fuel.isEmpty()) {
                be.status = 3;
            } else {
                int controlled = Math.min(s.cores, s.rods);
                double insertion = be.rods / 100.0;
                double active = s.cores - controlled * insertion;
                be.heatGen = (int) Math.round(HEAT_PER_CORE * active);
                be.fuelAcc += be.heatGen;
                while (be.fuelAcc >= FUEL_HEAT_PER_POINT && !fuel.isEmpty()) {
                    be.fuelAcc -= FUEL_HEAT_PER_POINT;
                    fuel.setDamageValue(fuel.getDamageValue() + 1);
                    if (fuel.getDamageValue() >= fuel.getMaxDamage()) {
                        fuel.shrink(1);
                    }
                }
                be.status = 1;
            }
        } else if (be.status != 4) {
            be.status = 0;
        }
        if (be.status != 1 && valid && !be.damaged) {
            // auch abgeschaltet bleibt Restwärme in nicht voll geregelten Kernen
            int uncontrolled = Math.max(0, s.cores - s.rods);
            if (uncontrolled > 0 && !be.firstFuel().isEmpty()) {
                be.heatGen = HEAT_PER_CORE * uncontrolled;
            }
        }
        // Kühlung
        double capacity = 20 + (valid ? s.volume * 4 + s.reinforced * 2 : 0);
        double heat = be.temperature * capacity + be.heatGen;
        int coolCap = valid ? s.cores * 2 + s.tubes * 8 + s.exchangers * 16 : 0;
        double boil = Math.max(0, Math.min(1, (be.temperature - 90) / 150.0));
        int removable = (int) Math.floor(coolCap * boil);
        removable = Math.min(removable, be.water.amount() * 4);
        removable = Math.min(removable, be.steam.free() / 2);
        if (removable > 0) {
            be.water.extract(FluidType.WATER, (removable + 3) / 4, false);
            be.steam.insert(FluidType.STEAM, removable * 2, false);
            be.steamAcc += removable * 2;
        }
        be.heatOut = removable;
        heat -= removable;
        heat -= Math.max(0, be.temperature - 20) * 0.02 * capacity / 20; // Abstrahlung
        be.temperature = Math.max(20, heat / capacity);
        be.totalHeat += removable;
        if (world.getGameTime() % 20 == 0) {
            be.lastSteamPerSec = be.steamAcc;
            be.steamAcc = 0;
        }
        // Sicherheit
        if (be.temperature >= WARN && world.getGameTime() % 40 == 0) {
            server.playSound(null, pos, ModReactor.ALARM_SOUND, SoundSource.BLOCKS, 2.0f, 1.0f);
            for (ServerPlayer p : server.players()) {
                if (p.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < 48 * 48) {
                    p.sendOverlayMessage(Component.translatable("message.techcore.reactor.warn",
                            (int) be.temperature).withStyle(ChatFormatting.RED));
                }
            }
        }
        if (be.autoScram && be.temperature >= SCRAM_TEMP && be.running) {
            be.scram();
        }
        if (be.temperature >= MELTDOWN && valid) {
            be.meltdown(server);
        }
        boolean active = be.status == 1;
        if (state.getValue(BlockStateProperties.POWERED) != active) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, active), Block.UPDATE_CLIENTS);
        }
        if (active && world.getGameTime() % 20 == 0) {
            be.setChanged();
        }
    }

    private ItemStack firstFuel() {
        for (ItemStack s : items) {
            if (s.is(ModReactor.FUEL_CELL)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Störfall (rein fiktiv): Explosion, Schutt, Reaktor zerstört. */
    private void meltdown(ServerLevel server) {
        ReactorStructure s = structure;
        damaged = true;
        running = false;
        status = 5;
        temperature = 300;
        water.set(FluidType.NONE, 0);
        steam.set(FluidType.NONE, 0);
        var rnd = server.getRandom();
        BlockState debris = ModReactor.DEBRIS.defaultBlockState();
        for (BlockPos p : s.interior) {
            BlockState b = server.getBlockState(p);
            if (b.getBlock() instanceof ReactorPartBlock part
                    && (part.role == ReactorPartBlock.Role.CORE || rnd.nextFloat() < 0.6f)) {
                server.setBlock(p, debris, Block.UPDATE_ALL);
            }
        }
        List<BlockPos> shell = s.shell;
        for (BlockPos p : shell) {
            BlockState b = server.getBlockState(p);
            boolean strong = b.getBlock() instanceof ReactorPartBlock part
                    && part.role == ReactorPartBlock.Role.REINFORCED;
            if (!p.equals(worldPosition) && rnd.nextFloat() < (strong ? 0.08f : 0.3f)) {
                server.setBlock(p, debris, Block.UPDATE_ALL);
            }
        }
        BlockPos c = s.interior.get(s.interior.size() / 2);
        server.explode(null, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 4.0f + s.cores * 0.5f, true,
                Level.ExplosionInteraction.BLOCK);
        server.sendParticles(ParticleTypes.LARGE_SMOKE, c.getX() + 0.5, c.getY() + 2, c.getZ() + 0.5, 60, 2, 2, 2, 0.05);
        for (ServerPlayer p : server.players()) {
            if (p.distanceToSqr(c.getX(), c.getY(), c.getZ()) < 96 * 96) {
                p.sendSystemMessage(Component.translatable("message.techcore.reactor.meltdown")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            }
        }
        recheck();
        setChanged();
    }

    @Override
    public Component report(ServerLevel level) {
        return Component.translatable("message.techcore.reactor.report",
                Component.translatable("gui.techcore.reactor.status." + status), (int) temperature, rods,
                lastSteamPerSec, water.amount());
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        water.write(view, "Wasser");
        steam.write(view, "Dampf");
        view.putDouble("Temperatur", temperature);
        view.putInt("Stäbe", rods);
        view.putInt("Laeuft", running ? 1 : 0);
        view.putInt("Auto", autoScram ? 1 : 0);
        view.putInt("Zerstoert", damaged ? 1 : 0);
        view.putLong("Waerme", totalHeat);
        view.putInt("Abbrand", fuelAcc);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        water.read(view, "Wasser");
        steam.read(view, "Dampf");
        temperature = view.getDoubleOr("Temperatur", 20);
        rods = Math.max(0, Math.min(100, view.getIntOr("Stäbe", 100)));
        running = view.getIntOr("Laeuft", 0) == 1;
        autoScram = view.getIntOr("Auto", 1) == 1;
        damaged = view.getIntOr("Zerstoert", 0) == 1;
        totalHeat = view.getLongOr("Waerme", 0L);
        fuelAcc = view.getIntOr("Abbrand", 0);
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
        return new ReactorMenu(syncId, inv, this, data, this);
    }
}
