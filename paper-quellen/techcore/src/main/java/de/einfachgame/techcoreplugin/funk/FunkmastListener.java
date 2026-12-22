package de.einfachgame.techcoreplugin.funk;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Abbauen des Funkmasts. Barrieren kann man im Überlebensmodus nicht abbauen,
 * darum: zweimal kurz hintereinander auf den Mast schlagen. Im Kreativmodus normal abbauen.
 * (Aufstellen und Rechtsklick laufen über den BlockListener.)
 */
public final class FunkmastListener implements Listener {
   private static final long ZWEITER_SCHLAG_MS = 2000L;
   private final Map<UUID, Long> ersterSchlag = new HashMap<>();

   @EventHandler(priority = EventPriority.LOW)
   public void schlagen(PlayerInteractEvent e) {
      if (e.getAction() != Action.LEFT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) {
         return;
      }

      Block b = e.getClickedBlock();
      Player p = e.getPlayer();
      if (b == null || b.getType() != Material.BARRIER || p.getGameMode() == GameMode.CREATIVE) {
         return;
      }

      FunkmastTile t = Funkmast.turmAn(b);
      if (t == null) {
         return;
      }

      e.setCancelled(true);
      if (!Funkmast.darfAbbauen(p, t)) {
         p.sendActionBar(Component.text("Das ist nicht dein Funkmast.", NamedTextColor.RED));
         return;
      }

      long jetzt = System.currentTimeMillis();
      Long vorher = this.ersterSchlag.get(p.getUniqueId());
      if (vorher == null || jetzt - vorher > ZWEITER_SCHLAG_MS) {
         this.ersterSchlag.put(p.getUniqueId(), jetzt);
         p.sendActionBar(Component.text("Nochmal schlagen, um den Funkmast abzubauen.", NamedTextColor.YELLOW));
         return;
      }

      this.ersterSchlag.remove(p.getUniqueId());
      Funkmast.abbauen(t, true);
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void abbauen(BlockBreakEvent e) {
      Block b = e.getBlock();
      if (b.getType() != Material.BARRIER) {
         return;
      }

      FunkmastTile t = Funkmast.turmAn(b);
      if (t == null) {
         return;
      }

      e.setCancelled(true);
      Player p = e.getPlayer();
      if (!Funkmast.darfAbbauen(p, t)) {
         p.sendActionBar(Component.text("Das ist nicht dein Funkmast.", NamedTextColor.RED));
         return;
      }

      Funkmast.abbauen(t, p.getGameMode() != GameMode.CREATIVE);
   }

   @EventHandler
   public void verlassen(PlayerQuitEvent e) {
      this.ersterSchlag.remove(e.getPlayer().getUniqueId());
   }
}
