package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.ChefAppearanceClient;
import ict.minesunshineone.kaleido.enhanced.ChefRenderState;
import net.minecraft.client.renderer.entity.ZombieVillagerRenderer;
import net.minecraft.client.renderer.entity.state.ZombieVillagerRenderState;
import net.minecraft.world.entity.monster.ZombieVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ZombieVillagerRenderer.class)
abstract class ChefZombieExtractMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/monster/ZombieVillager;Lnet/minecraft/client/renderer/entity/state/ZombieVillagerRenderState;F)V",
            at = @At("RETURN"))
    private void kaleido$extractChef(ZombieVillager entity, ZombieVillagerRenderState state, float partialTick, CallbackInfo ci) {
        ((ChefRenderState) state).kaleido$chef(ChefAppearanceClient.isChef(entity, state.villagerData));
    }
}
