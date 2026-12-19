package de.einfachgame.techcoreplugin.security;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class Lock {
   public static final int[] AUTO_LOCK_STEPS = new int[]{0, 10, 30, 60, 120, 300};
   private static final NamespacedKey K_OWNER = new NamespacedKey("techcore", "besitzer");
   private static final NamespacedKey K_OWNER_NAME = new NamespacedKey("techcore", "besitzer_name");
   private static final NamespacedKey K_CODE = new NamespacedKey("techcore", "code");
   private static final NamespacedKey K_AUTH = new NamespacedKey("techcore", "freigaben");
   private static final NamespacedKey K_AUTO = new NamespacedKey("techcore", "autosperre");
   private static final NamespacedKey K_REDSTONE = new NamespacedKey("techcore", "redstone");
   private static final NamespacedKey K_FAILED = new NamespacedKey("techcore", "fehlversuche");
   private UUID owner;
   private String ownerName = "";
   private String code = "";
   private final Map<UUID, String> authorized = new LinkedHashMap();
   private int autoLockSeconds = 30;
   private boolean redstone;
   private int failedInRow;
   private int failedTotal;
   private long blockedUntil;
   private final Map<UUID, Long> unlocked = new HashMap();

   public void claim(Player p) {
      if (this.owner == null) {
         this.owner = p.getUniqueId();
         this.ownerName = p.getName();
      }

   }

   public boolean hasOwner() {
      return this.owner != null;
   }

   public boolean isOwner(Player p) {
      return this.owner == null || this.owner.equals(p.getUniqueId()) || p.hasPermission("techcore.admin");
   }

   public boolean trusted(Player p) {
      return this.isOwner(p) || this.authorized.containsKey(p.getUniqueId());
   }

   public boolean hasCode() {
      return !this.code.isEmpty();
   }

   public boolean isUnlockedFor(Player p, long now) {
      Long until = (Long)this.unlocked.get(p.getUniqueId());
      return until != null && until > now;
   }

   public void unlock(Player p, long now) {
      this.unlocked.put(p.getUniqueId(), this.autoLockSeconds <= 0 ? Long.MAX_VALUE : now + (long)this.autoLockSeconds * 1000L);
   }

   public void lockAll() {
      this.unlocked.clear();
   }

   public Result tryCode(Player p, String input, long now) {
      if (!this.hasCode()) {
         return Lock.Result.NOT_SET;
      } else if (now < this.blockedUntil) {
         return Lock.Result.BLOCKED;
      } else if (this.code.equals(input)) {
         this.failedInRow = 0;
         this.unlock(p, now);
         return Lock.Result.OK;
      } else {
         ++this.failedInRow;
         ++this.failedTotal;
         if (this.failedInRow >= 5) {
            this.failedInRow = 0;
            this.blockedUntil = now + 30000L;
            return Lock.Result.BLOCKED;
         } else {
            return Lock.Result.WRONG;
         }
      }
   }

   public long blockedSeconds(long now) {
      return Math.max(0L, (this.blockedUntil - now + 999L) / 1000L);
   }

   public boolean setCode(String c) {
      if (c.length() >= 3 && c.length() <= 8 && c.chars().allMatch(Character::isDigit)) {
         this.code = c;
         this.lockAll();
         return true;
      } else {
         return false;
      }
   }

   public int autoLockSeconds() {
      return this.autoLockSeconds;
   }

   public void cycleAutoLock() {
      int i;
      for(i = 0; i < AUTO_LOCK_STEPS.length && AUTO_LOCK_STEPS[i] != this.autoLockSeconds; ++i) {
      }

      this.autoLockSeconds = AUTO_LOCK_STEPS[(i + 1) % AUTO_LOCK_STEPS.length];
   }

   public boolean redstone() {
      return this.redstone;
   }

   public void toggleRedstone() {
      this.redstone = !this.redstone;
   }

   public Map<UUID, String> authorized() {
      return this.authorized;
   }

   public void toggleAuthorized(UUID id, String name) {
      if (this.authorized.remove(id) == null) {
         this.authorized.put(id, name);
      }

   }

   public String ownerName() {
      return this.ownerName;
   }

   public int failedTotal() {
      return this.failedTotal;
   }

   public void save(PersistentDataContainer c) {
      if (this.owner != null) {
         c.set(K_OWNER, PersistentDataType.STRING, this.owner.toString());
         c.set(K_OWNER_NAME, PersistentDataType.STRING, this.ownerName);
      }

      c.set(K_CODE, PersistentDataType.STRING, this.code);
      StringBuilder sb = new StringBuilder();
      this.authorized.forEach((id, name) -> sb.append(id).append(':').append(name).append(';'));
      c.set(K_AUTH, PersistentDataType.STRING, sb.toString());
      c.set(K_AUTO, PersistentDataType.INTEGER, this.autoLockSeconds);
      c.set(K_REDSTONE, PersistentDataType.BOOLEAN, this.redstone);
      c.set(K_FAILED, PersistentDataType.INTEGER, this.failedTotal);
   }

   public void load(PersistentDataContainer c) {
      String o = (String)c.get(K_OWNER, PersistentDataType.STRING);
      this.owner = o == null ? null : UUID.fromString(o);
      this.ownerName = (String)c.getOrDefault(K_OWNER_NAME, PersistentDataType.STRING, "");
      this.code = (String)c.getOrDefault(K_CODE, PersistentDataType.STRING, "");
      this.authorized.clear();

      for(String part : ((String)c.getOrDefault(K_AUTH, PersistentDataType.STRING, "")).split(";")) {
         int i = part.indexOf(58);
         if (i > 0) {
            this.authorized.put(UUID.fromString(part.substring(0, i)), part.substring(i + 1));
         }
      }

      this.autoLockSeconds = (Integer)c.getOrDefault(K_AUTO, PersistentDataType.INTEGER, 30);
      this.redstone = (Boolean)c.getOrDefault(K_REDSTONE, PersistentDataType.BOOLEAN, false);
      this.failedTotal = (Integer)c.getOrDefault(K_FAILED, PersistentDataType.INTEGER, 0);
   }

   public static enum Result {
      OK,
      WRONG,
      BLOCKED,
      NOT_SET;
   }
}
