package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.BossEventsAccessor;
import ict.minesunshineone.kaleido.enhanced.CustomEffectHud;
import ict.minesunshineone.kaleido.enhanced.CustomEffectState;
import ict.minesunshineone.kaleido.enhanced.EffectInventoryCache;
import ict.minesunshineone.kaleido.enhanced.EnhancedConfig;
import ict.minesunshineone.kaleido.enhanced.wire.EffectStatusLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Merges synced effects cleanly into the vanilla inventory EffectsInInventory panel. */
@Mixin(EffectsInInventory.class)
abstract class EffectInventoryMixin {
    @Shadow @Final private AbstractContainerScreen<?> screen;
    @Shadow @Final private Minecraft minecraft;

    @Unique private EffectInventoryCache kaleido$panel;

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
        if (this.kaleido$panel == null) {
            this.kaleido$panel = new EffectInventoryCache(this::kaleido$nativeName);
        }
        float tickRate = this.minecraft.level.tickRateManager().tickrate();
        var normal = this.kaleido$panel.prepare(this.minecraft, extra, tickRate);
        int total = normal.size() + extra.size();
        int spacing = EffectStatusLayout.inventorySpacing(total);
        int width = right >= 120 ? right - 7 : 32;
        Font font = this.screen.getFont();
        int y = geom.kaleido$top();

        for (int i = 0; i < normal.size(); i++) {
            var row = normal.get(i);
            MobEffectInstance effect = row.effect();
            Component name = row.text().name();
            Component clock = row.text().clock();
            int box = kaleido$background(graphics, font, name, clock, x, y, effect.isAmbient(), width);
            kaleido$text(graphics, name, clock, font, x, y, box, spacing, mouseX, mouseY);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), x + 7, y + 7, 18, 18);
            y += spacing;
        }
        for (int i = 0; i < extra.size(); i++) {
            CustomEffectState.SyncedEffect effect = extra.get(i);
            var text = this.kaleido$panel.custom(i);
            Component name = text.name();
            Component clock = text.clock();
            int box = kaleido$background(graphics, font, name, clock, x, y, false, width);
            kaleido$text(graphics, name, clock, font, x, y, box, spacing, mouseX, mouseY);
            CustomEffectHud.drawEffectIcon(graphics, this.minecraft, font, effect, x + 7, y + 7, -1);
            y += spacing;
        }
        ci.cancel();
    }
}
