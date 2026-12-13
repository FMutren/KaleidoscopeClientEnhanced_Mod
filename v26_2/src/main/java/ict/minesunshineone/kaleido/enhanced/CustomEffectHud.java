package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EffectStatusLayout;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedEffectNames;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unified custom MobEffect HUD & Inventory engine:
 * 1) Always suppresses ict_kaleidoscope:effect_hud/v1 BossBars from BossHealthOverlay.
 * 2) Consumes tick-accurate effect_sync/v1 per sourceKey (with automatic BossBar fallback for unupgraded servers).
 * 3) Renders authentic vanilla 24x24 top-right MobEffect boxes + 18x18 mob_effect icons right after vanilla effects
 *    with exact vanilla row split (beneficial/neutral row 1, harmful row 2) and <=10s blinking alpha curve.
 * 4) Feeds ALL 58 public+private effects (including smc:elbow_strike & smc:ohh_ye_ye) into EffectsInInventory.
 */
public final class CustomEffectHud {
    private static final String BOSSBAR_MARKER = "ict_kaleidoscope:effect_hud/v1";
    private static final String EFFECT_MARKER = "ict_kaleidoscope:status_effect/v1/";
    private static final Identifier EFFECT_BG_SPRITE = Identifier.withDefaultNamespace("hud/effect_background");
    private static final int MAX_ENTRIES = 72;

    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    private static final LinkedHashMap<String, List<SyncedEffect>> SOURCES = new LinkedHashMap<>();
    private static final IdentityHashMap<Component, List<FallbackEntry>> FALLBACK_PARSED = new IdentityHashMap<>();

    public static final class SyncedEffect {
        public final Identifier id;
        public final int amplifier;
        public int remainingTicks;
        public final int category;
        public final int rgbColor;
        public final String displayName;
        public final Component fallbackIcon;
        public final String fallbackTime;

