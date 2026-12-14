package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.studio.Catalogue;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.List;

import static ca.defnotean.pastelpetal.journal.Desk.icon;

/** Small, optional decorating plans. Illustrations are real game views of the QA builds. */
public final class RoomIdeas {
    private RoomIdeas() {}
    record Scene(String title,String theme,String setup,String palette,List<String> pieces) {
        Scene(String title,String theme,String setup,String palette,String keys) {
            this(title,theme,setup,palette,List.of(keys.split(" ")));
        }
        String art(){return "rooms/"+ALL.indexOf(this);}
        int number(){return ALL.indexOf(this)+1;}
        String icon(){return Desk.icon(Workshop.get(pieces.getFirst()).item());}
        int placed(Diary diary) {
            int n=0;
            for(var key:pieces)if(diary.discoveries.contains("built:"+key))n++;
            return n;
        }
    }
    static final List<Scene> ALL=List.of(
        new Scene("Strawberry loft","Bedroom",
            "Leave two blocks for the canopy. Give your pet a corner by the rug and set a vase on the dresser.",
            "Birch floor, cherry beams and pink meadow wallpaper. Try cream candles and a lavender toy.",
            "canopy_bed nightstand dresser armoire reading_lamp bud_vase scented_candles gingham_rug pet_bed yarn_mouse pillow_pile flower_basket monstera string_lights meadow_paper wainscot"),
        new Scene("Mint breakfast","Kitchen",
            "Center the sink under a window. Set the coffee machine and cake stand on counters, with two seats at the table.",
            "Stripped birch underfoot, spruce beams and mint tile. Use a pale yellow seat next to a mint one.",
            "kitchen_sink fridge baking_station kitchen_counter espresso_machine cake_station dining_table pouf utensil_rack floating_shelf bud_vase monstera flower_basket paper_lantern ceramic_tile wainscot"),
        new Scene("Blueberry night","Living room",
            "Line up three sofa pieces facing the same way. Keep space in front for a low table and beside it for a fire.",
            "Spruce floor, dark oak beams and lavender stars. A sky blue beanbag makes a second reading spot.",
            "sofa_left sofa_middle sofa_right coffee_table fireplace bookcase bean_bag reading_lamp window_seat music_box scented_candles pillow_pile wish_lamp gingham_rug string_lights monstera star_paper wainscot"),
        new Scene("Powder room","Vanity",
            "Center a mirror between dressers. Give the nail bar its own stool and set out a favorite perfume.",
            "Cherry planks, birch beams and lavender gingham. Recolor the counters cream with the Sparkle Wand.",
            "vanity_table floor_mirror pouf makeup_kit jewelry_box perfume_tray nail_bar armoire dresser kitchen_counter neon_heart reading_lamp monstera flower_basket string_lights gingham_rug gingham_paper wainscot"),
        new Scene("Orchard path","Garden",
            "Run a birch path through a flower arch. Leave a little room between the swing and the fountain for a picnic.",
            "Cherry trees and a low azalea hedge. Try mint trellises, a pink swing and a sky blue fountain.",
            "flower_arch rose_trellis garden_swing fountain butterfly_house greenhouse picnic_basket mailbox flower_basket wish_lamp monstera"),
        new Scene("Sugar & steam","Café",
            "Build a counter with a work aisle behind it. Put the display case next to the serving tray and the till at the end.",
            "Birch, cherry and peach gingham. Place one pink and one peach lantern above the café counter.",
            "cafe_register kitchen_counter display_case serving_tray espresso_machine menu_board fridge cake_station dining_table pouf paper_lantern flower_basket floating_shelf scented_candles bud_vase monstera string_lights gingham_paper wainscot"),
        new Scene("Moonlit studio","Studio",
            "Set a tank on a bookcase beside your desk. Put tiny toys on a shelf. Leave a spot for your next drawing.",
            "Dark oak floor, spruce beams and sky blue stars. Mix blue and lavender around one glowing pink heart.",
            "gaming_desk writing_desk design_table aquarium bookcase collectors_shelf wall_calendar neon_heart floating_shelf wish_lamp reading_lamp pouf bean_bag pillow_pile gingham_rug scented_candles monstera star_paper wainscot"),
        new Scene("Cloud spa","Bathroom",
            "Put two baths side by side. Use counters as a ledge for candles and oils. Keep towels within reach.",
            "Calcite floor, birch beams and sky blue tile. Try a mint stool and soft pink towels.",
            "bubble_bath washbasin bath_oils towel_rail towels hamper nightstand kitchen_counter floor_mirror pouf linen_drapes monstera flower_basket paper_lantern floating_shelf scented_candles gingham_rug string_lights ceramic_tile wainscot")
    );


