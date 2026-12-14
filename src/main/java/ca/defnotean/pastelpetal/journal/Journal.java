package ca.defnotean.pastelpetal.journal;

import ca.defnotean.pastelpetal.command.CozyCommand;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.item.PlushieBackpackItem;
import ca.defnotean.pastelpetal.magic.AuraManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import static ca.defnotean.pastelpetal.journal.Desk.*;

public final class Journal {
    public static final String[] THEMES = {
        "Strawberry Milk", "Cottagecore", "Midnight Bloom", "Teddy Bear",
        "Ocean Pearl", "Lavender Dreams", "Matcha Cafe", "Cherry Noir"
    };
    private Journal() {}

    public static void contents(Desk d) {
        var p = d.profile();
        d.page("Cozy Journal", "meadow", d.player().getPlainTextName(),
            p.kitClaimed ? CozyProfileManager.getTitleDisplay(p.title) : "Starter Basket in Profile", "Contents");
        d.cover();
        d.link("profile", "Profile", "Titles, backpack and starter gifts", Journal::profile);
        d.link("wardrobe", "Wardrobe", "Personal style and auras", ca.defnotean.pastelpetal.fashion.Salon::open);
        d.link("pets", "Pets", "Meet your companions", ca.defnotean.pastelpetal.entity.PetJournal::open);
        int alerts=ca.defnotean.pastelpetal.social.Mail.unread(d.diary())+ca.defnotean.pastelpetal.social.Invitations.waiting(d.player());
        d.alerts(alerts);
        d.link("friends", "Friends", alerts>0?alerts+" waiting in your inbox":"Mail and shared stories", ca.defnotean.pastelpetal.social.Friends::open);
        d.link("quests", "Quests", "Your next little adventure", Journal::quests);
        d.link("boutique", "Boutique", "Spend your Petals", Journal::boutique);
        d.link("house", "Home", "Sanctuary report and decorating", Journal::room);
        d.link("camera", "Memories", "Your favorite moments", Journal::memories);
        d.link("coffee", "Cookbook", "Café, treats and picnics", ca.defnotean.pastelpetal.cafe.Cookbook::open);
        d.link("flower", "Collection", "Explore your keepsakes", ca.defnotean.pastelpetal.collection.CollectionBook::open);
        d.link("date", "Calendar", "Festivals, trading and stars", ca.defnotean.pastelpetal.season.Almanac::open);
        d.link("settings", "Settings", "Journal themes, sound and accessibility", Journal::settings);
    }

    public static void profile(Desk d) {
        var p = d.profile();
        d.page(d.player().getPlainTextName(), "avatar", CozyProfileManager.getTitleDisplay(p.title),
            p.questsCompleted + " quests finished\n" + p.totalGiftsGiven + " gifts sent", "My things");
        if (!p.kitClaimed) d.button("gift", "Starter Basket", "One free basket per world", () ->
            d.confirm("gift", "Welcome!", "Make space for 16 stacks. Your basket waits until everything fits.",
                "Claim my basket", () -> {
                    if (!CozyCommand.basketFits(d.player())) {d.say("Make room for your basket");return;}
                    if (CozyCommand.claimBasket(d.player()) == 1) {
                        d.diary().remember("Unpacked my very first basket.");
                        d.say("Your basket is here!");
                    }
                }));
        identity(d);
        d.link("origins/blossom_seal","Petalborn","Origins, gifts and stories",ca.defnotean.pastelpetal.petalborn.OriginBook::open);
        d.link("settings", "Preferences", "Make the journal yours", Journal::settings);
    }