        SyncedEffect(Identifier id, int amplifier, int remainingTicks, int category, int rgbColor,
                     String displayName, Component fallbackIcon, String fallbackTime) {
            this.id = id;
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

    private record FallbackEntry(Identifier id, int amplifier, int remainingTicks, String timeText, Component icon) { }

    private CustomEffectHud() { }

    // -------------------------------------------------------------------------
    // Network reception & client tick
    // -------------------------------------------------------------------------
    public static void receiveSync(ClientPacketListener listener, byte[] data) {
        Minecraft mc = Minecraft.getInstance();
        if (data == null || mc.getConnection() != listener) {
            return;
        }
        if (owner.get() != listener) {
            SOURCES.clear();
            owner = new WeakReference<>(listener);
        }
        if (data.length == 0) {
            SOURCES.clear();
            return;
        }
        EnhancedWire.EffectSyncPacket packet = EnhancedWire.EffectSyncPacket.decode(data);
        if (packet == null) {
            return;
        }
        if (packet.entries().isEmpty()) {
            SOURCES.remove(packet.sourceKey());
            return;
        }
        List<SyncedEffect> list = new ArrayList<>(packet.entries().size());
        for (EnhancedWire.EffectEntry entry : packet.entries()) {
            Identifier id = Identifier.tryParse(entry.effectId());
            if (id == null) {
                continue;
            }
            list.add(new SyncedEffect(
                    id,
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
    }

    public static void clear(ClientPacketListener listener) {
        if (listener == null || owner.get() == listener) {
            SOURCES.clear();
            FALLBACK_PARSED.clear();
            owner.clear();
        }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || owner.get() != mc.getConnection()) {
            if (!SOURCES.isEmpty()) {
                SOURCES.clear();
            }
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        var it = SOURCES.values().iterator();
        while (it.hasNext()) {
            List<SyncedEffect> list = it.next();
            for (int i = list.size() - 1; i >= 0; i--) {
                SyncedEffect effect = list.get(i);
                if (effect.remainingTicks > 0) {
                    effect.remainingTicks--;
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // BossBar suppression & fallback decoding
    // -------------------------------------------------------------------------
    public static boolean isEffectBossBar(Component title) {
        return title != null && BOSSBAR_MARKER.equals(title.getStyle().getInsertion());
    }

    public static Collection<LerpingBossEvent> filterOrdinaryBossBars(Collection<LerpingBossEvent> events) {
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

    /** Returns merged active custom effects (authoritative effect_sync/v1 + fallback BossBar entries if any). */
    public static List<SyncedEffect> activeEffects(Collection<LerpingBossEvent> bossEvents) {
        Minecraft mc = Minecraft.getInstance();
        LinkedHashMap<Identifier, SyncedEffect> merged = new LinkedHashMap<>();
        if (mc.getConnection() != null && owner.get() == mc.getConnection()) {
            for (List<SyncedEffect> list : SOURCES.values()) {
                for (SyncedEffect effect : list) {
                    if (merged.size() >= MAX_ENTRIES) {
                        break;
                    }
                    merged.put(effect.id, effect);
                }
            }
        }
        if (bossEvents != null && !bossEvents.isEmpty()) {
            for (LerpingBossEvent event : bossEvents) {
                if (!isEffectBossBar(event.getName())) {
                    continue;
                }
                List<FallbackEntry> parsed = FALLBACK_PARSED.computeIfAbsent(event.getName(), CustomEffectHud::decodeFallbackBossBar);
                for (FallbackEntry entry : parsed) {
                    if (merged.size() >= MAX_ENTRIES) {
                        break;
                    }
                    merged.putIfAbsent(entry.id(), new SyncedEffect(
                            entry.id(),
                            entry.amplifier(),
                            entry.remainingTicks(),
                            guessFallbackCategory(entry.id()),
                            -1,
                            "",
                            entry.icon(),
                            entry.timeText()
                    ));
                }
            }
        }
        return merged.isEmpty() ? List.of() : List.copyOf(merged.values());
    }

    private static int guessFallbackCategory(Identifier id) {
        return EnhancedEffectNames.guessFallbackCategory(id.getPath());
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
            FallbackEntry decoded = decodeFallbackEntry(icon, plainText);
            if (decoded != null) {
                result.add(decoded);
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

    private static FallbackEntry decodeFallbackEntry(Component icon, String durationLabel) {
        String marker = icon.getStyle().getInsertion();
        if (marker == null || marker.length() > 170 || !marker.startsWith(EFFECT_MARKER)) {
            return null;
        }
        int split = marker.lastIndexOf('/');
        if (split <= EFFECT_MARKER.length() || split == marker.length() - 1) {
            return null;
        }
        String idText = marker.substring(EFFECT_MARKER.length(), split);
        if (idText.indexOf(':') < 1) {
            return null;
        }
        Identifier id = Identifier.tryParse(idText);
        if (id == null) {
            return null;
        }
        String ns = id.getNamespace();
        if (!(ns.startsWith("kaleidoscope_") || ns.equals("kaleidoscopecookery") || ns.equals("smc"))) {
            return null;
        }
        int amp;
        try {
            amp = Integer.parseInt(marker.substring(split + 1));
        } catch (NumberFormatException ignored) {
            return null;
        }
        if (amp < 0 || amp > 255) {
            return null;
        }
        String prefix = amp == 0 ? " " : " " + (amp + 1) + " ";
        if (!durationLabel.startsWith(prefix) || durationLabel.length() == prefix.length()) {
            return null;
        }
        String timeStr = durationLabel.substring(prefix.length());
        int parsedTicks = parseDurationTicks(timeStr);
        return new FallbackEntry(id, amp, parsedTicks, timeStr, icon);
    }

    private static int parseDurationTicks(String timeStr) {
        try {
            String[] parts = timeStr.split(":");
            if (parts.length == 2) {
                return (Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1])) * 20;
            }
            if (parts.length == 3) {
                return (Integer.parseInt(parts[0]) * 3600 + Integer.parseInt(parts[1]) * 60 + Integer.parseInt(parts[2])) * 20;
            }
        } catch (NumberFormatException ignored) {
        }
        return -1;
    }

    // -------------------------------------------------------------------------
    // Vanilla Top-Right MobEffect HUD Rendering (MC 26.3 exact layout)
    // -------------------------------------------------------------------------
    public static void extractTopRightHud(GuiGraphicsExtractor graphics, Minecraft mc, Collection<LerpingBossEvent> bossEvents) {
        if (!EnhancedConfig.get().vanillaTopRightEffectHud) {
            return;
        }
        if (mc.player == null) {
            return;
        }
        if (mc.gui.screen() != null && mc.gui.screen().showsActiveEffects()) {
            return;
        }
        List<SyncedEffect> custom = activeEffects(bossEvents);
        if (custom.isEmpty()) {
            return;
        }

        // Count vanilla visible effects per row so custom effects append seamlessly with ZERO overlap!
        int vanillaBeneficial = 0;
        int vanillaHarmful = 0;
        for (MobEffectInstance inst : mc.player.getActiveEffects()) {
            if (!inst.showIcon()) {
                continue;
            }
            if (inst.getEffect().value().isBeneficial()) {
                vanillaBeneficial++;
            } else {
                vanillaHarmful++;
            }
        }

        List<SyncedEffect> row1 = new ArrayList<>();
        List<SyncedEffect> row2 = new ArrayList<>();
        for (SyncedEffect effect : custom) {
            if (effect.isBeneficialOrNeutral()) {
                row1.add(effect);
            } else {
                row2.add(effect);
            }
        }

        int screenW = graphics.guiWidth();
        int baseY = mc.isDemo() ? 16 : 1;
        renderHudRow(graphics, mc, row1, vanillaBeneficial, screenW, baseY);
        renderHudRow(graphics, mc, row2, vanillaHarmful, screenW, baseY + 26);
    }

    private static void renderHudRow(GuiGraphicsExtractor graphics, Minecraft mc, List<SyncedEffect> effects,
                                     int vanillaCount, int screenW, int rowY) {
        if (effects.isEmpty()) {
            return;
        }
        int totalCount = vanillaCount + effects.size();
        // Vanilla uses 25px spacing; compress cleanly if row would crowd the left half of screen.
        int maxRowWidth = Math.max(25, screenW - 8);
        int step = 25;
        if (totalCount * 25 > maxRowWidth && totalCount > 1) {
            step = Math.max(12, (maxRowWidth - 24) / (totalCount - 1));
        }

        for (int i = 0; i < effects.size(); i++) {
            SyncedEffect effect = effects.get(i);
            int slotIndex = vanillaCount + i + 1;
            int x = screenW - (slotIndex == 1 ? 25 : 25 + (slotIndex - 1) * step);
            if (x < 1) {
                break;
            }
            // Vanilla 24x24 effect box background
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, EFFECT_BG_SPRITE, x, rowY, 24, 24);

            // Exact vanilla blinking alpha curve when remainingTicks <= 200 (<= 10s)
            float alpha = computeBlinkAlpha(effect.remainingTicks);
            int iconColor = ARGB.white(alpha);
            drawEffectIcon(graphics, mc, mc.font, effect, x + 3, rowY + 3, iconColor);
        }
    }

    public static float computeBlinkAlpha(int remainingTicks) {
        return EffectStatusLayout.computeBlinkAlpha(remainingTicks);
    }

    public static void drawEffectIcon(GuiGraphicsExtractor graphics, Minecraft mc, Font font,
                                      SyncedEffect effect, int x, int y, int tintArgb) {
        Identifier texture = HudTextures.effect(mc, effect.id);
        if (texture != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0f, 0.0f, 18, 18, 18, 18, tintArgb);
            return;
        }
        if (effect.fallbackIcon != null
                && effect.fallbackIcon.getStyle().getFont() instanceof net.minecraft.network.chat.FontDescription.Resource glyphFont
                && !glyphFont.id().equals(Identifier.withDefaultNamespace("default"))) {
            graphics.text(font, effect.fallbackIcon, x + 3, y + 4, tintArgb);
            return;
        }
        // Clean colored dot fallback if an instant effect has no mob_effect PNG
        int rgb = effect.rgbColor >= 0 ? effect.rgbColor : 0xD4A75A;
        int alpha = ARGB.alpha(tintArgb);
        int fill = ARGB.color(alpha, ARGB.red(rgb), ARGB.green(rgb), ARGB.blue(rgb));
        graphics.fill(x + 4, y + 4, x + 14, y + 14, fill);
    }

    public static MutableComponent resolveDisplayName(SyncedEffect effect, Minecraft mc) {
        MutableComponent base = UnifiedEffectNames.resolve(effect.id, effect.displayName, mc.getLanguageManager().getSelected());
        if (effect.amplifier > 0 && effect.amplifier <= 9) {
            base.append(" ").append(Component.translatable("enchantment.level." + (effect.amplifier + 1)));
        }
        return base;
    }
}
