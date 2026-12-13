package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/** Looping 3D positional sound instance following an smc:ohh_ye_ye carrier (range 64 blocks). */
public final class OhhYeYeSoundInstance extends AbstractTickableSoundInstance {
    private static final SoundEvent FRIENDS_DRINK_EVENT = SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath("kaleidoscope_world_liquor", "music_disc_friends_drink"));

    private final Entity entity;

    public OhhYeYeSoundInstance(Entity entity) {
        super(FRIENDS_DRINK_EVENT, SoundSource.RECORDS, RandomSource.create());
        this.entity = entity;
        this.volume = 4.0F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        this.relative = false;
        updatePosition();
    }

    public Entity entity() {
        return this.entity;
    }

    public void stopNow() {
        this.stop();
    }

    private void updatePosition() {
        this.x = this.entity.getX();
        this.y = this.entity.getY();
        this.z = this.entity.getZ();
    }

    @Override
    public void tick() {
        if (!this.entity.isRemoved() && this.entity.isAlive()) {
            updatePosition();
        } else {
            this.stop();
        }
    }
}
