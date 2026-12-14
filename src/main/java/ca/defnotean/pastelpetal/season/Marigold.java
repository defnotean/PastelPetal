package ca.defnotean.pastelpetal.season;

import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.cafe.Visitor;
import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.*;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.Workshop;
import static ca.defnotean.pastelpetal.journal.Desk.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** One travelling stall per neighborhood. A player may also call the merchant on demand. */
public final class Marigold {
    private Marigold(){}
    private static final String[] LINES={
        "I pressed a pink petal between two pages. Now my whole book smells of spring.",
        "Berries hide under the leaves. Lift the big ones first.",
        "Fireflies keep time better than my pocket watch.",
        "Some pumpkins light up when you say their names. Some need a little help.",
        "I always save a lantern for the people who live across the water.",
        "Hot cocoa and a dry pair of mittens. That’s the entire packing list.",
        "I keep every envelope. The stamps remind me of places I’ve been.",
        "I caught a star once. It turned out to be a glowworm."
    };
    private static final Map<UUID,Integer> NEXT=new HashMap<>();
    record Goods(Item item,int count,int price){}
    static Item request(long day) {
        return switch((int)(day%8)) {
            case 0->Items.POPPY;
            case 1->Items.WHEAT;
            case 2->Items.PAPER;
            case 3->Items.APPLE;
            case 4->Items.SWEET_BERRIES;
            case 5->Items.CARROT;
            case 6->Items.SUGAR;
            default->Items.OXEYE_DAISY;
        };
    }
    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPING.register(s->NEXT.clear());
        ServerTickEvents.END_SERVER_TICK.register(s->{
            int tick=s.getTickCount();
            if(tick%400!=0)return;
            NEXT.values().removeIf(t->t-tick<=0);
            var level=s.overworld();
            long clock=level.getOverworldClockTime()%24000;
            if(level.isRaining() || clock<1700 || clock>10400)return;
            for(var p:level.players()) {
                if(p.isSpectator()||p.isRemoved()||!p.isAlive()||p.isSleeping()||p.isPassenger()||!p.onGround()||level.getRandom().nextInt(6)!=0)continue;
                var d=Social.diary(p);
                if(d.noVisitors || d.quietEvents || d.merchantDay>=Social.day(p) || FestivalGames.playing(p)
                    || !level.canSeeSky(p.blockPosition().above()) || nearby(p,40)!=null)continue;
                if(call(p,false)!=null) {
                    if(!d.social.quiet)Social.notify(p,"Marigold has come to visit  ·  Calendar → Marigold");
                    break;
                }
            }
        });
    }
    static Visitor nearby(ServerPlayer p,int range) {
        var box=p.getBoundingBox().inflate(range);
        return p.level().getEntitiesOfClass(Visitor.class,box,v->v.style()==6 && v.isAlive() && p.distanceToSqr(v)<=range*range)
            .stream().min(Comparator.comparingDouble(v->p.distanceToSqr(v))).orElse(null);
    }
    static Visitor call(ServerPlayer p,boolean invited) {
        if(p.level().dimension()!=Level.OVERWORLD || !p.isAlive() || p.isSpectator() || p.isRemoved())return null;
        var current=nearby(p,16);
        if(current!=null)return current;
        int now=p.level().getServer().getTickCount();
        if(NEXT.getOrDefault(p.getUUID(),now)-now>0)return null;
        var forward=p.getDirection();
        for(int i=0;i<4;i++,forward=forward.getClockWise()) {
            var pos=SafeLanding.find(p.level(),p.blockPosition().relative(forward,invited?3:6),false);
            if(pos==null)continue;
            var person=Visitor.meet(p.level(),6,pos,(merchant,buyer)->Desk.open(buyer,d->stall(d,merchant)));
            if(person==null)return null;
            person.lookAt(p,180,90);person.setYRot(person.getYHeadRot());
            NEXT.put(p.getUUID(),now+1600);
            Social.diary(p).merchantDay=Social.day(p);
            CozyProfileManager.markDirty();
            return person;
        }
        return null;
    }
    public static void visit(Desk d) {
        var guest=nearby(d.player(),40);
        var order=request(Social.day(d.player()));
        boolean active=guest!=null;
        d.page("Marigold",active?"gift":"meadow",active?"Nearby":"On the road",
            active?"Meet her at "+guest.getBlockX()+", "+guest.getBlockY()+", "+guest.getBlockZ()+". Her visit lasts three minutes.":
            "A wandering merchant with specials and daily requests. Call her to an open space in the Overworld.", "Travel shop");
        if(active&&guest.nearby(d.player()))d.link("bag","Browse the stall","Shop and trade",a->stall(a,guest));
        else if(!active)d.button("gift","Ring for Marigold","Invite her here",()->{
            var person=call(d.player(),true);
            if(person==null)d.say("Try clear ground or wait a little");
            else if(person.nearby(d.player()))d.go(a->stall(a,person));
            else d.say("Marigold is nearby");
        });
        d.note(icon(order),"Daily request","Bring 2 × "+name(order));
        d.button("flower","Chance visits",d.diary().noVisitors?"Off":"On during the day",()->{d.diary().noVisitors=!d.diary().noVisitors;d.changed();});
        d.button("note","Refresh","Check for Marigold",()->{});
    }
    private static String name(Item item){return Labels.item(new ItemStack(item));}
    static List<Goods> goods(long day) {
        var flowers=List.of(Items.PINK_PETALS,Items.LILY_OF_THE_VALLEY,Items.CORNFLOWER,Items.ALLIUM,Items.SUNFLOWER,Items.WHITE_TULIP,Items.ROSE_BUSH,Items.BLUE_ORCHID);
        var decor=List.of("flower_basket","greenhouse","wind_chimes","scented_candles","paper_lantern","reading_lamp","perfume_tray","wish_lamp");
        int n=Festival.at(day).ordinal();
        Item sweet=Festival.at(day).recipe().item();
        var specials=List.of(Items.FERN,Items.HONEY_BOTTLE,Items.GLOW_BERRIES,Items.COCOA_BEANS,
            Items.PUMPKIN,Items.SNOWBALL,Items.CHERRY_SAPLING,Items.AMETHYST_SHARD);
        return List.of(new Goods(flowers.get((int)(day%8)),2,3),new Goods(specials.get((int)((day/2)%8)),1,3),
            new Goods(sweet,1,5),new Goods(Workshop.get(decor.get(n)).item(),1,3),new Goods(ModItems.STRAWBERRY,2,4));
    }
    private static void stall(Desk d,Visitor v) {
        if(!v.nearby(d.player())) {
            d.page("Marigold","bag","Too far away","Walk up to Marigold to trade or check the calendar.", "Travel shop");
            d.link("date","Find Marigold","Check for visits",Marigold::visit);return;
        }
        long day=Social.day(d.player());
        var time=Festival.at(day);
        d.page("Marigold",time.art(),time.title,LINES[time.ordinal()],"From my cart");
        Item order=request(day);
        if(d.diary().orderDay<day)d.button(icon(order),"2 × "+name(order),"Deliver for 8 Petals",()->
            d.confirm(icon(order),"Daily request","Give two "+name(order)+" to Marigold for 8 Petals?","Deliver",()->d.say(deliver(d.player(),v,day))));
        else d.note("star","Thank you!","Come by tomorrow");
        for(var item:goods(day)) {
            String title=(item.count>1?item.count+" × ":"")+name(item.item);
            d.button(icon(item.item),title,item.price+" Petals",()->
                d.confirm(icon(item.item),title,"Buy this for "+item.price+" Petals?","Buy",()->{
                    if(!v.nearby(d.player()) || Social.day(d.player())!=day){d.say("Come back for a fresh list");return;}
                    if(d.order(item.item,item.count,item.price)){d.say("Enjoy your "+name(item.item)+"!");}
                }));
        }
    }
    static String deliver(ServerPlayer p,Visitor visitor,long day) {
        var diary=Social.diary(p);
        if(!visitor.nearby(p) || visitor.style()!=6 || Social.day(p)!=day || diary.orderDay>=day)return "Come back for a new request";
        Item order=request(day);
        if(!Supplies.take(p,List.of(order,order)))return "Bring two "+name(order);
        diary.orderDay=day;
        if(diary.increment("marigold")==1)diary.remember("Helped Marigold stock her cart.");
        CozyProfileManager.addPetals(p,8,"");
        return "Thank you!  +8 Petals";
    }
}
