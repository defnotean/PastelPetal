package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.SafeLanding;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.studio.Workshop.Site;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class Cafe {
    private Cafe() {}
    private static final String[] LINES={
        "I followed the smell all the way from the meadow.",
        "Could I take something warm back to my bookshop?",
        "I have the window seat. The one with the best sunbeam.",
        "I found a four-leaf clover on the way here. Lucky me!",
        "I've saved just enough room for something sweet.",
        "I took the long road through the pines. Worth it."
    };
    public record Order(Site site, Visitor guest, String meal) {}
    private static final Map<UUID,Order> ORDERS=new HashMap<>();
    public static void register() {
        Visitor.register();
        Workshop.station("cafe",Cafe::at);
        Workshop.station("menu",(d,b) -> {
            Site till=Cookbook.near(d.player(),"cafe");
            if(till!=null)shop(d,till); else guide(d);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> ORDERS.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((h,s) -> end(h.getPlayer()));
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if(s.getTickCount()%40!=0)return;
            ORDERS.entrySet().removeIf(e -> {
                Order order=e.getValue();
                ServerPlayer p=s.getPlayerList().getPlayer(e.getKey());
                if(p!=null && order.guest.isAlive() && !order.guest.isRemoved()
                        && p.level()==order.guest.level() && p.distanceToSqr(order.guest)<32*32
                        && p.level().getBlockState(order.site.pos()).is(order.site.piece().block()))return false;
                if(!order.guest.isRemoved())order.guest.discard();
                return true;
            });
        });
    }
    private static void end(ServerPlayer p) {
        Order order=ORDERS.remove(p.getUUID());
        if(order!=null)order.guest.discard();
    }
    private static FurnitureEntity counter(ServerPlayer p,Site site) {
        if(site==null || !site.piece().kind().equals("cafe") || !site.available(p))return null;
        if(p.level().getBlockEntity(site.pos()) instanceof FurnitureEntity f && f.counter()!=null)return f;
        return null;
    }
    private static boolean ours(ServerPlayer p,FurnitureEntity f) {
        return f!=null && p.getStringUUID().equals(f.counter().owner);
    }
    private static boolean editable(Desk d,Site site,FurnitureEntity f) {
        if(f!=null && f==counter(d.player(),site) && ours(d.player(),f))return true;
        d.say("Return to your own till");
        return false;
    }
    private static void missing(Desk d) {
        d.page("Petal Till","house","Away from the counter","Move closer to the till and open it again.", "A little break");
        d.link("coffee","Cookbook","Browse your recipes",Cookbook::open);
    }
    public static void guide(Desk d) {
        var site=Cookbook.near(d.player(),"cafe");
        d.page("My café",icon(Workshop.get("cafe_register").item()),d.diary().count("served")+" orders served",
            "Set down a till, choose your menu and ring the bell for a visitor. Stock a shelf for players to buy treats from you.", "Get started");
        if(site!=null)d.link("coffee","Open till","Manage a counter or browse",a -> at(a,site));
        Cookbook.equipment(d,"cafe_register");
        Cookbook.equipment(d,"menu_board");
        Cookbook.equipment(d,"display_case");
        d.link("pets","Regulars","Woodland visitors",Guestbook::open);
    }
    public static void at(Desk d,Site site) {
        var p=d.player();
        var f=counter(p,site);
        if(f==null){missing(d);return;}
        var shop=f.counter();
        if(shop.owner.isEmpty()){
            d.page("Petal Till","house","New counter","Claim this unassigned till to start a café.", "Set up");
            d.button("coffee","Start café","Become the owner",() -> {
                if(p.mayBuild() && counter(p,site)==f && shop.owner.isEmpty()){shop.owner=p.getStringUUID();f.setChanged();}
            });
            return;
        }
        if(!ours(p,f)){shop(d,site);return;}
        var order=ORDERS.get(p.getUUID());
        d.page(shop.name,icon(site.piece().item()),shop.open?"Open for business":"Closed to shoppers",
            "Ring the bell for woodland visitors. Named prices apply to player sales. The first three visitors each day leave a larger tip.", "Behind the counter");
        if(order==null) d.button("coffee","Ring the bell","Invite a woodland guest",() -> {
            if(!editable(d,site,f))return;
            var next=invite(p,site);
            if(next==null) { d.say("Leave space beside the till");return; }
            d.go(a -> ticket(a,next));
        });
        else {
            d.link("pets",Visitor.NAMES.get(order.guest.style())+"'s order",mealName(order.meal),a -> ticket(a,order));
            d.button("home","End visit","Say goodbye without serving",() -> end(p));
        }
        d.link("note","Guest menu",shop.menu.size()+" dishes listed",a -> menu(a,site));
        d.link("pets","Regulars",Guestbook.finished(d.diary())+" of 6 stories",Guestbook::open);
        d.link("bag","Stock the counter","Set aside treats for players",a -> stock(a,site));
        d.link("friends","Storefront","See your public menu",a -> shop(a,site));
        d.button("house",shop.open?"Close shop":"Open shop",shop.open?"Pause player sales":"Let players buy stock",() -> {
            if(editable(d,site,f)){shop.open=!shop.open;f.setChanged();}
        });
        d.link("settings","Café settings","Name and price",a -> settings(a,site));
        d.note("coin","Petals from sales",d.diary().count("cafe_income")+" from player purchases");
    }
    private static void settings(Desk d,Site site) {
        var f=counter(d.player(),site);
        if(!ours(d.player(),f)){missing(d);return;}
        var shop=f.counter();
        d.page("Café settings","house",shop.name,"Use a name other players will see. The shelf price is per item and applies to all player purchases.", "Customize");
        d.field("Café name",24,shop.name);
        d.button("note","Save name","Use the name above",() -> {
            if(!editable(d,site,f))return;
            if(d.input().isBlank()){d.say("Give your café a name");return;}
            shop.name=d.input();f.setChanged();d.say("Name saved");
        });
        d.note("coin","Price",shop.price+" Petals each");
        for(int step:new int[]{-1,1,-5,5})d.button("coin",(step<0?"Lower":"Raise")+" by "+Math.abs(step),"Between 1 and 30 Petals",() -> {
            if(editable(d,site,f)){shop.price=Math.clamp(shop.price+step,1,30);f.setChanged();}
        });
    }
    private static Item meal(String id) {
        return switch(id) {
            case "drink" -> Recipes.DRINK;
            case "cake" -> Recipes.CAKE;
            default -> Recipes.BOOK.get(id).item();
        };
    }
    private static String mealName(String id) {return Labels.item(new ItemStack(meal(id)));}
    private static void menu(Desk d,Site site) {
        var f=counter(d.player(),site);
        if(!ours(d.player(),f)){missing(d);return;}
        var shop=f.counter();
        d.page("Guest menu","coffee",shop.menu.size()+" of 6 dishes",
            "Tap a dish to add or remove it. Each regular tries the next dish on their next visit. Any drink or cake design counts.", "Recipes");
        List<String> ids=new ArrayList<>(List.of("drink","cake"));
        ids.addAll(Recipes.BOOK.keySet());
        for(String id:ids) {
            var recipe=Recipes.BOOK.get(id);
            if(recipe!=null && !Cookbook.known(d.diary(),recipe) && !shop.menu.contains(id))continue;
            d.button(icon(meal(id)),mealName(id),shop.menu.contains(id)?"★ On the menu":"Add to menu",() -> {
                if(!editable(d,site,f))return;
                if(shop.menu.contains(id)) {
                    if(shop.menu.size()==1){d.say("Leave at least one dish");return;}
                    shop.menu.remove(id);
                } else if(shop.menu.size()<6)shop.menu.add(id);
                else {d.say("Choose up to six dishes");return;}
                f.setChanged();
            });
        }
    }
    /** After one lap of the guest list each regular tries the next menu item. */
    static int menuSlot(int served,int size) {
        int guests=TastingBook.USUALS.size();
        return Math.floorMod(Math.floorMod(served,guests)+Math.floorDiv(served,guests),size);
    }
    public static Order invite(ServerPlayer p,Site site) {
        var f=counter(p,site);
        if(!ours(p,f) || ORDERS.containsKey(p.getUUID()))return null;
        var spot=SafeLanding.find(p.level(),site.pos(),false);
        if(spot==null)return null;
        var diary=CozyProfileManager.get(p).diary;
        int served=diary.count("served");
        int style=Math.floorMod((long)p.getUUID().hashCode()+served,TastingBook.USUALS.size());
        var menu=f.counter().menu;
        if(menu.isEmpty())return null;
        var orderId=menu.get(menuSlot(served,menu.size()));
        UUID owner=p.getUUID();
        var guest=Visitor.invite(p.level(),style,spot,player -> {
            Order order=ORDERS.get(owner);
            if(order!=null && player.getUUID().equals(owner))Desk.open(player,d -> ticket(d,order));
            else player.sendOverlayMessage(Component.literal("I'm waiting for a treat at "+f.counter().name+"."));
        });
        if(guest==null)return null;
        guest.lookAt(p,180,90);
        guest.setYRot(guest.getYHeadRot());
        var order=new Order(site,guest,orderId);
        ORDERS.put(owner,order);
        Celebration.personal(p).sound(PetalSounds.get("chimes").value(),.6f,1);
        return order;
    }
    private static boolean live(ServerPlayer p,Order order) {
        return order!=null && ORDERS.get(p.getUUID())==order && order.guest.nearby(p) && ours(p,counter(p,order.site));
    }
    static Order drinkOrder(ServerPlayer p) {
        Order order=ORDERS.get(p.getUUID());
        return order!=null && order.meal.equals("drink") && order.guest.isAlive() && !order.guest.isRemoved()
            && order.guest.level()==p.level()?order:null;
    }
    static void orderLink(Desk d) {
        var order=drinkOrder(d.player());
        if(order==null)return;
        int guest=order.guest.style();
        String label=Visitor.NAMES.get(guest)+"'s order";
        if(live(d.player(),order))d.link("guests/"+guest,label,"Select a drink to serve",a->ticket(a,order));
        else d.note("guests/"+guest,label,"Take the drink back to your till");
    }
    private static void ticket(Desk d,Order order) {
        if(!live(d.player(),order)) {
            d.page("Order slip","coffee","Out for a walk","Return to the guest and your till. Ring the bell again if they have left.", "Guest book");
            d.link("pets","Regulars","Visitors served",Guestbook::open);
            return;
        }
        int style=order.guest.style();
        var item=meal(order.meal);
        d.page(Visitor.NAMES.get(style),icon(item),mealName(order.meal),Guestbook.greeting(d.diary(),style,LINES[style]),"Serve one");
        if(item==Recipes.DRINK){
            var usual=TastingBook.USUALS.get(style);
            String hint=usual.flavors()+" · "+usual.recipe().choice(1).label();
            d.link("mixing/berry","Mix by hand",hint,new MixingCounter());
            d.link("coffee","Mix their usual","Load the house recipe",new MixingCounter(usual.recipe()));
            d.link("note","Any drink is fine",TastingBook.thanked(d.diary(),style)?"Read their note":"First match · +5 Petals",
                a->TastingBook.usual(a,style));
        }
        int n=0;
        var items=d.player().getInventory().getNonEquipmentItems();
        for(int i=0;i<items.size();i++) {
            var s=items.get(i);
            if(!s.is(item))continue;
            int slot=i;n++;
            ItemStack expected=s.copyWithCount(1);
            boolean match=item==Recipes.DRINK && TastingBook.matches(style,Recipes.Design.read(s));
            boolean note=match && !TastingBook.thanked(d.diary(),style);
            d.button(Recipes.icon(s),"Serve "+Labels.item(s),(match?"★ Their usual · ":"")+"From slot "+(i+1),() -> {
                if(!serve(d.player(),order,slot,expected)){d.say("Check the order and your bag");return;}
                if(note){
                    d.replace(a->TastingBook.usual(a,style));
                    d.say("Their usual! +5 Petals · New note");
                }else{
                    d.back();
                    d.say(Guestbook.visits(d.diary(),style)<=3?Visitor.NAMES.get(style)+" left a note in Regulars":"Thank you for the treat!");
                }
            });
        }
        if(n==0)d.note("bag","Bring one",mealName(order.meal));
        if(Recipes.BOOK.containsKey(order.meal))
            d.link("quests","Read recipe","Open the Sugar Oven",a -> Cookbook.dish(a,Recipes.BOOK.get(order.meal),Cookbook.near(a.player(),"bake")));
        else d.link("note","Cookbook","Try any design",Cookbook::open);
        d.button("home","Return to the kitchen","Your guest will wait a bit",d::close);
    }
    public static boolean serve(ServerPlayer p,Order order,int slot,ItemStack expected) {
        if(!live(p,order) || slot<0 || slot>=p.getInventory().getNonEquipmentItems().size())return false;
        var offer=p.getInventory().getItem(slot);
        if(!offer.is(meal(order.meal)) || !ItemStack.isSameItemSameComponents(offer,expected))return false;
        var guest=order.guest;
        int index=guest.style();
        String name=Visitor.NAMES.get(index);
        var served=Recipes.Design.read(offer);
        offer.shrink(1);
        p.getInventory().setChanged();
        Celebration.personal(p).sendParticles(ParticleTypes.HEART,guest.getX(),guest.getY()+1.6,guest.getZ(),5,.3,.16,.3,.01);
        end(p);
        var diary=CozyProfileManager.get(p).diary;
        diary.increment("served");
        if(diary.increment("visitor:"+index)==1)diary.remember("Served "+mealName(order.meal)+" to "+name+".");
        long today=p.level().getServer().overworld().getGameTime()/24000L;
        if(today>diary.cafeDay){diary.cafeDay=today;diary.dailyTips=0;}
        int tips=diary.dailyTips<3?10:3;
        diary.dailyTips=Math.min(3,diary.dailyTips+1);
        if(CozyWorldEventManager.isEventActive(CozyWorldEventManager.EventType.CAFE_RUSH))tips+=3;
        if(order.meal.equals("drink"))tips+=TastingBook.bonus(p,index,served);
        CozyProfileManager.addPetals(p,tips,name+"'s order");
        CozyQuestManager.sharing(p);
        CozyQuestManager.recordProgress(p,"treat",1);
        return true;
    }

    private static void stock(Desk d,Site site) {
        var f=counter(d.player(),site);
        if(!ours(d.player(),f)){missing(d);return;}
        boolean free=false;
        d.page("Stock shelf","bag",f.counter().price+" Petals each","Tap an item from your bag to put one on sale, or tap a listed treat to take it back.", "Nine spots");
        for(int i=0;i<9;i++) {
            var s=f.getItem(i);
            if(s.isEmpty()){free=true;continue;}
            int slot=i;
            var expected=s.copy();
            d.button(Recipes.icon(s),Labels.item(s),"Take back  ·  Shelf "+(i+1),() -> {
                if(!editable(d,site,f) || !ItemStack.matches(f.getItem(slot),expected))return;
                Desk.give(d.player(),f.removeItem(slot,1));
                d.say("Back in your bag");
            });
        }
        if(!free)return;
        var inventory=d.player().getInventory().getNonEquipmentItems();
        int found=0;
        for(int i=0;i<inventory.size();i++) {
            var s=inventory.get(i);
            if(!Recipes.treat(s))continue;
            int slot=i;found++;
            var sample=s.copyWithCount(1);
            d.button(Recipes.icon(s),Labels.item(s),"Put one on sale  ·  Bag "+(i+1),() -> {
                if(!editable(d,site,f))return;
                if(!deposit(d.player(),site,slot,sample))d.say("Check your bag and shelf");
                else d.say("Ready for sale");
            });
        }
        if(found==0)d.note("coffee","Bring a treat","Bake before stocking the shelf");
    }
    public static boolean deposit(ServerPlayer p,Site site,int slot,ItemStack expected) {
        var f=counter(p,site);
        if(!ours(p,f) || slot<0 || slot>=p.getInventory().getNonEquipmentItems().size())return false;
        var current=p.getInventory().getItem(slot);
        if(!Recipes.treat(current)||!ItemStack.isSameItemSameComponents(expected,current))return false;
        for(int i=0;i<9;i++)if(f.getItem(i).isEmpty()) {
            f.setItem(i,current.split(1));
            p.getInventory().setChanged();
            return true;
        }
        return false;
    }
    private static void shop(Desk d,Site site) {
        var p=d.player();
        var f=counter(p,site);
        if(f==null){missing(d);return;}
        var shop=f.counter();
        d.page(shop.name,"coffee",shop.open?"Today's counter":"Closed for now",
            "Menu specials include "+mealName(shop.menu.getFirst())+". Only treats on the stocked shelf can be purchased.", "For sale");
        if(shop.open) {
            if(f.isEmpty())d.note("house","Sold out","Come back soon");
            for(int i=0;i<9;i++) {
                var s=f.getItem(i);
                if(s.isEmpty())continue;
                int slot=i,price=shop.price;
                var expected=s.copy();
                String label=Labels.item(s);
                if(ours(p,f))d.note(Recipes.icon(s),label,price+" Petals");
                else d.button(Recipes.icon(s),label,price+" Petals",() ->
                    d.confirm(Recipes.icon(expected),label,"Buy one for "+price+" Petals from "+shop.name+"?", "Buy now",() -> {
                        if(!Supplies.fits(p,expected))d.say("Make room in your inventory");
                        else if(counter(p,site)!=f || !purchase(p,site,slot,expected,price))d.say("Check price, stock and balance");
                        else d.say("Enjoy your treat!");
                    }));
            }
        }
        d.link("note","See guest menu","What the locals order",a -> {
            var current=counter(p,site);
            if(current==null){missing(a);return;}
            a.page(current.counter().name,"coffee","Today's menu","The chef prepares these dishes for visitors.", "Specials");
            for(String id:current.counter().menu)a.note(icon(meal(id)),mealName(id),"House special");
        });
    }
    public static boolean purchase(ServerPlayer buyer,Site site,int slot,ItemStack expected,int price) {
        FurnitureEntity f=counter(buyer,site);
        if(f==null || slot<0 || slot>=9 || ours(buyer,f))return false;
        Counter till=f.counter();
        var offer=f.getItem(slot);
        if(!till.open || price!=till.price || price<1 || price>30 || !Recipes.treat(offer) || offer.getCount()!=1
            || !ItemStack.matches(offer,expected) || !Supplies.fits(buyer,offer))return false;
        var seller=CozyProfileManager.existing(till.owner);
        if(seller==null || seller.petals>Integer.MAX_VALUE-price || !CozyProfileManager.spendPetals(buyer,price))return false;
        var sold=f.removeItem(slot,1);
        seller.petals+=price;
        seller.diary.increment("shop_sales");
        seller.diary.counts.merge("cafe_income",price,(a,b)-> (int)Math.min(Integer.MAX_VALUE,(long)a+b));
        var customer=CozyProfileManager.get(buyer);
        customer.diary.increment("visited_cafe");
        Desk.give(buyer,sold);
        return true;
    }
}
