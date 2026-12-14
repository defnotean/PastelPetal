package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.studio.MusicBox;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.season.*;
import ca.defnotean.pastelpetal.social.Social;
import java.util.*;
import net.minecraft.world.item.ItemStack;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.journal.Desk.icon;

/** The awakening pool is opt-in. A player can read every chapter objective before choosing. */
public final class OriginBook {
    private OriginBook(){}
    private static final String[] PERKS={
        "Your two gifts, personal story and natural traits",
        "Unlock the second row of eight colors for this origin",
        "Wear a special form with its own animation",
        "Your gifts recover 25% faster",
        "Your crown, longer duets and story keepsakes"
    };
    public static void open(Desk d){
        var c=d.diary().origins;
        var o=c.current();
        if(o==null){
            d.page("Petalborn","origins/pool","The wishing pool",
                "Thirteen reflections drift across the water. Choose one, or play just as you are. Change for free. Your stories wait for you.","At the water");
            d.link("origins/blossom_seal","Choose an origin","Meet thirteen paths",OriginBook::selection);
            d.link("star","How it works","Gifts, stages and changing",OriginBook::help);
            d.link("lock","Hidden paths",c.secretCount()+" / 3 discovered",OriginBook::hidden);
            d.link("note","My stories",c.paths.size()+" begun",OriginBook::shelf);
            d.button("home","Maybe later","Keep playing as you are",d::close);
            return;
        }
        var path=c.path();
        var desc=path.next()<4?o.leaves.get(path.next()).hint():"Your story is complete. Play its tune, print a keepsake or try another reflection.";
        d.page("Petalborn",o.art(),o.title+"  ·  "+STAGES.get(path.stage()-1),desc,"Stage "+path.stage()+" of 5");
        var pond=Harmony.pond(d.player());
        if(pond!=null)d.link(icon(OriginItems.LILY),"Moonpool dance",pond.instruction(d.player()),Harmony::open);
        d.link(o.seal(),"My gifts","Powers and shortcuts",OriginBook::powers);
        d.row("note","My story",o.book,(path.stage()-1)*25,()->d.go(OriginBook::story));
        d.link("wardrobe","My traits","Change your appearance",OriginBook::traits);
        extra(d,o);
        if(path.stage()==5)d.link(o.seal(),"Story keepsakes","Card, tune and epilogue",a->keepsakes(a,o));
        d.link("friends","Origin duets","Magic with a friend",Harmony::open);
        d.link("origins/blossom_seal","Change origin","Free ritual  ·  Keep all progress",OriginBook::selection);
        d.link("lock","Hidden paths",c.secretCount()+" / 3 discovered",OriginBook::hidden);
        d.link("star","Growth stages","What you unlock",OriginBook::growth);
        d.link("settings","Origin settings","Optional weakness and rest",OriginBook::options);
        d.link("note","My stories",c.paths.size()+" begun",OriginBook::shelf);
    }
    private static void help(Desk d){
        d.page("A new reflection","origins/dawn","Start when you like",
            "Pick an origin and an opening color. The ritual is free. You can change back, or rest your gifts entirely, without losing a chapter.","What to expect");
        d.note("star","Use a gift","Use the gift key alone or while sneaking. Check Controls for your key.");
        d.note("note","Four chapters","Earn them in any order");
        d.note("wardrobe","Five stages","Color, form, speed and light");
        d.note("lock","Weaknesses","Off unless you choose them");
        d.link("origins/blossom_seal","Choose an origin","Compare the paths",OriginBook::selection);
        d.link("settings","Controls","Check the gift key",Journal::settings);
    }
    static void selection(Desk d){
        var c=d.diary().origins;
        d.page("Choose an origin","origins/pool","The wishing pool",
            "Read about a gift before choosing it. You will keep your outfits, home and progress when you change.","Reflections");
        for(var o:ALL)if(c.unlocked(o)){
            var path=c.path(o);
            String hint=path==null?o.main:STAGES.get(path.stage()-1)+"  ·  "+(c.current()==o?"Current":"Return");
            d.link(o.seal(),o.title,hint,a->preview(a,o));
        }
        d.link("lock","Hidden paths",c.secretCount()+" / 3 discovered",OriginBook::hidden);
        if(c.current()!=null)d.link("home","Rest my gifts","Play without an origin",OriginBook::rest);
    }
    public static void preview(Desk d,Origin o){
        var c=d.diary().origins;
        if(!c.unlocked(o)){hidden(d);return;}
        d.page(o.title,o.art(),o.book,o.passive,"This path");
        if(c.current()==o)d.link(o.seal(),"My gifts","Your current origin",OriginBook::powers);
        else if(c.path(o)!=null)d.link(o.seal(),"Return to this path","Keep traits and story",a->oath(a,o,c.path(o).twilight));
        else d.link(o.seal(),"Begin ritual","Choose your first color",a->ritual(a,o));
        d.link("wardrobe","Try in mirror","Colors and transformations",new Fitting(o));
        d.note("star",o.main,"First gift");
        d.note("star",o.second,"Second gift");
        d.link("note","Read the story","See all four discoveries",a->chapters(a,o));
        d.note("lock","Optional weakness",o.weakness);
        d.link("origins/blossom_seal","All origins","Keep looking",OriginBook::selection);
    }
    private static final class Fitting implements Desk.Page {
        private final Origin origin;
        private boolean moon,form,animal;
        Fitting(Origin origin){this.origin=origin;}
        @Override public void draw(Desk d){
            var c=d.diary().origins;
            if(!c.unlocked(origin)){hidden(d);return;}
            int style=Traits.preset(origin,moon);
            int flags=animal?(origin==KITSUNE?Spirit.FOX:Spirit.CURL):form?Spirit.FORM:0;
            d.page(origin.title,"avatar",animal?(origin==KITSUNE?"Fox form":"A little nap"):form?origin.form():Traits.Slot.COLOR.worn(style),
                "Try the starting looks. Drag to turn or open the mirror. Your own traits and story stay as you left them.","Fitting room");
            d.reflection(Spirit.pack(origin,form?3:1,style,flags));
            d.button("origins/tint_"+Traits.Slot.COLOR.index(Traits.preset(origin,false)),"Sunrise",
                (moon?"":"★  ")+Traits.Slot.COLOR.worn(Traits.preset(origin,false)),()->moon=false);
            d.button("origins/tint_"+Traits.Slot.COLOR.index(Traits.preset(origin,true)),"Twilight",
                (moon?"★  ":"")+Traits.Slot.COLOR.worn(Traits.preset(origin,true)),()->moon=true);
            d.button(origin.seal(),"Special form",form?"★  "+origin.form():"Try "+origin.form()+"  ·  Stage 3",()->{
                form=!form;animal=false;
            });
            if(origin==KITSUNE || origin==FELINE)d.button(origin.seal(),origin==KITSUNE?"Fox form":"Curl up",
                animal?"Try two feet again":"Try this gift",()->{animal=!animal;form=false;});
            if(c.current()==origin)d.link("wardrobe","My traits","Return to your own look",OriginBook::traits);
            else if(c.path(origin)!=null)d.link(origin.seal(),"Return to this path","Keep your saved traits",a->oath(a,origin,c.path(origin).twilight));
            else d.link(origin.seal(),"Begin ritual","Choose your first color",a->ritual(a,origin));
            d.link("note","All origins","Keep looking",OriginBook::selection);
        }
    }

