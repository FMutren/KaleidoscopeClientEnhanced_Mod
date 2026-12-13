package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.ChefAppearanceClient;
import net.minecraft.client.renderer.entity.ZombieVillagerRenderer;
import net.minecraft.client.renderer.entity.state.ZombieVillagerRenderState;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ZombieVillagerRenderer.class)
abstract class ChefZombieAppearanceMixin {
    @Unique private final ChefAppearanceClient kaleido$chef = new ChefAppearanceClient(true);

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/monster/zombie/ZombieVillager;Lnet/minecraft/client/renderer/entity/state/ZombieVillagerRenderState;F)V",
            at = @At("RETURN"))
    private void kaleido$skin(ZombieVillager entity, ZombieVillagerRenderState state, float delta, CallbackInfo ci) {
        state.villagerData = this.kaleido$chef.skin(entity, state.villagerData);
    }
}
