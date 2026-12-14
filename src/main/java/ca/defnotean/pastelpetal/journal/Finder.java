package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.cafe.*;
import ca.defnotean.pastelpetal.collection.*;
import ca.defnotean.pastelpetal.entity.PetJournal;
import ca.defnotean.pastelpetal.fashion.*;
import ca.defnotean.pastelpetal.gameplay.CozyGachaSystem;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.season.*;
import ca.defnotean.pastelpetal.social.*;
import ca.defnotean.pastelpetal.studio.*;
import java.text.Normalizer;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;

/** Search public journal destinations. Never index another player's messages, pet names or album. */
final class Finder {
    private Finder() {}
    private static final int LIMIT=40;
    private static final Pattern ACCENTS=Pattern.compile("\\p{M}+");
    private static final Pattern SEPARATOR=Pattern.compile("[^a-z0-9]+");
    record Topic(String icon,String title,String hint,String words,Desk.Page page) {}
    record Result(String title,int rank,Consumer<Desk> add) {}
    private static Topic topic(String icon,String title,String hint,String words,Desk.Page page) {
        return new Topic(icon,title,hint,words,page);
    }

    private static final List<Topic> TOPICS=List.of(
        topic("trips/0","Day trips","Guided adventures","outing quest beginner start souvenir frame tutorial",DayTrips::open),
        topic("profile","Profile","Basket, titles and bag","starter basket kit gift backpack equip title name",Journal::profile),
        topic("quests","Crafting guide","Recipes and supplies","ingredients materials recipe make building craft",CraftGuide::open),
        topic("pets","Pets","Meet your companions","pet care cat kitty dog corgi fox moose bunny rabbit fairy feed carry play collar petting friend lost find personality",PetJournal::open),
        topic("settings","Controls","View and change shortcuts","keybind bind mapping key binds keyboard shortcuts hotkeys camera backpack journal controls settings conflict",Journal::controls),
        topic("settings","Settings","Journal and accessibility","theme color palette contrast motion sound quiet volume particles accessibility atmosphere",Journal::settings),
        topic("friends","Friends","Meet and play together","invite social hug duo high five dance piggyback hold hands sleepover together gift friend adventure quilt patch friendship",Friends::open),
        topic("lock","Privacy","Who can contact you","mute block settings profile visits teleport requests invite permission mail gifts",Friends::privacy),
        topic("note","Mailbox","Send a letter or gift","write message post mail present parcel offline",Mail::open),
        topic("friends","Invitations","Check your inbox","social pending requests accept visit",Invitations::list),
        topic("date","Celebrations","Mark a special day","birthday anniversary party friend",Friends::celebrations),
        topic("friends","Emotes","Wave, blush or twirl","solo dance animation pose star tea heart cheer",Journal::emotes),
        topic("camera","Memories","Camera and albums","selfie photo print picture sticker filter postcard share memory album friends viewfinder lens timer shutter pose",Journal::memories),
        topic("field/azure","Photo walks","Your nature album","album animal wildlife pet insect portrait butterfly camera walk collage daylight nightfall",ca.defnotean.pastelpetal.photo.Albums::walks),
        topic("note","Pocket Sketchpad","Private drawing studio","draw doodle sketch pixel art painting brush canvas pattern palette mirror pencil paint",ca.defnotean.pastelpetal.photo.Albums::sketchpad),
        topic("note","My scrapbook","Private pages on this device","collage diary note journal photo album sticker write memories",ca.defnotean.pastelpetal.photo.Albums::scraps),
        topic("note","Milestones","Your recent memories","story memories diary history",Journal::milestones),
        topic("wardrobe","Wardrobe","Hair, nails and clothes","fashion style salon outfit dress dye color accessory shoes skirt wings",Salon::open),
        topic("wardrobe","Saved outfits","Revisit a favorite","fashion wardrobe look preset save style slot",Salon::saved),
        topic("flower","Face studio","Cheek art and glasses","blush freckles cheeks makeup rouge dye hair earrings shades",Salon::face),
        topic("swatch0","Nail bar","Polish and manicures","lacquer nails color french glitter salon tips",Salon::nails),
        topic("profile","Vanity mirror","See your outfit","dressing mirror profile title aura emote style vanity",Journal::vanity),
        topic("star","Aura","Change your sparkles","trail glow particle effect sparkle color magic",Journal::auras),
        topic("star","Treasures","Secret accessories","fashion unlock mystery secret cosmetic reward",Treasures::open),
        topic("house","Home","Your room report","sanctuary decoration tier bonus rest score cozy house tea",Journal::room),
        topic("home","Furniture","Browse by room","interiors decor home living kitchen lounge bedroom bath garden studio cafe decorating",Catalogue::rooms),
        topic("house","Room ideas","Eight furnished examples","lookbook room decorating build guide house interiors inspiration plan pin",RoomIdeas::open),
        topic("note","Blueprints","Design collection","plan drawing paper sketch learn furniture",Blueprints::open),
        topic("coffee","Cookbook","Drinks, baking and menus","cafe cook recipe tea coffee cake strawberry food bake dessert kitchen bakery drink",Cookbook::open),
        topic("coffee","Mixing counter","Pour two flavors","mix blend drink syrup juice shake barista stir swirl layer mocktail coffee espresso latte milkshake boba soda refresher",MixingCounter::open),
        topic("star","Tasting book","Drinks and regulars","taste drink mix blend cards pair recipes usual barista",TastingBook::open),
        topic("mixing/swirl","Mix together","Share two drinks","mix drinks swap taste trade friends cheers half party duet syrup",HalfAndHalf::open),
        topic("friends","Recipe swap","Study a treat in your bag","learn dessert gift drink cake favorites card recipe copy",ca.defnotean.pastelpetal.cafe.RecipeSwap::open),
        topic("coffee","Running a café","Serve your guests","cafe shop order tip counter visitor menu business",Cafe::guide),
        topic("coffee","Regulars","The café guest book","regular guest cafe visitor story melody music mallow maple nori clover pip juniper",Guestbook::open),
        topic("gift","Picnics","Pack a basket","party friends share picnic blanket outdoor lunch",Picnic::guide),
        topic("flower","Gardening","Flowers and pressing","botany seed press plant garden grow flower window box bouquet vase",Garden::open),
        topic("flower","Perfumery","Blend a scent","fragrance bottle perfume flower aura",Perfumery::open),
        topic("date","Calendar","This world’s seasons","event clock weather season today beacon year day time",Almanac::open),
        topic("star","World events","Beacon wishes","wishkeeper beacon sparks firefly festival starfall cafe rush sakura breeze timer",Almanac::event),
        topic("date","Festivals","Replay a favorite","season festival fair party picnic mini game stamp contest",Almanac::year),
        topic("star","Night sky","Stars and wishes","star constellation aurora shooting stargazing night sky",Stargazing::open),
        topic("bag","Marigold","A travelling shop","trade market merchant trader traveling shop",Marigold::visit),
        topic("flower","Collection","Browse keepsakes","album collections collect progress",CollectionBook::open),
        topic("gift","Plushie shelf","Meet the soft toys","plushie hug plush story toy shelf collection bunny",Plushies::open),
        topic("flower","Insects","Wings in the wild","butterfly moth bugs catch net jar release field guide",FieldGuide::bugs),
        topic("pets","Woodland friends","Wildlife guide","wild forest creature sketch animal visitor field guide",FieldGuide::woods),
        topic("star","Aquarium","Collect aquatic friends","fish tank lagoon bucket axolotl water aquatic",Lagoon::open),
        topic("note","Melodies","Music box collection","piano song score music compose tune melody instrument",MusicBox::collection),
        topic("note","Keepsake cards","Card collection","album set card collect tales",CardBook::open),
        topic("star","Stickers","Decorate photos and mail","stamp design print photo letters sticker",CardBook::stickers),
        topic("quests","Quests","Goals and rewards","challenges task quest daily reroll petals earn",Journal::quests),
        topic("boutique","Petal shop","Buy a specific item","shop price boutique petals buy spend clothes egg",Journal::shop),
        topic("origins/blossom_seal","Petalborn","Origins and gifts","origin origins awakening ceremony change powers gifts abilities traits magic epilogue story frame",ca.defnotean.pastelpetal.petalborn.OriginBook::open),
        topic("gift","Capsules","Prizes and odds","surprise mystery random boutique gacha rarity pity",Journal::capsules)
    );