    public static void vanity(Desk d) {
        CozyProfileManager.checkMilestoneTitles(d.player());
        d.page("Vanity mirror","avatar",CozyProfileManager.getTitleDisplay(d.profile().title),
            "Drag to turn. Use Mirror for a closer look at your outfit.","Getting ready");
        d.link("wardrobe","Wardrobe","Outfits and accessories",ca.defnotean.pastelpetal.fashion.Salon::open);
        d.link("flower","Face studio","Blush, freckles and more",ca.defnotean.pastelpetal.fashion.Salon::face);
        d.link("swatch0","Nail bar","Polish and patterns",ca.defnotean.pastelpetal.fashion.Salon::nails);
        identity(d);
        d.link("friends","Emotes","Twirl, wave or share a heart",Journal::emotes);
        d.link("profile","Profile","Gifts and achievements",Journal::profile);
        d.button("note","Profile in chat","Private summary",()->{d.close();BestieSocialSystem.sendProfile(d.player(),d.player());});
    }

    private static void identity(Desk d) {
        d.link("profile", "Choose a title", d.profile().unlockedTitles.size() + " unlocked", Journal::titles);
        d.link("friends", "Profile frames", "Wear a friendship frame", ca.defnotean.pastelpetal.social.Friends::frames);
        d.link("star", "Aura", AuraManager.displayName(AuraManager.getAura(d.player())), Journal::auras);
        d.button("bag", "Backpack", "Open the bag you are wearing", () -> {
            d.close();
            if (!PlushieBackpackItem.openWornBackpack(d.player())) PlushieBackpackItem.openBackpackSlotMenu(d.player());
        });
        d.button("wardrobe", "Change backpack", "Use the center slot to equip one", () -> {
            d.close();
            PlushieBackpackItem.openBackpackSlotMenu(d.player());
        });
    }

    public static void settings(Desk d) {
        Diary p = d.diary();
        d.page("Settings", "settings", "Make it yours", "Change the look and feel of your journal in this world.", "Preferences");
        d.link("flower", "Journal theme", THEMES[Math.floorMod(p.theme, THEMES.length)], Journal::themes);
        d.button("star", "Reduce motion", yes(p.simple), () -> { p.simple = !p.simple; d.changed(); Comfort.sync(d.player()); });
        d.button("profile", "High contrast", yes(p.contrast), () -> { p.contrast = !p.contrast; d.changed(); Comfort.sync(d.player()); });
        d.button("note", "Page sounds", yes(!p.silent), () -> { p.silent = !p.silent; d.changed(); Comfort.sync(d.player()); });
        d.link("meadow", "Atmosphere", "Nature, music and skies", Comfort::open);
        d.link("lock", "Privacy", "Invitations, gifts and mail", ca.defnotean.pastelpetal.social.Friends::privacy);
        d.link("settings","Controls","View and change shortcuts",Journal::controls);
    }
    static void controls(Desk d){
        d.page("Controls","settings","On this device","Look for PastelPetal under Key Binds.","My shortcuts");
        d.note("note","Cozy Journal","");
        d.note("camera","Pocket Camera","");
        d.note("bag","Open backpack","");
        d.note("star","Origin gift","");
        d.controls();
        d.note("note","Large text","Press R on a journal page to read its text and choices.");
    }

    public static String yes(boolean on) { return on ? "On" : "Off"; }

    private static void themes(Desk d) {
        d.page("Paper & ink", "meadow", "Choose a palette", "Changes are saved automatically.", "Themes");
        for (int i = 0; i < THEMES.length; i++) {
            int id = i;
            d.button("theme" + i, THEMES[i], i == d.diary().theme ? "Current" : "Try this theme", () -> {
                d.diary().theme = id;
                Comfort.sync(d.player());
                d.changed();
            });
        }
    }

    private static void titles(Desk d) {
        d.page("My titles", "avatar", CozyProfileManager.getTitleDisplay(d.profile().title),
            "Pick a title to display on your profile.", "Milestones");
        for (String key : CozyProfileManager.getAllTitleKeys()) {
            boolean owned = d.profile().unlockedTitles.contains(key);
            d.button(owned ? "star" : "lock", CozyProfileManager.getTitleDisplay(key),
                owned ? (key.equals(d.profile().title) ? "Wearing" : "Choose") : CozyProfileManager.getTitleUnlockHint(key),
                owned ? () -> CozyProfileManager.setTitle(d.player(), key) : null);
        }
    }