    private static void ritual(Desk d,Origin o){
        d.page("The first ripple","origins/dawn",o.title,o.prologue,"Choose a light");
        for(int i=0;i<2;i++){
            boolean moon=i==1;
            String color=Traits.Slot.COLOR.worn(Traits.preset(o,moon));
            d.link(moon?"origins/moth_seal":"origins/honey_seal",moon?"Twilight":"Sunrise",color+"  ·  Starting color",a->oath(a,o,moon));
        }
        d.note("flower","A first color","Change your traits any time");
        d.button("home","Go back","Leave the water still",d::back);
    }
    private static void oath(Desk d,Origin o,boolean moon){
        var before=d.diary().origins.current();
        if(!d.diary().origins.unlocked(o) || before==o){open(d);return;}
        var path=d.diary().origins.path(o);
        d.page("At the wishing pool",moon?"origins/twilight":"origins/dawn",o.title,
            path==null?(moon?"The first star touches your palm.":"The sun leaves a ribbon of light on the water.")+
                " Your reflection is ready. The choice is free and reversible.":"The water remembers you. Your colors, stage and story are still here.",
            "Make a wish");
        d.button(o.seal(),"Awaken as "+o.title,path==null?"Start your story":"Continue your story",()->{
            if(current(d.player())!=before || !d.diary().origins.unlocked(o)){d.home();return;}
            String result=awaken(d.player(),o,moon);
            if(current(d.player())!=o){d.say(result);return;}
            d.root(OriginBook::welcome);
        });
        d.button("home","Not yet","Keep my current gifts",d::back);
        d.note("wardrobe","Keep my wardrobe","Outfits stay separate");
        if(before!=null)d.note(before.seal(),before.title,"Return to this story any time");
    }
    static void welcome(Desk d){
        var o=current(d.player());
        if(o==null){open(d);return;}
        var path=book(d.player()).path();
        d.page(o.title,"origins/awakening",STAGES.get(path.stage()-1)+"  ·  "+o.book,
            o.prologue,"Your first step");
        d.preview(o.id);
        d.link(o.seal(),"Step through","Meet your gifts",OriginBook::open);
        d.link("wardrobe","See my reflection","Turn and change your traits",OriginBook::traits);
        d.link("note","My story","Read your first clue",OriginBook::story);
        d.button("home","Back to the world","Try your gift",d::close);
    }
    static void powers(Desk d){
        var o=current(d.player());
        if(o==null){open(d);return;}
        d.page("My gifts",o.art(),o.title,o.passive,"Use a gift");
        var dance=Harmony.pond(d.player());
        if(dance!=null)d.link(icon(OriginItems.LILY),"Moonpool dance","Play or leave your dance",Harmony::open);
        d.giftShortcuts();
        d.button(o.seal(),o.main,"Gift key",()->cast(d,o,false));
        d.button("star",o.second,"Sneak + gift key",()->cast(d,o,true));
        extra(d,o);
        guideLink(d);
        d.link("note","My story","See all four clues",OriginBook::story);
        d.note("friends","Duet gift",o.duet);
        d.link("settings","Origin settings","Optional weakness",OriginBook::options);
    }
    private static void guideLink(Desk d){
        String mode=switch(d.diary().origins.guidance){
            case 1->"Gift keys and timers";
            case 2->"Your next clue";
            case 3->"Gifts and a clue";
            default->"Off  ·  Pin keys or clues";
        };
        d.link("note","On-screen guide",mode,OriginBook::guide);
    }
    private static void guide(Desk d){
        var c=d.diary().origins;
        var o=c.current();
        if(o==null){open(d);return;}
        var path=c.path();
        var step=path.tracked();
        boolean gifts=(c.guidance&1)!=0,story=(c.guidance&2)!=0;
        String goal=step<4?o.leaves.get(step).summary():Epilogue.earned(d.diary(),o)?"All chapters complete":Epilogue.of(o).frame();
        d.page("On-screen guide",o.art(),goal,
            "Keep a small note in the corner as you play. Pin a chapter in My story, or let the guide pick the next clue. Only you can see it.","Show while playing");
        d.button(o.seal(),"Gift keys",gifts?"On  ·  Keys and timers":"Off",()->{
            c.guidance^=1;refresh(d.player());
        });
        d.button("note","Story clue",story?"On  ·  Follow this path":"Off",()->{
            c.guidance^=2;refresh(d.player());
        });
        if(path.bookmark!=0)d.button("star","Follow in order","Start with the first open clue",()->{
            path.bookmark=0;c.guidance|=2;refresh(d.player());
        });
        d.link("note","My story","Choose a chapter",OriginBook::story);
        if(c.guidance!=0)d.button("home","Hide guide","Turn off both hints",()->{
            c.guidance=0;refresh(d.player());
        });
    }
    private static void cast(Desk d,Origin o,boolean alt){
        if(current(d.player())!=o){d.home();return;}
        if((o==HUMAN && alt || (o==SUGAR || o==WITCH) && !alt) && Harmony.pond(d.player())==null){
            d.go(CraftMagic::open);return;
        }
        d.close();
        use(d.player(),alt);
    }
    static void extra(Desk d,Origin o){
        var c=d.diary().origins;
        switch(o){
            case FAIRY -> d.link("flower","Garden colors",Integer.bitCount(c.blooms)+" / 8 grown",OriginBook::flowers);
            case FELINE -> d.link("stars/1","Moon song","Night sky and forecast",Stargazing::open);
            case SIREN -> d.link(icon(OriginItems.PEARL),"Ocean song","Learn to find pearls",a->souvenir(a,o));
            case SPRITE -> {
                if(c.friend>=0)d.button(FieldKind.WOODS.get(c.friend).art(),"Walk together",FieldKind.WOODS.get(c.friend).title,()->d.say(GreenMagic.visit(d.player())));
                d.link("field/mouse","Woodland friends","Snacks and habitats",FieldGuide::woods);
                d.link(icon(OriginItems.MOREL),"Hidden mushrooms","Find a golden cap",a->souvenir(a,o));
            }
            case CELESTIAL -> {
                d.link("star","Make a wish",LightMagic.WISHES.get(Math.min(c.path().choice,2)),a->choose(a,o,"Shooting stars",
                    "During a meteor shower your wishes last longer. Choose a blessing, then call a falling star under open sky.",
                    LightMagic.WISHES,List.of("Slow falling","Regeneration","Speed")));
                d.link("stars/0","Star chart",Integer.bitCount(c.signs)+" bearings traced with magic",Stargazing::open);
            }
            case DREAM -> {
                d.link("origins/dream_seal","Last dream",c.dream==0?"Sleep or weave one":c.dream==1?"A letter to open":"A delivery for you",Dreaming::page);
                d.link("field/rose","Butterfly companion","Choose a visitor",a->choose(a,o,"Butterfly post","Call one butterfly to join you for a few minutes.",
                    FieldKind.WINGS.stream().map(k->k.title).toList(),FieldKind.WINGS.stream().map(k->k.where).toList()));
            }
            case SUGAR,WITCH,HUMAN -> d.link(o.seal(),o==HUMAN?"Sewing basket":o==SUGAR?"Sugar kitchen":"Herb basket","Your recipes",CraftMagic::open);
            case KITSUNE -> d.link(o.seal(),"Fox form","Pouncing and doubles",a->souvenir(a,o));
            case HONEY -> d.link("flower","Honeycomb",c.nectar+" / 3 kinds of nectar",a->souvenir(a,o));
            case CRYSTAL -> d.link(icon(OriginItems.CRYSTALS.get(0)),"Lapidary","Four glowing designs",OriginBook::gems);
            case CLOUD -> d.link(o.seal(),"Little weather","Choose a local forecast",a->choose(a,o,"Little weather",
                "Choose a spell for a small patch of sky. Use your second gift outside. The rest of the world keeps its weather.",
                List.of("Shower","Sunbreak","Flurry"),List.of("Water a small garden","Warmth and a breeze","Cool off and drift gently")));
            case MOTH -> d.link(o.seal(),"Trailhead",c.homeWorld.isEmpty()?"Mark a place":c.homeX+", "+c.homeY+", "+c.homeZ,a->souvenir(a,o));
            case OTTER -> d.link(icon(OriginItems.SHELL),"Skip stones","Best  ·  "+d.diary().count("stone_skips"),a->souvenir(a,o));
            case STAG -> d.link("stars/0","Aurora watch","Find the northern lights",Stargazing::open);
        }
    }
    private static void souvenir(Desk d,Origin o){
        String tip=switch(o){
            case HONEY->"Call a bee. Gather pollen from a flower, then pollinate a crop or small flower. After three varieties, look away and harvest with an empty bottle. A full hive also works.";
            case SIREN->"Sing close above sand, gravel or clay while underwater. A Humming Pearl holds a note of your song. Use it for a short underwater breath or send it to a friend.";
            case OTTER->"Slide over water or dive by sand, gravel or clay for a River Shell. For long skips, face a pool and throw just below the horizon. A low throw bounces best.";
            case SPRITE->"Listen on soil by a tree, then walk up to the golden cap and listen again. A Glow Morel gives night vision. Try podzol or mycelium too.";
            case KITSUNE->"Use your first gift on the ground to change shape. Jump and use it again to pounce. Send out your doubles, run four blocks away and return before the fire fades.";
            case MOTH->"Mark a trailhead on dry ground. Use your second gift to light a trail home. Hold an item to replace a distant marker. The trail points the way. Choose safe footing as you go.";
            default->o.passive;
        };
        d.page(o.title,o.art(),o.book,tip,"Field notes");
        if(o==HONEY){
            for(var id:d.diary().origins.pollen)d.note("item:"+id,"Nectar",Desk.human(id.substring(id.indexOf(':')+1)));
            d.note("coffee","One jar","Bring a glass bottle and leave room in your bag");
        }
        if(o==MOTH)d.note("home","Trailhead",d.diary().origins.homeWorld);
        d.link("star","My gifts","Back to magic",OriginBook::powers);
        d.link("note","My story","Four discoveries",OriginBook::story);
    }
    private static void gems(Desk d){
        d.page("Lapidary",CRYSTAL.art(),"Light and glass","Listen for exposed minerals. Use one glass block to cut a crystal from the light. The stone stays in place.","Four facets");
        String[] from={"Amethyst or coal","Emerald or copper","Diamond or lapis","Gold or iron"};
        for(int i=0;i<4;i++)d.note(icon(OriginItems.CRYSTALS.get(i)),OriginItems.GEM_NAMES.get(i),from[i]);
        d.link("star","My gifts","Use a gift",OriginBook::powers);
    }
    private static void choose(Desk d,Origin o,String title,String tip,List<String> names,List<String> hints){
        if(current(d.player())!=o){open(d);return;}
        var path=d.diary().origins.path();
        d.page(title,o.art(),o.title,tip,"Choose one");
        for(int i=0;i<names.size();i++){
            int option=i;
            String art=o==DREAM?FieldKind.WINGS.get(i).art():o.seal();
            d.button(art,names.get(i),(option==path.choice?"★  ":"")+hints.get(i),()->{
                if(current(d.player())==o){path.choice=option;refresh(d.player());}
            });
        }
    }
    private static void flowers(Desk d){
        var c=d.diary().origins;
        if(c.current()!=FAIRY){open(d);return;}
        d.page("Garden colors",FAIRY.art(),Integer.bitCount(c.blooms)+" / 8 grown",
            "Select a wildflower. Aim at an open spot on grass, moss or soil and use your second gift.","Choose a bloom");
        for(int i=0;i<GreenMagic.FLOWERS.size();i++){
            int n=i;var flower=GreenMagic.FLOWERS.get(i);
            d.button(icon(flower),Labels.item(new ItemStack(flower)),c.path().choice==n?"Current":(c.blooms&1<<n)!=0?"Already grown":"Try this one",()->{
                if(c.current()==FAIRY){c.path().choice=n;d.changed();}
            });
        }
    }
    private static void shelf(Desk d){
        var c=d.diary().origins;
        d.page("My stories","origins/twilight","Your little library",
            "Four discoveries and five stages in each story. Old chapters stay here while you explore another path.","Reading room");
        if(c.paths.isEmpty())d.link("origins/blossom_seal","Choose an origin","Begin a new story",OriginBook::selection);
        for(var o:ALL)if(c.path(o)!=null)d.link(o.seal(),o.book,o.title+"  ·  "+(c.path(o).stage()-1)+" / 4",a->chapters(a,o));
    }
    static void story(Desk d){
        var o=current(d.player());if(o==null){open(d);return;}
        chapters(d,o);
    }
    private static void chapters(Desk d,Origin o){
        var path=d.diary().origins.path(o);
        d.page(o.book,o.art(),o.title,o.prologue,"Your chapters");
        for(int i=0;i<4;i++){
            int step=i;
            var leaf=o.leaves.get(i);boolean done=path!=null&&path.earned(i);
            d.link(done?"star":"note",leaf.title(),done?"Read the story":leaf.summary(),a->{
                boolean read=path!=null && path.earned(step);
                a.page(leaf.title(),o.art(),read?"A memory":"A discovery",read?leaf.story():leaf.hint(),"Your story");
                if(!read && current(a.player())==o && path!=null){
                    var c=a.diary().origins;
                    boolean pinned=(c.guidance&2)!=0 && path.bookmark==step+1;
                    a.button("note",pinned?"Unpin chapter":"Pin this chapter",pinned?"Hide the clue":"Follow on screen",()->{
                        if(c.current()!=o || path.earned(step))return;
                        path.bookmark=pinned?0:step+1;
                        if(pinned)c.guidance&=~2;else c.guidance|=2;
                        refresh(a.player());
                        a.say(pinned?"Clue hidden":"Pinned to your guide");
                    });
                    a.link(o.seal(),"My gifts","How to play",OriginBook::powers);
                    extra(a,o);
                }else if(current(a.player())!=o)a.link(o.seal(),"Visit this path",o.title,b->preview(b,o));
                if(read)a.link("note","How I found it",leaf.summary(),q->{
                    q.page(leaf.title(),o.art(),"A discovery",leaf.hint(),"Field notes");
                    q.button("note","Read the story",o.book,q::back);
                    if(current(q.player())==o){
                        q.link(o.seal(),"My gifts","Use an ability",OriginBook::powers);
                        extra(q,o);
                    }
                });
                a.button("home","All chapters",o.book,a::back);
            });
        }
        Epilogue.link(d,o);
        if(current(d.player())==o)guideLink(d);
        if(path!=null && path.stage()==5)d.link(o.seal(),"Story keepsakes","Card, sticker and tune",a->keepsakes(a,o));
        if(path!=null)d.link("star","Stage "+path.stage()+" of 5",STAGES.get(path.stage()-1),a->growth(a,o));
        if(current(d.player())==o)d.link(o.seal(),"My gifts","Use an ability",OriginBook::powers);
    }
    private static void keepsakes(Desk d,Origin o){
        if(MusicBox.storyTune(d.diary(),o)==null){open(d);return;}
        var card=CardBook.cards().get(CardBook.CLASSIC+o.ordinal());
        d.page("Story keepsakes",card.art(),o.book,
            "Your story has a song now. Copy it for a friend, hang a print at home or seal a letter with your new sticker.","Radiant");
        d.link(card.sticker(),"Card and sticker","Print or send a copy",a->CardBook.story(a,o));
        d.link("note","Story tune",o.form(),a->MusicBox.storyScore(a,null,o));
        Epilogue.link(d,o);
        d.link(o.seal(),"Read again","All four chapters",a->chapters(a,o));
        d.link("house","Wishing pool","Find another story",OriginBook::open);
    }
    private static void growth(Desk d){
        var o=current(d.player());if(o==null){open(d);return;}
        growth(d,o);
    }
    private static void growth(Desk d,Origin o){
        var path=d.diary().origins.path(o);
        int stage=path==null?0:path.stage();
        d.page("Growth stages",o.art(),o.title,"Each new discovery brings your origin one stage further. Reach them in any order.","Stages");
        for(int i=0;i<5;i++)d.note(stage>i?"star":"lock",(i+1)+"  "+STAGES.get(i),PERKS[i]);
        if(stage==5)d.link(o.seal(),"Story keepsakes","Card, sticker and tune",a->keepsakes(a,o));
        if(current(d.player())==o)d.link(o.seal(),"My story","What to try next",OriginBook::story);
    }
    static void traits(Desk d){
        var c=d.diary().origins;var path=c.path();
        if(path==null){open(d);return;}
        var o=c.current();
        d.page("My traits","avatar",o.title,"Drag to turn. These details stay with this origin. Try the mirror to see them up close.","Appearance");
        for(var slot:Traits.Slot.values())d.link(slot.sample(path.traits),slot.title,slot.worn(path.traits),a->closet(a,o,slot));
        Harmony.linkBands(d);
        if(path.stage()>=3)d.button("star","Special form",o.form()+(path.radiant?"  ·  On":"  ·  Off"),()->{
            if(current(d.player())==o && path.stage()>=3){path.radiant=!path.radiant;refresh(d.player());}
        });
        else d.note("lock","Special form",o.form()+"  ·  Stage 3");
        d.button("note","Restore traits","Your original design",()->{
            if(c.current()==o){path.traits=Traits.preset(o,path.twilight);path.radiant=false;path.band=0;refresh(d.player());}
        });
        d.button("home","Hide all traits","Wear just your outfit",()->{
            if(c.current()==o){path.traits=Traits.Slot.COLOR.with(0,Traits.Slot.COLOR.index(path.traits));path.radiant=false;path.band=0;refresh(d.player());}
        });
    }
    static void closet(Desk d,Origin o,Traits.Slot slot){
        if(current(d.player())!=o){open(d);return;}
        var path=book(d.player()).path();
        d.page(slot.title,"avatar",slot.worn(path.traits),"Select to wear it. Each origin remembers its own colors and traits.","Your design");
        for(int i=0;i<slot.choices.size();i++){
            int k=i;boolean locked=slot==Traits.Slot.COLOR && i>=8 && path.stage()<2 && i!=Traits.Slot.COLOR.index(Traits.preset(o,path.twilight));
            String art=slot.icon(i);
            d.row(locked?"lock":art,slot.choices.get(i),locked?"Stage 2":slot.index(path.traits)==i?"Current":"Try on",-1,locked?null:()->{
                if(current(d.player())==o){path.traits=slot.with(path.traits,k);refresh(d.player());}
            });
        }
    }
    private static void clue(Desk d,String label,String next,boolean done){
        d.note(done?"star":"note",label,done?"Found":next);
    }
    private static void clueList(Desk d,int id){
        var p=d.player();var book=d.diary();
        switch(id){
            case 0 -> {
                clue(d,"Night visitor","Study one of the three",metNightVisitor(book));
                clue(d,"Open the net","Release an insect",book.count("released")>0);
                clue(d,"Nightfall","Overworld after dark",Passage.night(p));
                d.link("field/moon","Insect guide","Encounters and nets",FieldGuide::bugs);
            }
            case 1 -> {
                int fish=book.count("fish");
                clue(d,"Aquarium",fish+" / 2 different species",fish>=2);
                clue(d,"A deep breath","Dive in a river or sea",riverSwim(p));
                d.link("stickers/35","Lagoon friends","Visit two species",ca.defnotean.pastelpetal.collection.Lagoon::open);
            }
            case 2 -> {
                int signs=Stargazing.count(book);
                clue(d,"A shared snack","Feed a woodland visitor",book.count("fed")>0);
                clue(d,"Three signs",signs+" / 3 constellations",signs>=3);
                var sky=Stargazing.conditions(p);
                boolean glow=Passage.night(p) && SkyDates.lights(p.level().getOverworldClockTime());
                clue(d,"Aurora watch",glow?sky:"Wait for an aurora",glow && sky==null);
                d.link("field/mouse","Woodland friends","Find a favorite snack",FieldGuide::woods);
                d.link("star","Night sky","See the forecast",Stargazing::open);
            }
        }
    }
    private static void hidden(Desk d){
        var c=d.diary().origins;
        d.page("Hidden paths","origins/twilight",c.secretCount()+" / 3 found",
            "Discover these paths in the Overworld. Your field notes count even while you rest your gifts.","Three clues");
        String[] clues={"Study a Dusk Moth, Pearl Moon Moth or Honey Firefly. Release an insect from a net. Wait for nightfall.",
            "Keep two different aquarium species, then dive into a river or an ocean.",
            "Feed a woodland friend and trace three signs. On a clear aurora night, look above the horizon under open sky."};
        for(int i=0;i<3;i++){
            var o=ALL.get(OPEN+i);
            if(c.unlocked(o)){d.link(o.seal(),o.title,"A new reflection",a->preview(a,o));continue;}
            int n=i;
            String name=List.of("On quiet wings","Under the river","Northern lights").get(i);
            d.link("lock",name,clues[i],a->{
                if(c.unlocked(o)){preview(a,o);return;}
                a.page(name,"origins/twilight","A hidden path",clues[n],"Field notes");
                clueList(a,n);
                a.button("note","Check again","Refresh these clues",()->examine(a.player()));
            });
        }
        d.button("note","Check again","Refresh your field notes",()->examine(d.player()));
    }
    private static void options(Desk d){
        var c=d.diary().origins;var o=c.current();var path=c.path();
        if(path==null){open(d);return;}
        d.page("Origin settings",o.art(),"Optional weakness",o.weakness+". You can change this at any time. Your choices stay with this path.","Just for you");
        d.button("lock","Optional weakness",path.weakness?"On":"Off",()->{
            if(c.current()==o){path.weakness=!path.weakness;refresh(d.player());}
        });
        guideLink(d);
        d.link("settings","Journal settings","Motion, controls and sound",Journal::settings);
        d.link("origins/blossom_seal","Change origin","Free ritual",OriginBook::selection);
        d.link("home","Rest my gifts","Play without an origin",OriginBook::rest);
    }
    static void rest(Desk d){
        var o=current(d.player());
        d.page("Still water","origins/pool","Rest your gifts?","You will play without an active origin. Your previous stories and traits stay safe.","A little pause");
        d.button("home","Rest now","Keep all stories",()->{
            if(o!=null && current(d.player())==o)d.say(awaken(d.player(),null,false));
            d.root(OriginBook::open);
        });
        d.button("star","Keep my gifts","Leave everything as it is",d::back);
    }
}
