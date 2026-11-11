package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.crafting.MillRecipes;
import de.einfachgame.techcore.crafting.RecipeBook;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;

/** Die Mechanische Mühle: mahlt Knochen, Pflanzen und Stein (Rezepte siehe MillRecipes). */
public class MechanicalMillBlockEntity extends MechanicalRecipeMachineBlockEntity {

    /** Prüft nur, ob für einen Gegenstand ein Rezept existiert (für die Plätze der Oberfläche). */
    public static final RecipeBook INPUT_CHECK = MillRecipes.TABLE;

    private static final Spec SPEC = new Spec("block.techcore.mechanical_mill", MillRecipes.TABLE,
            TechCoreConfig.MILL_DEMAND, TechCoreConfig.MILL_MIN_SPEED, TechCoreConfig.MILL_WORK);

    public MechanicalMillBlockEntity(BlockPos pos, BlockState state) {
        super(ModMachines.MILL_ENTITY, pos, state, SPEC);
    }

    @Override
    protected MenuType<RecipeMachineScreenHandler> menuType() {
        return ModMachines.MILL_MENU;
    }
}
