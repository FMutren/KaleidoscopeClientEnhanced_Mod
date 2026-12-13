package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EffectStatusLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Owned by one inventory screen. Never retain a player or share mutable render buffers between screens. */
public final class EffectInventoryCache {
    private static final Comparator<VanillaRow> BY_EFFECT = Comparator.comparing(VanillaRow::effect);
    private final Function<MobEffectInstance, Component> nativeName;
    private final ArrayList<VanillaRow> input = new ArrayList<>();
    private final ArrayList<VanillaRow> sorted = new ArrayList<>();
    private final ArrayList<Text> custom = new ArrayList<>();
    private Language language;
    private String selected;

    public EffectInventoryCache(Function<MobEffectInstance, Component> nativeName) {
        this.nativeName = nativeName;
    }

    public List<VanillaRow> prepare(Minecraft mc, List<CustomEffectState.SyncedEffect> extra, float tickRate) {
        Language current = Language.getInstance();
        String code = mc.getLanguageManager().getSelected();
        if (language != current || !Objects.equals(code, selected)) {
            language = current;
            selected = code;
            input.clear();
            sorted.clear();
            custom.clear();
        }
        // Compare in source order, not sorted order: natural ordering is stable for ties and
        // can change when the very same MobEffectInstance ticks down or changes ambient state.
        int index = 0;
        boolean dirty = false;
        for (MobEffectInstance effect : mc.player.getActiveEffects()) {
            if (index == input.size()) input.add(new VanillaRow());
            VanillaRow row = input.get(index++);
            dirty |= row.update(effect, tickRate, nativeName);
        }
        while (input.size() > index) {
            input.removeLast();
            dirty = true;
        }
        if (dirty) {
            sorted.clear();
            for (int i = 0; i < input.size(); i++) sorted.add(input.get(i));
            sorted.sort(BY_EFFECT);
        }
        for (int i = 0; i < extra.size(); i++) {
            if (i == custom.size()) custom.add(new Text());
            custom.get(i).updateCustom(mc, extra.get(i), tickRate);
        }
        while (custom.size() > extra.size()) custom.removeLast();
        return sorted;
    }

    public Text custom(int index) {
        return custom.get(index);
    }

    public static final class VanillaRow {
        private final Text text = new Text();
        private MobEffectInstance effect;
        private int duration;
        private boolean ambient;

        private boolean update(MobEffectInstance next, float tickRate, Function<MobEffectInstance, Component> nativeName) {
            boolean changed = effect != next || text.amplifier != next.getAmplifier();
            boolean reorder = changed || duration != next.getDuration() || ambient != next.isAmbient();
            effect = next;
            duration = next.getDuration();
            ambient = next.isAmbient();
            if (changed) {
                text.amplifier = next.getAmplifier();
                text.name = nativeName.apply(next);
                text.tooltip = null;
            }
            int seconds = next.isInfiniteDuration() ? -1 : EffectStatusLayout.durationSeconds(duration, tickRate);
            if (changed || text.seconds != seconds) {
                text.seconds = seconds;
                text.clock = MobEffectUtil.formatDuration(next, 1.0f, tickRate);
                text.tooltip = null;
            }
            return reorder;
        }

        public MobEffectInstance effect() { return effect; }
        public Text text() { return text; }
    }

    public static final class Text {
        private String id;
        private String displayName;
        private int amplifier;
        private int seconds = Integer.MIN_VALUE;
        private String fallback;
        private Component name;
        private Component clock;
        private List<Component> tooltip;

        private void updateCustom(Minecraft mc, CustomEffectState.SyncedEffect effect, float tickRate) {
            // A fresh sync packet can replace every effect even when only the timer changed.
            if (!effect.idString.equals(id) || effect.amplifier != amplifier
                    || !Objects.equals(effect.displayName, displayName)) {
                id = effect.idString;
                amplifier = effect.amplifier;
                displayName = effect.displayName;
                name = CustomEffectState.resolveDisplayName(effect, mc);
                tooltip = null;
            }
            int next = EffectStatusLayout.durationSeconds(effect.remainingTicks, tickRate);
            String label = effect.remainingTicks < 0 ? effect.fallbackTime : null;
            if (seconds != next || !Objects.equals(fallback, label)) {
                seconds = next;
                fallback = label;
                clock = Component.literal(label != null ? label : EffectStatusLayout.formatSeconds(next));
                tooltip = null;
            }
        }

        public Component name() { return name; }
        public Component clock() { return clock; }

        public List<Component> tooltip() {
            if (tooltip == null) tooltip = List.of(name, clock);
            return tooltip;
        }
    }
}
