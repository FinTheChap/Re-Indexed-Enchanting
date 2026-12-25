package com.finthechap.reindexed;

import com.sun.net.httpserver.HttpServer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/** Sends the textures to players, so they don't have to install anything. */
final class PackServer {
    private static final UUID ID = UUID.fromString("6a4f1a0e-3c0b-4f0c-9d55-1c7d8a0b26e1");
    private final byte[] sha1;
    private final int port;
    private final String url;
    private final HttpServer server;

    PackServer(byte[] pack, String ip, int port, String url) throws IOException, NoSuchAlgorithmException {
        this.sha1 = MessageDigest.getInstance("SHA-1").digest(pack);
        this.port = port;
        this.url = url;
        server = HttpServer.create(ip.isEmpty() ? new InetSocketAddress(port) : new InetSocketAddress(ip, port), 0);
        server.createContext("/pack.zip", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Content-Type", "application/zip");
                exchange.sendResponseHeaders(200, pack.length);
                exchange.getResponseBody().write(pack);
            }
        });
        server.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    void send(Player player) {
        InetSocketAddress joined = player.getVirtualHost();
        String address = url.isEmpty() ? "http://" + (joined == null ? "127.0.0.1" : joined.getHostString()) + ":" + port + "/pack.zip" : url;
        player.setResourcePack(ID, address, sha1, Component.text("Re-Indexed Enchanting needs its textures for the enchanting menu, books and items."), false);
    }

    void stop() {
        server.stop(0);
    }
}