    public static void auras(Desk d) {
        d.page("My aura", "avatar", "A little sparkle", "Choose an effect to follow you around.", "Auras");
        for (String key : AuraManager.MODES) {
            d.button("star", AuraManager.displayName(key), key.equals(AuraManager.getAura(d.player())) ? "Current" : "Choose", () -> {
                AuraManager.choose(d.player(),key);
            });
        }
    }

    public static void quests(Desk d) {
        CozyQuestManager.ensureQuests(d.player());
        d.page("Quests", "quests", d.profile().questsCompleted + " complete",
              d.profile().usedQuestSwap ? "Finish all three for a fresh set and another free swap."
                  : "Finish all three for a fresh set. Open a quest to swap one per set for free.", "My adventures");
        for (var q : d.profile().quests) {
            d.row(q.completed ? "star" : "flower", q.title, q.progress + "/" + q.target + "   +" + q.rewardPetals + " Petals",
                q.progress * 100 / Math.max(1, q.target), () -> d.go(book -> {
                    book.page(q.title, "quests", "+" + q.rewardPetals + " Petals", q.description, "My progress");
                    book.row("star", q.completed ? "Complete" : "In progress", q.progress + " of " + q.target,
                        q.progress * 100 / Math.max(1, q.target), null);
                    if(!q.completed) {
                        guidance(book,q.type);
                        if(!book.profile().usedQuestSwap)
                            book.button("flower","Swap this quest","Free once per set",()->book.replace(a->swapList(a,q)));
                    }
                    book.button("home", "Back to quests", "View all three", book::back);
                }));
        }
        int fee = CozyQuestManager.EARLY_REFRESH_COST;
        d.link("trips/0","Day trips","Collect camera frames",DayTrips::open);
        d.button("date", "Change quests", fee + " Petals", () ->
            d.confirm("quests", "New quests?", "This replaces all three adventures, including unfinished ones.",
                "Spend " + fee + " Petals", () -> d.say(CozyQuestManager.refreshQuests(d.player()) >= 0 ? "Fresh adventures!" : "Not enough Petals")));
    }

    private static void swapList(Desk d,CozyProfile.QuestProgress q) {
        var choices=CozyQuestManager.alternatives(d.profile(),q);
        d.page("Swap a quest","flower",q.title,"Choose an activity to preview it. Your other two quests and their progress will stay as they are.","One free swap");
        if(choices.isEmpty())d.note("note","Your quests changed","Go back for a fresh look");
        for(var next:choices) {
            d.link("quests",next.title(),"Goal "+next.target()+"  ·  +"+next.rewardPetals()+" Petals",book->{
                int shown=q.progress;
                book.page(next.title(),"quests","+"+next.rewardPetals()+" Petals",next.description(),"Swap for free");
                book.note("note","Replaces",q.title);
                if(shown>0)book.note("star","Progress lost",shown+" of "+q.target+" on the old quest");
                book.button("flower","Confirm swap","Once per set  ·  Free",()->{
                    boolean ok=CozyQuestManager.swapQuest(book.player(),q,shown,next.id());
                    book.back();book.back();
                    book.say(ok?"New quest  ·  "+next.title():"Quests changed. Check your progress.");
                });
                book.button("home","Keep my quest","Return to quests",()->{book.back();book.back();});
                guidance(book,next.type());
            });
        }
    }

