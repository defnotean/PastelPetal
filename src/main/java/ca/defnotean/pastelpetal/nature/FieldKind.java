package ca.defnotean.pastelpetal.nature;

import java.util.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Stable names for the journal, item data and artwork. Ordinals are used only by matching clients. */
public enum FieldKind {
    ROSE("Rose Swallowtail",Items.POPPY,"Meadow by day","Looks like two petals dancing together until the dark little tails come into view."),
    AZURE("Teacup Blue",Items.CORNFLOWER,"Riverside by day","In sunlight, those blue wings flash like river stones under clear water."),
    AMBER("Marmalade",Items.DANDELION,"Meadow by day","On cold mornings it warms both wings in the sun before taking off."),
    CLOVER("Clover Glasswing",Items.OXEYE_DAISY,"Woods by day","The little windows in its wings make a fine hiding place among clover."),
    DUSK("Dusk Moth",Items.LILAC,"Woods by night","Two velvet wings dotted with tiny eyes. Watch it weave between the trees."),
    MOON("Pearl Moon Moth",Items.GLOW_BERRIES,"Meadow by night","Trailing ribbons of pale green make it easy to follow under a moonlit sky."),
    LANTERN("Honey Firefly",Items.SUGAR_CANE,"Riverside by night","A warm light winks in the reeds. Sometimes another answers."),
    LADY("Button Ladybird",Items.SWEET_BERRIES,"Meadow by day","Check the berry leaves. Count the spots before it slips away."),
    SQUIRREL("Cinnamon Squirrel",Items.APPLE,"Woods by day","Hides a snack under every other tree. The tail doubles as a blanket."),
    HEDGEHOG("Pocket Hedgehog",Items.BROWN_MUSHROOM,"Meadow by night","Sniffs every mushroom twice. A drowsy little explorer with a nose for adventure."),
    MOUSE("Hazel Dormouse",Items.WHEAT_SEEDS,"Woods by night","Nestles in a bundle of warm leaves after a night of seed gathering."),
    BADGER("Bramble Badger",Items.CARROT,"Woods at dusk","The white stripe appears just before the rest of the face. A quiet garden visitor.");
    public final String title,where,note;
    public final Item favorite;
    FieldKind(String title,Item favorite,String where,String note) {
        this.title=title;this.favorite=favorite;this.where=where;this.note=note;
    }
    public boolean winged(){return ordinal()<8;}
    public String id(){return name().toLowerCase(Locale.ROOT);}
    public String art(){return "field/"+id();}
    public String key(){return "wild:"+id();}
    public static final List<FieldKind> ALL=List.of(values()),WINGS=ALL.subList(0,8),WOODS=ALL.subList(8,ALL.size());
    public static FieldKind from(String id) {
        for(var k:ALL)if(k.id().equals(id))return k;
        return null;
    }
}
