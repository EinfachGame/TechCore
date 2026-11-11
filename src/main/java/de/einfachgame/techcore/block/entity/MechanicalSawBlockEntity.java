package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.crafting.RecipeBook;
import de.einfachgame.techcore.crafting.SawRecipes;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;

/** Die Mechanische Säge: sägt Baumstämme zu Brettern und Bretter zu Stöcken (Rezepte siehe SawRecipes). */
public class MechanicalSawBlockEntity extends MechanicalRecipeMachineBlockEntity {

    /** Prüft nur, ob für einen Gegenstand ein Rezept existiert (für die Plätze der Oberfläche). */
    public static final RecipeBook INPUT_CHECK = SawRecipes.TABLE;

    private static final Spec SPEC = new Spec("block.techcore.mechanical_saw", SawRecipes.TABLE,
            TechCoreConfig.SAW_DEMAND, TechCoreConfig.SAW_MIN_SPEED, TechCoreConfig.SAW_WORK);

    public MechanicalSawBlockEntity(BlockPos pos, BlockState state) {
        super(ModMachines.SAW_ENTITY, pos, state, SPEC);
    }

    @Override
    protected MenuType<RecipeMachineScreenHandler> menuType() {
        return ModMachines.SAW_MENU;
    }
}
