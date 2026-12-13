package ict.minesunshineone.kaleido.enhanced.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Zero-copy read-only accessor for CustomData's internal CompoundTag (never mutate the returned tag!). */
@Mixin(CustomData.class)
public interface CustomDataAccessor {
    @Accessor("tag")
    CompoundTag kaleido$tag();
}
