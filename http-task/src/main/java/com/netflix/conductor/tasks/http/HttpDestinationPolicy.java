/* SPDX-License-Identifier: Apache-2.0 */
package com.netflix.conductor.tasks.http;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Immutable, explicit HTTPS/443 allowlist with administrator-pinned IPv4 addresses. */
public final class HttpDestinationPolicy {
    public static final HttpDestinationPolicy DEFAULT =
            parse(System.getenv().getOrDefault("CONDUCTOR_HTTP_DESTINATIONS", ""));
    private static final Set<String> METHODS = Set.of("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
    private static final Set<String> DENIED_HEADERS = Set.of(
            "host", "connection", "proxy-connection", "proxy-authorization", "proxy-authenticate",
            "transfer-encoding", "content-length", "te", "trailer", "upgrade", "expect",
            "cookie", "set-cookie", "forwarded", "via", "accept-encoding", "keep-alive");
    private final Map<String, InetAddress> destinations;

    private HttpDestinationPolicy(Map<String, InetAddress> destinations) {
        this.destinations = Map.copyOf(destinations);
    }

    public static HttpDestinationPolicy parse(String config) {
        Map<String, InetAddress> values = new HashMap<>();
        if (!config.isBlank()) {
            for (String entry : config.split(";", -1)) {
                String[] pair = entry.split("=", -1);
                if (pair.length != 2) throw denied();
                String host = hostname(pair[0]);
                byte[] ip = publicIpv4(pair[1]);
                try {
                    if (values.putIfAbsent(host, InetAddress.getByAddress(host, ip)) != null) throw denied();
                } catch (UnknownHostException e) {
                    throw denied();
                }
            }
        }
        return new HttpDestinationPolicy(values);
    }

    public URI validate(String url, String method, Map<String, ?> headers) {
        if (url == null || url.length() > 8192 || method == null || !METHODS.contains(method)
                || headers == null || headers.size() > 64 || url.indexOf('\\') >= 0
                || url.chars().anyMatch(c -> c <= 32 || c >= 127)) throw denied();
        URI uri;
        try { uri = URI.create(url); } catch (IllegalArgumentException e) { throw denied(); }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.isOpaque() || uri.getRawUserInfo() != null
                || uri.getRawFragment() != null || uri.getHost() == null
                || (uri.getPort() != -1 && uri.getPort() != 443)) throw denied();
        String host = hostname(uri.getHost());
        String authority = uri.getRawAuthority();
        if (!(authority.equalsIgnoreCase(host) || authority.equalsIgnoreCase(host + ":443"))
                || !destinations.containsKey(host)) throw denied();
        for (var header : headers.entrySet()) {
            if (header.getKey() == null || !header.getKey().matches("[!#$%&'*+.^_`|~0-9A-Za-z-]{1,128}")) throw denied();
            String key = header.getKey().toLowerCase(Locale.ROOT);
            if (DENIED_HEADERS.contains(key) || key.startsWith("x-forwarded-") || key.startsWith("proxy-")) throw denied();
            if (header.getValue() != null) {
                String v = header.getValue().toString();
                if (v.length() > 8192 || v.chars().anyMatch(c -> c < 32 || c == 127)) throw denied();
            }
        }
        return uri;
    }

    public InetAddress[] resolve(String host) throws UnknownHostException {
        InetAddress ip;
        try { ip = destinations.get(hostname(host)); } catch (IllegalArgumentException e) { ip = null; }
        if (ip == null) throw new UnknownHostException("Destination not authorized");
        return new InetAddress[] {ip};
    }

    public static int timeout(int milliseconds) {
        if (milliseconds < 1 || milliseconds > 30_000) throw denied();
        return milliseconds;
    }

    private static String hostname(String host) {
        if (host == null || host.length() > 253 || !host.matches("(?i)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z](?:[a-z0-9-]{0,61}[a-z0-9])?")) throw denied();
        return host.toLowerCase(Locale.ROOT);
    }

    private static byte[] publicIpv4(String text) {
        String[] parts = text.split("\\.", -1);
        if (parts.length != 4) throw denied();
        int[] p = new int[4];
        byte[] out = new byte[4];
        for (int i = 0; i < 4; i++) {
            if (!parts[i].matches("0|[1-9][0-9]{0,2}")) throw denied();
            p[i] = Integer.parseInt(parts[i]);
            if (p[i] > 255) throw denied();
            out[i] = (byte)p[i];
        }
        int a=p[0], b=p[1], c=p[2];
        // Conservative rejection of IANA special-purpose, private, loopback, CGNAT,
        // link-local, multicast, documentation, benchmarking and reserved ranges.
        if (a == 0 || a == 10 || a == 127 || a >= 224 || (a == 100 && b >= 64 && b <= 127)
                || (a == 169 && b == 254) || (a == 172 && b >= 16 && b <= 31)
                || (a == 192 && (b == 0 || b == 168 || (b == 88 && c == 99)))
                || (a == 198 && (b == 18 || b == 19 || (b == 51 && c == 100)))
                || (a == 203 && b == 0 && c == 113)
                || (a == 192 && b == 31 && c == 196) || (a == 192 && b == 52 && c == 193)
                || (a == 192 && b == 175 && c == 48)) throw denied();
        return out;
    }

    private static IllegalArgumentException denied() {
        return new IllegalArgumentException("HTTP request violates hardened destination policy");
    }
}
