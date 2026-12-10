/* SPDX-License-Identifier: Apache-2.0 */
import com.netflix.conductor.tasks.http.HttpDestinationPolicy;
import com.netflix.conductor.tasks.http.BoundedResponseStream;
import java.util.Map;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/** Standalone JDK-only tests; no connections are attempted. */
public final class HttpDestinationPolicyTest {
    private static int passed;
    private static void check(boolean value) {
        if (!value) throw new AssertionError("Unexpected result");
        passed++;
    }
    private static void deny(Runnable action) {
        try { action.run(); throw new AssertionError("Expected rejection"); }
        catch (IllegalArgumentException expected) { passed++; }
    }
    public static void main(String[] args) throws Exception {
        var p = HttpDestinationPolicy.parse("api.example.com=8.8.8.8;other.example.com=1.1.1.1");
        check(p.validate("https://api.example.com/v1?q=ok", "GET", Map.of()).getHost().equals("api.example.com"));
        check(p.validate("HTTPS://API.EXAMPLE.COM:443/", "POST", Map.of("Authorization", "Bearer synthetic")).getPort() == 443);
        check(p.resolve("api.example.com")[0].getHostAddress().equals("8.8.8.8"));
        check(p.resolve("API.EXAMPLE.COM")[0].getHostAddress().equals("8.8.8.8"));
        for (String url : new String[]{"http://api.example.com", "https://api.example.com:444/", "https://127.0.0.1/", "https://[::1]/", "https://[::ffff:127.0.0.1]/", "https://169.254.169.254/", "https://api.example.com@evil.example.com/", "https://evil.example.com@api.example.com/", "https://api.example.com.evil.example.com/", "https://api.example.com./", "https://api%2eexample.com/", "https://api.example.com/#fragment", "https://api.example.com:0443/", "https://api.example.com\\@other.example.com/", "https://api.example.com/\n", "file:///etc/hosts", "//api.example.com/", "https://2130706433/"}) {
            deny(() -> p.validate(url, "GET", Map.of()));
        }
        for (String ip : new String[]{"0.0.0.0", "10.1.2.3", "100.64.0.1", "127.0.0.1", "169.254.169.254", "172.16.0.1", "192.168.0.1", "192.0.2.1", "198.18.0.1", "198.51.100.1", "203.0.113.1", "224.0.0.1", "240.0.0.1", "255.255.255.255", "008.8.8.8", "8.8.8.256", "::1"}) {
            deny(() -> HttpDestinationPolicy.parse("api.example.com="+ip));
        }
        for (String h : new String[]{"Host", "Connection", "Transfer-Encoding", "Proxy-Authorization", "Cookie", "X-Forwarded-For", "Accept-Encoding"}) {
            deny(() -> p.validate("https://api.example.com/", "GET", Map.of(h,"value")));
        }
        deny(() -> p.validate("https://api.example.com/", "CONNECT", Map.of()));
        deny(() -> p.validate("https://api.example.com/", "GET", Map.of("X-Test","one\r\ntwo")));
        deny(() -> HttpDestinationPolicy.parse("api.example.com=8.8.8.8;API.EXAMPLE.COM=1.1.1.1"));
        deny(() -> HttpDestinationPolicy.parse("").validate("https://api.example.com/","GET",Map.of()));
        deny(() -> HttpDestinationPolicy.timeout(0));
        deny(() -> HttpDestinationPolicy.timeout(30001));
        check(HttpDestinationPolicy.timeout(30000) == 30000);
        try { p.resolve("unapproved.example.com"); throw new AssertionError("DNS rejection missing"); }
        catch (java.net.UnknownHostException expected) { passed++; }
        try(var stream = new BoundedResponseStream(new ByteArrayInputStream(new byte[8]), 8)) { check(stream.readAllBytes().length==8); }
        try(var stream = new BoundedResponseStream(new ByteArrayInputStream(new byte[9]), 8)) {
            stream.readAllBytes(); throw new AssertionError("Oversize response accepted");
        } catch(IOException expected) { passed++; }
        try(var stream = new BoundedResponseStream(new ByteArrayInputStream(new byte[2]), 1)) {
            check(stream.read()==0);
            stream.read(); throw new AssertionError("Oversize response accepted");
        } catch(IOException expected) { passed++; }
        System.out.println("PASS: "+passed+" HTTP destination/stream assertions (offline)");
    }
}
