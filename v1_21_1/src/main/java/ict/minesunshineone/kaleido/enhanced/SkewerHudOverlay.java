package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.systems.RenderSystem;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.CustomData;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Demultiplexes Grilling's skewer eating bitmap-font frames without consuming normal action bars (MC 1.21.1). */
public final class SkewerHudOverlay {
    private static final String NS = "kaleidoscope_grilling";
    private static final ResourceLocation FONT = ResourceLocation.fromNamespaceAndPath(NS, "skewer_eating_hud");
    private static final ResourceLocation BASE = texture("skewer_eating_base");
    private static final ResourceLocation YELLOW = texture("skewer_eating_progress_yellow");
    private static final ResourceLocation GREEN = texture("skewer_eating_progress_green");
    private static final ResourceLocation ATLAS = texture("skewer_eating_icons");
    private static final int WIDTH = 102;
    private static final int HEIGHT = 5;
    private static final int ICON = 16;
    private static final int MINIMUM = 25;
    private static Display display;

    private record Glyph(char ch, Style style) { }
    private record Layer(int index, int argb) { }
    private record Display(WeakReference<LocalPlayer> owner, WeakReference<ClientPacketListener> connection,
                           CustomData stamp, String token, int tick, List<Layer> layers) { }

    private SkewerHudOverlay() { }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(NS, "textures/gui/" + name + ".png");
    }

    private static String token(CustomData data) {
        if (data == null) {
            return "";
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains("PublicBukkitValues", 10)) {
            return "";
        }
        return tag.getCompound("PublicBukkitValues").getString(NS + ":eating_token");
    }

    public static boolean receive(ClientPacketListener connection, Component text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != connection || !FONT.equals(text.getStyle().getFont())) {
            return false;
        }
        var glyphs = new ArrayList<Glyph>();
        boolean invalid = text.visit((style, content) -> {
            if (!FONT.equals(style.getFont()) || glyphs.size() + content.length() > 36) {
                return Optional.of(Boolean.TRUE);
            }
            for (int i = 0; i < content.length(); i++) {
                glyphs.add(new Glyph(content.charAt(i), style));
            }
            return Optional.empty();
        }, Style.EMPTY).isPresent();
        if (invalid) {
            return false;
        }
        int n = glyphs.size();
        if (n == 1 && glyphs.getFirst().ch == '\uf100') {
            display = null;
            return true;
        }
        if (n < 6 || n % 2 != 0 || glyphs.getFirst().ch != '\uf164' || !bar(glyphs.get(1).ch)
                || !space(glyphs.get(2).ch) || !space(glyphs.getLast().ch)) {
            return false;
        }
        var layers = new ArrayList<Layer>((n - 4) / 2);
        boolean pending = glyphs.get(1).ch < '\ue080';
        for (int i = 3; i < n - 1; i += 2) {
            var icon = glyphs.get(i);
            if (icon.ch < '\ue200' || icon.ch >= '\uf000' || !space(glyphs.get(i + 1).ch)) {
                return false;
            }
            int index = icon.ch - '\ue200';
            if (((index & 1) == 1) != pending) {
                return false;
            }
            int tint = icon.style.getColor() == null ? 0xffffff : icon.style.getColor().getValue();
            String metadata = icon.style.getInsertion();
            if (metadata != null && metadata.startsWith("ict_skewer:") && metadata.length() <= 17) {
                try {
                    tint = Integer.parseUnsignedInt(metadata.substring(11), 16) & 0xffffff;
                } catch (NumberFormatException malformed) {
                    return false;
                }
            } else if (pending && tint != 0xffffff) {
                tint = EnhancedMath.skewerUndim(tint);
            }
            layers.add(new Layer(index & ~1, 0xff000000 | tint));
        }
        var actor = mc.player;
        if (actor == null || !actor.isUsingItem()) {
            display = null;
            return true;
        }
        var stamp = actor.getUseItem().get(DataComponents.CUSTOM_DATA);
        var previous = display;
        String marker = previous != null && previous.owner.get() == actor && stamp == previous.stamp ? previous.token : token(stamp);
        if (marker.length() != 36) {
            display = null;
            return true;
        }
        display = new Display(new WeakReference<>(actor), new WeakReference<>(connection), stamp, marker, actor.tickCount, List.copyOf(layers));
        return true;
    }

    private static boolean bar(char ch) {
        return ch >= '\ue000' && ch <= '\ue066' || ch >= '\ue080' && ch <= '\ue0e6';
    }

    private static boolean space(char ch) {
        return ch >= '\uf000' && ch <= '\uf200';
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Display current = display;
        if (current == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || current.owner.get() != player || current.connection.get() != mc.getConnection()
                || !player.isUsingItem() || player.tickCount - current.tick > 10) {
            display = null;
            return;
        }
        var item = player.getUseItem();
        var stamp = item.get(DataComponents.CUSTOM_DATA);
        if (stamp != current.stamp && !current.token.equals(token(stamp))) {
            display = null;
            return;
        }
        int duration = item.getUseDuration(player);
        if (duration <= 0) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(true);
        float elapsed = Math.max(0.0f, player.getTicksUsingItem() + partial);
        boolean ready = elapsed >= MINIMUM;
        int fill = Math.clamp(Math.round(WIDTH * elapsed / duration), 0, WIDTH);
        int x = graphics.guiWidth() / 2 + 50 - WIDTH / 2;
        int y = graphics.guiHeight() - 54;
        int iconX = x + Math.round(WIDTH * MINIMUM / (float) duration) - ICON / 2;
        int iconY = y - (ICON - HEIGHT) / 2;

        RenderSystem.enableBlend();
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        graphics.blit(BASE, x, y, 0.0f, 0.0f, WIDTH, HEIGHT, WIDTH, HEIGHT);
        if (fill > 0) {
            graphics.blit(ready ? GREEN : YELLOW, x, y, 0.0f, 0.0f, fill, HEIGHT, WIDTH, HEIGHT);
        }

        HudTextures.Dimensions dims = HudTextures.dimensions(mc, ATLAS);
        if (dims == null || dims.width() != 16 * ICON || dims.height() % ICON != 0) {
            return;
        }
        int atlasWidth = dims.width();
        int atlasHeight = dims.height();
        for (Layer layer : current.layers) {
            int cell = layer.index + (ready ? 0 : 1);
            int v = (cell / 16) * ICON;
            if (v >= atlasHeight) {
                continue;
            }
            int tint = ready ? layer.argb : EnhancedMath.skewerDim(layer.argb);
            float r = ((tint >> 16) & 0xFF) / 255.0f;
            float g = ((tint >> 8) & 0xFF) / 255.0f;
            float b = (tint & 0xFF) / 255.0f;
            graphics.setColor(r, g, b, 1.0f);
            graphics.blit(ATLAS, iconX, iconY, (cell % 16) * ICON, v, ICON, ICON, atlasWidth, atlasHeight);
        }
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
