package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.mixin.SkewerSoundSourceAccessor;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

import java.lang.ref.WeakReference;
import java.util.Set;

public final class SkewerLocalAudio {
    private static final Set<String> CUES = Set.of("one_skewer_eat", "two_skewer_eat", "three_skewer_eat", "four_skewer_eat");
    private static final Int2ObjectOpenHashMap<Bound> ACTIVE = new Int2ObjectOpenHashMap<>();
    private static WeakReference<ClientLevel> world = new WeakReference<>(null);

    private record Bound(Entity entity, SoundInstance clip) { }

    private SkewerLocalAudio() { }

    public static boolean ignore(SoundManager manager, SoundInstance sound) {
        if (!(sound instanceof EntityBoundSoundInstance bound) || sound.getSource() != SoundSource.PLAYERS
                || !"kaleidoscope_grilling".equals(McCompat.soundNamespace(sound))
                || !CUES.contains(McCompat.soundPath(sound))) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        Entity entity = ((SkewerSoundSourceAccessor) (Object) bound).kaleido$sourceEntity();
        if (!mc.isSameThread() || mc.getConnection() == null || mc.level == null
                || entity.level() != mc.level || !McCompat.isItemDisplayType(entity)) {
            return false;
        }
        if (world.get() != mc.level) {
            clear(manager);
            world = new WeakReference<>(mc.level);
        }
        if (mc.level.getEntity(entity.getId()) != entity) {
            return true;
        }
        Bound old = ACTIVE.get(entity.getId());
        if (old != null) {
            if (old.entity == entity && manager.isActive(old.clip)) {
                return true;
            }
            manager.stop(old.clip);
        }
        if (ACTIVE.size() >= 64 && old == null) {
            ACTIVE.int2ObjectEntrySet().removeIf(e -> !manager.isActive(e.getValue().clip));
            if (ACTIVE.size() >= 64) {
                return true;
            }
        }
        ACTIVE.put(entity.getId(), new Bound(entity, sound));
        return false;
    }

    public static void remove(IntList ids) {
        Minecraft mc = Minecraft.getInstance();
        if (world.get() != mc.level || ACTIVE.isEmpty()) {
            return;
        }
        for (int i = 0; i < ids.size(); i++) {
            Bound bound = ACTIVE.remove(ids.getInt(i));
            if (bound != null) {
                mc.getSoundManager().stop(bound.clip);
            }
        }
    }

    public static void clear(SoundManager manager) {
        if (!ACTIVE.isEmpty() && manager != null) {
            for (Bound bound : ACTIVE.values()) {
                manager.stop(bound.clip);
            }
        }
        ACTIVE.clear();
        world.clear();
    }
}
