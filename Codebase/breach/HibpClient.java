package breach;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import utils.Constants;

public class HibpClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(Constants.HTTP_TIMEOUT_SECONDS);
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private record Entry(long time, List<String> lines) {}
    private static final Map<String,Entry> CACHE = new LinkedHashMap<>();

    public List<String> getHashSuffixes(String prefix) throws IOException, InterruptedException {
        if (prefix == null || !prefix.matches("[A-F0-9]{5}")) throw new IllegalArgumentException("Invalid hash prefix.");
        if (!utils.Preferences.network()) throw new IOException("Network checks disabled.");
        synchronized (CACHE) {
            Entry e = CACHE.get(prefix);
            if (e != null && System.nanoTime() - e.time < Duration.ofMinutes(15).toNanos()) return e.lines;
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(Constants.HIBP_API_URL + prefix))
                .timeout(TIMEOUT).header("Add-Padding", "true").header("User-Agent","SecurePassVault").GET().build();
        for (int attempt = 0; attempt < 2; attempt++) {
            var response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 503 && attempt == 0) continue;
            if (response.statusCode() != 200 || response.body().length() > 1_000_000) throw new IOException("Breach check unavailable.");
            List<String> lines = response.body().lines().toList();
            if (lines.isEmpty() || lines.stream().anyMatch(l -> !l.matches("[0-9A-Fa-f]{35}:[0-9]{1,12}")))
                throw new IOException("Invalid range response.");
            synchronized (CACHE) {
                if (CACHE.size() >= 64) CACHE.remove(CACHE.keySet().iterator().next());
                CACHE.put(prefix, new Entry(System.nanoTime(), lines));
            }
            return lines;
        }
        throw new IOException("Breach check unavailable.");
    }
}