    private static String fold(String s) {
        var plain=Normalizer.normalize(s,Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        return SEPARATOR.matcher(ACCENTS.matcher(plain).replaceAll("")).replaceAll(" ").strip();
    }

    private static int rank(String label,String terms,String phrase,String[] words) {
        String name=fold(label);
        if(name.equals(phrase))return 0;
        if(name.startsWith(phrase))return 1;
        if(name.contains(phrase))return 2;
        var searchable=name+" "+fold(terms);
        for(var word:words) {
            if(searchable.contains(word))continue;
            String stem=word.endsWith("ies")?word.substring(0,word.length()-3)+"y":
                word.length()>3 && word.endsWith("s")?word.substring(0,word.length()-1):word;
            if(!searchable.contains(stem))return -1;
        }
        return 3;
    }

    static List<Result> find(MinecraftServer server,String query) {
        var results=new ArrayList<Result>();
        var phrase=fold(query);
        if(phrase.isBlank())return List.of();
        var words=phrase.split(" ");
        for(var t:TOPICS) {
            int score=rank(t.title(),t.words()+" "+t.hint(),phrase,words);
            if(score>=0)results.add(new Result(t.title(),score,d->d.link(t.icon(),t.title(),t.hint(),t.page())));
        }
        for(var o:ca.defnotean.pastelpetal.petalborn.Origin.ALL)if(!o.secret()){
            int score=rank(o.title,"petalborn origin "+o.main+" "+o.second,phrase,words);
            if(score>=0)results.add(new Result(o.title,score,d->d.link(o.seal(),o.title,"Petalborn  ·  "+o.main,
                a->ca.defnotean.pastelpetal.petalborn.OriginBook.preview(a,o))));
        }
        for(var trip:DayTrips.ALL) {
            var tags=String.join(" ",trip.stops().stream().map(s->s.name()+" "+s.hint()).toList());
            int score=rank(trip.name(),"outing day trip "+trip.frame()+" "+tags,phrase,words);
            if(score>=0)results.add(new Result(trip.name(),score,d->d.link(trip.art(),trip.name(),
                "Day trip  ·  "+trip.frame(),a->DayTrips.trip(a,trip))));
        }
        var offers=new LinkedHashMap<Item,CozyGachaSystem.ShopEntry>();
        for(var room:RoomIdeas.ALL) {
            int score=rank(room.title(),"room ideas "+room.theme(),phrase,words);
            if(score>=0)results.add(new Result(room.title(),score,d->d.link(room.icon(),room.title(),
                room.theme()+"  ·  Room ideas",a->RoomIdeas.view(a,room))));
        }
        for(var offer:CozyGachaSystem.stock())offers.put(offer.item(),offer);
        for(var entry:CraftGuide.entries(server)) {
            var offer=offers.remove(entry.result());
            var piece=Workshop.get(entry.path());
            String kind=piece==null?"":piece.category()+" furniture";
            String terms=entry.path()+" craft recipe "+kind+(offer==null?"":" buy shop "+offer.displayName());
            int score=rank(entry.label(),terms,phrase,words);
            if(score<0)continue;
            String hint=offer!=null?"Recipe  ·  "+offer.price()+" Petals":"Recipe"+(piece!=null?"  ·  "+piece.category():"");
            results.add(new Result(entry.label(),score,d->d.link(Desk.icon(entry.result()),entry.label(),hint,
                a->CraftGuide.plan(a,entry.path()))));
        }
        for(var offer:offers.values()) {
            int score=rank(offer.displayName(),"shop buy "+offer.key(),phrase,words);
            if(score>=0)results.add(new Result(offer.displayName(),score,
                d->Journal.offer(d,offer,offer.displayName(),true)));
        }
        results.sort(Comparator.comparingInt(Result::rank).thenComparing(Result::title,String.CASE_INSENSITIVE_ORDER));
        return results;
    }

    static void open(Desk d) { draw(d,"",0); }

    private static void draw(Desk d,String query,int offset) {
        var results=find(d.server(),query);
        int count=results.size();
        if(offset>=count)offset=0;
        int end=Math.min(offset+LIMIT,count);
        var hint=query.isBlank()?"Try “bunny”, “café” or “swing”.\nCtrl + F opens Find.":
            count==0?"Try a shorter word. Search activities, trips, recipes or shop items.":
            "Matches for “"+query+"”. Choose a page or item to see more.";
        var sub=query.isBlank()?"Where to?":count==0?"No matches":
            count>LIMIT?(offset+1)+"–"+end+" of "+count:count+(count==1?" match":" matches");
        d.page("Find","finder",sub,hint,"Search the journal");
        d.finder();
        d.field("Activity or item",36,query);
        d.submitOnEnter();
        d.button("quests","Search","Press Enter or tap here",()->{
            String term=d.input();
            d.replace(b->draw(b,term,0));
        });
        if(results.isEmpty()) {
            for(var topic:TOPICS.subList(0,5))d.link(topic.icon(),topic.title(),topic.hint(),topic.page());
        } else {
            for(var match:results.subList(offset,end))match.add().accept(d);
            if(end<count)d.link("note","More results","See the next set",b->draw(b,query,end));
        }
    }
}
