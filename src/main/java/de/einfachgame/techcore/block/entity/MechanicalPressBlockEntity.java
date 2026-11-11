package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.crafting.PressRecipes;
import de.einfachgame.techcore.crafting.RecipeBook;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;

/** Die Mechanische Presse: presst viele kleine Teile zu einem größeren Gegenstand (Rezepte siehe PressRecipes). */
public class MechanicalPressBlockEntity extends MechanicalRecipeMachineBlockEntity {

    /** Prüft nur, ob für einen Gegenstand ein Rezept existiert (für die Plätze der Oberfläche). */
    public static final RecipeBook INPUT_CHECK = PressRecipes.TABLE;

    private static final Spec SPEC = new Spec("block.techcore.mechanical_press", PressRecipes.TABLE,
            TechCoreConfig.PRESS_DEMAND, TechCoreConfig.PRESS_MIN_SPEED, TechCoreConfig.PRESS_WORK);

    public MechanicalPressBlockEntity(BlockPos pos, BlockState state) {
        super(ModMachines.PRESS_ENTITY, pos, state, SPEC);
    }

    @Override
    protected MenuType<RecipeMachineScreenHandler> menuType() {
        return ModMachines.PRESS_MENU;
    }
}
