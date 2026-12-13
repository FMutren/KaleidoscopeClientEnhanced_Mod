package ict.minesunshineone.kaleido.enhanced.wire;

import java.util.LinkedHashMap;
import java.util.function.Function;

/** Bounded because resource identifiers can come from the network. Null is a cached miss. */
public final class HudLookupCache<K, V> {
    private final int capacity;
    private final LinkedHashMap<K, V> values = new LinkedHashMap<>(16, 0.75f, true);

    public HudLookupCache(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity");
        this.capacity = capacity;
    }

    public V get(K key, Function<K, V> resolve) {
        V value = values.get(key);
        if (value != null || values.containsKey(key)) return value;
        value = resolve.apply(key);
        if (values.size() == capacity) values.pollFirstEntry();
        values.put(key, value);
        return value;
    }

    public void clear() {
        values.clear();
    }
}
