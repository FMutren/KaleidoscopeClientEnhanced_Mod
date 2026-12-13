package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedConfigData;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Screenshot-style Look-At Block HUD Card (ict_kaleidoscope:block_hud/v1):
 * - Right of crosshair (w/2 + 16), vertically centered, clamped inside screen bounds, smooth fade-in.
 * - Dark translucent card (0xD81A1A1E), crisp 1px outer border (0x9032323A), signature top accent bar (default gold 0xFFD4A75A).
 * - Renders real 16x16 ItemStacks (with DataComponents.ITEM_MODEL + CustomModelData fallback),
 *   sprite items (Tavern Shaker colored rhombus), 4-column compact grid mode, progress/capacity bars, colored info lines,
 *   AND optional centered bottomCounter above hotbar (e.g. "129 / 256").
 */
public final class BlockHudOverlay {
    private static final int CARD_BG = 0xD81A1A1E;
    private static final int CARD_BORDER = 0x9032323A;
    private static final int DIVIDER_COLOR = 0x55484852;
    private static final int BAR_BG = 0xCC0E0E12;
    private static final int BAR_BORDER = 0x80383844;
    private static final int TITLE_COLOR = 0xFFF5F5F7;
    private static final int SUBTITLE_COLOR = 0xFFB8B8C4;
    private static final int ITEM_NAME_COLOR = 0xFFECECF0;
    private static final int ITEM_COUNT_COLOR = 0xFFD4A75A;
    private static final int BOTTOM_COUNTER_COLOR = 0xFFF5F5F7;

    private static final int PAD_X = 9;
    private static final int PAD_Y = 7;
    private static final int MIN_CARD_WIDTH = 128;
    private static final int MAX_CARD_WIDTH = 228;
    private static final int ROW_HEIGHT = 18;
    private static final int GRID_CELL = 20;
    private static final int GRID_COLS = 4;

    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    // New servers renew unchanged cards every 40 ticks. Legacy servers only send diffs.
    private static final long LEASE_NANOS = 6_000_000_000L;
    private static long receivedAt;
    private static byte[] lastPayload;
    private static PreparedCard currentCard;
    private static float fadeAlpha = 0.0f;
    private static long lastRenderNanos = 0L;

    private record PreparedItem(
            ItemStack stack,
            ResourceLocation spriteTexture,
            int tintColor,
            boolean compactGrid,
            int count,
            Component label
    ) { }

    private record PreparedBar(Component label, float progress, int fillColor, Component valueText) { }

    private record PreparedLine(Component text, int color) { }

    private record PreparedCard(
            Component title,
            int accentColor,
            Component subtitle,
            Component bottomCounter,
            List<PreparedItem> items,
            List<PreparedBar> bars,
            List<PreparedLine> lines
    ) { }

    private BlockHudOverlay() { }

