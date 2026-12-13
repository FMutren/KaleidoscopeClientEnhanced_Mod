package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.BossEventsAccessor;
import ict.minesunshineone.kaleido.enhanced.CustomEffectHud;
import ict.minesunshineone.kaleido.enhanced.CustomEffectState;
import ict.minesunshineone.kaleido.enhanced.EnhancedConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collections;

/** Merges ALL 58 public + private custom effects cleanly into the vanilla inventory EffectsInInventory panel. */
@Mixin(EffectsInInventory.class)
abstract class EffectInventoryMixin {
    @Shadow @Final private AbstractContainerScreen<?> screen;
    @Shadow @Final private Minecraft minecraft;

    @Invoker("getEffectName") abstract Component kaleido$nativeName(MobEffectInstance effect);
    @Invoker("extractBackground") abstract int kaleido$background(GuiGraphicsExtractor graphics, Font font, Component name, Component time, int x, int y, boolean ambient, int width);
    @Invoker("extractText") abstract void kaleido$text(GuiGraphicsExtractor graphics, Component name, Component time, Font font, int x, int y, int width, int spacing, int mouseX, int mouseY);

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void kaleido$mergeEffects(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (!EnhancedConfig.get().inventoryEffectPanelEnabled || this.minecraft.player == null || this.minecraft.level == null) {
            return;
        }
        EffectInventoryScreenAccessor geom = (EffectInventoryScreenAccessor) this.screen;
        int x = geom.kaleido$left() + geom.kaleido$canvasWidth() + 2;
        int right = this.screen.width - x;
        if (right < 32) {
            return;
        }
        var bossEvents = ((BossEventsAccessor) this.minecraft.gui.hud.getBossOverlay()).kaleido$allBossEvents();
        var extra = CustomEffectHud.activeEffects(bossEvents);
        if (extra.isEmpty()) {
            return;
        }
        var normal = new ArrayList<>(this.minecraft.player.getActiveEffects());
        Collections.sort(normal);
        int total = normal.size() + extra.size();
        int spacing = total > 5 ? Math.max(1, 132 / (total - 1)) : 33;
        int width = right >= 120 ? right - 7 : 32;
        Font font = this.screen.getFont();
        int y = geom.kaleido$top();
        float tickRate = this.minecraft.level.tickRateManager().tickrate();

        for (MobEffectInstance effect : normal) {
            Component name = kaleido$nativeName(effect);
            Component clock = MobEffectUtil.formatDuration(effect, 1.0f, tickRate);
            int box = kaleido$background(graphics, font, name, clock, x, y, effect.isAmbient(), width);
            kaleido$text(graphics, name, clock, font, x, y, box, spacing, mouseX, mouseY);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), x + 7, y + 7, 18, 18);
            y += spacing;
        }
        for (CustomEffectState.SyncedEffect effect : extra) {
            Component name = CustomEffectHud.resolveDisplayName(effect, this.minecraft);
            Component clock = Component.literal(effect.formattedDuration(tickRate));
            int box = kaleido$background(graphics, font, name, clock, x, y, false, width);
            kaleido$text(graphics, name, clock, font, x, y, box, spacing, mouseX, mouseY);
            CustomEffectHud.drawEffectIcon(graphics, this.minecraft, font, effect, x + 7, y + 7, -1);
            y += spacing;
        }
        ci.cancel();
    }
}
