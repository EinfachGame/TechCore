package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.registry.ModBlocks;
import de.einfachgame.techcore.registry.ModCables;
import de.einfachgame.techcore.registry.ModCars;
import de.einfachgame.techcore.registry.ModComputers;
import de.einfachgame.techcore.registry.ModConstruct;
import de.einfachgame.techcore.registry.ModDeco;
import de.einfachgame.techcore.registry.ModEconomy;
import de.einfachgame.techcore.registry.ModElectronics;
import de.einfachgame.techcore.registry.ModLogistics;
import de.einfachgame.techcore.registry.ModFactory;
import de.einfachgame.techcore.registry.ModControl;
import de.einfachgame.techcore.registry.ModRopeways;
import de.einfachgame.techcore.registry.ModWinter;
import de.einfachgame.techcore.registry.ModTrains;
import de.einfachgame.techcore.registry.ModSecurity;
import de.einfachgame.techcore.registry.ModOil;
import de.einfachgame.techcore.registry.ModReactor;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.registry.ModGuide;
import de.einfachgame.techcore.registry.ModIndustry;
import de.einfachgame.techcore.registry.ModLifts;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.registry.ModMechanics;
import de.einfachgame.techcore.registry.ModMovers;
import de.einfachgame.techcore.registry.ModPhones;
import de.einfachgame.techcore.registry.ModPipes;
import de.einfachgame.techcore.registry.ModRails;
import de.einfachgame.techcore.registry.ModSteam;
import de.einfachgame.techcore.registry.ModTransport;
import java.util.List;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * Inhalt des Handbuchs: Kapitel, Einträge und Werkbank-Rezepte.
 * NICHT von Hand ändern: wird von tools/gen_guide.py aus den Rezeptdateien erzeugt.
 * Die Texte stehen in den Sprachdateien (guide.techcore.*).
 */
final class GuideData {

    private GuideData() {
    }

    /** Ein Werkbank-Rezept: 9 Felder (null = leer), Anzahl, und ob die Anordnung egal ist. */
    record Recipe(ItemLike[] grid, int count, boolean shapeless) {
    }

    record Entry(String id, ItemLike icon, Recipe recipe) {
    }

    record Chapter(String id, ItemLike icon, List<Entry> entries) {
    }

