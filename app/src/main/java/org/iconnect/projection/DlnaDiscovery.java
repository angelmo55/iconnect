package org.iconnect.projection;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.SystemClock;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class DlnaDiscovery {
    private static final String[] TYPES = {
        "urn:schemas-upnp-org:device:MediaServer:1",
        "urn:schemas-upnp-org:device:MediaRenderer:1"
    };

    static List<String> scan(Context context) throws IOException {
        ConnectivityManager connections = context.getSystemService(ConnectivityManager.class);
        Network network = localNetwork(connections);
        if (network == null) throw new IOException("Conecta esta central a una red Wi-Fi o Ethernet.");

        WifiManager wifi = context.getApplicationContext().getSystemService(WifiManager.class);
        NetworkCapabilities capabilities = connections.getNetworkCapabilities(network);
        WifiManager.MulticastLock lock = null;
        if (wifi != null && capabilities != null && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            lock = wifi.createMulticastLock("IConnect SSDP");
            lock.setReferenceCounted(false);
            lock.acquire();
        }

        Map<String, String> discovered = new LinkedHashMap<>();
        try (DatagramSocket socket = new DatagramSocket()) {
            network.bindSocket(socket);
            socket.setSoTimeout(400);
            InetAddress multicast = InetAddress.getByName("239.255.255.250");
            for (String type : TYPES) {
                byte[] request = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\n"
                    + "MAN: \"ssdp:discover\"\r\nMX: 2\r\nST: " + type + "\r\n\r\n")
                    .getBytes(StandardCharsets.US_ASCII);
                socket.send(new DatagramPacket(request, request.length, multicast, 1900));
            }
            long deadline = SystemClock.elapsedRealtime() + 3000;
            byte[] buffer = new byte[4096];
            while (SystemClock.elapsedRealtime() < deadline && !Thread.currentThread().isInterrupted()) {
                DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(reply);
                } catch (SocketTimeoutException timeout) {
                    continue;
                }
                Map<String, String> headers = parseReply(
                    new String(reply.getData(), 0, reply.getLength(), StandardCharsets.US_ASCII));
                String type = headers.get("st");
                if (type == null) continue;
                String lower = type.toLowerCase(Locale.ROOT);
                String role;
                if (lower.startsWith("urn:schemas-upnp-org:device:mediaserver:")) role = "Servidor multimedia";
                else if (lower.startsWith("urn:schemas-upnp-org:device:mediarenderer:")) role = "Reproductor multimedia";
                else continue;
                String address = reply.getAddress().getHostAddress();
                String id = headers.get("usn");
                discovered.put((id == null ? address : id) + "|" + role, role + " · " + address);
                if (discovered.size() >= 40) break;
            }
        } finally {
            if (lock != null && lock.isHeld()) lock.release();
        }
        return new ArrayList<>(discovered.values());
    }

    private static Network localNetwork(ConnectivityManager manager) {
        if (manager == null) return null;
        Network active = manager.getActiveNetwork();
        if (active != null && local(manager.getNetworkCapabilities(active))) return active;
        for (Network network : manager.getAllNetworks()) {
            if (local(manager.getNetworkCapabilities(network))) return network;
        }
        return null;
    }

    private static boolean local(NetworkCapabilities capabilities) {
        return capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    private static Map<String, String> parseReply(String packet) {
        Map<String, String> headers = new LinkedHashMap<>();
        String[] lines = packet.split("\r?\n");
        if (lines.length == 0 || !lines[0].matches("HTTP/1\\.[01] 200(?: .*)?")) return headers;
        for (int i = 1; i < lines.length && !lines[i].isEmpty(); i++) {
            int colon = lines[i].indexOf(':');
            if (colon > 0) headers.put(lines[i].substring(0, colon).trim().toLowerCase(Locale.ROOT),
                lines[i].substring(colon + 1).trim());
        }
        return headers;
    }
}
