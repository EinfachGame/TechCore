package de.einfachgame.techcoreplugin.security;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.tile.Tile;
import java.time.Duration;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class NukeTile extends Tile implements Lockable {
   private static final int COUNTDOWN = 300;
   private static final NamespacedKey K_LEFT = new NamespacedKey("techcore", "countdown");
   private final Lock lock = new Lock();
   private int left = -1;

   public NukeTile(BlockDef def, Block block) {
      super(def, block);
   }

   public Lock lock() {
      return this.lock;
   }

   public String lockTitle() {
      return this.left >= 0 ? "Atombombe – SCHARF (" + this.left / 20 + " s)" : "Atombombe";
   }

   public boolean alwaysAsk() {
      return true;
   }

   public String extraInfo() {
      return this.left >= 0 ? "Code eingeben = ENTSCHÄRFEN" : "Code eingeben = SCHARF schalten";
   }

   public Tile.Role role() {
      return Tile.Role.STORAGE;
   }

   public int capacity() {
      return 0;
   }

   public boolean managedGui() {
      return false;
   }

   public List<Component> status() {
      return List.of(Component.text(this.left >= 0 ? "SCHARF – " + this.left / 20 + " s" : "gesichert"));
   }

   public void open(Player player) {
      Keypad.use(player, this, this);
   }

   public boolean armed() {
      return this.left >= 0;
   }

   public void onUnlocked(Player player) {
      this.lock.lockAll();
      if (this.left >= 0) {
         this.left = -1;
         this.broadcast(Component.text("Die Atombombe wurde entschärft.", NamedTextColor.GREEN), 200);
         this.world.playSound(this.center(), Sound.BLOCK_NOTE_BLOCK_PLING, SoundCategory.BLOCKS, 2.0F, 2.0F);
      } else if (!Boolean.TRUE.equals(this.world.getGameRuleValue(GameRule.TNT_EXPLODES))) {
         player.sendActionBar(Component.text("Explosionen sind auf diesem Server aus (Spielregel tntExplodes).", NamedTextColor.RED));
      } else {
         this.left = 300;
         this.broadcast(Component.text("☢ ATOMBOMBE SCHARF bei " + this.x + " " + this.y + " " + this.z + " – 15 Sekunden!", NamedTextColor.RED), 200);
      }
   }

   public void tick(long time) {
      if (this.left >= 0) {
         if (this.left % 20 == 0) {
            int s = this.left / 20;
            this.world.playSound(this.center(), Sound.BLOCK_NOTE_BLOCK_PLING, SoundCategory.BLOCKS, 3.0F, s <= 5 ? 2.0F : 1.2F);

            for(Player p : this.world.getPlayers()) {
               if (p.getLocation().distanceSquared(this.center()) < (double)40000.0F) {
                  p.showTitle(Title.title(Component.text("☢ " + s, NamedTextColor.RED), Component.text("Atombombe", NamedTextColor.GOLD), Times.times(Duration.ZERO, Duration.ofMillis(1100L), Duration.ZERO)));
               }
            }
         }

         if (this.left-- == 0) {
            this.left = -1;
            Location c = this.center();
            Block b = this.block();
            Blocks.forget(b);
            b.setType(Material.AIR, false);
            NukeExplosion.start(c);
         }

      }
   }

   private void broadcast(Component msg, int radius) {
      for(Player p : this.world.getPlayers()) {
         if (p.getLocation().distanceSquared(this.center()) < (double)radius * (double)radius) {
            p.sendMessage(msg);
         }
      }

   }

   public void save(PersistentDataContainer c) {
      this.lock.save(c);
      c.set(K_LEFT, PersistentDataType.INTEGER, this.left);
   }

   public void load(PersistentDataContainer c) {
      this.lock.load(c);
      this.left = (Integer)c.getOrDefault(K_LEFT, PersistentDataType.INTEGER, -1);
   }
}