    static final List<Chapter> CHAPTERS = List.of(
        new Chapter("start", ModGuide.GUIDE_BOOK, List.of(
)),
        new Chapter("power", ModBlocks.GENERATOR, List.of(
                new Entry("generator", ModBlocks.GENERATOR, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.FURNACE, Items.IRON_INGOT, Items.REDSTONE, Items.REDSTONE, Items.REDSTONE}, 1, false)),
                new Entry("solar_generator", ModExtras.SOLAR_GENERATOR, new Recipe(new ItemLike[]{Items.GLASS, Items.GLASS, Items.GLASS, Items.COPPER_INGOT, Items.REDSTONE, Items.COPPER_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("battery", ModExtras.BATTERY, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.REDSTONE_BLOCK, Items.COPPER_INGOT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("cable", ModBlocks.CABLE, new Recipe(new ItemLike[]{Items.COPPER_INGOT, Items.COPPER_INGOT, Items.COPPER_INGOT, null, null, null, null, null, null}, 6, false)),
                new Entry("strong_cable", ModExtras.STRONG_CABLE, new Recipe(new ItemLike[]{ModBlocks.CABLE, ModBlocks.CABLE, ModBlocks.CABLE, ModBlocks.CABLE, Items.GOLD_INGOT, ModBlocks.CABLE, ModBlocks.CABLE, ModBlocks.CABLE, ModBlocks.CABLE}, 8, false)),
                new Entry("cable_connector", ModCables.CABLE_CONNECTOR, new Recipe(new ItemLike[]{ModBlocks.CABLE, null, null, Items.CLAY_BALL, null, null, Items.IRON_INGOT, null, null}, 2, false)),
                new Entry("cable_drum", ModCables.CABLE_DRUM, new Recipe(new ItemLike[]{ModBlocks.CABLE, ModBlocks.CABLE, ModBlocks.CABLE, ModBlocks.CABLE, Items.STICK, ModBlocks.CABLE, ModBlocks.CABLE, ModBlocks.CABLE, ModBlocks.CABLE}, 1, false)),
                new Entry("control_panel", ModBlocks.CONTROL_PANEL, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("terminal", ModExtras.TERMINAL, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, Items.COPPER_INGOT, Items.REDSTONE, Items.COPPER_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)))),
        new Chapter("machines", ModBlocks.CRUSHER, List.of(
                new Entry("crusher", ModBlocks.CRUSHER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.COBBLESTONE, Items.PISTON, Items.COBBLESTONE, Items.REDSTONE, Items.REDSTONE, Items.REDSTONE}, 1, false)),
                new Entry("electric_furnace", ModExtras.ELECTRIC_FURNACE, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.FURNACE, Items.COPPER_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("compressor", ModExtras.COMPRESSOR, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.PISTON, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_BLOCK, Items.IRON_INGOT, Items.REDSTONE, Items.REDSTONE, Items.REDSTONE}, 1, false)),
                new Entry("sorter", ModExtras.SORTER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.HOPPER, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)))),
        new Chapter("mechanics", ModMechanics.SHAFT, List.of(
                new Entry("hand_crank", ModMechanics.HAND_CRANK, new Recipe(new ItemLike[]{ModMechanics.SHAFT, null, null, Items.LEVER, null, null, null, null, null}, 1, false)),
                new Entry("motor", ModMechanics.MOTOR, new Recipe(new ItemLike[]{Items.COPPER_INGOT, Items.REDSTONE, Items.COPPER_INGOT, Items.IRON_INGOT, ModMechanics.SHAFT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.REDSTONE, Items.COPPER_INGOT}, 1, false)),
                new Entry("shaft", ModMechanics.SHAFT, new Recipe(new ItemLike[]{Items.IRON_INGOT, null, null, Items.IRON_INGOT, null, null, null, null, null}, 4, false)),
                new Entry("gear_small", ModMechanics.GEAR_SMALL, new Recipe(new ItemLike[]{null, Items.IRON_INGOT, null, Items.IRON_INGOT, ModMechanics.SHAFT, Items.IRON_INGOT, null, Items.IRON_INGOT, null}, 1, false)),
                new Entry("gear_large", ModMechanics.GEAR_LARGE, new Recipe(new ItemLike[]{ModMechanics.GEAR_SMALL, null, null, ModMechanics.GEAR_SMALL, null, null, null, null, null}, 1, false)),
                new Entry("gearbox", ModMechanics.GEARBOX, new Recipe(new ItemLike[]{ModMechanics.GEAR_SMALL, ModMechanics.SHAFT, ModMechanics.GEAR_SMALL, ModMechanics.SHAFT, Items.IRON_INGOT, ModMechanics.SHAFT, ModMechanics.GEAR_SMALL, ModMechanics.SHAFT, ModMechanics.GEAR_SMALL}, 1, false)),
                new Entry("clutch", ModMechanics.CLUTCH, new Recipe(new ItemLike[]{ModMechanics.SHAFT, null, null, Items.REDSTONE, null, null, ModMechanics.SHAFT, null, null}, 1, false)),
                new Entry("reverser", ModMechanics.REVERSER, new Recipe(new ItemLike[]{ModMechanics.SHAFT, ModMechanics.GEAR_SMALL, ModMechanics.SHAFT, null, null, null, null, null, null}, 1, false)),
                new Entry("speedometer", ModMechanics.SPEEDOMETER, new Recipe(new ItemLike[]{ModMechanics.SHAFT, null, null, Items.COMPASS, null, null, ModMechanics.SHAFT, null, null}, 1, false)),
                new Entry("gearshift", ModControl.GEARSHIFT, new Recipe(new ItemLike[]{Items.REDSTONE, null, null, ModMechanics.SHAFT, null, null, ModMechanics.REVERSER, null, null}, 1, false)))),
        new Chapter("mech_machines", ModMachines.MECHANICAL_PRESS, List.of(
                new Entry("mechanical_crusher", ModMechanics.MECHANICAL_CRUSHER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.PISTON, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, ModMechanics.SHAFT, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("mechanical_press", ModMachines.MECHANICAL_PRESS, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.PISTON, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, ModMovers.FRAME, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("mechanical_saw", ModMachines.MECHANICAL_SAW, new Recipe(new ItemLike[]{null, Items.IRON_AXE, null, ModMechanics.GEAR_SMALL, ModMovers.FRAME, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("mechanical_mill", ModMachines.MECHANICAL_MILL, new Recipe(new ItemLike[]{null, Items.GRINDSTONE, null, ModMechanics.GEAR_SMALL, ModMovers.FRAME, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("mechanical_arm", ModMachines.MECHANICAL_ARM, new Recipe(new ItemLike[]{null, null, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, ModMovers.FRAME, Items.IRON_INGOT, ModMechanics.SHAFT, Items.IRON_INGOT, null}, 1, false)),
                new Entry("mechanical_drill", ModMachines.MECHANICAL_DRILL, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.DIAMOND, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, ModMovers.FRAME, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, ModMechanics.MOTOR, Items.IRON_INGOT}, 1, false)),
                new Entry("drill_advancer", ModMachines.DRILL_ADVANCER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.PISTON, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, ModMovers.FRAME, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)))),
        new Chapter("transport", ModExtras.CONVEYOR, List.of(
                new Entry("conveyor", ModExtras.CONVEYOR, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.REDSTONE, Items.REDSTONE, null, null, null}, 6, false)),
                new Entry("control_conveyor", ModTransport.CONTROL_CONVEYOR, new Recipe(new ItemLike[]{Items.REDSTONE, null, null, ModExtras.CONVEYOR, null, null, null, null, null}, 1, false)),
                new Entry("belt_inlet", ModTransport.BELT_INLET, new Recipe(new ItemLike[]{Items.HOPPER, null, null, ModExtras.CONVEYOR, null, null, null, null, null}, 1, false)),
                new Entry("belt_outlet", ModTransport.BELT_OUTLET, new Recipe(new ItemLike[]{ModExtras.CONVEYOR, null, null, Items.HOPPER, null, null, null, null, null}, 1, false)),
                new Entry("splitter", ModTransport.SPLITTER, new Recipe(new ItemLike[]{ModExtras.CONVEYOR, Items.HOPPER, ModExtras.CONVEYOR, null, null, null, null, null, null}, 1, false)),
                new Entry("filter_switch", ModTransport.FILTER_SWITCH, new Recipe(new ItemLike[]{ModTransport.SPLITTER, null, null, Items.COMPARATOR, null, null, null, null, null}, 1, false)),
                new Entry("item_shaft", ModTransport.ITEM_SHAFT, new Recipe(new ItemLike[]{Items.IRON_BARS, Items.HOPPER, Items.IRON_BARS, null, null, null, null, null, null}, 2, false)),
                new Entry("pipe", ModPipes.PIPE, new Recipe(new ItemLike[]{Items.COPPER_INGOT, Items.GLASS, Items.COPPER_INGOT, null, null, null, null, null, null}, 8, false)),
                new Entry("chute", ModLogistics.CHUTE, new Recipe(new ItemLike[]{Items.IRON_INGOT, null, Items.IRON_INGOT, Items.IRON_INGOT, null, Items.IRON_INGOT, Items.IRON_INGOT, null, Items.IRON_INGOT}, 4, false)),
                new Entry("item_collector", ModLogistics.ITEM_COLLECTOR, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.HOPPER, Items.IRON_INGOT, Items.GOLD_NUGGET, Items.REDSTONE, Items.GOLD_NUGGET, null, null, null}, 1, false)),
                new Entry("link_tool", ModLogistics.LINK_TOOL, new Recipe(new ItemLike[]{null, null, Items.REDSTONE, null, Items.IRON_INGOT, null, Items.IRON_INGOT, null, null}, 1, false)))),
        new Chapter("rails", ModTrains.LOCO_STEAM_ITEM, List.of(
                new Entry("rail", ModRails.RAIL, new Recipe(new ItemLike[]{Items.COPPER_INGOT, null, Items.COPPER_INGOT, Items.COPPER_INGOT, Items.STICK, Items.COPPER_INGOT, Items.COPPER_INGOT, null, Items.COPPER_INGOT}, 8, false)),
                new Entry("curve_rail", ModRails.CURVE_RAIL, new Recipe(new ItemLike[]{ModRails.RAIL, null, null, Items.IRON_NUGGET, null, null, null, null, null}, 2, false)),
                new Entry("switch_rail", ModRails.SWITCH_RAIL, new Recipe(new ItemLike[]{ModRails.RAIL, null, null, Items.LEVER, null, null, null, null, null}, 1, false)),
                new Entry("drive_rail", ModRails.DRIVE_RAIL, new Recipe(new ItemLike[]{null, Items.REDSTONE, null, Items.GOLD_INGOT, ModRails.RAIL, Items.GOLD_INGOT, null, null, null}, 1, false)),
                new Entry("stop_rail", ModRails.STOP_RAIL, new Recipe(new ItemLike[]{ModRails.RAIL, null, null, Items.REDSTONE_TORCH, null, null, null, null, null}, 1, false)),
                new Entry("station", ModRails.STATION, new Recipe(new ItemLike[]{ModRails.RAIL, null, null, Items.HOPPER, null, null, null, null, null}, 1, false)),
                new Entry("end_stop", ModRails.END_STOP, new Recipe(new ItemLike[]{ModRails.RAIL, null, null, Items.IRON_INGOT, null, null, null, null, null}, 1, false)),
                new Entry("cart", ModRails.CART_ITEM, new Recipe(new ItemLike[]{Items.IRON_INGOT, null, Items.IRON_INGOT, Items.IRON_INGOT, Items.CHEST, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, null, ModMechanics.GEAR_SMALL}, 1, false)),
                new Entry("unloader", ModPipes.UNLOADER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.HOPPER, Items.IRON_INGOT, Items.REDSTONE, ModBlocks.CABLE, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("cart_loader", ModControl.CART_LOADER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.HOPPER, Items.IRON_INGOT, Items.REDSTONE, Items.CHEST, Items.REDSTONE, Items.IRON_INGOT, Items.HOPPER, Items.IRON_INGOT}, 1, false)),
                new Entry("track_detector", ModControl.TRACK_DETECTOR, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.DETECTOR_RAIL, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("loco_steam", ModTrains.LOCO_STEAM_ITEM, new Recipe(new ItemLike[]{Items.IRON_BARS, null, null, Items.FURNACE, ModSteam.TANK, Items.FURNACE, ModFactory.STEEL_INGOT, Items.MINECART, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("loco_diesel", ModTrains.LOCO_DIESEL_ITEM, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.GLASS_PANE, ModFactory.STEEL_INGOT, Items.PISTON, Items.MINECART, Items.PISTON, ModFactory.STEEL_INGOT, Items.COAL_BLOCK, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("loco_electric", ModTrains.LOCO_ELECTRIC_ITEM, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.GLASS_PANE, ModFactory.STEEL_INGOT, ModMechanics.MOTOR, Items.MINECART, ModMechanics.MOTOR, ModFactory.STEEL_INGOT, ModExtras.BATTERY, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("loco_shunter", ModTrains.LOCO_SHUNTER_ITEM, new Recipe(new ItemLike[]{Items.GLASS_PANE, ModFactory.STEEL_INGOT, null, ModMechanics.MOTOR, Items.MINECART, null, null, null, null}, 1, false)),
                new Entry("passenger_wagon", ModTrains.PASSENGER_WAGON_ITEM, new Recipe(new ItemLike[]{Items.GLASS_PANE, Items.GLASS_PANE, Items.GLASS_PANE, Items.OAK_SLAB, Items.MINECART, Items.OAK_SLAB, null, null, null}, 1, false)),
                new Entry("tank_wagon", ModTrains.TANK_WAGON_ITEM, new Recipe(new ItemLike[]{ModSteam.TANK, null, null, Items.MINECART, null, null, null, null, null}, 1, false)),
                new Entry("coupler", ModTrains.COUPLER, new Recipe(new ItemLike[]{null, Items.IRON_CHAIN, null, Items.IRON_INGOT, null, null, null, null, null}, 1, false)),
                new Entry("schedule", ModTrains.SCHEDULE, new Recipe(new ItemLike[]{Items.PAPER, Items.CLOCK, null, null, null, null, null, null, null}, 1, false)),
                new Entry("rail_signal", ModTrains.SIGNAL, new Recipe(new ItemLike[]{Items.REDSTONE_LAMP, null, null, Items.OBSERVER, null, null, Items.IRON_BARS, null, null}, 2, false)))),
        new Chapter("communication", ModEconomy.SMARTPHONE, List.of(
                new Entry("phone", ModPhones.PHONE, new Recipe(new ItemLike[]{Items.SMOOTH_STONE, Items.SMOOTH_STONE, Items.SMOOTH_STONE, ModBlocks.CABLE, Items.REDSTONE, ModBlocks.CABLE, Items.SMOOTH_STONE, Items.STONE_BUTTON, Items.SMOOTH_STONE}, 1, false)),
                new Entry("computer", ModComputers.COMPUTER, new Recipe(new ItemLike[]{Items.GLASS_PANE, Items.GLASS_PANE, Items.GLASS_PANE, Items.GLASS_PANE, Items.REDSTONE, Items.GLASS_PANE, Items.IRON_INGOT, ModBlocks.CONTROL_PANEL, Items.IRON_INGOT}, 1, false)),
                new Entry("smartphone", ModEconomy.SMARTPHONE, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("radio_tower", ModComputers.RADIO_TOWER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE_BLOCK, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("atm", ModEconomy.ATM, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, Items.REDSTONE, Items.EMERALD, Items.REDSTONE, Items.IRON_INGOT, Items.CHEST, Items.IRON_INGOT}, 1, false)),
                new Entry("power_meter", ModEconomy.POWER_METER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, ModBlocks.CABLE, Items.CLOCK, ModBlocks.CABLE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("water_meter", ModEconomy.WATER_METER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, ModSteam.FLUID_PIPE, Items.CLOCK, ModSteam.FLUID_PIPE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("web_server", ModElectronics.WEB_SERVER, new Recipe(new ItemLike[]{Items.IRON_INGOT, ModElectronics.MEMORY_CHIP, Items.IRON_INGOT, ModElectronics.MEMORY_CHIP, ModElectronics.CPU, ModElectronics.MEMORY_CHIP, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("electronics_bench", ModElectronics.ELECTRONICS_BENCH, new Recipe(new ItemLike[]{Items.GLASS_PANE, Items.REDSTONE, Items.GLASS_PANE, Items.COPPER_INGOT, Items.CRAFTING_TABLE, Items.COPPER_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("pcb", ModElectronics.PCB, new Recipe(new ItemLike[]{Items.REDSTONE, Items.COPPER_INGOT, Items.REDSTONE, Items.SMOOTH_STONE_SLAB, Items.SMOOTH_STONE_SLAB, Items.SMOOTH_STONE_SLAB, null, null, null}, 2, false)),
                new Entry("cpu", ModElectronics.CPU, new Recipe(new ItemLike[]{Items.IRON_NUGGET, Items.REDSTONE, Items.IRON_NUGGET, Items.REDSTONE, Items.GOLD_INGOT, Items.REDSTONE, Items.IRON_NUGGET, Items.REDSTONE, Items.IRON_NUGGET}, 2, false)),
                new Entry("memory_chip", ModElectronics.MEMORY_CHIP, new Recipe(new ItemLike[]{Items.REDSTONE, Items.REDSTONE, Items.REDSTONE, Items.GOLD_NUGGET, Items.COPPER_INGOT, Items.GOLD_NUGGET, null, null, null}, 2, false)),
                new Entry("battery_cell", ModElectronics.BATTERY_CELL, new Recipe(new ItemLike[]{null, Items.COPPER_INGOT, null, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("antenna_module", ModElectronics.ANTENNA_MODULE, new Recipe(new ItemLike[]{Items.IRON_NUGGET, null, null, Items.COPPER_INGOT, null, null, Items.COPPER_INGOT, null, null}, 2, false)),
                new Entry("display_panel", ModElectronics.DISPLAY_PANEL, new Recipe(new ItemLike[]{Items.GLASS_PANE, Items.GLASS_PANE, Items.GLASS_PANE, Items.GLASS_PANE, Items.REDSTONE, Items.GLASS_PANE, Items.IRON_NUGGET, Items.IRON_NUGGET, Items.IRON_NUGGET}, 1, false)),
                new Entry("speaker", ModElectronics.SPEAKER, new Recipe(new ItemLike[]{null, Items.NOTE_BLOCK, null, Items.IRON_NUGGET, Items.NOTE_BLOCK, Items.IRON_NUGGET, null, null, null}, 2, false)),
                new Entry("led", ModElectronics.LED, new Recipe(new ItemLike[]{Items.GLASS_PANE, null, null, Items.REDSTONE, null, null, Items.IRON_NUGGET, null, null}, 4, false)),
                new Entry("phone_case", ModElectronics.PHONE_CASE, new Recipe(new ItemLike[]{Items.IRON_NUGGET, Items.IRON_INGOT, Items.IRON_NUGGET, Items.IRON_NUGGET, null, Items.IRON_NUGGET, Items.IRON_NUGGET, Items.IRON_INGOT, Items.IRON_NUGGET}, 1, false)))),
        new Chapter("vehicles", ModCars.CAR_ITEM, List.of(
                new Entry("car", ModCars.CAR_ITEM, new Recipe(new ItemLike[]{Items.GLASS, Items.GLASS, Items.GLASS, ModExtras.BATTERY, ModMechanics.MOTOR, ModExtras.BATTERY, Items.IRON_BLOCK, ModBlocks.CONTROL_PANEL, Items.IRON_BLOCK}, 1, false)),
                new Entry("charger", ModCars.CHARGER, new Recipe(new ItemLike[]{Items.IRON_INGOT, ModExtras.STRONG_CABLE, Items.IRON_INGOT, Items.IRON_INGOT, ModExtras.BATTERY, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)))),
        new Chapter("steam", ModSteam.BOILER, List.of(
                new Entry("fluid_pipe", ModSteam.FLUID_PIPE, new Recipe(new ItemLike[]{Items.COPPER_INGOT, Items.DRIED_KELP, Items.COPPER_INGOT, null, null, null, null, null, null}, 8, false)),
                new Entry("tank", ModSteam.TANK, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS, Items.IRON_INGOT, Items.GLASS, null, Items.GLASS, Items.IRON_INGOT, Items.GLASS, Items.IRON_INGOT}, 1, false)),
                new Entry("pump", ModSteam.PUMP, new Recipe(new ItemLike[]{Items.IRON_INGOT, ModSteam.FLUID_PIPE, Items.IRON_INGOT, Items.COPPER_INGOT, ModMechanics.MOTOR, Items.COPPER_INGOT, Items.IRON_INGOT, Items.BUCKET, Items.IRON_INGOT}, 1, false)),
                new Entry("boiler", ModSteam.BOILER, new Recipe(new ItemLike[]{Items.COPPER_INGOT, Items.COPPER_INGOT, Items.COPPER_INGOT, Items.COPPER_INGOT, Items.BUCKET, Items.COPPER_INGOT, Items.IRON_INGOT, Items.FURNACE, Items.IRON_INGOT}, 1, false)),
                new Entry("heater", ModSteam.HEATER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.REDSTONE, ModBlocks.CABLE, Items.REDSTONE, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("steam_engine", ModSteam.STEAM_ENGINE, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.PISTON, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, ModMovers.FRAME, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("steam_turbine", ModSteam.STEAM_TURBINE, new Recipe(new ItemLike[]{Items.IRON_INGOT, ModSteam.FLUID_PIPE, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, ModMovers.FRAME, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, ModBlocks.GENERATOR, Items.IRON_INGOT}, 1, false)),
                new Entry("gauge", ModSteam.GAUGE, new Recipe(new ItemLike[]{null, Items.GLASS_PANE, null, Items.COPPER_INGOT, Items.REDSTONE, Items.COPPER_INGOT, null, null, null}, 1, false)),
                new Entry("condenser", ModControl.CONDENSER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.BUCKET, Items.COPPER_INGOT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("flow_meter", ModControl.FLOW_METER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, ModSteam.FLUID_PIPE, Items.CLOCK, ModSteam.FLUID_PIPE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)))),
        new Chapter("farming", ModIndustry.HARVESTER, List.of(
                new Entry("harvester", ModIndustry.HARVESTER, new Recipe(new ItemLike[]{Items.IRON_HOE, Items.IRON_INGOT, Items.IRON_HOE, Items.REDSTONE, ModMovers.FRAME, Items.REDSTONE, Items.IRON_INGOT, ModBlocks.CABLE, Items.IRON_INGOT}, 1, false)),
                new Entry("planter", ModIndustry.PLANTER, new Recipe(new ItemLike[]{Items.WHEAT_SEEDS, Items.IRON_INGOT, Items.WHEAT_SEEDS, Items.REDSTONE, ModMovers.FRAME, Items.REDSTONE, Items.IRON_INGOT, ModBlocks.CABLE, Items.IRON_INGOT}, 1, false)),
                new Entry("tree_cutter", ModIndustry.TREE_CUTTER, new Recipe(new ItemLike[]{Items.IRON_AXE, Items.IRON_INGOT, Items.IRON_AXE, Items.REDSTONE, ModMovers.FRAME, Items.REDSTONE, Items.IRON_INGOT, ModBlocks.CABLE, Items.IRON_INGOT}, 1, false)),
                new Entry("sprinkler", ModIndustry.SPRINKLER, new Recipe(new ItemLike[]{null, Items.COPPER_INGOT, null, Items.COPPER_INGOT, ModSteam.FLUID_PIPE, Items.COPPER_INGOT, null, ModSteam.FLUID_PIPE, null}, 1, false)))),
        new Chapter("factory", ModIndustry.AUTO_CRAFTER, List.of(
                new Entry("auto_crafter", ModIndustry.AUTO_CRAFTER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.CRAFTING_TABLE, Items.IRON_INGOT, Items.REDSTONE, ModMovers.FRAME, Items.REDSTONE, Items.IRON_INGOT, ModBlocks.CABLE, Items.IRON_INGOT}, 1, false)),
                new Entry("blueprint", ModConstruct.BLUEPRINT, new Recipe(new ItemLike[]{Items.LAPIS_LAZULI, Items.PAPER, Items.LAPIS_LAZULI, Items.PAPER, Items.INK_SAC, Items.PAPER, Items.LAPIS_LAZULI, Items.PAPER, Items.LAPIS_LAZULI}, 1, false)),
                new Entry("builder", ModConstruct.BUILDER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.DISPENSER, Items.IRON_INGOT, Items.REDSTONE, ModMovers.FRAME, Items.REDSTONE, Items.IRON_INGOT, ModBlocks.CABLE, Items.IRON_INGOT}, 1, false)),
                new Entry("scanner", ModIndustry.SCANNER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, Items.REDSTONE, Items.COMPASS, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("speed_upgrade", ModIndustry.SPEED_UPGRADE, new Recipe(new ItemLike[]{Items.REDSTONE, Items.SUGAR, Items.REDSTONE, Items.GOLD_INGOT, Items.PAPER, Items.GOLD_INGOT, Items.REDSTONE, Items.SUGAR, Items.REDSTONE}, 1, false)),
                new Entry("efficiency_upgrade", ModIndustry.EFFICIENCY_UPGRADE, new Recipe(new ItemLike[]{Items.REDSTONE, Items.LAPIS_LAZULI, Items.REDSTONE, Items.GOLD_INGOT, Items.PAPER, Items.GOLD_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI, Items.REDSTONE}, 1, false)),
                new Entry("capacity_upgrade", ModIndustry.CAPACITY_UPGRADE, new Recipe(new ItemLike[]{Items.REDSTONE, Items.CHEST, Items.REDSTONE, Items.GOLD_INGOT, Items.PAPER, Items.GOLD_INGOT, Items.REDSTONE, Items.CHEST, Items.REDSTONE}, 1, false)),
                new Entry("range_upgrade", ModIndustry.RANGE_UPGRADE, new Recipe(new ItemLike[]{Items.REDSTONE, Items.ENDER_PEARL, Items.REDSTONE, Items.GOLD_INGOT, Items.PAPER, Items.GOLD_INGOT, Items.REDSTONE, Items.ENDER_PEARL, Items.REDSTONE}, 1, false)),
                new Entry("wireless_sender", ModIndustry.WIRELESS_SENDER, new Recipe(new ItemLike[]{null, Items.REDSTONE_TORCH, null, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("wireless_receiver", ModIndustry.WIRELESS_RECEIVER, new Recipe(new ItemLike[]{null, Items.REDSTONE_TORCH, null, Items.IRON_INGOT, Items.COMPARATOR, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("remote_control", ModIndustry.REMOTE_CONTROL, new Recipe(new ItemLike[]{null, Items.REDSTONE_TORCH, null, Items.IRON_INGOT, Items.REDSTONE, null, Items.IRON_INGOT, Items.IRON_INGOT, null}, 1, false)),
                new Entry("redstone_timer", ModLogistics.REDSTONE_TIMER, new Recipe(new ItemLike[]{null, Items.REDSTONE, null, Items.REDSTONE, Items.CLOCK, Items.REDSTONE, Items.STONE, Items.STONE, Items.STONE}, 1, false)),
                new Entry("level_switch", ModLogistics.LEVEL_SWITCH, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.COMPARATOR, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("mixer", ModFactory.MIXER, new Recipe(new ItemLike[]{Items.IRON_INGOT, ModMechanics.SHAFT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.CAULDRON, Items.COPPER_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("assembler", ModFactory.ASSEMBLER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.PISTON, Items.IRON_INGOT, Items.COPPER_INGOT, Items.CRAFTING_TABLE, Items.COPPER_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("packager", ModFactory.PACKAGER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.PISTON, Items.IRON_INGOT, Items.OAK_PLANKS, Items.CHEST, Items.OAK_PLANKS, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("deployer", ModFactory.DEPLOYER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.HOPPER, Items.IRON_INGOT, Items.IRON_INGOT, Items.PISTON, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)),
                new Entry("item_counter", ModControl.ITEM_COUNTER, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, Items.HOPPER, Items.COMPARATOR, Items.HOPPER, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("logic_gate", ModControl.LOGIC_GATE, new Recipe(new ItemLike[]{Items.REDSTONE, Items.REDSTONE_TORCH, Items.REDSTONE, Items.STONE, Items.STONE, Items.STONE, null, null, null}, 1, false)),
                new Entry("motion_sensor", ModControl.MOTION_SENSOR, new Recipe(new ItemLike[]{null, Items.GLASS, null, Items.REDSTONE, Items.OBSERVER, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("production_upgrade", ModIndustry.PRODUCTION_UPGRADE, new Recipe(new ItemLike[]{Items.REDSTONE, ModFactory.MACHINE_PART, Items.REDSTONE, Items.GOLD_INGOT, ModElectronics.PCB, Items.GOLD_INGOT, Items.REDSTONE, ModFactory.MACHINE_PART, Items.REDSTONE}, 1, false)),
                new Entry("automation_upgrade", ModIndustry.AUTOMATION_UPGRADE, new Recipe(new ItemLike[]{Items.REDSTONE, Items.HOPPER, Items.REDSTONE, Items.GOLD_INGOT, ModFactory.CONTROL_BOARD, Items.GOLD_INGOT, Items.REDSTONE, Items.HOPPER, Items.REDSTONE}, 1, false)),
                new Entry("control_upgrade", ModIndustry.CONTROL_UPGRADE, new Recipe(new ItemLike[]{Items.REDSTONE, Items.REDSTONE_TORCH, Items.REDSTONE, Items.GOLD_INGOT, ModElectronics.PCB, Items.GOLD_INGOT, Items.REDSTONE, Items.REDSTONE_TORCH, Items.REDSTONE}, 1, false)),
                new Entry("steel_blend", ModFactory.STEEL_BLEND, null),
                new Entry("steel_ingot", ModFactory.STEEL_INGOT, null),
                new Entry("steel_sheet", ModFactory.STEEL_SHEET, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, null, null, null, null, null, null, null}, 1, false)),
                new Entry("bronze_blend", ModFactory.BRONZE_BLEND, null),
                new Entry("bronze_ingot", ModFactory.BRONZE_INGOT, null),
                new Entry("bronze_gear", ModFactory.BRONZE_GEAR, null),
                new Entry("machine_part", ModFactory.MACHINE_PART, null),
                new Entry("control_board", ModFactory.CONTROL_BOARD, null),
                new Entry("package", ModFactory.PACKAGE, null))),
        new Chapter("deco", ModDeco.HAZARD_STRIPES, List.of(
                new Entry("steel_plate", ModDeco.STEEL_PLATE, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, null, Items.IRON_INGOT, Items.IRON_INGOT, null, null, null, null}, 4, false)),
                new Entry("steel_grate", ModDeco.STEEL_GRATE, new Recipe(new ItemLike[]{Items.IRON_BARS, null, Items.IRON_BARS, null, Items.IRON_BARS, null, Items.IRON_BARS, null, Items.IRON_BARS}, 4, false)),
                new Entry("machine_casing", ModDeco.MACHINE_CASING, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, null, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 4, false)),
                new Entry("hazard_stripes", ModDeco.HAZARD_STRIPES, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.DYE.yellow(), null, Items.DYE.black(), Items.IRON_INGOT, null, null, null, null}, 4, false)),
                new Entry("industrial_lamp", ModDeco.INDUSTRIAL_LAMP, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS, Items.IRON_INGOT, Items.GLASS, Items.GLOWSTONE, Items.GLASS, Items.IRON_INGOT, Items.GLASS, Items.IRON_INGOT}, 4, false)),
                new Entry("industrial_glass", ModDeco.INDUSTRIAL_GLASS, new Recipe(new ItemLike[]{Items.IRON_NUGGET, Items.GLASS, Items.IRON_NUGGET, Items.GLASS, null, Items.GLASS, Items.IRON_NUGGET, Items.GLASS, Items.IRON_NUGGET}, 4, false)),
                new Entry("metal_floor", ModDeco.METAL_FLOOR, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_NUGGET, null, Items.IRON_NUGGET, null, null, null}, 6, false)),
                new Entry("tech_wall", ModDeco.TECH_WALL, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.GLASS_PANE, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, null, null, null}, 6, false)),
                new Entry("cable_duct", ModDeco.CABLE_DUCT, new Recipe(new ItemLike[]{Items.IRON_INGOT, null, Items.IRON_INGOT, Items.IRON_INGOT, ModBlocks.CABLE, Items.IRON_INGOT, Items.IRON_INGOT, null, Items.IRON_INGOT}, 4, false)),
                new Entry("valve", ModDeco.VALVE, new Recipe(new ItemLike[]{null, Items.DYE.red(), null, ModSteam.FLUID_PIPE, ModSteam.FLUID_PIPE, ModSteam.FLUID_PIPE, null, null, null}, 2, false)),
                new Entry("industrial_fan", ModDeco.INDUSTRIAL_FAN, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_BARS, Items.IRON_INGOT, Items.IRON_BARS, ModMechanics.GEAR_SMALL, Items.IRON_BARS, Items.IRON_INGOT, Items.IRON_BARS, Items.IRON_INGOT}, 2, false)),
                new Entry("industrial_door", ModDeco.INDUSTRIAL_DOOR, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, null, Items.IRON_INGOT, Items.GLASS_PANE, null, Items.IRON_INGOT, Items.IRON_INGOT, null}, 3, false)))),
        new Chapter("movers", ModMovers.ANCHOR, List.of(
                new Entry("frame", ModMovers.FRAME, new Recipe(new ItemLike[]{Items.IRON_BARS, Items.IRON_INGOT, Items.IRON_BARS, Items.IRON_INGOT, Items.IRON_BARS, Items.IRON_INGOT, Items.IRON_BARS, Items.IRON_INGOT, Items.IRON_BARS}, 4, false)),
                new Entry("cargo_frame", ModMovers.CARGO_FRAME, new Recipe(new ItemLike[]{ModMovers.FRAME, null, null, Items.CHEST, null, null, null, null, null}, 1, false)),
                new Entry("anchor", ModMovers.ANCHOR, new Recipe(new ItemLike[]{Items.REDSTONE, ModMovers.FRAME, Items.REDSTONE, ModMovers.FRAME, ModMechanics.GEAR_SMALL, ModMovers.FRAME, Items.REDSTONE, ModMovers.FRAME, Items.REDSTONE}, 1, false)),
                new Entry("mechanical_piston", ModConstruct.MECHANICAL_PISTON, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, ModMechanics.GEAR_SMALL, Items.PISTON, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, ModMechanics.SHAFT, Items.IRON_INGOT}, 1, false)),
                new Entry("bearing", ModControl.BEARING, new Recipe(new ItemLike[]{Items.SMOOTH_STONE_SLAB, Items.SMOOTH_STONE_SLAB, Items.SMOOTH_STONE_SLAB, Items.IRON_INGOT, ModMechanics.GEAR_LARGE, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT}, 1, false)))),
        new Chapter("ropeways", ModRopeways.STATION, List.of(
                new Entry("ropeway_station", ModRopeways.STATION, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, ModMechanics.MOTOR, ModFactory.STEEL_INGOT, ModMechanics.GEAR_LARGE, ModFactory.CONTROL_BOARD, ModMechanics.GEAR_LARGE, ModFactory.STEEL_INGOT, ModFactory.MACHINE_PART, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("ropeway_pylon", ModRopeways.PYLON, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModMechanics.GEAR_SMALL, Items.IRON_BARS, ModMechanics.GEAR_SMALL, null, Items.IRON_BARS, null}, 2, false)),
                new Entry("ropeway_tool", ModRopeways.TOOL, new Recipe(new ItemLike[]{null, null, Items.COMPASS, null, Items.IRON_INGOT, null, Items.IRON_INGOT, null, null}, 1, false)),
                new Entry("lift_pass", ModWinter.LIFT_PASS, new Recipe(new ItemLike[]{Items.PAPER, Items.GOLD_NUGGET, null, null, null, null, null, null, null}, 4, false)),
                new Entry("ski", ModWinter.SKI, new Recipe(new ItemLike[]{Items.OAK_PLANKS, null, Items.OAK_PLANKS, Items.OAK_PLANKS, null, Items.OAK_PLANKS, Items.IRON_NUGGET, null, Items.IRON_NUGGET}, 1, false)),
                new Entry("snowboard", ModWinter.SNOWBOARD, new Recipe(new ItemLike[]{Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.IRON_NUGGET, null, Items.IRON_NUGGET, null, null, null}, 1, false)),
                new Entry("ski_poles", ModWinter.SKI_POLES, new Recipe(new ItemLike[]{Items.IRON_NUGGET, null, Items.IRON_NUGGET, Items.STICK, null, Items.STICK, Items.STICK, null, Items.STICK}, 1, false)),
                new Entry("snow_cannon", ModWinter.SNOW_CANNON, new Recipe(new ItemLike[]{Items.IRON_INGOT, ModSteam.FLUID_PIPE, Items.IRON_INGOT, Items.SNOW_BLOCK, ModMechanics.MOTOR, Items.SNOW_BLOCK, Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("piste_marker_blue", ModWinter.PISTE_MARKER_BLUE, new Recipe(new ItemLike[]{Items.DYE.blue(), null, null, Items.STICK, null, null, Items.STICK, null, null}, 4, false)),
                new Entry("piste_marker_red", ModWinter.PISTE_MARKER_RED, new Recipe(new ItemLike[]{Items.DYE.red(), null, null, Items.STICK, null, null, Items.STICK, null, null}, 4, false)),
                new Entry("piste_marker_black", ModWinter.PISTE_MARKER_BLACK, new Recipe(new ItemLike[]{Items.DYE.black(), null, null, Items.STICK, null, null, Items.STICK, null, null}, 4, false)))),
        new Chapter("security", ModSecurity.CODE_CHEST, List.of(
                new Entry("code_chest", ModSecurity.CODE_CHEST, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.CHEST, Items.IRON_INGOT, Items.IRON_INGOT, ModFactory.CONTROL_BOARD, Items.IRON_INGOT}, 1, false)),
                new Entry("industrial_code_chest", ModSecurity.INDUSTRIAL_CODE_CHEST, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModSecurity.CODE_CHEST, ModFactory.CONTROL_BOARD, ModSecurity.CODE_CHEST, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("code_door", ModSecurity.CODE_DOOR, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, null, Items.IRON_INGOT, ModFactory.CONTROL_BOARD, null, Items.IRON_INGOT, Items.IRON_INGOT, null}, 1, false)),
                new Entry("industrial_code_door", ModSecurity.INDUSTRIAL_CODE_DOOR, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, null, ModFactory.STEEL_INGOT, ModFactory.CONTROL_BOARD, null, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, null}, 1, false)),
                new Entry("reinforced_code_door", ModSecurity.REINFORCED_CODE_DOOR, new Recipe(new ItemLike[]{ModFactory.STEEL_SHEET, Items.OBSIDIAN, null, ModSecurity.INDUSTRIAL_CODE_DOOR, ModFactory.CONTROL_BOARD, null, ModFactory.STEEL_SHEET, Items.OBSIDIAN, null}, 1, false)),
                new Entry("factory_code_door", ModSecurity.FACTORY_CODE_DOOR, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.DYE.yellow(), null, ModFactory.STEEL_INGOT, ModFactory.CONTROL_BOARD, null, ModFactory.STEEL_INGOT, Items.DYE.yellow(), null}, 2, false)),
                new Entry("nuke", ModSecurity.NUKE, new Recipe(new ItemLike[]{Items.TNT, ModFactory.STEEL_SHEET, Items.TNT, ModFactory.STEEL_SHEET, ModReactor.REACTOR_CRYSTAL, ModFactory.STEEL_SHEET, Items.TNT, ModFactory.CONTROL_BOARD, Items.TNT}, 1, false)))),
        new Chapter("oil", ModOil.OIL_DERRICK, List.of(
                new Entry("oil_scanner", ModOil.OIL_SCANNER, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.GLASS_PANE, ModFactory.STEEL_INGOT, Items.COMPASS, ModFactory.CONTROL_BOARD, Items.COMPASS, ModFactory.STEEL_INGOT, ModFactory.MACHINE_PART, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("oil_pump", ModOil.OIL_PUMP, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.PISTON, ModFactory.STEEL_INGOT, ModMechanics.GEAR_SMALL, ModMechanics.MOTOR, ModMechanics.GEAR_SMALL, ModFactory.STEEL_INGOT, Items.PISTON, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("oil_derrick", ModOil.OIL_DERRICK, new Recipe(new ItemLike[]{Items.IRON_BARS, null, Items.IRON_BARS, Items.IRON_BARS, ModOil.OIL_PUMP, Items.IRON_BARS, ModFactory.STEEL_SHEET, Items.DIAMOND_PICKAXE, ModFactory.STEEL_SHEET}, 1, false)),
                new Entry("oil_storage", ModOil.OIL_STORAGE, new Recipe(new ItemLike[]{ModFactory.STEEL_SHEET, ModFactory.STEEL_SHEET, ModFactory.STEEL_SHEET, ModSteam.TANK, ModSteam.TANK, ModSteam.TANK, ModFactory.STEEL_SHEET, ModFactory.STEEL_SHEET, ModFactory.STEEL_SHEET}, 1, false)),
                new Entry("refinery", ModOil.REFINERY, new Recipe(new ItemLike[]{ModSteam.TANK, Items.BLAST_FURNACE, ModSteam.TANK, ModFactory.CONTROL_BOARD, ModFactory.MACHINE_PART, ModFactory.CONTROL_BOARD, ModFactory.STEEL_SHEET, ModSteam.FLUID_PIPE, ModFactory.STEEL_SHEET}, 1, false)),
                new Entry("oil_terminal", ModOil.OIL_TERMINAL, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.GLASS_PANE, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModFactory.CONTROL_BOARD, ModFactory.STEEL_INGOT, null, null, null}, 1, false)),
                new Entry("gas_station_tank", ModOil.GAS_STATION_TANK, new Recipe(new ItemLike[]{ModFactory.STEEL_SHEET, null, ModFactory.STEEL_SHEET, ModSteam.TANK, null, ModSteam.TANK, ModFactory.STEEL_SHEET, ModFactory.STEEL_SHEET, ModFactory.STEEL_SHEET}, 1, false)),
                new Entry("gas_pump", ModOil.GAS_PUMP, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.GLASS_PANE, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModFactory.CONTROL_BOARD, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModSteam.FLUID_PIPE, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("diesel_pump", ModOil.DIESEL_PUMP, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.GLASS_PANE, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModFactory.CONTROL_BOARD, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, Items.COAL, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("station_terminal", ModOil.STATION_TERMINAL, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, Items.GLASS_PANE, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModFactory.CONTROL_BOARD, ModFactory.STEEL_INGOT, null, Items.DYE.red(), null}, 1, false)),
                new Entry("station_roof", ModOil.STATION_ROOF, new Recipe(new ItemLike[]{ModFactory.STEEL_SHEET, ModFactory.STEEL_SHEET, ModFactory.STEEL_SHEET, Items.GLOWSTONE, Items.GLOWSTONE, Items.GLOWSTONE, null, null, null}, 6, false)),
                new Entry("station_sign", ModOil.STATION_SIGN, new Recipe(new ItemLike[]{Items.CONCRETE.red(), Items.CONCRETE.red(), Items.CONCRETE.red(), Items.CONCRETE.red(), Items.GLOWSTONE, Items.CONCRETE.red(), Items.CONCRETE.red(), Items.CONCRETE.red(), Items.CONCRETE.red()}, 2, false)),
                new Entry("oil_barrel", ModOil.OIL_BARREL, new Recipe(new ItemLike[]{Items.IRON_INGOT, null, null, Items.BARREL, null, null, Items.IRON_INGOT, null, null}, 1, false)),
                new Entry("asphalt", ModOil.ASPHALT, new Recipe(new ItemLike[]{ModOil.TAR, Items.GRAVEL, ModOil.TAR, Items.GRAVEL, Items.GRAVEL, Items.GRAVEL, ModOil.TAR, Items.GRAVEL, ModOil.TAR}, 8, false)),
                new Entry("canister", ModOil.CANISTER, new Recipe(new ItemLike[]{null, Items.IRON_NUGGET, null, ModOil.PLASTIC, Items.DYE.red(), ModOil.PLASTIC, ModOil.PLASTIC, ModOil.PLASTIC, ModOil.PLASTIC}, 1, false)),
                new Entry("plastic", ModOil.PLASTIC, null),
                new Entry("tar", ModOil.TAR, null),
                new Entry("sports_car", ModOil.SPORTS_CAR_ITEM, new Recipe(new ItemLike[]{Items.GLASS_PANE, ModOil.PLASTIC, Items.GLASS_PANE, ModFactory.STEEL_SHEET, ModCars.CAR_ITEM, ModFactory.STEEL_SHEET, ModOil.PLASTIC, ModMechanics.MOTOR, ModOil.PLASTIC}, 1, false)))),
        new Chapter("reactor", ModReactor.CONTROLLER, List.of(
                new Entry("reactor_crystal_ore", ModReactor.CRYSTAL_ORE, null),
                new Entry("reactor_crystal", ModReactor.REACTOR_CRYSTAL, null),
                new Entry("reactor_fuel_cell", ModReactor.FUEL_CELL, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, ModReactor.REACTOR_CRYSTAL, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModReactor.REACTOR_CRYSTAL, ModFactory.STEEL_INGOT, ModFactory.STEEL_INGOT, ModReactor.REACTOR_CRYSTAL, ModFactory.STEEL_INGOT}, 1, false)),
                new Entry("reactor_casing", ModReactor.CASING, new Recipe(new ItemLike[]{ModFactory.STEEL_SHEET, Items.IRON_INGOT, ModFactory.STEEL_SHEET, Items.IRON_INGOT, Items.CONCRETE.gray(), Items.IRON_INGOT, ModFactory.STEEL_SHEET, Items.IRON_INGOT, ModFactory.STEEL_SHEET}, 4, false)),
                new Entry("reactor_reinforced", ModReactor.REINFORCED, new Recipe(new ItemLike[]{Items.OBSIDIAN, ModReactor.CASING, Items.OBSIDIAN, ModReactor.CASING, Items.OBSIDIAN, ModReactor.CASING, Items.OBSIDIAN, ModReactor.CASING, Items.OBSIDIAN}, 4, false)),
                new Entry("reactor_controller", ModReactor.CONTROLLER, new Recipe(new ItemLike[]{ModReactor.CASING, Items.GLASS_PANE, ModReactor.CASING, ModFactory.CONTROL_BOARD, ModReactor.REACTOR_CRYSTAL, ModFactory.CONTROL_BOARD, ModReactor.CASING, Items.REDSTONE_BLOCK, ModReactor.CASING}, 1, false)),
                new Entry("reactor_core", ModReactor.CORE, new Recipe(new ItemLike[]{ModFactory.STEEL_SHEET, ModReactor.REACTOR_CRYSTAL, ModFactory.STEEL_SHEET, ModReactor.REACTOR_CRYSTAL, ModReactor.CASING, ModReactor.REACTOR_CRYSTAL, ModFactory.STEEL_SHEET, ModReactor.REACTOR_CRYSTAL, ModFactory.STEEL_SHEET}, 1, false)),
                new Entry("reactor_control_rod", ModReactor.ROD, new Recipe(new ItemLike[]{ModFactory.STEEL_INGOT, null, null, Items.COAL_BLOCK, null, null, ModFactory.STEEL_INGOT, null, null}, 2, false)),
                new Entry("reactor_coolant_tube", ModReactor.TUBE, new Recipe(new ItemLike[]{Items.COPPER_INGOT, null, null, ModSteam.FLUID_PIPE, null, null, Items.COPPER_INGOT, null, null}, 4, false)),
                new Entry("reactor_heat_exchanger", ModReactor.EXCHANGER, new Recipe(new ItemLike[]{Items.COPPER_INGOT, Items.COPPER_INGOT, Items.COPPER_INGOT, ModSteam.FLUID_PIPE, ModFactory.STEEL_SHEET, ModSteam.FLUID_PIPE, Items.COPPER_INGOT, Items.COPPER_INGOT, Items.COPPER_INGOT}, 1, false)),
                new Entry("reactor_inlet", ModReactor.INLET, new Recipe(new ItemLike[]{ModReactor.CASING, ModSteam.FLUID_PIPE, ModReactor.CASING, ModSteam.FLUID_PIPE, ModMechanics.MOTOR, ModSteam.FLUID_PIPE, ModReactor.CASING, ModSteam.FLUID_PIPE, ModReactor.CASING}, 1, false)),
                new Entry("reactor_outlet", ModReactor.OUTLET, new Recipe(new ItemLike[]{ModReactor.CASING, ModSteam.FLUID_PIPE, ModReactor.CASING, ModSteam.FLUID_PIPE, null, ModSteam.FLUID_PIPE, ModReactor.CASING, ModSteam.FLUID_PIPE, ModReactor.CASING}, 1, false)),
                new Entry("reactor_emergency_stop", ModReactor.EMERGENCY, new Recipe(new ItemLike[]{Items.CONCRETE.red(), null, null, ModReactor.CASING, null, null, null, null, null}, 1, false)),
                new Entry("reactor_turbine", ModReactor.TURBINE, new Recipe(new ItemLike[]{ModFactory.STEEL_SHEET, ModFactory.CONTROL_BOARD, ModFactory.STEEL_SHEET, ModMechanics.GEAR_LARGE, ModSteam.STEAM_TURBINE, ModMechanics.GEAR_LARGE, ModFactory.STEEL_SHEET, ModBlocks.CABLE, ModFactory.STEEL_SHEET}, 1, false)),
                new Entry("reactor_terminal", ModReactor.TERMINAL, new Recipe(new ItemLike[]{ModReactor.CASING, Items.GLASS_PANE, ModReactor.CASING, ModReactor.CASING, ModFactory.CONTROL_BOARD, ModReactor.CASING, null, null, null}, 1, false)),
                new Entry("reactor_debris", ModReactor.DEBRIS, null))),
        new Chapter("lifts", ModLifts.WINCH, List.of(
                new Entry("winch", ModLifts.WINCH, new Recipe(new ItemLike[]{Items.IRON_INGOT, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, ModLifts.ROPE, ModMovers.FRAME, ModLifts.ROPE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 1, false)),
                new Entry("motor_winch", ModLifts.MOTOR_WINCH, new Recipe(new ItemLike[]{ModLifts.WINCH, ModMechanics.MOTOR, Items.REDSTONE, null, null, null, null, null, null}, 1, true)),
                new Entry("rope", ModLifts.ROPE, new Recipe(new ItemLike[]{Items.STRING, null, null, Items.STRING, null, null, Items.STRING, null, null}, 3, false)),
                new Entry("hook", ModLifts.HOOK, new Recipe(new ItemLike[]{null, Items.IRON_INGOT, null, null, Items.IRON_INGOT, null, Items.IRON_INGOT, Items.IRON_INGOT, null}, 1, false)),
                new Entry("load_platform", ModLifts.LOAD_PLATFORM, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, ModMovers.FRAME, ModMovers.FRAME, ModMovers.FRAME, null, null, null}, 2, false)),
                new Entry("crane_arm", ModLifts.CRANE_ARM, new Recipe(new ItemLike[]{Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, null, ModMovers.FRAME, null, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT}, 4, false)),
                new Entry("trolley", ModLifts.TROLLEY, new Recipe(new ItemLike[]{ModMechanics.GEAR_SMALL, ModMechanics.MOTOR, ModMechanics.GEAR_SMALL, Items.IRON_INGOT, ModMovers.FRAME, Items.IRON_INGOT, null, null, null}, 1, false)),
                new Entry("lift_stop", ModLifts.LIFT_STOP, new Recipe(new ItemLike[]{Items.REDSTONE, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, null, null, null}, 2, false)))));

    /** Sucht einen Eintrag nach seiner Block-Kennung, oder null. */
    static Entry find(String id) {
        for (Chapter chapter : CHAPTERS) {
            for (Entry entry : chapter.entries()) {
                if (entry.id().equals(id)) {
                    return entry;
                }
            }
        }
        return null;
    }

    /** Das Kapitel, in dem ein Eintrag steht (oder das erste Kapitel). */
    static Chapter chapterOf(String id) {
        for (Chapter chapter : CHAPTERS) {
            for (Entry entry : chapter.entries()) {
                if (entry.id().equals(id)) {
                    return chapter;
                }
            }
        }
        return CHAPTERS.get(0);
    }
}
