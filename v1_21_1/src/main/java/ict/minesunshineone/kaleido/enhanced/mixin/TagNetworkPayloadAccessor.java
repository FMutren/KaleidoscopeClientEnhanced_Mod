package ict.minesunshineone.kaleido.enhanced.mixin;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagNetworkSerialization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(TagNetworkSerialization.NetworkPayload.class)
public interface TagNetworkPayloadAccessor {
    @Accessor("tags") Map<ResourceLocation, IntList> kaleido$tags();
}
