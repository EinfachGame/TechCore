package de.einfachgame.techcoreplugin.pack;

import com.sun.net.httpserver.HttpServer;
import de.einfachgame.techcoreplugin.Worlds;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

/**
 * Liefert das TechCore-Ressourcenpaket über einen kleinen eingebauten Webserver.
 *
 * KiezCraft: Das Paket wird beim Start in zwei Teile zerlegt.
 * Teil 1 (Gegenstände, Modelle, Texturen, Töne im Namensraum "techcore") bekommt jeder beim Beitreten,
 * damit gehandelte TechCore-Teile überall richtig aussehen.
 * Teil 2 (die fünf Dateien unter assets/minecraft, die Notenblock und gewachste Kupfertüren umfärben)
 * gibt es nur in der TechCore-Welt. So sehen Kupfertüren und Notenblöcke in den anderen Welten normal aus.
 * Andere Server-Pakete bleiben erhalten (replace = false).
 */
public final class PackServer implements Listener {
   private static final UUID ITEMS_ID = UUID.nameUUIDFromBytes("techcore-pack".getBytes(StandardCharsets.UTF_8));
   private static final UUID BLOCKS_ID = UUID.nameUUIDFromBytes("techcore-bloecke".getBytes(StandardCharsets.UTF_8));
   private static final String ITEMS_PATH = "/techcore-pack.zip";
   private static final String BLOCKS_PATH = "/techcore-bloecke.zip";
   private static final String VANILLA = "assets/minecraft/";
   /** Feste Zeit für alle Einträge, damit das Paket nach jedem Neustart dieselbe Prüfsumme hat und der Client es nicht neu lädt. */
   private static final long ZIP_TIME = 315532800000L;

   private record Pack(UUID id, String path, byte[] zip, String sha1) {
   }

   private final Pack items;
   private final Pack blocks;
   /** KiezCraft: veränderlich, /techcoreadmin pack port wechselt ihn bis zum Neustart. */
   private int port;
   /** KiezCraft: server-ip aus der server.properties; leer = alle Adressen. */
   private final String bindIp;
   private final String fixedUrl;
   private final String host;
   private final boolean required;
   private final Logger log;
   private final Set<UUID> withBlocks = new HashSet<>();
   private final Set<UUID> warned = new HashSet<>();
   private HttpServer http;
   private ExecutorService pool;

   public PackServer(InputStream packStream, int port, String bindIp, String fixedUrl, String host, boolean required, boolean blocksOnlyInWorld, Logger log) throws IOException {
      byte[] whole = packStream.readAllBytes();
      this.port = port;
      this.bindIp = bindIp == null ? "" : bindIp.trim();
      this.fixedUrl = fixedUrl == null ? "" : fixedUrl.trim();
      this.host = host == null ? "" : host.trim();
      this.required = required;
      this.log = log;
      if (blocksOnlyInWorld && this.fixedUrl.isEmpty()) {
         this.items = pack(ITEMS_ID, ITEMS_PATH, split(whole, false));
         this.blocks = pack(BLOCKS_ID, BLOCKS_PATH, split(whole, true));
      } else {
         if (blocksOnlyInWorld) {
            log.info("TechCore: Mit eigener Paket-URL wird das ganze Paket beim Beitreten geschickt (Kupfertüren sehen dann überall wie Code-Türen aus).");
         }

         this.items = pack(ITEMS_ID, ITEMS_PATH, whole);
         this.blocks = null;
      }

   }

   public byte[] bytes() {
      return this.items.zip();
   }

   public void start() {
      if (!this.fixedUrl.isEmpty()) {
         this.log.info("TechCore-Ressourcenpaket über " + this.fixedUrl);
      } else {
         String fehler = this.open(this.port);
         if (fehler == null) {
            this.log.info("TechCore-Ressourcenpaket wird auf " + this.where(this.port) + " bereitgestellt (" + this.items.zip().length / 1024 + " KB" + (this.blocks == null ? "" : ", Blockteil " + this.blocks.zip().length / 1024 + " KB nur in der TechCore-Welt") + ").");
         } else {
            this.log.warning("TechCore: Webserver für das Ressourcenpaket konnte auf " + this.where(this.port) + " nicht starten: " + fehler + " – trage in der config.yml einen anderen Port oder eine eigene URL ein.");
         }
      }
   }

