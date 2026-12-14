package ca.defnotean.pastelpetal.fashion;

import java.util.Arrays;
import java.util.List;

/** Stable wire format. Only public style indexes are ever synchronized. */
public final class Look {
    // Slot can be the first class touched (e.g. a player opens the secret drawer before a fitting).
    // Keep the labels independent of Look.BARE so either initialization order is safe.
    private static final class Dyes {
        static final List<String> NAMES = List.of(
        "Blush", "Ivory", "Rose", "Pistachio", "Sage", "Mocha", "Cinnamon", "Honey",
        "Raven", "Amethyst", "Lilac", "Moonlight", "Lagoon", "Pearl", "Sky", "Mint",
        "Cherry", "Oat", "Espresso", "Peach", "Plum", "Navy", "Butter", "Coral",
        "White dye", "Orange dye", "Magenta dye", "Light blue dye", "Yellow dye", "Lime dye", "Pink dye", "Gray dye",
        "Silver dye", "Cyan dye", "Purple dye", "Blue dye", "Brown dye", "Green dye", "Red dye", "Black dye"
        );
    }
    public static final int[] RGB = {
        0xf7aabb,0xfff0d8,0xcf4d6d,0xb8d18a,0x65886a,0x855047,0xb26a49,0xeaa747,
        0x262235,0x6e458e,0xc9a5ed,0xabb7e4,0x359ba8,0xfff8f0,0x87c8ee,0x96dfcb,
        0xb52043,0xe3bf96,0x482d39,0xffb289,0x582c57,0x253861,0xffdb6b,0xf67f65,
        0xf6f8fa,0xf88725,0xd85ada,0x54b8e9,0xffdf40,0x89c338,0xfa83b4,0x4b4e55,
        0xafb0a3,0x1e929a,0x924bd0,0x4659b9,0x88512e,0x5e842b,0xc73530,0x1c1a20
    };
    public enum Slot {
        HAIR("Hair", "Bob", "Twin buns", "High ponytail", "Two braids", "Long waves", "Pixie cut"),
        HAT("Hair pieces", "Ribbon bow", "Daisy chain", "Moon circlet", "Bear ears", "Shell clips", "Butterflies", "Beret", "Cherry ribbons", "Winter pompom", "Wish crown",
            "Blossom pins", "Berry toque", "Sun hat", "Witch hat", "Autumn wreath", "Cupid wings", "Moon diadem", "Tufted ears"),
        FACE("Glasses", "Round frames", "Cat eye", "Heart shades", "Wire squares"),
        EARS("Earrings", "Pearl drops", "Gold hoops", "Stars", "Cherries", "Siren fins"),
        NECK("Necklace", "Pearl strand", "Choker", "Locket", "Star charm", "Dew pendant"),
        TOP("Clothes", "Knit sweater", "Bow dress", "Oversized hoodie", "Cloud pajamas", "Garden dress", "Lace blouse", "Long cardigan", "Dusk dress", "Snow cape",
            "Petal kimono", "Jam apron", "Sailor set", "Velvet cloak", "Harvest shawl", "Valentine dress", "Starlit gown", "Patchwork overalls"),
        SHOES("Shoes", "Mary Janes", "Bow boots", "Bunny slippers", "Lace sandals", "Sneakers"),
        WRIST("Bracelet", "Friend beads", "Heart cuffs", "Shell bracelet", "Moon chain"),
        NAILS("Manicure", "Painted tips", "French tips", "Alternating", "Glitter"),
        BASE("Fabric"), TRIM("Trim"), ACCENT("Accents"), HAIR_TINT("Hair color"), POLISH("Nail color"),
        BACK("Back pieces", "Trail pack", "Cottage cape", "Glasswing", "Squirrel tail", "Wildflower veil", "Sketch satchel", "Waltz scarf"),
        CHEEKS("Cheek art", "Blush", "Freckles", "Hearts", "Wildflowers", "Stardust", "Whiskers"),
        PIGMENT("Cheek color");

        public final String label;
        public final List<String> options;
        Slot(String label, String... names) {
            this.label = label;
            if (names.length == 0) options = Dyes.NAMES;
            else {
                var variants = new java.util.ArrayList<String>();
                variants.add("None");
                variants.addAll(Arrays.asList(names));
                options = List.copyOf(variants);
            }
        }
        public boolean color() { return this==PIGMENT || ordinal() >= BASE.ordinal() && ordinal() <= POLISH.ordinal(); }
    }
    public static final Look BARE = new Look(0,0,0,0,0,0,0,0,0,0,1,2,5,0);
    public static final List<Look> SETS = List.of(
        new Look(2,1,3,4,3,2,1,2,2, 0,1,2,5,2),
        new Look(4,2,1,1,3,5,2,1,1, 4,1,22,6,3),
        new Look(5,3,0,3,2,8,2,4,4, 8,9,11,20,10),
        new Look(1,4,1,0,3,3,3,1,3, 17,1,5,18,7),
        new Look(5,5,0,1,1,6,4,3,2, 14,13,12,17,15),
        new Look(3,6,0,3,4,4,3,4,4, 10,13,11,9,10),
        new Look(6,7,4,2,3,7,5,1,1, 3,1,4,18,4),
        new Look(1,8,2,4,2,1,1,2,3, 8,16,13,8,16)
    );
    private final int[] values;
    private Look(int... indexes) {
        if (indexes.length==Slot.BACK.ordinal() || indexes.length==Slot.CHEEKS.ordinal())
            indexes=Arrays.copyOf(indexes,Slot.values().length);
        if (indexes.length != Slot.values().length) throw new IllegalArgumentException("Missing wardrobe slot");
        values = indexes;
        for (Slot slot : Slot.values()) if (get(slot)<0 || get(slot)>=slot.options.size()) throw new IllegalArgumentException(slot.name());
    }
    public int get(Slot slot) { return values[slot.ordinal()]; }
    public int rgb(Slot slot) { return 0xff000000 | RGB[get(slot)]; }
    public String description(Slot slot) { return slot.options.get(get(slot)); }
    public Look change(Slot slot, int index) {
        int[] copy = values.clone();
        copy[slot.ordinal()] = index;
        return new Look(copy);
    }
    public String encode() {
        StringBuilder result = new StringBuilder();
        for (int i : values) result.append((char)('A'+i));
        return result.toString();
    }
    public static Look read(String encoded) {
        if (encoded == null) return BARE;
        if (encoded.length()==Slot.BACK.ordinal() || encoded.length()==Slot.CHEEKS.ordinal())
            encoded+="A".repeat(Slot.values().length-encoded.length());
        if (encoded.length() != Slot.values().length) return BARE;
        int[] indexes = new int[encoded.length()];
        for (Slot s : Slot.values()) {
            int i=encoded.charAt(s.ordinal())-'A';
            if (i<0 || i>=s.options.size()) return BARE;
            indexes[s.ordinal()]=i;
        }
        return new Look(indexes);
    }
}