    private static void guidance(Desk book,String type){
        switch(type){
            case "decor" -> {
                if(!book.profile().kitClaimed)book.link("gift","Starter Basket","Get some free decorations",Journal::profile);
                book.link("house","Interiors","See how to craft furniture",ca.defnotean.pastelpetal.studio.Catalogue::rooms);
            }
            case "cuddle" -> {
                book.link("pets","Meet a pet","Care, cuddles and play",ca.defnotean.pastelpetal.entity.PetJournal::open);
                book.link(icon(ModItems.BUNNY_PLUSHIE),"Plushie shelf","Use a placed plushie",ca.defnotean.pastelpetal.collection.Plushies::open);
            }
            case "festival" -> book.link("date","Choose a festival","Play any time",ca.defnotean.pastelpetal.season.Almanac::year);
            case "kitchen","treat" -> book.link("coffee","Cookbook","Make something to share",ca.defnotean.pastelpetal.cafe.Cookbook::open);
            case "garden","flowers" -> book.link("flora/honeybell","Herbarium","Growing and pressing flowers",ca.defnotean.pastelpetal.nature.Garden::open);
            case "release" -> book.link("field/rose","Insect guide","Butterfly Net and sightings",ca.defnotean.pastelpetal.nature.FieldGuide::bugs);
            case "perfume" -> book.link("fragrance/3","Perfumery","Choose your ingredients",ca.defnotean.pastelpetal.nature.Perfumery::open);
            case "gift" -> {
                book.link("friends","Send a parcel","Mail a gift to a friend",ca.defnotean.pastelpetal.social.Mail::open);
                book.link("field/squirrel","Woodland friends","Bring a favorite snack",ca.defnotean.pastelpetal.nature.FieldGuide::woods);
                book.link("coffee","Serve a visitor","Help a woodland regular",ca.defnotean.pastelpetal.cafe.Cafe::guide);
            }
            case "bloom" -> {
                if(!book.profile().kitClaimed)book.link("gift","Starter Basket","Includes a Sparkle Wand",Journal::profile);
                book.link("date","World events","Look for special blooms",ca.defnotean.pastelpetal.season.Almanac::open);
            }
            case "harvest" -> book.link(icon(ModItems.STRAWBERRY),"Strawberry patch","Plant berries and pick ripe fruit",Journal::shop);
        }
    }

    public static void room(Desk d) { Home.open(d); }

    public static void emotes(Desk d) {
        d.page("Emotes", "friends", "Say hello", "Play an emote for friends nearby.", "Perform");
        for (var key : BestieSocialSystem.EMOTE_KEYS)
            d.button("friends", human(key), "Play nearby", () -> { d.close(); BestieSocialSystem.triggerEmote(d.player(), key); });
    }

    public static void memories(Desk d) {
        ca.defnotean.pastelpetal.photo.Albums.open(d);
    }

    public static void milestones(Desk d) {
        d.page("Memories", "camera", "Little moments", "Your 40 most recent milestones.", "Keepsakes");
        int i = 1;
        for (String line : d.diary().memories) d.link("note", line, "Memory " + i++, b ->
            b.page("Memory", "camera", "A little moment", line, "Keepsake"));
        if (d.diary().memories.isEmpty()) d.note("flower", "A fresh page", "Go make a memory!");
    }

    public static void boutique(Desk d) {
        d.page("Boutique", "boutique", "Something special", "Earn Petals from quests and spending time with pets and friends.", "Browse");
        d.link("bag", "Shop", "Choose exactly what to buy", Journal::shop);
        CraftGuide.link(d);
        d.link("house", "Interiors", "Furniture, decor and stations", ca.defnotean.pastelpetal.studio.Catalogue::rooms);
        d.link(icon(ModItems.BUNNY_PLUSHIE),"Plushie shelf","Meet all twelve",ca.defnotean.pastelpetal.collection.Plushies::open);
        d.link("flora/honeybell","Flower shop","Bouquets and window gardens",ca.defnotean.pastelpetal.nature.Garden::open);
        d.link("gift", "Mystery capsules", "Odds and prize collections", Journal::capsules);
    }