   /**
    * KiezCraft: Öffnet den Webserver. Steht in der server.properties eine server-ip, nur auf dieser Adresse, wie Paper
    * selbst: Auf einem geteilten Rechner (Nitrado) belegt das Plugin so keinen Port auf fremden Adressen.
    * Rückgabe null bei Erfolg, sonst der Fehlertext.
    */
   private String open(int p) {
      HttpServer server;
      try {
         server = HttpServer.create(this.bindIp.isEmpty() ? new InetSocketAddress(p) : new InetSocketAddress(this.bindIp, p), 0);
      } catch (IOException | RuntimeException ex) {
         return ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
      }

      this.serve(server, this.items);
      if (this.blocks != null) {
         this.serve(server, this.blocks);
      }

      ExecutorService threads = Executors.newFixedThreadPool(2, (r) -> {
         Thread t = new Thread(r, "TechCore-Paket");
         t.setDaemon(true);
         return t;
      });
      server.setExecutor(threads);
      server.start();
      this.http = server;
      this.pool = threads;
      this.port = p;
      return null;
   }

   private String where(int p) {
      return this.bindIp.isEmpty() ? "Port " + p : this.bindIp + ":" + p;
   }

   /**
    * KiezCraft: Port im laufenden Betrieb wechseln (/techcoreadmin pack port), damit sich auf Nitrado ein erreichbarer
    * Port ohne Neustarts finden lässt. Gilt bis zum Neustart. Rückgabe null bei Erfolg, sonst der Grund.
    */
   public String moveTo(int newPort) {
      if (!this.fixedUrl.isEmpty()) {
         return "es ist eine eigene URL eingestellt (ressourcenpaket.url), der eingebaute Webserver läuft nicht";
      } else if (newPort < 1 || newPort > 65535) {
         return "der Port muss zwischen 1 und 65535 liegen";
      } else if (newPort == this.port && this.http != null) {
         return null;
      } else {
         int old = this.port;
         boolean ran = this.http != null;
         this.stop();
         String fehler = this.open(newPort);
         if (fehler == null) {
            this.log.info("TechCore-Ressourcenpaket jetzt auf " + this.where(newPort) + " (vorher Port " + old + ", gilt bis zum Neustart).");
            return null;
         } else {
            if (ran && this.open(old) != null) {
               this.log.warning("TechCore: Paket-Webserver läuft nicht mehr, auch Port " + old + " ließ sich nicht wieder öffnen.");
            }

            return fehler;
         }
      }
   }

   /** KiezCraft: Kurzinfo für /techcoreadmin pack info. */
   public String info() {
      if (!this.fixedUrl.isEmpty()) {
         return "Ressourcenpaket über eigene URL: " + this.fixedUrl;
      } else {
         return "Paket-Webserver " + (this.http == null ? "läuft nicht" : "läuft") + " auf " + this.where(this.port) + ", Adresse für Spieler: " + (this.host.isEmpty() ? "die, mit der sie verbunden sind" : this.host) + ", Pfade " + ITEMS_PATH + (this.blocks == null ? "" : " und " + BLOCKS_PATH) + ".";
      }
   }

   private void serve(HttpServer server, Pack pack) {
      server.createContext(pack.path(), (ex) -> {
         try (ex) {
            if (!ex.getRequestURI().getPath().equals(pack.path())) {
               ex.sendResponseHeaders(404, -1L);
               return;
            }

            ex.getResponseHeaders().add("Content-Type", "application/zip");
            ex.sendResponseHeaders(200, (long)pack.zip().length);
            try (OutputStream out = ex.getResponseBody()) {
               out.write(pack.zip());
            }
         }
      });
   }

   public void stop() {
      if (this.http != null) {
         this.http.stop(0);
         this.http = null;
      }

      if (this.pool != null) {
         this.pool.shutdownNow();
         this.pool = null;
      }

   }

   @EventHandler
   public void onQuit(PlayerQuitEvent e) {
      this.withBlocks.remove(e.getPlayer().getUniqueId());
      this.warned.remove(e.getPlayer().getUniqueId());
   }

