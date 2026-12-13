package ict.minesunshineone.kaleido.enhanced.wire;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Per-play-connection aliases. Untrusted manifests can only bind known behavior slots, never arbitrary IDs. */
public final class CapabilityBindings {
    public static final int MAX_BYTES = 4096;
    private static final Pattern PATH = Pattern.compile("[a-z0-9_][a-z0-9_./-]{0,95}");
    private final Set<String> allowed;
    private Map<String, String> aliases = Map.of();

    public CapabilityBindings(Set<String> allowed) {
        this.allowed = Set.copyOf(allowed);
    }

    public String lookup(String path) {
        return aliases.get(path);
    }

    /** One ASCII capability=channel pair per line. Disjoint extensions can announce independently. */
    public boolean accept(byte[] payload) {
        if (payload == null || payload.length == 0 || payload.length > MAX_BYTES) return false;
        Map<String, String> next = new HashMap<>(aliases);
        for (String row : new String(payload, StandardCharsets.US_ASCII).split("\\r?\\n")) {
            int eq = row.indexOf('=');
            if (eq < 1) return false;
            String key = row.substring(0, eq);
            String path = row.substring(eq + 1);
            if (!allowed.contains(key) || !PATH.matcher(path).matches() || path.startsWith("cap/")
                    || path.contains("..") || path.contains("//")) return false;
            String previous = next.get(path);
            if (previous != null) {
                if (!previous.equals(key)) return false;
            } else {
                if (next.containsValue(key)) return false;
                next.put(path, key);
            }
        }
        if (next.isEmpty()) return false;
        aliases = Map.copyOf(next);
        return true;
    }
}
