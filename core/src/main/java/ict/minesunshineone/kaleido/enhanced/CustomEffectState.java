package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EffectStatusLayout;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedEffectNames;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Shared state, BossBar filter, fallback decoder, and dirty-cached row split for CustomEffectHud.
 * Zero-allocation fast path when no custom effects are active.
 */
public final class CustomEffectState {
    private static final int MAX_ENTRIES = 72;

    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    private static final LinkedHashMap<String, List<SyncedEffect>> SOURCES = new LinkedHashMap<>();
    private static final IdentityHashMap<Component, List<FallbackEntry>> FALLBACK_PARSED = new IdentityHashMap<>();

    // Dirty-flagged cache for authoritative SOURCES snapshot (rebuilt only on packet updates)
    private static boolean sourcesDirty = true;
    private static List<SyncedEffect> cachedSourcesAll = List.of();
    private static List<SyncedEffect> cachedSourcesRow1 = List.of();
    private static List<SyncedEffect> cachedSourcesRow2 = List.of();

    public static final class SyncedEffect {
        public final String idString;
        public final String namespace;
        public final String path;
        public final int amplifier;
        public int remainingTicks;
        public final int category;
        public final int rgbColor;
        public final String displayName;
        public final Component fallbackIcon;
        public final String fallbackTime;

        SyncedEffect(String namespace, String path, int amplifier, int remainingTicks, int category, int rgbColor,
                     String displayName, Component fallbackIcon, String fallbackTime) {
            this.namespace = namespace;
            this.path = path;
            this.idString = namespace + ":" + path;
            this.amplifier = amplifier;
            this.remainingTicks = remainingTicks;
            this.category = category;
            this.rgbColor = rgbColor;
            this.displayName = displayName;
            this.fallbackIcon = fallbackIcon;
            this.fallbackTime = fallbackTime;
        }

        public boolean isBeneficialOrNeutral() {
            return this.category != EnhancedWire.CAT_HARMFUL;
        }

        public String formattedDuration(float tickRate) {
            if (this.fallbackTime != null && this.remainingTicks < 0) {
                return this.fallbackTime;
            }
            return EffectStatusLayout.formatDuration(this.remainingTicks, tickRate);
        }
    }

    public record EffectRows(List<SyncedEffect> all, List<SyncedEffect> row1, List<SyncedEffect> row2) {
        public static final EffectRows EMPTY = new EffectRows(List.of(), List.of(), List.of());

        public boolean isEmpty() {
            return this.all.isEmpty();
        }
    }

    private record FallbackEntry(String namespace, String path, int amplifier, int remainingTicks, String timeText, Component icon) { }

    private CustomEffectState() { }

    public static void receiveSync(ClientPacketListener listener, byte[] data) {
        Minecraft mc = Minecraft.getInstance();
        if (data == null || mc.getConnection() != listener) {
            return;
        }
        if (owner.get() != listener) {
            SOURCES.clear();
            owner = new WeakReference<>(listener);
            sourcesDirty = true;
        }
        if (data.length == 0) {
            if (!SOURCES.isEmpty()) {
                SOURCES.clear();
                sourcesDirty = true;
            }
            return;
        }
        EnhancedWire.EffectSyncPacket packet = EnhancedWire.EffectSyncPacket.decode(data);
        if (packet == null) {
            return;
        }
        if (packet.entries().isEmpty()) {
            if (SOURCES.remove(packet.sourceKey()) != null) {
                sourcesDirty = true;
            }
            return;
        }
        List<SyncedEffect> list = new ArrayList<>(packet.entries().size());
        for (EnhancedWire.EffectEntry entry : packet.entries()) {
            String rawId = entry.effectId();
            int colon = rawId.indexOf(':');
            if (colon <= 0 || colon >= rawId.length() - 1) {
                continue;
            }
            String ns = rawId.substring(0, colon);
            String path = rawId.substring(colon + 1);
            if (!isValidResourceSegment(ns, false) || !isValidResourceSegment(path, true)) {
                continue;
            }
            list.add(new SyncedEffect(
                    ns,
                    path,
                    entry.amplifier(),
                    entry.remainingTicks(),
                    entry.category(),
                    entry.rgbColor(),
                    entry.displayName(),
                    null,
                    null
            ));
        }
        if (list.isEmpty()) {
            SOURCES.remove(packet.sourceKey());
        } else {
            SOURCES.put(packet.sourceKey(), list);
        }
        sourcesDirty = true;
    }

