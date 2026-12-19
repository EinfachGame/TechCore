package de.einfachgame.techcoreplugin.security;

import org.bukkit.entity.Player;

public interface Lockable {
   Lock lock();

   String lockTitle();

   void onUnlocked(Player var1);

   default boolean usesRedstone() {
      return false;
   }

   default boolean alwaysAsk() {
      return false;
   }

   default String extraInfo() {
      return "";
   }
}
