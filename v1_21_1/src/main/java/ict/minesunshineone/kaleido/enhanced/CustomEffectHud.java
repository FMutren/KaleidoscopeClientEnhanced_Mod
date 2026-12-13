package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.systems.RenderSystem;
import ict.minesunshineone.kaleido.enhanced.wire.EffectStatusLayout;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedEffectNames;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.effect.MobEffectInstance;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Unified custom MobEffect HUD & Inventory engine for MC 1.21.1:
 * 1) Suppresses ict_kaleidoscope:effect_hud/v1 BossBars from BossHealthOverlay.
 * 2) Consumes tick-accurate effect_sync/v1 per sourceKey (with automatic BossBar fallback).
 * 3) Renders authentic vanilla 24x24 top-right MobEffect boxes + 18x18 mob_effect icons right after vanilla effects.
 * 4) Feeds ALL 58 public+private effects (including smc:elbow_strike & smc:ohh_ye_ye) into EffectRenderingInventoryScreen.
 */
public final class CustomEffectHud {
    private static final ResourceLocation EFFECT_BG_SPRITE = ResourceLocation.withDefaultNamespace("hud/effect_background");
    private static final int MAX_ENTRIES = 72;

    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    private static final LinkedHashMap<String, List<SyncedEffect>> SOURCES = new LinkedHashMap<>();
    private static final IdentityHashMap<Component, List<FallbackEntry>> FALLBACK_PARSED = new IdentityHashMap<>();

    public static final class SyncedEffect {
        public final ResourceLocation id;
        public final int amplifier;
        public int remainingTicks;
        public final int category;
        public final int rgbColor;
        public final String displayName;
        public final Component fallbackIcon;
        public final String fallbackTime;

        SyncedEffect(ResourceLocation id, int amplifier, int remainingTicks, int category, int rgbColor,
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

    private record FallbackEntry(ResourceLocation id, int amplifier, int remainingTicks, String timeText, Component icon) { }

    private CustomEffectHud() { }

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
            ResourceLocation id = ResourceLocation.tryParse(entry.effectId());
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
        Minecraft mc = Minecraft.getInstance();
        LinkedHashMap<ResourceLocation, SyncedEffect> merged = new LinkedHashMap<>();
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
                            EnhancedEffectNames.guessFallbackCategory(entry.id().getPath()),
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
            if (marker != null) {
                ResourceLocation id = ResourceLocation.tryBuild(marker.namespace(), marker.path());
                if (id != null) {
                    result.add(new FallbackEntry(id, marker.amplifier(), marker.remainingTicks(), marker.timeText(), icon));
                }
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

    // -------------------------------------------------------------------------
    // Vanilla Top-Right MobEffect HUD Rendering (MC 1.21.1 exact layout)
    // -------------------------------------------------------------------------
    public static void renderTopRightHud(GuiGraphics graphics, Minecraft mc, Collection<LerpingBossEvent> bossEvents) {
        if (!EnhancedConfig.get().vanillaTopRightEffectHud || mc.player == null) {
            return;
        }
        if (mc.screen instanceof EffectRenderingInventoryScreen<?> screen && screen.canSeeEffects()) {
            return;
        }
        List<SyncedEffect> custom = activeEffects(bossEvents);
        if (custom.isEmpty()) {
            return;
        }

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

    private static void renderHudRow(GuiGraphics graphics, Minecraft mc, List<SyncedEffect> effects,
                                     int vanillaCount, int screenW, int rowY) {
        if (effects.isEmpty()) {
            return;
        }
        int step = EffectStatusLayout.rowStep(vanillaCount + effects.size(), screenW);
        for (int i = 0; i < effects.size(); i++) {
            SyncedEffect effect = effects.get(i);
            int slotIndex = vanillaCount + i + 1;
            int x = EffectStatusLayout.slotX(screenW, slotIndex, step);
            if (x < 1) {
                break;
            }
            RenderSystem.enableBlend();
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            graphics.blitSprite(EFFECT_BG_SPRITE, x, rowY, 24, 24);
            float alpha = EffectStatusLayout.computeBlinkAlpha(effect.remainingTicks);
            drawEffectIcon(graphics, mc, mc.font, effect, x + 3, rowY + 3, alpha);
        }
    }

    public static void drawEffectIcon(GuiGraphics graphics, Minecraft mc, Font font,
                                      SyncedEffect effect, int x, int y, float alpha) {
        ResourceLocation texture = HudTextures.effect(mc, effect.id);
        if (texture != null) {
            RenderSystem.enableBlend();
            graphics.setColor(1.0f, 1.0f, 1.0f, alpha);
            graphics.blit(texture, x, y, 0.0f, 0.0f, 18, 18, 18, 18);
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            return;
        }
        if (effect.fallbackIcon != null) {
            ResourceLocation glyphFont = effect.fallbackIcon.getStyle().getFont();
            if (glyphFont != null && !glyphFont.equals(Style.DEFAULT_FONT)) {
                int argb = FastColor.ARGB32.color(Math.clamp(Math.round(alpha * 255.0f), 0, 255), 255, 255, 255);
                graphics.drawString(font, effect.fallbackIcon, x + 3, y + 4, argb);
                return;
            }
        }
        int rgb = effect.rgbColor >= 0 ? effect.rgbColor : 0xD4A75A;
        int a = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        int fill = FastColor.ARGB32.color(a, (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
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
