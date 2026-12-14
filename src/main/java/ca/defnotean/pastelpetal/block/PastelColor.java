package ca.defnotean.pastelpetal.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Cozy 6-color pastel palette shared by pastel blocks, outfits, and companion pets.
 */
public enum PastelColor implements StringRepresentable {
    SAKURA("sakura", 0xFFB7D5),
    LAVENDER("lavender", 0xD4B5FF),
    MINT("mint", 0xB5F0D8),
    PEACH("peach", 0xFFD1B3),
    BUTTERCREAM("buttercream", 0xFFF2B2),
    SKY("sky", 0xB5E2FF);

    public static final EnumProperty<PastelColor> COLOR = EnumProperty.create("color", PastelColor.class);
    public static final StringRepresentable.EnumCodec<PastelColor> CODEC = StringRepresentable.fromEnum(PastelColor::values);

    private final String serializedName;
    private final int colorHex;

    PastelColor(String serializedName, int colorHex) {
        this.serializedName = serializedName;
        this.colorHex = colorHex;
    }

    @Override
    public String getSerializedName() {
        return this.serializedName;
    }

    public int getColorHex() {
        return this.colorHex;
    }

    public PastelColor next() {
        PastelColor[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public static PastelColor byIndex(int idx) {
        PastelColor[] values = values();
        return values[Math.floorMod(idx, values.length)];
    }

    public static PastelColor fromDye(DyeColor dye) {
        return switch (dye) {
            case PINK, RED, MAGENTA -> SAKURA;
            case PURPLE, GRAY, BLACK -> LAVENDER;
            case LIME, GREEN, CYAN -> MINT;
            case ORANGE, BROWN -> PEACH;
            case YELLOW, WHITE, LIGHT_GRAY -> BUTTERCREAM;
            case LIGHT_BLUE, BLUE -> SKY;
        };
    }
}
