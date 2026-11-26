package com.lukeaylwin.autcraftutils.client.features;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.InitialDirContext;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Hashtable;

/**
 * Asks the Autcraft server how many players are online, using the standard Minecraft
 * "server list ping". Runs on a background thread, so the game never freezes while waiting.
 * It is written in plain Java on purpose, so it does not depend on Minecraft's own
 * (frequently changing) pinger code.
 */
public final class ServerPing {

    public static final String HOST = "mc.autcraft.com";
    public static final int DEFAULT_PORT = 25565;

    private static final long REFRESH_MS = 60_000L; // ask at most once a minute
    private static final int TIMEOUT_MS = 4000;

    private static volatile boolean finishedOnce = false; // true after the first attempt ends
    private static volatile boolean reachable = false;
    private static volatile int online = 0;
    private static volatile int max = 0;

    private static volatile boolean running = false;
    private static volatile long lastStart = 0L;

    private ServerPing() {
    }

    /** True once at least one ping attempt has finished (successful or not). */
    public static boolean hasResult() {
        return finishedOnce;
    }

    public static boolean isOnline() {
        return reachable;
    }

    public static int onlinePlayers() {
        return online;
    }

    public static int maxPlayers() {
        return max;
    }

    /** Starts a new ping in the background, if the last one was more than a minute ago. */
    public static void refreshIfStale() {
        long now = System.currentTimeMillis();
        if (running || now - lastStart < REFRESH_MS) {
            return;
        }
        running = true;
        lastStart = now;

        Thread thread = new Thread(ServerPing::ping, "AutcraftUtils-ServerPing");
        thread.setDaemon(true);
        thread.start();
    }

    private static void ping() {
        try {
            String host = HOST;
            int port = DEFAULT_PORT;

            // Some servers publish their real address in an SRV record
            String[] srv = lookupSrv(HOST);
            if (srv != null) {
                host = srv[0];
                port = Integer.parseInt(srv[1]);
            }

            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
                socket.setSoTimeout(TIMEOUT_MS);

                DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                DataInputStream in = new DataInputStream(socket.getInputStream());

                // Handshake packet: protocol version, address, port, next state (1 = status)
                ByteArrayOutputStream handshakeBytes = new ByteArrayOutputStream();
                DataOutputStream handshake = new DataOutputStream(handshakeBytes);
                writeVarInt(handshake, 0x00);
                writeVarInt(handshake, -1); // any version works for a status request
                writeString(handshake, HOST);
                handshake.writeShort(port);
                writeVarInt(handshake, 1);
                writeVarInt(out, handshakeBytes.size());
                out.write(handshakeBytes.toByteArray());

                // Status request packet
                writeVarInt(out, 1);
                writeVarInt(out, 0x00);
                out.flush();

                // Status response
                readVarInt(in); // packet length, not needed
                int packetId = readVarInt(in);
                if (packetId != 0x00) {
                    throw new IOException("Unexpected packet " + packetId);
                }
                int length = readVarInt(in);
                if (length <= 0 || length > 1_000_000) {
                    throw new IOException("Bad response length");
                }
                byte[] data = new byte[length];
                in.readFully(data);

                JsonObject json = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject players = json.getAsJsonObject("players");
                online = players.get("online").getAsInt();
                max = players.get("max").getAsInt();
                reachable = true;
            }
        } catch (Exception e) {
            reachable = false;
        } finally {
            finishedOnce = true;
            running = false;
        }
    }

    /** Looks up _minecraft._tcp.<host>. Returns {target, port}, or null if there is no SRV record. */
    private static String[] lookupSrv(String host) {
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            env.put("java.naming.provider.url", "dns:");
            env.put("com.sun.jndi.dns.timeout.initial", "3000");
            env.put("com.sun.jndi.dns.timeout.retries", "1");

            InitialDirContext context = new InitialDirContext(env);
            Attributes attributes = context.getAttributes("_minecraft._tcp." + host, new String[]{"SRV"});
            Attribute srv = attributes.get("srv");
            if (srv != null && srv.size() > 0) {
                // Format: priority weight port target
                String[] parts = srv.get(0).toString().split(" ");
                String target = parts[3];
                if (target.endsWith(".")) {
                    target = target.substring(0, target.length() - 1);
                }
                return new String[]{target, parts[2]};
            }
        } catch (Exception ignored) {
            // No SRV record, or DNS lookup is not available. Use the plain address.
        }
        return null;
    }

    // ---- Minecraft protocol helpers ----

    private static void writeVarInt(DataOutputStream out, int value) throws IOException {
        while ((value & ~0x7F) != 0) {
            out.writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.writeByte(value);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int value = 0;
        int shift = 0;
        while (true) {
            int b = in.readUnsignedByte();
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
            shift += 7;
            if (shift >= 35) {
                throw new IOException("VarInt is too big");
            }
        }
    }

    private static void writeString(DataOutputStream out, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, bytes.length);
        out.write(bytes);
    }
}