    public static void receive(ClientPacketListener listener, byte[] data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != listener || !EnhancedHandshake.isConnected(listener)) return;
        if (data == null || data.length == 0 || !EnhancedConfig.get().blockHudEnabled) {
            clear(listener);
            return;
        }
        long now = System.nanoTime();
        if (owner.get() == listener && Arrays.equals(lastPayload, data)) {
            receivedAt = now;
            return;
        }
        EnhancedWire.BlockHudPacket packet = EnhancedWire.BlockHudPacket.decode(data);
        if (packet == null) {
            clear(listener);
            return;
        }
        boolean wasEmpty = currentCard == null || owner.get() != listener;
        currentCard = prepare(packet);
        if (owner.get() != listener) owner = new WeakReference<>(listener);
        lastPayload = data;
        receivedAt = now;
        if (wasEmpty) {
            fadeAlpha = 0.0f;
            lastRenderNanos = now;
        }
    }

    static void expire(ClientPacketListener listener) {
        if (currentCard != null && System.nanoTime() - receivedAt >= LEASE_NANOS) clear(listener);
    }

    public static void clear(ClientPacketListener listener) {
        if (listener == null || owner.get() == listener) {
            currentCard = null;
            lastPayload = null;
            lastRenderNanos = 0;
            fadeAlpha = 0.0f;
            owner.clear();
        }
    }

    private static PreparedCard prepare(EnhancedWire.BlockHudPacket packet) {
        Component title = HudTextResolver.resolve(packet.title());
        int accent = packet.accentColor() == 0 ? 0xFFD4A75A : (0xFF000000 | (packet.accentColor() & 0x00FFFFFF));
        Component subtitle = packet.subtitle().isEmpty() ? null : HudTextResolver.resolve(packet.subtitle());
        Component bottomCounter = packet.bottomCounter().isEmpty() ? null : HudTextResolver.resolve(packet.bottomCounter());

        List<PreparedItem> items = new ArrayList<>(packet.items().size());
        for (EnhancedWire.BlockHudItem raw : packet.items()) {
            if (raw.isSpriteMode()) {
                ResourceLocation spriteTex = resolveSpriteTexture(raw.itemModelId());
                Component label = raw.label().isEmpty() ? Component.empty() : HudTextResolver.resolve(raw.label());
                items.add(new PreparedItem(ItemStack.EMPTY, spriteTex, raw.tintColor(), raw.compactGrid(), raw.count(), label));
            } else {
                ItemStack stack = buildItemStack(raw);
                Component label;
                if (!raw.label().isEmpty()) {
                    label = HudTextResolver.resolve(raw.label());
                } else if (!raw.compactGrid()) {
                    label = stack.getHoverName();
                } else {
                    label = Component.empty();
                }
                items.add(new PreparedItem(stack, null, raw.tintColor(), raw.compactGrid(), raw.count(), label));
            }
        }

        List<PreparedBar> bars = new ArrayList<>(packet.bars().size());
        for (EnhancedWire.BlockHudBar raw : packet.bars()) {
            bars.add(new PreparedBar(
                    HudTextResolver.resolve(raw.label()),
                    Mth.clamp(raw.progress(), 0.0f, 1.0f),
                    raw.fillColor() == 0 ? accent : (0xFF000000 | (raw.fillColor() & 0x00FFFFFF)),
                    raw.valueText().isEmpty() ? Component.empty() : HudTextResolver.resolve(raw.valueText())
            ));
        }

        List<PreparedLine> lines = new ArrayList<>(packet.lines().size());
        for (EnhancedWire.BlockHudLine raw : packet.lines()) {
            int color = raw.color() == 0 ? 0xFFE0E0E0 : (0xFF000000 | (raw.color() & 0x00FFFFFF));
            lines.add(new PreparedLine(HudTextResolver.resolve(raw.text()), color));
        }

        return new PreparedCard(title, accent, subtitle, bottomCounter, List.copyOf(items), List.copyOf(bars), List.copyOf(lines));
    }

    private static ResourceLocation resolveSpriteTexture(String spriteId) {
        ResourceLocation parsed = ResourceLocation.tryParse(spriteId);
        if (parsed == null) {
            return null;
        }
        String path = parsed.getPath();
        if (!path.startsWith("textures/")) {
            path = "textures/" + path;
        }
        if (!path.endsWith(".png")) {
            path = path + ".png";
        }
        return ResourceLocation.fromNamespaceAndPath(parsed.getNamespace(), path);
    }

    private static ItemStack buildItemStack(EnhancedWire.BlockHudItem raw) {
        Item item = Items.PAPER;
        if (raw.baseItemId() != null && !raw.baseItemId().isEmpty()) {
            ResourceLocation itemId = ResourceLocation.tryParse(raw.baseItemId());
            if (itemId != null && BuiltInRegistries.ITEM.containsKey(itemId)) {
                item = BuiltInRegistries.ITEM.getValue(itemId);
            }
        }
        ItemStack stack = new ItemStack(item, 1);
        if (raw.itemModelId() != null && !raw.itemModelId().isEmpty()) {
            ResourceLocation modelId = ResourceLocation.tryParse(raw.itemModelId());
            if (modelId != null) {
                stack.set(DataComponents.ITEM_MODEL, modelId);
            }
        } else if (raw.customModelData() != 0) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
                    List.of((float) raw.customModelData()), List.of(), List.of(), List.of()));
        }
        if (raw.glint()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, Boolean.TRUE);
        }
        if (raw.tintColor() != -1) {
            int rgb = raw.tintColor() & 0x00FFFFFF;
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb));
            if (item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION || item == Items.TIPPED_ARROW) {
                stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(rgb), List.of(), Optional.empty()));
            }
        }
        return stack;
    }

    public static void render(GuiGraphics graphics) {
        EnhancedConfigData config = EnhancedConfig.get();
        if (!config.blockHudEnabled) {
            return;
        }
        PreparedCard card = currentCard;
        if (card == null) {
            fadeAlpha = 0.0f;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() != owner.get() || mc.screen != null) {
            return;
        }

        // Smooth 140ms fade-in
        long now = System.nanoTime();
        float dt = lastRenderNanos == 0L ? 0.016f : Math.clamp((now - lastRenderNanos) / 1_000_000_000.0f, 0.0f, 0.1f);
        lastRenderNanos = now;
        fadeAlpha = Math.min(1.0f, fadeAlpha + dt * 7.5f);
        float alpha = fadeAlpha * fadeAlpha * (3.0f - 2.0f * fadeAlpha);
        if (alpha <= 0.02f) {
            return;
        }

        Font font = mc.font;
        int screenW = graphics.guiWidth();
        int screenH = graphics.guiHeight();

        // Measure card dimensions
        int contentWidth = font.width(card.title());
        if (card.subtitle() != null) {
            contentWidth = Math.max(contentWidth, font.width(card.title()) + 8 + font.width(card.subtitle()));
        }

        // Measure item rows & compact grids
        int bodyHeight = 0;
        int idx = 0;
        while (idx < card.items().size()) {
            if (card.items().get(idx).compactGrid()) {
                int start = idx;
                while (idx < card.items().size() && card.items().get(idx).compactGrid()) {
                    idx++;
                }
                int count = idx - start;
                int cols = Math.min(count, GRID_COLS);
                int rows = (count + GRID_COLS - 1) / GRID_COLS;
                contentWidth = Math.max(contentWidth, cols * GRID_CELL - 2);
                bodyHeight += rows * GRID_CELL + 2;
            } else {
                PreparedItem item = card.items().get(idx++);
                int rowW = 20 + font.width(item.label());
                if (item.count() > 0) {
                    rowW += 10 + font.width("×" + item.count());
                }
                contentWidth = Math.max(contentWidth, rowW);
                bodyHeight += ROW_HEIGHT + 2;
            }
        }

        for (PreparedBar bar : card.bars()) {
            int headerW = font.width(bar.label()) + (bar.valueText().getString().isEmpty() ? 0 : 10 + font.width(bar.valueText()));
            contentWidth = Math.max(contentWidth, Math.max(headerW, 110));
            bodyHeight += 18;
        }

        for (PreparedLine line : card.lines()) {
            contentWidth = Math.max(contentWidth, font.width(line.text()));
            bodyHeight += 11;
        }

        int cardW = Mth.clamp(contentWidth + PAD_X * 2, MIN_CARD_WIDTH, MAX_CARD_WIDTH);
        int headerHeight = 14;
        boolean hasBody = bodyHeight > 0;
        int cardH = PAD_Y + headerHeight + (hasBody ? 6 + bodyHeight : 0) + PAD_Y - 1;

        // Anchor right of crosshair, vertically centered, safely clamped inside screen bounds
        int cardX = Math.min(screenW / 2 + 16, screenW - cardW - 8);
        cardX = Math.max(8, cardX);
        int cardY = Mth.clamp((screenH - cardH) / 2, 8, Math.max(8, screenH - cardH - 8));

        graphics.nextStratum();

        // Subtle drop shadow
        graphics.fill(cardX + 2, cardY + 2, cardX + cardW + 2, cardY + cardH + 2, scaleAlpha(0x45000000, alpha));
        // Card body
        graphics.fill(cardX, cardY, cardX + cardW, cardY + cardH, scaleAlpha(CARD_BG, alpha));
        // Crisp 1px outer frame
        drawOutline(graphics, cardX, cardY, cardW, cardH, scaleAlpha(CARD_BORDER, alpha));
        // Signature 2px top accent bar (warm gold for 厨架, or block's accentColor)
        graphics.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 3, scaleAlpha(card.accentColor(), alpha));

        int curY = cardY + PAD_Y;
        int innerX = cardX + PAD_X;
        int innerRight = cardX + cardW - PAD_X;

        // Title header (+ optional right-aligned subtitle badge)
        graphics.drawString(font, card.title(), innerX, curY, scaleAlpha(TITLE_COLOR, alpha));
        if (card.subtitle() != null) {
            int subW = font.width(card.subtitle());
            graphics.drawString(font, card.subtitle(), innerRight - subW, curY, scaleAlpha(SUBTITLE_COLOR, alpha));
        }
        curY += headerHeight;

        if (hasBody) {
            // Subtle accent-tinted divider line below header
            graphics.fill(innerX, curY, innerRight, curY + 1, scaleAlpha(DIVIDER_COLOR, alpha));
            curY += 5;

            // Render items (list rows vs compact 4-col grid)
            idx = 0;
            while (idx < card.items().size()) {
                if (card.items().get(idx).compactGrid()) {
                    int start = idx;
                    while (idx < card.items().size() && card.items().get(idx).compactGrid()) {
                        idx++;
                    }
                    int count = idx - start;
                    for (int k = 0; k < count; k++) {
                        int col = k % GRID_COLS;
                        int row = k / GRID_COLS;
                        int cellX = innerX + col * GRID_CELL;
                        int cellY = curY + row * GRID_CELL;
                        renderItemIcon(graphics, font, card.items().get(start + k), cellX, cellY, true, alpha);
                    }
                    int rows = (count + GRID_COLS - 1) / GRID_COLS;
                    curY += rows * GRID_CELL + 2;
                } else {
                    PreparedItem item = card.items().get(idx++);
                    renderItemIcon(graphics, font, item, innerX, curY, false, alpha);
                    int textY = curY + 4;
                    String countStr = item.count() > 0 ? "×" + item.count() : "";
                    int countW = countStr.isEmpty() ? 0 : font.width(countStr);
                    int maxNameW = Math.max(24, (innerRight - (innerX + 20)) - (countW > 0 ? countW + 6 : 0));
                    String nameRaw = item.label().getString();
                    String trimmedName = font.plainSubstrByWidth(nameRaw, maxNameW);
                    if (trimmedName.length() < nameRaw.length() && maxNameW > 12) {
                        trimmedName = font.plainSubstrByWidth(nameRaw, maxNameW - 6) + "…";
                    }
                    graphics.drawString(font, trimmedName, innerX + 20, textY, scaleAlpha(ITEM_NAME_COLOR, alpha));
                    if (!countStr.isEmpty()) {
                        graphics.drawString(font, countStr, innerRight - countW, textY, scaleAlpha(ITEM_COUNT_COLOR, alpha));
                    }
                    curY += ROW_HEIGHT + 2;
                }
            }

            // Render progress/capacity bars
            int barW = innerRight - innerX;
            for (PreparedBar bar : card.bars()) {
                graphics.drawString(font, bar.label(), innerX, curY, scaleAlpha(ITEM_NAME_COLOR, alpha));
                if (!bar.valueText().getString().isEmpty()) {
                    int valW = font.width(bar.valueText());
                    graphics.drawString(font, bar.valueText(), innerRight - valW, curY, scaleAlpha(SUBTITLE_COLOR, alpha));
                }
                int barY = curY + 10;
                graphics.fill(innerX, barY, innerX + barW, barY + 5, scaleAlpha(BAR_BG, alpha));
                drawOutline(graphics, innerX, barY, barW, 5, scaleAlpha(BAR_BORDER, alpha));
                int fillW = Math.round((barW - 2) * bar.progress());
                if (fillW > 0) {
                    graphics.fill(innerX + 1, barY + 1, innerX + 1 + fillW, barY + 4, scaleAlpha(bar.fillColor(), alpha));
                }
                curY += 18;
            }

            // Render colored info lines
            for (PreparedLine line : card.lines()) {
                graphics.drawString(font, line.text(), innerX, curY, scaleAlpha(line.color(), alpha));
                curY += 11;
            }
        }

        // Optional centered bottomCounter above hotbar (e.g. "129 / 256", matching screenshot)
        if (config.blockHudBottomCounter && card.bottomCounter() != null) {
            int counterW = font.width(card.bottomCounter());
            int counterX = (screenW - counterW) / 2;
            int counterY = screenH - 52;
            graphics.fill(counterX - 6, counterY - 3, counterX + counterW + 6, counterY + 11, scaleAlpha(0xB8141418, alpha));
            drawOutline(graphics, counterX - 6, counterY - 3, counterW + 12, 14, scaleAlpha(0x703A3A44, alpha));
            graphics.drawString(font, card.bottomCounter(), counterX, counterY, scaleAlpha(BOTTOM_COUNTER_COLOR, alpha));
        }
    }

    private static void drawOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    private static void renderItemIcon(GuiGraphics graphics, Font font, PreparedItem item,
                                       int x, int y, boolean drawGridCount, float alpha) {
        if (item.spriteTexture() != null) {
            int tint = item.tintColor() != -1 ? (0xFF000000 | (item.tintColor() & 0x00FFFFFF)) : 0xFFFFFFFF;
            graphics.blit(RenderPipelines.GUI_TEXTURED, item.spriteTexture(), x, y, 0.0f, 0.0f, 16, 16, 16, 16, scaleAlpha(tint, alpha));
            if (drawGridCount && item.count() > 1) {
                String c = String.valueOf(item.count());
                graphics.drawString(font, c, x + 17 - font.width(c), y + 9, scaleAlpha(0xFFFFFFFF, alpha));
            }
            return;
        }
        if (!item.stack().isEmpty()) {
            graphics.renderFakeItem(item.stack(), x, y);
            if (drawGridCount && item.count() > 1) {
                graphics.renderItemDecorations(font, item.stack(), x, y, String.valueOf(item.count()));
            }
        }
    }

    private static int scaleAlpha(int argb, float factor) {
        return EnhancedMath.scaleArgbAlpha(argb, factor);
    }
}
