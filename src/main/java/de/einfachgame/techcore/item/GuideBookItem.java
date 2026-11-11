package de.einfachgame.techcore.item;

import de.einfachgame.techcore.guide.GuideOpener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Das TechCore-Handbuch: Rechtsklick öffnet die Anleitung (nur auf dem Client, der Server macht nichts). */
public class GuideBookItem extends Item {

    public GuideBookItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (world.isClientSide()) {
            GuideOpener.open("");
        }
        return InteractionResult.SUCCESS;
    }
}
