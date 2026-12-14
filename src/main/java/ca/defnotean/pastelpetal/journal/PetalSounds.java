package ca.defnotean.pastelpetal.journal;

import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class PetalSounds {
    private static final Map<String, Holder.Reference<SoundEvent>> REGISTRY = new HashMap<>();
    public static void register() {
        var sounds = new ArrayList<>(List.of("turn", "stamp", "shutter", "chimes", "birds", "crickets", "frogs",
                "hearth", "tea", "camera_timer", "apple_lane", "tidal_pool", "lavender_sky", "ivory",
                "overture_0", "overture_1", "overture_2", "buzz", "breeze", "stream", "shimmer",
                "wishing_pool", "pond_bloom", "pond_answer", "pond_close", "gem_note",
                "mix_pour", "mix_stir", "mix_shake"));
        for (var origin : ca.defnotean.pastelpetal.petalborn.Origin.ALL) sounds.add("gift_" + origin.id);
        for (String key : sounds) {
            var id = Identifier.fromNamespaceAndPath("pastelpetal", key);
            REGISTRY.put(key, Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
        }
    }
    public static Holder.Reference<SoundEvent> get(String key) { return REGISTRY.get(key); }
}