   @EventHandler
   public void onJoin(PlayerJoinEvent e) {
      this.send(e.getPlayer());
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onWorldChange(PlayerChangedWorldEvent e) {
      if (this.blocks != null) {
         Player p = e.getPlayer();
         boolean inside = Worlds.active(p.getWorld());
         boolean has = this.withBlocks.contains(p.getUniqueId());
         if (inside && !has) {
            this.push(p, this.blocks);
         } else if (!inside && has) {
            this.withBlocks.remove(p.getUniqueId());
            p.removeResourcePacks(BLOCKS_ID);
         }

      }
   }

   @EventHandler
   public void onStatus(PlayerResourcePackStatusEvent e) {
      if (!e.getID().equals(ITEMS_ID) && !e.getID().equals(BLOCKS_ID)) {
         return;
      }

      Player p = e.getPlayer();
      switch (e.getStatus()) {
         case DECLINED -> p.sendMessage(Component.text("Ohne das TechCore-Paket siehst du Maschinen nur als Notenblöcke. Mit /techcore pack bekommst du es noch einmal.", NamedTextColor.YELLOW));
         case FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> {
            p.sendMessage(Component.text("Das TechCore-Paket konnte nicht geladen werden. Mit /techcore pack versuchst du es noch einmal.", NamedTextColor.RED));
            if (this.warned.add(p.getUniqueId())) {
               this.log.warning("TechCore: Paket für " + p.getName() + " nicht geladen (" + e.getStatus() + "), Adresse " + this.url(p, e.getID().equals(BLOCKS_ID) ? this.blocks : this.items));
            }
         }
         default -> {
         }
      }

   }

   /** Schickt alle Teile, die gerade passen (beim Beitreten und für /techcore pack). */
   public void send(Player p) {
      this.withBlocks.remove(p.getUniqueId());
      if (this.blocks != null && Worlds.active(p.getWorld())) {
         this.push(p, this.items, this.blocks);
      } else {
         this.push(p, this.items);
      }

   }

   private void push(Player p, Pack... packs) {
      ResourcePackInfo[] infos = new ResourcePackInfo[packs.length];

      for(int i = 0; i < packs.length; ++i) {
         String url = this.url(p, packs[i]);
         if (url == null) {
            return;
         }

         infos[i] = ResourcePackInfo.resourcePackInfo(packs[i].id(), URI.create(url), packs[i].sha1());
         if (packs[i] == this.blocks) {
            this.withBlocks.add(p.getUniqueId());
         }
      }

      p.sendResourcePacks(ResourcePackRequest.resourcePackRequest().packs(List.of(infos)).replace(false).required(this.required).prompt(Component.text("TechCore braucht dieses Paket für Blöcke und Texturen.", NamedTextColor.AQUA)).build());
   }

   private String url(Player p, Pack pack) {
      if (!this.fixedUrl.isEmpty()) {
         return this.fixedUrl;
      } else if (this.http == null) {
         return null;
      } else {
         String h = this.host;
         if (h.isEmpty()) {
            InetSocketAddress virtual = p.getVirtualHost();
            h = virtual == null ? "" : virtual.getHostString();
         }

         int zero = h.indexOf(0);
         if (zero >= 0) {
            h = h.substring(0, zero);
         }

         if (h.endsWith(".")) {
            h = h.substring(0, h.length() - 1);
         }

         if (h.isEmpty()) {
            h = "localhost";
         }

         if (h.indexOf(':') >= 0 && !h.startsWith("[")) {
            h = "[" + h + "]";
         }

         return "http://" + h + ":" + this.port + pack.path();
      }
   }

   private static Pack pack(UUID id, String path, byte[] zip) {
      return new Pack(id, path, zip, HexFormat.of().formatHex(sha1(zip)));
   }

   /** Zerlegt das Paket: blocks = true nur die Dateien unter assets/minecraft, sonst alles andere. pack.mcmeta kommt in beide. */
   private static byte[] split(byte[] whole, boolean blocks) throws IOException {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(whole)); ZipOutputStream out = new ZipOutputStream(bytes)) {
         ZipEntry e;
         while((e = in.getNextEntry()) != null) {
            String name = e.getName();
            if (e.isDirectory()) {
               continue;
            }

            byte[] data = in.readAllBytes();
            if (name.equals("pack.mcmeta")) {
               if (blocks) {
                  data = new String(data, StandardCharsets.UTF_8).replace("TechCore (Plugin)", "TechCore-Blöcke (nur TechCore-Welt)").getBytes(StandardCharsets.UTF_8);
               }
            } else if (name.startsWith(VANILLA) != blocks) {
               continue;
            }

            ZipEntry copy = new ZipEntry(name);
            copy.setTime(ZIP_TIME);
            out.putNextEntry(copy);
            out.write(data);
            out.closeEntry();
         }
      }

      return bytes.toByteArray();
   }

   private static byte[] sha1(byte[] data) {
      try {
         return MessageDigest.getInstance("SHA-1").digest(data);
      } catch (NoSuchAlgorithmException ex) {
         throw new IllegalStateException(ex);
      }
   }
}
