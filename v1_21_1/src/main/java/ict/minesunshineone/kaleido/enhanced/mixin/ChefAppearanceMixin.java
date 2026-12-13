package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ict.minesunshineone.kaleido.enhanced.ChefAppearanceClient;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.VillagerHeadModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Swaps Butcher profession texture to Chef for both Villager and ZombieVillager on MC 1.21.1. */
@Mixin(VillagerProfessionLayer.class)
abstract class ChefAppearanceMixin<T extends LivingEntity & VillagerDataHolder, M extends EntityModel<T> & VillagerHeadModel>
        extends RenderLayer<T, M> {
    @Shadow @Final private String path;

    protected ChefAppearanceMixin(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", ordinal = 1,
                    target = "Lnet/minecraft/client/renderer/entity/layers/VillagerProfessionLayer;renderColoredCutoutModel(Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;I)V"))
    private <E extends LivingEntity> void kaleido$chefSkin(EntityModel<E> model, ResourceLocation texture, PoseStack pose,
                                                           MultiBufferSource buffer, int packedLight, E entity, int color) {
        ResourceLocation effective = entity instanceof VillagerDataHolder holder
                ? ChefAppearanceClient.overrideProfessionTexture(entity, holder.getVillagerData(), this.path, texture)
                : texture;
        renderColoredCutoutModel(model, effective, pose, buffer, packedLight, entity, color);
    }
}
