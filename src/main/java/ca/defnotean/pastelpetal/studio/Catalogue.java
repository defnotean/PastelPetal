package ca.defnotean.pastelpetal.studio;

import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.studio.Workshop.Piece;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.util.*;

public final class Catalogue {
    private Catalogue() {}
    public static void rooms(Desk d) {
        var rooms=new LinkedHashMap<String,List<Piece>>();
        for(Piece p: Workshop.all())rooms.computeIfAbsent(p.category(),k -> new ArrayList<>()).add(p);
        d.page("Interiors","house","Design library","Pick a room to browse plans. A star marks each design you have placed.", "Room by room");
        for(var e:rooms.entrySet()) {
            List<Piece> pieces=e.getValue();
            long done=pieces.stream().filter(p -> d.diary().discoveries.contains("built:"+p.id())).count();
            d.row(icon(pieces.getFirst().item()),e.getKey(),done+" of "+pieces.size()+" placed", (int)(done*100/pieces.size()),
                () -> d.go(a -> designs(a,e.getKey(),pieces)));
        }
        d.link("star","Placement guide","Rotation, surfaces and seats",Catalogue::tips);
    }
    private static void designs(Desk d,String name,List<Piece> items) {
        d.page(name,icon(items.getFirst().item()),"Design library","Craft any piece or order it here. Select a design to see what it does.", "Designs");
        for(Piece p:items) {
            boolean placed=d.diary().discoveries.contains("built:"+p.id());
            d.link(icon(p.item()),p.name(),(placed?"★  ":"")+p.cost()+" Petals  ·  "+feature(p),a -> detail(a,p));
        }
    }
    private static String feature(Piece p) {
        return switch(p.kind()) {
            case "decor" -> "Decoration";
            case "bed" -> "Sleep";
            case "seat","swing","lounge","bath" -> "Take a seat";
            case "surface","shelf" -> "Item display";
            case "vase" -> "Arrange flowers";
            case "light","tap","drape" -> "Toggle";
            case "salon","nails" -> "Wardrobe";
            case "storage" -> "27 slots";
            default -> "Interactive";
        };
    }
    public static void detail(Desk d,Piece p) {
        int count=p.count();
        String label=count>1?count+" × "+p.name():p.name();
        String instructions=p.tip().isEmpty() ? switch(p.kind()) {
            case "catalog" -> "Sketch designs you have placed or learned. Bring paper and an ink sac for each copy.";
            case "storage" -> "Use to open a cabinet with 27 slots. Anyone at the cabinet can access the contents.";
            case "surface" -> "Place one item at a time. Aim where it should sit. Tap near it with an empty hand to pick it up.";
            case "shelf" -> "Place one treasure on each side. Tap with an empty hand to take one back.";
            case "seat","swing","lounge","bath" -> "Use to settle in. Sneak when you want to stand up.";
            case "salon","nails" -> "Try on new looks, change your colors and save your favorites.";
            case "frame","string" -> "Hang a photo, map, pressed flower or keepsake card. Tap with an empty hand to retrieve it.";
            case "drape" -> "Tap to draw the curtains or let the sunshine in.";
            case "light" -> "Tap to switch the light on or off.";
            default -> "Use your Sparkle Wand to change the color. Sneak and use the wand to rotate.";
        } : p.tip();
        d.page(p.name(),icon(p.item()),p.category(),instructions,"Make it yours");
        d.link("quests","Crafting plan","Makes "+count, a -> plan(a,p));
        d.button("coin","Order "+(count>1?count:"one"),p.cost()+" Petals", () ->
            d.confirm(icon(p.item()),p.name(),"Order "+label+" for "+p.cost()+" Petals?", "Spend "+p.cost()+" Petals",() -> {
                if(d.order(p.item(),count,p.cost())) { d.say("Delivered "+label); }
            }));
        d.link("star","Placement guide","How to style your home",Catalogue::tips);
    }
    public static void plan(Desk d,Piece p) {
        ca.defnotean.pastelpetal.journal.CraftGuide.plan(d,p.id());
    }
    public static void tips(Desk d) {
        d.page("Decorating","house","At home","Place a design facing you. Sneak while building against a cabinet, seat or display.", "Little tricks");
        d.note("star","Change the color","Tap with your Sparkle Wand or use dye");
        d.note("star","Rotate a quarter turn","Sneak and tap with your wand");
        d.note("wardrobe","Beds","Leave room above both halves");
        d.note("bag","Storage","Shared like a chest. Break to drop contents");
        d.note("coffee","Tables and trays","Aim at an empty spot. Up to four items");
        d.note("flower","Take an item back","Tap near it with an empty hand");
        d.note("house","Seats","Sneak to stand up");
    }
}