    static Scene pinned(Diary diary) {
        return diary.roomIdea>0 && diary.roomIdea<=ALL.size()?ALL.get(diary.roomIdea-1):null;
    }
    static void link(Desk d) {
        var current=pinned(d.diary());
        if(current!=null)d.link("star",current.title(),"Pinned room  ·  My list",b->view(b,current));
        d.link("house","Room ideas","Eight furnished examples",RoomIdeas::open);
    }
    public static void open(Desk d) {
        var pinned=pinned(d.diary());
        var cover=pinned==null?ALL.get(Math.floorMod(d.diary().theme,ALL.size())):pinned;
        d.page("Room ideas",cover.art(),cover.title(),
            "Eight rooms to borrow ideas from. Tap one for a closer look and its list of designs.","Inspiration");
        for(var scene:ALL) {
            String label=scene.theme()+(scene==pinned?"  ·  Pinned":"");
            d.link(scene.icon(),scene.title(),label,b->view(b,scene));
        }
    }
    private static void photo(Desk d) {
        d.preview("zoom");
        d.button("camera","Full photo","Take a closer look",()->{});
    }
    static void view(Desk d,Scene scene) {
        var diary=d.diary();
        boolean active=pinned(diary)==scene;
        d.page(scene.title(),scene.art(),scene.theme(),scene.setup(),"Room notes");
        // The first action opens a client-only, full-screen copy of this same picture.
        photo(d);
        int placed=scene.placed(diary);
        int total=scene.pieces().size();
        d.row("note","Design list",placed+" of "+total+" tried",placed*100/total,()->d.go(b->list(b,scene,false)));
        d.link("flower","Color notes","Finishes and accents",b->{
            b.page(scene.title(),scene.art(),"Color notes",scene.palette(),"Details");
            photo(b);
            b.link("star","Placement guide","Change colors and rotation",Catalogue::tips);
            b.link("quests","Sparkle Wand","Craft your styling tool",a->CraftGuide.plan(a,"sparkle_wand"));
        });
        d.button("star",active?"Unpin room":"Pin room",active?"Remove shortcut from Home":
            pinned(diary)==null?"Show first under Home":"Replace my Home shortcut",()->{
            diary.roomIdea=active?0:scene.number();
            d.changed();d.say(active?"Room unpinned":"Pinned to Home");
        });
        d.link("house","All room ideas","Browse eight builds",RoomIdeas::open);
    }
    private static void list(Desk d,Scene scene,boolean missing) {
        d.page(scene.title(),scene.art(),missing?"Still to try":"Workshop designs",
            "A star marks any design you’ve placed. Visit a piece for its plan or price. Use as many as you like.","Furniture");
        photo(d);
        d.button("star",missing?"All designs":"New to me",missing?"Show the complete list":"Hide designs I’ve placed",
            ()->d.replace(b->list(b,scene,!missing)));
        int count=0;
        for(var key:scene.pieces()) {
            boolean done=d.diary().discoveries.contains("built:"+key);
            if(missing && done)continue;
            var piece=Workshop.get(key);
            int packed=d.player().getInventory().countItem(piece.item());
            String status=(done?"★  ":"")+(packed>0?packed+" in bag":piece.cost()+" Petals  ·  "+piece.count()+" per order");
            d.link(icon(piece.item()),piece.name(),status,b->Catalogue.detail(b,piece));
            count++;
        }
        if(count==0)d.note("flower","Tried them all","Time for your own spin");
    }
}
