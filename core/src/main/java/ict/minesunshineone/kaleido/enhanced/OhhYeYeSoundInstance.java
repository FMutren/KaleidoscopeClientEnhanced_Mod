package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Looping 3D positional sound instance following a tracked carrier (MC 1.21–26.3). */
public final class OhhYeYeSoundInstance extends AbstractTickableSoundInstance {
    private static final String PATH = "effects/dance_loop";
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(ClientIds.of("ict_kaleidoscope", PATH));
    private static Boolean present;

    static boolean available(Minecraft mc) {
        if (present == null) present = mc.getSoundManager().getSoundEvent(ClientIds.of("ict_kaleidoscope", PATH)) != null;
        return present;
    }

    static void invalidate() {
        present = null;
    }

    private final LivingEntity entity;

    public OhhYeYeSoundInstance(LivingEntity entity) {
        super(SOUND, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.entity = entity;
        this.looping = true;
        this.delay = 0;
        this.volume = 1.0F;
        this.pitch = 1.0F;
        this.attenuation = Attenuation.LINEAR;
        this.x = entity.getX();
        this.y = entity.getY();
        this.z = entity.getZ();
    }

    public LivingEntity entity() {
        return this.entity;
    }

    public void stopNow() {
        this.stop();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (this.entity == null || !this.entity.isAlive() || this.entity.isRemoved()) {
            this.stop();
            return;
        }
        this.x = this.entity.getX();
        this.y = this.entity.getY();
        this.z = this.entity.getZ();
    }
}
