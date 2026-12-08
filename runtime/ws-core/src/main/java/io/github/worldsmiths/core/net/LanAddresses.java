package io.github.worldsmiths.core.net;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * Best-effort local IPv4 discovery for sample HUD / join helpers. Not a routing table — skips
 * loopback and down/virtual interfaces.
 */
public final class LanAddresses {

    private LanAddresses() {}

    /** Non-loopback IPv4 addresses currently up on this device (may be empty). */
    public static List<String> ipv4() {
        List<String> out = new ArrayList<String>();
        try {
            Enumeration<NetworkInterface> nics = NetworkInterface.getNetworkInterfaces();
            if (nics == null) {
                return out;
            }
            for (NetworkInterface nic : Collections.list(nics)) {
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addrs = nic.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        out.add(addr.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) {
            // Sample/HUD helper — empty list is fine.
        }
        return out;
    }

    /** Replace the last dotted octet of an IPv4 literal (invalid input returned unchanged). */
    public static String withLastOctet(String ipv4, int octet) {
        if (ipv4 == null) {
            return null;
        }
        int lastDot = ipv4.lastIndexOf('.');
        if (lastDot <= 0) {
            return ipv4;
        }
        int clamped = octet;
        if (clamped < 0) {
            clamped = 0;
        } else if (clamped > 255) {
            clamped = 255;
        }
        return ipv4.substring(0, lastDot) + "." + clamped;
    }
}
