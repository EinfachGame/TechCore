package de.einfachgame.kiezstory.dashboard;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/**
 * Verschickt das Dashboard-Ressourcenpaket als ZWEITES Paket (zusätzlich zum TechCore-Paket).
 * Dafür läuft ein kleiner Webserver auf einem eigenen Port (Standard 8164).
 */
final class DashboardPaket {

    static final UUID PAKET_ID = UUID.nameUUIDFromBytes("kiezstory-dashboard-pack".getBytes());
    static final String DATEI = "kiez-dashboard-pack.zip";

    private final byte[] zip;
    private final String sha1;
    private final int port;
    private final String festeUrl;
    private final boolean pflicht;
    private final Logger log;
    private HttpServer http;
    private ExecutorService threads;

    DashboardPaket(InputStream in, int port, String festeUrl, boolean pflicht, Logger log) throws IOException {
        this.zip = in.readAllBytes();
        this.sha1 = sha1(zip);
        this.port = port;
        this.festeUrl = festeUrl == null ? "" : festeUrl.trim();
        this.pflicht = pflicht;
        this.log = log;
    }

    void start() {
        if (!festeUrl.isEmpty()) {
            log.info("Dashboard-Ressourcenpaket über " + festeUrl);
            return;
        }
        try {
            http = HttpServer.create(new InetSocketAddress(port), 0);
            http.createContext("/" + DATEI, ex -> {
                ex.getResponseHeaders().add("Content-Type", "application/zip");
                ex.sendResponseHeaders(200, zip.length);
                try (OutputStream o = ex.getResponseBody()) {
                    o.write(zip);
                }
            });
            threads = Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "KiezStory-Paket");
                t.setDaemon(true);
                return t;
            });
            http.setExecutor(threads);
            http.start();
            log.info("Dashboard-Ressourcenpaket läuft auf Port " + port + " (" + zip.length / 1024 + " KB).");
        } catch (IOException e) {
            http = null;
            log.warning("Dashboard: Webserver für das Ressourcenpaket konnte auf Port " + port
                    + " nicht starten: " + e.getMessage()
                    + " – trage in der config.yml unter dashboard einen anderen Port oder eine eigene URL ein.");
        }
    }

    void stop() {
        if (http != null) {
            http.stop(0);
            http = null;
        }
        if (threads != null) {
            threads.shutdownNow();
            threads = null;
        }
    }

    /** Schickt das Paket an den Spieler. Das TechCore-Paket bleibt dabei aktiv (replace = false). */
    boolean senden(Player p) {
        String url = url(p);
        if (url == null) {
            return false;
        }
        ResourcePackInfo info = ResourcePackInfo.resourcePackInfo(PAKET_ID, URI.create(url), sha1);
        p.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                .packs(info)
                .replace(false)
                .required(pflicht)
                .prompt(Component.text("Kiez-Story braucht dieses Paket für das Dashboard.", NamedTextColor.AQUA))
                .build());
        return true;
    }

    private String url(Player p) {
        if (!festeUrl.isEmpty()) {
            return festeUrl;
        }
        if (http == null) {
            return null;
        }
        String host = "";
        InetSocketAddress virtual = p.getVirtualHost();
        if (virtual != null) {
            host = virtual.getHostString();
        }
        int null0 = host.indexOf('\0');      // Forge/Proxy hängen manchmal Daten an
        if (null0 >= 0) {
            host = host.substring(0, null0);
        }
        if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        if (host.isEmpty()) {
            host = "localhost";
        }
        if (host.contains(":") && !host.startsWith("[")) { // IPv6
            host = "[" + host + "]";
        }
        return "http://" + host + ":" + port + "/" + DATEI;
    }

    private static String sha1(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