    public static void shop(Desk d) {
        d.page("Petal shop", "boutique", "Handpicked", "Choose an item for a closer look before spending Petals.", "Catalog");
        for(String category:java.util.List.of("Pets","Plushies","Treats","Clothes","Home","Magic","Everything")) {
            var goods=CozyGachaSystem.stock().stream().filter(i->category.equals("Everything")||department(i.key()).equals(category)).toList();
            if(!goods.isEmpty())d.link(icon(goods.getFirst().item()),category,goods.size()+" choices",b->goods(b,category,goods));
        }
    }

    private static String department(String key) {
        if(key.endsWith("_egg"))return "Pets";
        if(key.startsWith("plush_"))return "Plushies";
        if(key.endsWith("_backpack"))return "Clothes";
        return switch(key) {
            case "boba_tea","matcha_latte","macaron_box","star_cookie","strawberry_cake","strawberry" -> "Treats";
            case "cat_ears","bunny_ears","flower_crown","ribbon_bow","pastel_beret","heart_sunglasses","star_halo","fairy_wings" -> "Clothes";
            case "sparkle_wand","friendship_bracelet","waystone_charm","pastel_star_charm","sakura_parasol" -> "Magic";
            default -> "Home";
        };
    }

    private static void goods(Desk d,String category,java.util.List<CozyGachaSystem.ShopEntry> goods) {
        d.page(category,icon(goods.getFirst().item()),"Petal shop","Choose one to confirm. If it won’t fit, you keep your Petals.", "For sale");
        for (var item : goods) offer(d,item,item.displayName(),true);
    }

    static void offer(Desk d,CozyGachaSystem.ShopEntry item,String label,boolean showPlan) {
        d.button(icon(item.item()),label,item.price()+" Petals  ·  Review",()->
            d.confirm(icon(item.item()),item.displayName(),"Buy from the boutique for "+item.price()+" Petals?",
                "Spend "+item.price()+" Petals",()->d.say(CozyGachaSystem.buyShopItem(d.player(),item.key())?"Purchased!":
                    Supplies.fits(d.player(),new ItemStack(item.item(),item.count()))?"Not enough Petals":"Make room in your inventory"),
                b->{if(showPlan && CraftGuide.has(b,item.item()))b.link("quests","Crafting plan","Make it yourself",
                    t->CraftGuide.plan(t,item.item()));}));
    }

    public static void capsules(Desk d) {
        d.page("Capsules", "gift", "Your next draw", CozyGachaSystem.odds(d.profile()) + ". No repeats within a tier until you have them all.", "Prizes");
        int cost = CozyGachaSystem.PULL_COST;
        d.button("gift", "Open a capsule", cost + " Petals", () -> d.confirm("gift", "A surprise?", CozyGachaSystem.odds(d.profile()),
            "Spend " + cost + " Petals", () -> {
                if (CozyGachaSystem.startPull(d.player())) d.close();
                else d.say(d.player().getInventory().getFreeSlot()<0?"Keep one free slot":"Check balance or wait");
            }));
        for (int i = 0; i < 3; i++) {
            int grade = i;
            String title = new String[]{"Common","Rare","Mythic"}[i];
            var pool = CozyGachaSystem.prizes(i);
            long have = pool.stream().filter(e -> d.diary().discoveries.contains(CozyGachaSystem.stamp(grade, e))).count();
            d.row("star", title, have + " / " + pool.size(), (int)(100 * have / pool.size()), () -> d.go(book -> {
                book.page(title, "gift", "Prize list", "Stars mark prizes found through capsules.", "Discoveries");
                for (var e : pool) {
                    boolean found = book.diary().discoveries.contains(CozyGachaSystem.stamp(grade, e));
                    book.note(icon(e.item()), Labels.item(new ItemStack(e.item())), found ? "★ Found" : "Undiscovered");
                }
            }));
        }
        d.link("boutique", "Direct purchases", "Choose an item", Journal::shop);
    }
}
