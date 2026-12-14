package ca.defnotean.pastelpetal.fashion;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Journal;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import static ca.defnotean.pastelpetal.fashion.Look.Slot.*;

public final class Salon {
    private static final AttachmentType<String> OUTFIT = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath("pastelpetal", "style"), settings -> settings.copyOnDeath()
            .syncWith(ByteBufCodecs.stringUtf8(32), AttachmentSyncPredicate.all()));

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var p = handler.getPlayer();
            var diary=CozyProfileManager.get(p).diary;
            if (!diary.outfit.isEmpty()) p.setAttached(OUTFIT,Treasures.allowed(diary,Look.read(diary.outfit)).encode());
        });
    }

    public static String worn(Player p) { return p.getAttachedOrElse(OUTFIT, ""); }
    public static void wear(ServerPlayer p, Look look) {
        var diary = CozyProfileManager.get(p).diary;
        diary.outfit = Treasures.allowed(diary,look).encode();
        p.setAttached(OUTFIT, diary.outfit);
        CozyProfileManager.markDirty();
    }
    private static void wear(Desk d, Look look) {
        wear(d.player(), look);
        d.diary().collect("fashion:first");
    }

    public static void open(Desk d) {
        d.page("Wardrobe", "avatar", "Fitting room", "Drag to turn. Clothing leaves your armor slots free.", "My style");
        d.link("wardrobe", "Collections", "Eight complete looks", Salon::sets);
        d.link("profile", "Mix & match", "Hair, clothes and jewelry", Salon::slots);
        d.link("flower", "Dye studio", "Six independent colors", Salon::colors);
        d.link("bag", "Saved outfits", d.diary().savedLooks.size() + " of 12 hangers", Salon::saved);
        d.link("gift", "Secret drawer", Treasures.unlocked(d.diary()) + " / " + Treasures.ALL.size() + " treasures", Treasures::open);
        d.link("flower","Face studio","Choose cheek art",Salon::face);
        d.link("swatch"+Look.read(d.diary().outfit).get(POLISH),"Nail bar","Swatches and manicures",Salon::nails);
        d.link("fragrance/3","Perfumery","Wear a signature scent",ca.defnotean.pastelpetal.nature.Perfumery::open);
        d.link("star", "Aura", "Sparkles and petals", Journal::auras);
        d.button("home","Original skin","Take off cosmetics", () -> wear(d, Look.BARE));
    }

    private static void sets(Desk d) {
        d.page("Collections", "avatar", "Try on a look", "Try any combination for free. Save your favorites in the wardrobe.", "Choose a style");
        for (int i=0; i<Look.SETS.size(); i++) {
            int id = i;
            Look outfit = Look.SETS.get(i);
            d.button("theme"+i, Journal.THEMES[i], outfit.encode().equals(d.diary().outfit) ? "Wearing" : outfit.description(TOP),
                () -> {
                    wear(d, outfit);
                    d.diary().collect("style:" + id);
                });
        }
        d.link("wardrobe","Seasonal pieces","Festival rewards", Salon::seasonal);
    }

    public static void seasonal(Desk d) {
        d.page("Seasonal pieces", "avatar", "Festival rewards", "Pick a locked look to play its game. Replay any festival at any time.", "Special pieces");
        for (int i=0;i<8;i++) {
            int id = i;
            boolean earned = d.diary().discoveries.contains("festival:" + id);
            d.button(earned ? "festival/seal_"+id : "lock", JOURNEY[id], earned ? seasonalLook(id).description(TOP) : ca.defnotean.pastelpetal.season.Festival.ALL.get(id).title,
                earned ? () -> wear(d, seasonalLook(id)) : () -> d.go(a->ca.defnotean.pastelpetal.season.Almanac.party(a,ca.defnotean.pastelpetal.season.Festival.ALL.get(id))));
        }
        d.link("gift","Secret drawer","Discover nine more treasures",Treasures::open);
    }
    private static final String[] JOURNEY = ca.defnotean.pastelpetal.season.Festival.ALL.stream().map(f->f.outfit).toArray(String[]::new);
    public static Look seasonalLook(int i) {
        Look l = Look.SETS.get(new int[]{1,0,4,2,6,3,7,5}[i]);
        l=l.change(BASE,new int[]{0,16,14,20,6,14,2,21}[i]).change(TRIM,new int[]{2,13,13,9,22,13,13,10}[i])
            .change(ACCENT,new int[]{1,0,12,7,16,10,0,11}[i]).change(FACE,i==2?3:0).change(NECK,i==7?4:0);
        if(i==1 || i==5)l=l.change(HAIR,1);
        if(i==2)l=l.change(SHOES,4);
        if(i==7)l=l.change(HAIR,4).change(SHOES,1);
        return Treasures.festive(l.change(POLISH,l.get(ACCENT)),i);
    }
    public static void face(Desk d) {
        Look current=Look.read(d.diary().outfit);
        d.page("Face studio","avatar",current.description(CHEEKS),
            "Drag to turn. Try cheek art with glasses, earrings or a new haircut.","At the mirror");
        d.preview("face");
        link(d,current,CHEEKS,PIGMENT,FACE,EARS,HAIR,HAIR_TINT,HAT);
        d.link("wardrobe","Wardrobe","See your full outfit",Salon::open);
        d.link("bag","Saved outfits","Save this look",Salon::saved);
    }
    public static void nails(Desk d) {
        Look l=Look.read(d.diary().outfit);
        d.page("Nail bar","polish",l.get(NAILS)==0?"Sample set":l.description(NAILS),
            switch(l.get(NAILS)) {
                case 0 -> "Choose a manicure to wear this polish. The samples show painted tips.";
                case 2 -> "Pale ivory tips over your nail color.";
                case 3 -> "Alternates between your outfit trim and your nail color.";
                case 4 -> "A dash of gold on one nail on each hand.";
                default -> "Match your outfit or try something new.";
            },"Lacquer set");
        d.preview(l.encode());
        link(d,l,NAILS,POLISH);
        d.link("swatch"+l.get(TRIM),"Outfit trim","Also used for Alternating",b->choose(b,TRIM,true));
        d.link("wardrobe","Wardrobe","See your full outfit",Salon::open);
        d.link("bag","Saved outfits","Save this look",Salon::saved);
    }
    private static void link(Desk d,Look current,Look.Slot... slots) {
        for(var slot:slots) {
            String icon=slot.color()?"swatch"+current.get(slot):slot==HAIR?"profile":"wardrobe";
            d.link(icon,slot.label,current.description(slot),b->choose(b,slot));
        }
    }
    private static void slots(Desk d) {
        d.page("Mix & match", "avatar", "Piece by piece", "Select a slot to change it.", "Accessories");
        Look current=Look.read(d.diary().outfit);
        for (var slot: Look.Slot.values()) if (!slot.color())link(d,current,slot);
    }
    private static void colors(Desk d) {
        d.page("Dye studio", "avatar", "Six colors", "Choose a swatch or copy a dye in your hand. Samples are free.", "Color channels");
        Look current = Look.read(d.diary().outfit);
        for (var slot:Look.Slot.values()) if (slot.color())link(d,current,slot);
    }
    private static void choose(Desk d, Look.Slot slot) {
        choose(d,slot,slot==NAILS || slot==POLISH);
    }
    private static void choose(Desk d,Look.Slot slot,boolean polish) {
        Look l=Look.read(d.diary().outfit);
        String note="Drag your model to see all sides.";
        if(polish)note=slot==TRIM?"Changes the trim on your outfit, too.":l.get(NAILS)==0
            ?"Sample only. Choose a manicure to wear this color.":"Try any shade or style for free.";
        if(slot==PIGMENT && l.get(CHEEKS)==0)note="Pick a shade, then choose a cheek design to wear it.";
        d.page(slot.label,polish?"polish":"avatar",l.description(slot),note,slot.color() ? "Palette" : "Try on");
        if(polish)d.preview(l.encode());
        else if(slot==CHEEKS || slot==PIGMENT || slot==FACE || slot==EARS || slot==HAIR || slot==HAIR_TINT || slot==HAT)d.preview("face");
        if (slot.color()) {
            var dye = d.player().getMainHandItem().get(DataComponents.DYE);
            if (dye != null) d.button("flower","Match held dye","Sample its color",() -> wear(d,l.change(slot,24+dye.getId())));
        }
        for (int i=0;i<slot.options.size();i++) {
            int id=i;
            if (!slot.color() && !Treasures.available(d.diary(),slot,id)) continue;
            d.button(slot.color() ? "swatch"+id : i==l.get(slot) ? "star" : "wardrobe", slot.options.get(i),
                l.get(slot)==id ? "Current" : "Try on", () -> wear(d, l.change(slot,id)));
        }
    }
    public static void saved(Desk d) {
        var closet=d.diary().savedLooks;
        d.page("My outfits","avatar","Personal collection","Give this outfit a name or select a saved look.", "Hangers");
        d.field("Outfit name",22,"");
        d.button("note","Save this outfit","Up to 12 saved looks", () -> {
            String name=d.input();
            if (name.isBlank()) { d.say("Choose a name first"); return; }
            if (closet.containsKey(name)) {
                d.confirm("wardrobe","Replace outfit?",name,"Replace",() -> { closet.put(name,d.diary().outfit); d.changed(); });
            } else if (closet.size()>=12) d.say("Free a hanger first");
            else {
                closet.put(name,d.diary().outfit);
                d.diary().remember("Saved a look called " + name + ".");
                d.say("Saved " + name);
            }
        });
        for (var entry:closet.entrySet()) {
            String name=entry.getKey();
            Look look=Look.read(entry.getValue());
            d.link("swatch"+look.get(BASE), name,look.description(TOP),b -> {
                b.page(name,"avatar",look.description(TOP),look.description(BASE)+" with "+look.description(TRIM),"Outfit");
                if(Treasures.allowed(b.diary(),look)==look)
                    b.button("wardrobe","Wear this look","Switch cosmetics", () -> { wear(b,look); b.back(); });
                else b.link("lock","Find missing pieces","Some pieces are locked",Treasures::open);
                b.button("note","Remove","Free one hanger", () -> b.confirm("bag","Remove outfit?", name,"Remove", () -> {
                    closet.remove(name); b.changed(); b.back();
                }));
            });
        }
    }
}
