package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.ChefAppearanceClient;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerRenderer.class)
abstract class ChefVillagerAppearanceMixin {
    @Unique private final ChefAppearanceClient kaleido$chef = new ChefAppearanceClient(false);

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/npc/villager/Villager;Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;F)V",
            at = @At("RETURN"))
    private void kaleido$skin(Villager entity, VillagerRenderState state, float delta, CallbackInfo ci) {
        state.villagerData = this.kaleido$chef.skin(entity, state.villagerData);
    }
}
