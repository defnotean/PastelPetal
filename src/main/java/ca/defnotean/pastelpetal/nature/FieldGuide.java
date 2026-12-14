package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import static ca.defnotean.pastelpetal.journal.Desk.*;

public final class FieldGuide {
    private FieldGuide(){}
    public static void register() {
        ButterflyNet.register();Flutter.register();Woodlander.register();Outings.register();
    }
    static void observe(ServerPlayer p,Entity visitor,FieldKind k,InteractionHand hand) {
        if(!visitor.isAlive() || !p.isAlive() || p.isSpectator() || visitor.level()!=p.level()
            || !p.isWithinEntityInteractionRange(visitor,0) || !p.hasLineOfSight(visitor))return;
        var diary=Social.diary(p);
        var held=p.getItemInHand(hand);
        boolean wing=k.winged(),first=diary.collect(k.key());
        if(first){
            int n=diary.increment(wing?"insects":"woodland");
            if(n==1)diary.remember("Spotted a "+k.title+" for the first time.");
            if(diary.count("insects")+diary.count("woodland")==FieldKind.ALL.size())CozyProfileManager.unlockTitle(p,"field_guide");
        }
        if(visitor instanceof Flutter insect && held.is(ButterflyNet.NET)) {
            Social.notify(p,ButterflyNet.catchOne(p,insect,held)?"Caught "+k.title+"  ·  Use your net to release":"Release the guest in your net first");
            return;
        }
        if(!wing && Supplies.plain(held,k.favorite)) {
            var now=p.level().getGameTime();
            if(now<diary.nextFeed && diary.nextFeed-now<=80){Social.notify(p,"Still nibbling");return;}
            held.consume(1,p);diary.nextFeed=now+80;
            p.getInventory().setChanged();
            if(diary.collect("fed:"+k.id()))diary.increment("fed");
            if(visitor instanceof Woodlander guest)ca.defnotean.pastelpetal.petalborn.GreenMagic.befriend(p,guest);
            ca.defnotean.pastelpetal.gameplay.CozyQuestManager.sharing(p);
            WorldEffects.particles(p.level(), ParticleTypes.HEART,visitor.getX(),visitor.getY()+.68,visitor.getZ(),3,.18,.1,.18,.01);
            Social.notify(p,k.title+" liked that!");
            return;
        }
        Desk.open(p,d->entry(d,k));
    }
    public static void bugs(Desk d) {list(d,true);}
    public static void woods(Desk d) {list(d,false);}
    private static void list(Desk d,boolean bugs) {
        var diary=d.diary();
        var kinds=bugs?FieldKind.WINGS:FieldKind.WOODS;
        d.page(bugs?"Insect guide":"Woodland friends",bugs?"field/rose":"field/squirrel",
            diary.count(bugs?"insects":"woodland")+" / "+kinds.size()+" spotted",
            bugs?"Use an empty hand to sketch an insect. A net lets you release it elsewhere.":"Use an empty hand to make a sketch or hold a favorite snack to lead a friend a little way.","On the trail");
        for(var k:kinds)d.link(k.art(),k.title,(diary.discoveries.contains(k.key())?"★  ":"")+k.where,b->entry(b,k));
        if(bugs)d.link(icon(ButterflyNet.NET),"Butterfly Net","Crafting and releases",FieldGuide::net);
        d.button("settings","Wild encounters",diary.noWildlife?"Fewer visitors near me":"Let visitors appear near me",()->{
            diary.noWildlife=!diary.noWildlife;d.changed();
        });
    }
    static void entry(Desk d,FieldKind k) {
        var diary=d.diary();
        boolean learned=diary.discoveries.contains(k.key());
        String food=Labels.item(new ItemStack(k.favorite));
        d.page(k.title,k.art(),k.where,learned?k.note:"Observe one with an empty hand to fill this page. Offer a favorite if you can't find one.","Field notes");
        d.note(learned?"star":"note",learned?"Sketched":"Still looking",k.where);
        d.button(icon(k.favorite),"Attract nearby","1 × "+food,()->d.confirm(k.art(),"A garden visitor","Leave one "+food+" in a clear space nearby to invite a "+k.title+" at any time?","Leave an offering",()->{
            String reason=Outings.invite(d.player(),k);
            if(reason==null){d.close();Social.notify(d.player(),k.title+" came for a visit!");}
            else d.say(reason);
        }));
        if(k.winged()) {
            d.link(icon(ButterflyNet.NET),"Butterfly Net",diary.discoveries.contains("release:"+k.id())?"★ Released":"Catch and release",FieldGuide::net);
            var house=Workshop.get("butterfly_house");
            d.link(icon(house.item()),house.name(),"Build a display",b->Catalogue.detail(b,house));
        } else d.note("pets","Favorite snack",(diary.discoveries.contains("fed:"+k.id())?"★ Fed  ·  ":"")+food);
    }
    private static void net(Desk d) {
        d.page("Butterfly Net",icon(ButterflyNet.NET),d.diary().count("released")+" / 8 released",
            "Use on a small bug for a gentle catch. Use it again to set your guest free. Release all eight for a title.","Crafting table");
        d.link("quests","Crafting plan","String and sticks",b->CraftGuide.plan(b,"butterfly_net"));
        d.button("coin","Order one","6 Petals",()->d.confirm(icon(ButterflyNet.NET),"Butterfly Net","Order one for 6 Petals?","Spend 6 Petals",()->{
            if(d.order(ButterflyNet.NET,1,6)) {d.say("Net delivered");}
        }));
    }
}
