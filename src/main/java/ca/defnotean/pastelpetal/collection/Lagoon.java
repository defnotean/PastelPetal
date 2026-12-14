package ca.defnotean.pastelpetal.collection;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.*;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import static ca.defnotean.pastelpetal.journal.Desk.*;

public final class Lagoon {
    private Lagoon() {}
    public record Species(Item bucket,String name,String id,String hint) {}
    public static final List<Species> ALL=List.of(
        new Species(Items.COD_BUCKET,"Cod","cod","Watch for schools of silver in the open ocean."),
        new Species(Items.SALMON_BUCKET,"Salmon","salmon","Look upstream in a river. Try to spot all three sizes."),
        new Species(Items.TROPICAL_FISH_BUCKET,"Tropical fish","tropical","Look for bright reefs in warm seas and little pools in lush caves."),
        new Species(Items.PUFFERFISH_BUCKET,"Pufferfish","puffer","Try a warm ocean and give the spines plenty of space."),
        new Species(Items.TADPOLE_BUCKET,"Tadpole","tadpole","Try feeding slimeballs to two frogs at the water's edge. Wait for the eggs to hatch."),
        new Species(Items.AXOLOTL_BUCKET,"Axolotl","axolotl","Look for a pool above clay on a trip through a lush cave.")
    );
    public static Species identify(ItemStack held) {
        for(var fish:ALL)if(held.is(fish.bucket))return fish;
        return null;
    }
    public static void welcome(ServerPlayer p,Species species) {
        var diary=Social.diary(p);
        if(diary.collect("fish:"+species.id)) {
            int n=diary.increment("fish");
            Social.notify(p,species.name+"  ·  "+n+" of "+ALL.size()+" lagoon friends");
            if(n==ALL.size()) {
                diary.remember("Every little lagoon friend has visited my aquarium.");
                CozyProfileManager.unlockTitle(p,"lagoon");
            }
        }
    }
    /** Copy only the visible, typed variant data. Bucket NBT and custom names stay server-side. */
    public static void appearance(ItemStack bucket,ItemStack display) {
        display.copyFrom(DataComponents.AXOLOTL_VARIANT,bucket);
        display.copyFrom(DataComponents.SALMON_SIZE,bucket);
        display.copyFrom(DataComponents.TROPICAL_FISH_PATTERN,bucket);
        display.copyFrom(DataComponents.TROPICAL_FISH_BASE_COLOR,bucket);
        display.copyFrom(DataComponents.TROPICAL_FISH_PATTERN_COLOR,bucket);
    }
    public static void open(Desk d) {
        var piece=Workshop.get("aquarium");
        d.page("Lagoon friends",icon(piece.item()),d.diary().count("fish")+" of "+ALL.size(),
            "Add up to four buckets. Empty-hand taps return the original buckets. Every visit counts, even if you release them.", "Life underwater");
        for(var fish:ALL) {
            boolean own=d.diary().discoveries.contains("fish:"+fish.id);
            d.link(icon(fish.bucket),fish.name,own?"★ Visited":"Where to look",a->{
                a.page(fish.name,icon(fish.bucket),own?"Met this friend":"Field notes",fish.hint,"Bring a water bucket");
                a.note(icon(Items.WATER_BUCKET),"Use on the animal","Then use on an aquarium");
                a.link(icon(piece.item()),piece.name(),"Build or order a tank",b->Catalogue.detail(b,piece));
            });
        }
        d.link(icon(piece.item()),piece.name(),"Tank for four friends",b->Catalogue.detail(b,piece));
    }
}