    public static void clear(ClientPacketListener listener) {
        if (listener == null || owner.get() == listener) {
            SOURCES.clear();
            FALLBACK_PARSED.clear();
            owner.clear();
            cachedSourcesAll = List.of();
            cachedSourcesRow1 = List.of();
            cachedSourcesRow2 = List.of();
            sourcesDirty = false;
        }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || owner.get() != mc.getConnection()) {
            if (!SOURCES.isEmpty()) {
                SOURCES.clear();
                cachedSourcesAll = List.of();
                cachedSourcesRow1 = List.of();
                cachedSourcesRow2 = List.of();
                sourcesDirty = false;
            }
            return;
        }
        if (mc.isPaused() || SOURCES.isEmpty()) {
            return;
        }
        for (List<SyncedEffect> list : SOURCES.values()) {
            for (int i = list.size() - 1; i >= 0; i--) {
                SyncedEffect effect = list.get(i);
                if (effect.remainingTicks > 0) {
                    effect.remainingTicks--;
                }
            }
        }
    }

    public static boolean isEffectBossBar(Component title) {
        return title != null && EffectStatusLayout.BOSSBAR_MARKER.equals(title.getStyle().getInsertion());
    }

    public static Collection<LerpingBossEvent> filterOrdinaryBossBars(Collection<LerpingBossEvent> events) {
        if (events.isEmpty()) {
            return events;
        }
        if (FALLBACK_PARSED.size() > 128) {
            FALLBACK_PARSED.clear();
        }
        ArrayList<LerpingBossEvent> ordinary = null;
        int index = 0;
        for (LerpingBossEvent event : events) {
            if (isEffectBossBar(event.getName())) {
                if (ordinary == null) {
                    ordinary = new ArrayList<>(events.size());
                    int prior = 0;
                    for (LerpingBossEvent before : events) {
                        if (prior++ == index) {
                            break;
                        }
                        ordinary.add(before);
                    }
                }
            } else if (ordinary != null) {
                ordinary.add(event);
            }
            index++;
        }
        return ordinary == null ? events : ordinary;
    }

    public static List<SyncedEffect> activeEffects(Collection<LerpingBossEvent> bossEvents) {
        return activeRows(bossEvents).all();
    }

    public static EffectRows activeRows(Collection<LerpingBossEvent> bossEvents) {
        Minecraft mc = Minecraft.getInstance();
        boolean hasSources = !SOURCES.isEmpty() && mc.getConnection() != null && owner.get() == mc.getConnection();
        boolean hasFallbackBar = false;
        if (bossEvents != null && !bossEvents.isEmpty()) {
            for (LerpingBossEvent event : bossEvents) {
                if (isEffectBossBar(event.getName())) {
                    hasFallbackBar = true;
                    break;
                }
            }
        }
        if (!hasSources && !hasFallbackBar) {
            return EffectRows.EMPTY;
        }
        if (hasSources && !hasFallbackBar) {
            ensureSourcesCache();
            return cachedSourcesAll.isEmpty()
                    ? EffectRows.EMPTY
                    : new EffectRows(cachedSourcesAll, cachedSourcesRow1, cachedSourcesRow2);
        }

        // Slow path only when legacy fallback BossBars are present
        LinkedHashMap<String, SyncedEffect> merged = new LinkedHashMap<>();
        if (hasSources) {
            ensureSourcesCache();
            for (SyncedEffect effect : cachedSourcesAll) {
                if (merged.size() >= MAX_ENTRIES) {
                    break;
                }
                merged.put(effect.idString, effect);
            }
        }
        for (LerpingBossEvent event : bossEvents) {
            if (!isEffectBossBar(event.getName())) {
                continue;
            }
            List<FallbackEntry> parsed = FALLBACK_PARSED.computeIfAbsent(event.getName(), CustomEffectState::decodeFallbackBossBar);
            for (FallbackEntry entry : parsed) {
                if (merged.size() >= MAX_ENTRIES) {
                    break;
                }
                String key = entry.namespace() + ":" + entry.path();
                merged.putIfAbsent(key, new SyncedEffect(
                        entry.namespace(),
                        entry.path(),
                        entry.amplifier(),
                        entry.remainingTicks(),
                        EnhancedEffectNames.guessFallbackCategory(entry.path()),
                        -1,
                        "",
                        entry.icon(),
                        entry.timeText()
                ));
            }
        }
        if (merged.isEmpty()) {
            return EffectRows.EMPTY;
        }
        List<SyncedEffect> all = List.copyOf(merged.values());
        List<SyncedEffect> row1 = new ArrayList<>(all.size());
        List<SyncedEffect> row2 = new ArrayList<>(4);
        for (SyncedEffect effect : all) {
            if (effect.isBeneficialOrNeutral()) {
                row1.add(effect);
            } else {
                row2.add(effect);
            }
        }
        return new EffectRows(all, row1, row2);
    }

    private static void ensureSourcesCache() {
        if (!sourcesDirty) {
            return;
        }
        sourcesDirty = false;
        if (SOURCES.isEmpty()) {
            cachedSourcesAll = List.of();
            cachedSourcesRow1 = List.of();
            cachedSourcesRow2 = List.of();
            return;
        }
        LinkedHashMap<String, SyncedEffect> merged = new LinkedHashMap<>();
        for (List<SyncedEffect> list : SOURCES.values()) {
            for (SyncedEffect effect : list) {
                if (merged.size() >= MAX_ENTRIES) {
                    break;
                }
                merged.put(effect.idString, effect);
            }
        }
        if (merged.isEmpty()) {
            cachedSourcesAll = List.of();
            cachedSourcesRow1 = List.of();
            cachedSourcesRow2 = List.of();
            return;
        }
        List<SyncedEffect> all = List.copyOf(merged.values());
        List<SyncedEffect> r1 = new ArrayList<>(all.size());
        List<SyncedEffect> r2 = new ArrayList<>(4);
        for (SyncedEffect effect : all) {
            if (effect.isBeneficialOrNeutral()) {
                r1.add(effect);
            } else {
                r2.add(effect);
            }
        }
        cachedSourcesAll = all;
        cachedSourcesRow1 = List.copyOf(r1);
        cachedSourcesRow2 = List.copyOf(r2);
    }

    public static MutableComponent resolveDisplayName(SyncedEffect effect, Minecraft mc) {
        MutableComponent base = UnifiedEffectNames.resolve(
                effect.namespace, effect.path, effect.displayName, mc.getLanguageManager().getSelected());
        if (effect.amplifier > 0 && effect.amplifier <= 9) {
            base.append(" ").append(Component.translatable("enchantment.level." + (effect.amplifier + 1)));
        }
        return base;
    }

    private static List<FallbackEntry> decodeFallbackBossBar(Component title) {
        if (title.getContents() != PlainTextContents.EMPTY) {
            return List.of();
        }
        List<Component> parts = title.getSiblings();
        if (parts.size() < 2 || parts.size() > 23) {
            return List.of();
        }
        List<FallbackEntry> result = new ArrayList<>(6);
        int i = 0;
        while (i < parts.size()) {
            if (result.size() >= 6 || i + 1 >= parts.size()) {
                return List.of();
            }
            Component icon = parts.get(i++);
            if (!icon.getSiblings().isEmpty()) {
                return List.of();
            }
            Component time = parts.get(i++);
            if (!isDurationPart(time)) {
                if (i >= parts.size()) {
                    return List.of();
                }
                time = parts.get(i++);
                if (!isDurationPart(time)) {
                    return List.of();
                }
            }
            if (i < parts.size()) {
                if (!parts.get(i++).getString(4).equals("   ") || i >= parts.size()) {
                    return List.of();
                }
            }
            String plainText = ((PlainTextContents) time.getContents()).text();
            EffectStatusLayout.FallbackMarker marker = EffectStatusLayout.parseFallbackMarker(
                    icon.getStyle().getInsertion(), plainText);
            if (marker != null && isValidResourceSegment(marker.namespace(), false)
                    && isValidResourceSegment(marker.path(), true)) {
                result.add(new FallbackEntry(
                        marker.namespace(), marker.path(), marker.amplifier(),
                        marker.remainingTicks(), marker.timeText(), icon));
            }
        }
        return List.copyOf(result);
    }

    private static boolean isDurationPart(Component part) {
        return part.getSiblings().isEmpty()
                && part.getContents() instanceof PlainTextContents plain
                && plain.text().length() <= 24
                && plain.text().startsWith(" ");
    }

    private static boolean isValidResourceSegment(String value, boolean allowSlash) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')
                    || c == '_' || c == '-' || c == '.' || (allowSlash && c == '/');
            if (!ok) {
                return false;
            }
        }
        return true;
    }
}
