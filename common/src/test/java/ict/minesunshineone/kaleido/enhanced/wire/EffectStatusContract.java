package ict.minesunshineone.kaleido.enhanced.wire;

import java.util.ArrayList;
import java.util.List;

/** Offline checks for the shared HUD/inventory state. No Minecraft or Mixin runtime required. */
public final class EffectStatusContract {
    private EffectStatusContract() { }

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        layout();
        timers();
        sourceLimits();
        fallback();
    }

    private static void layout() {
        for (int width : new int[]{24, 25, 26, 100, 176, 320, 854, 1920}) {
            for (int vanilla = 0; vanilla <= 20; vanilla++) {
                int left = width - 25 * vanilla;
                int available = EffectStatusLayout.customRowWidth(width, vanilla);
                for (int count = 1; count <= EffectStatusCache.MAX_ENTRIES; count++) {
                    int step = EffectStatusLayout.rowStep(count, available);
                    check(step >= 12 && step <= 25, "step bounds");
                    for (int slot = 1; slot <= count; slot++) {
                        int x = EffectStatusLayout.slotX(available, slot, step);
                        if (slot == 1 && left >= 26) check(x == left - 25, "first custom slot");
                        if (x < 1) break;
                        check(x + 24 < left, "overlap with vanilla icons");
                    }
                }
            }
        }
        check(EffectStatusLayout.inventorySpacing(5) == 33, "normal panel");
        check(EffectStatusLayout.inventorySpacing(6) == 26, "dense panel");
        check(EffectStatusLayout.inventorySpacing(200) == 1, "panel minimum spacing");
        check(EffectStatusLayout.durationSeconds(39, 20) == 1, "timer bucket");
        check(EffectStatusLayout.durationSeconds(39, 10) == 3, "tick rate change");
        check(EffectStatusLayout.formatDuration(19, 0).equals("0:00"), "subsecond");
        check(EffectStatusLayout.formatDuration(71999, 20).equals("59:59"), "minute rollover");
        check(EffectStatusLayout.formatDuration(72100, 20).equals("1:00:05"), "hour rollover");
    }

    private static void timers() {
        Fixture f = new Fixture();
        f.replace("a", entry("expired", 0), entry("shared", 3), entry("short", 1));
        f.replace("b", entry("shared", 2));
        var initial = f.active();
        check(initial.size() == 2 && initial.getFirst().remainingTicks == 2, "zero filtered, later source wins");
        f.cache.tick();
        var one = f.active();
        check(one.size() == 1 && one.getFirst().remainingTicks == 1, "partial expiry");
        f.cache.tick();
        check(f.active().getFirst().remainingTicks == 1, "shadowed source also ticks");
        f.cache.tick();
        check(f.active().isEmpty(), "all expired without a clear packet");
        f.replace("a", entry("timer", 100));
        var before = f.active();
        f.cache.tick();
        check(f.active() == before && before.getFirst().remainingTicks == 99, "tick reuses snapshot");
        f.replace("a", entry("timer", 0));
        check(f.active().isEmpty(), "zero replacement clears source");
    }

    private static void sourceLimits() {
        Fixture f = new Fixture();
        for (int i = 0; i < EffectStatusCache.MAX_SOURCES; i++) f.replace("s" + i, entry("e" + i, 20));
        var full = f.active();
        f.replace("overflow", entry("rejected", 20));
        check(f.active() == full && full.size() == EffectStatusCache.MAX_SOURCES, "no eviction on overflow");
        f.replace("s0", entry("refreshed", 1));
        check(f.active().getFirst().idString.equals("refreshed"), "existing source still updates");
        f.cache.tick();
        f.replace("new", entry("admitted", 2));
        check(f.active().getLast().idString.equals("admitted"), "expiry frees a slot");
        f.replace("s1");
        f.replace("another", entry("admitted2", 2));
        check(f.active().getLast().idString.equals("admitted2"), "clear frees a slot");

        f.cache.clear();
        List<EnhancedWire.EffectEntry> many = new ArrayList<>();
        for (int i = 0; i <= EffectStatusCache.MAX_ENTRIES; i++) many.add(entry("e" + i, 1));
        f.cache.replace(new EnhancedWire.EffectSyncPacket("large", many), Effect::new);
        f.replace("other", entry("hidden", 2));
        check(f.active("legacy").size() == EffectStatusCache.MAX_ENTRIES, "merged row cap");
        f.cache.tick();
        check(f.active().size() == 1 && f.active().getFirst().remainingTicks == 1, "hidden source ages");
        f.cache.clear();
        check(f.active().isEmpty(), "connection reset clears sources");
    }

    private static void fallback() {
        Fixture f = new Fixture();
        var first = f.active("ordinary", "a", "b");
        check(f.active("a", "b") == first && f.parses == 2, "ordinary events do not invalidate fallback");
        f.replace("sync", entry("a", 1));
        var mixed = f.active("a", "b");
        check(mixed.size() == 2 && mixed.getFirst().remainingTicks == 1, "sync takes precedence");
        check(f.active("a", "b") == mixed && f.parses == 2, "mixed cache hit");
        f.cache.tick();
        check(f.active("a", "b").getFirst() == first.getFirst(), "legacy label survives expiry");
        check(f.active("a", new String("b")).getLast() != first.getLast() && f.parses == 3, "title identity changed");
        check(f.active("b", "a").getFirst().idString.equals("b"), "title order changed");
        check(f.active("b").size() == 1 && f.active().isEmpty(), "removed titles disappear");
        f.active("invalid");
        int parses = f.parses;
        check(f.active("invalid").isEmpty() && f.parses == parses, "cache negative result");
        f.cache.clear();
        f.active("invalid");
        check(f.parses == parses + 1, "connection reset drops titles");
        String[] flood = new String[EffectStatusCache.MAX_TITLES + 30];
        java.util.Arrays.fill(flood, "invalid");
        f.cache.clear();
        parses = f.parses;
        f.active(flood);
        f.active(flood);
        check(f.parses - parses == EffectStatusCache.MAX_TITLES, "bounded fallback even without filter");
    }

    private static EnhancedWire.EffectEntry entry(String id, int ticks) {
        return new EnhancedWire.EffectEntry(id, 0, ticks, 0, 0, "");
    }

    private static final class Effect extends EffectStatusCache.Entry {
        Effect(EnhancedWire.EffectEntry entry) {
            super(entry.effectId(), entry.remainingTicks());
        }
    }

    private static final class Fixture {
        final EffectStatusCache<String, Effect> cache = new EffectStatusCache<>();
        int parses;

        void replace(String key, EnhancedWire.EffectEntry... entries) {
            cache.replace(new EnhancedWire.EffectSyncPacket(key, List.of(entries)), Effect::new);
        }

        List<Effect> active(String... events) {
            return cache.active(List.of(events), title -> title.equals("ordinary") ? null : title, title -> {
                parses++;
                return title.equals("invalid") ? List.of() : List.of(new Effect(entry(title, 0)));
            });
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
