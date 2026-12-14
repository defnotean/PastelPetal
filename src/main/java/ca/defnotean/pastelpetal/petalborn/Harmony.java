package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.social.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

/** Duets are initiated by one player and accepted by the other. Both contribute their own gift. */
public final class Harmony {
    private Harmony(){}
    private static final Map<UUID,Pond> PONDS=new HashMap<>();
    static void register(){
        ServerLifecycleEvents.SERVER_STOPPING.register(s->PONDS.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->leave(h.getPlayer()));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(server.getTickCount()%10!=0 || PONDS.isEmpty())return;
            for(var event:new HashSet<>(PONDS.values()))event.tick();
        });
    }
    static Pond pond(ServerPlayer p){return PONDS.get(p.getUUID());}
    static boolean tap(ServerPlayer p){
        var event=pond(p);
        if(event==null)return false;
        event.play(p);
        return true;
    }
    static void leave(ServerPlayer p){
        var event=pond(p);
        if(event!=null)event.finish(false);
    }
    static boolean friends(ServerPlayer p,ServerPlayer q){
        return ready(p) && ready(q) && Social.mutual(p,q) && Social.visible(p,q) && Social.visible(q,p)
            && Social.canShare(p,q);
    }
    static boolean pair(Origin a,Origin b,Origin x,Origin y){return a==x && b==y || a==y && b==x;}
    public static void link(Desk d,ServerPlayer q){
        var p=d.player();
        if(!friends(p,q) || current(p)==null || current(q)==null || current(p)==current(q))return;
        UUID id=q.getUUID();
        d.link(current(q).seal(),"Origin duet",current(p).title+" + "+current(q).title,
            b->card(b,id));
    }
    static void open(Desk d){
        var p=d.player();
        var event=pond(p);
        if(event!=null){event.page(d);return;}
        d.page("Origin duets","origins/pond","A gift from each of you",
            "Meet a nearby friend with a different origin. Both profiles must be visible to each other. A Blossom Fairy and a Pearl Siren can also wake a pond together.","Invitation");
        int n=0;
        for(var q:p.level().players()){
            if(!friends(p,q) || current(p)==null || current(q)==null || current(p)==current(q) || !Social.near(p,q,12))continue;
            var id=q.getUUID();
            d.link(current(q).seal(),q.getPlainTextName(),current(q).title,b->card(b,id));n++;
        }
        if(n==0)d.note("friends","No partners nearby","Try a different origin within twelve blocks");
        d.link("note","Invitations","Check your requests",Invitations::list);
        linkBands(d);
        d.link(Desk.icon(OriginItems.LILY),"Moonpool dance","Six turns beside the water",Harmony::rules);
        d.link("friends","My friends","Find a friend or change privacy",Friends::open);
        d.button("note","Look again","Refresh",()->{});
    }
    static void rules(Desk d){
        d.page("Moonpool dance","origins/pond","One lily at a time",
            "Meet beside a pond with at least three open water blocks. The fairy opens a bud, then the siren sings to it. Repeat for three lilies. Follow the glow and use your gift within four blocks.","For two");
        d.note("flower","Blossom Fairy","Wake one lily at a time");
        d.note("field/rose","Pearl Siren","Call a butterfly to each flower");
        d.note(Desk.icon(OriginItems.LILY),"Take a flower home","First dance of the day");
        d.link("friends","Find a partner","Open duets",Harmony::open);
    }
    private static void card(Desk d,UUID id){
        var p=d.player();
        var q=d.server().getPlayerList().getPlayer(id);
        if(!friends(p,q) || current(p)==null || current(q)==null || current(p)==current(q)){
            d.page("Origin duet","friends","Not available","Check your origins and privacy before inviting a friend.","Friends");
            d.link("friends","Back to duets","Find a partner",Harmony::open);return;
        }
        var a=current(p);var b=current(q);
        d.page("Origin duet",b.art(),q.getPlainTextName(),a.title+" and "+b.title+". You both get the blessings below and unlock a friendship band in each other’s colors.","Two gifts");
        d.button("friends","Invite to duet","Share a blessing",()->d.say(invite(p,q,a,b,false)));
        if(pair(a,b,FAIRY,SIREN))d.button(Desk.icon(OriginItems.LILY),"Invite to the pond","Take turns waking three lilies",()->d.say(invite(p,q,a,b,true)));
        d.note(a.seal(),a.title,a.duet);
        d.note(b.seal(),b.title,b.duet);
        if(pair(a,b,FAIRY,SIREN))d.link(Desk.icon(OriginItems.LILY),"How to play","Moonpool dance",Harmony::rules);
    }
    static String invite(ServerPlayer p,ServerPlayer q,Origin a,Origin b,boolean pond){
        var issue=check(p,q,a,b,pond);
        if(issue!=null)return issue;
        if(pond && water(p,q).size()!=3)return "Find three open water blocks close together";
        String title=pond?"Moonpool dance":"Origin duet";
        String description=pond?"Take turns waking three lilies with your gifts? You can leave in Petalborn.":
            "Share a blessing and unlock each other’s friendship bands? "+a.title+" brings "+a.duet.toLowerCase(Locale.ROOT)+". "+b.title+" brings "+b.duet.toLowerCase(Locale.ROOT)+".";
        var response=Invitations.send(p,q,title,description,(sender,partner)->start(sender,partner,a,b,pond));
        return response==null?"Invitation sent":response;
    }
    private static String check(ServerPlayer p,ServerPlayer q,Origin a,Origin b,boolean pond){
        if(!friends(p,q) || !Social.invitable(p,q))return "Unable to start a duet";
        if(!Social.near(p,q,12))return "Stand within twelve blocks of each other";
        if(a==null || b==null || a==b || current(p)!=a || current(q)!=b)return "Check your two different origins";
        if(pond && !pair(a,b,FAIRY,SIREN))return "Meet a Blossom Fairy or Pearl Siren";
        if(pond(p)!=null || pond(q)!=null || Gestures.busy(p)||Gestures.busy(q))return "Finish the current activity first";
        long now=p.level().getGameTime();
        if(!pond && (Journey.waiting(now,book(p).duetAfter)||Journey.waiting(now,book(q).duetAfter)))return "Wait for the current blessing to fade";
        return null;
    }
    static String start(ServerPlayer p,ServerPlayer q,Origin a,Origin b,boolean pond){
        String issue=check(p,q,a,b,pond);
        if(issue!=null)return issue;
        if(pond){
            var pads=water(p,q);
            if(pads.size()!=3)return "Find three open water blocks close together";
            var dance=new Pond(a==FAIRY?p:q,a==SIREN?p:q,pads);
            PONDS.put(p.getUUID(),dance);PONDS.put(q.getUUID(),dance);
            dance.draw();dance.prompt();
            return null;
        }
        grant(p,q);
        return null;
    }
    private static void grant(ServerPlayer p,ServerPlayer q){
        var a=current(p);var b=current(q);
        int duration=book(p).path().stage()==5 || book(q).path().stage()==5?1500:1000;
        for(var reader:List.of(p,q)){
            bless(reader,a,duration);bless(reader,b,duration);
            var c=book(reader);var j=active(reader);
            c.duetAfter=j.now(reader)+duration;j.bondUntil=c.duetAfter;
            j.paint(reader,c.path());
            Spirit.scene(reader,Scene.DUET,current(reader==p?q:p).ordinal(),reader.position(),60);
            CozyProfileManager.markDirty();
            var diary=Social.diary(reader);
            var friend=current(reader==p?q:p);
            if(diary.collect("duet:"+friend.id)){
                diary.remember("Shared a duet. "+a.title+" and "+b.title+".");
                Social.notify(reader,friend.title+" band  ·  Petalborn, My traits");
            }
        }
        Social.activity(p,q,"duet");
    }
    static void linkBands(Desk d){
        long count=ALL.stream().filter(o->d.diary().discoveries.contains("duet:"+o.id)).count();
        d.link("friends","Friendship bands",count+" / "+ALL.size()+" collected",Harmony::bands);
    }
    static boolean band(ServerPlayer p,Origin expected,Origin charm){
        if(!ready(p) || expected==null || current(p)!=expected)return false;
        if(charm!=null && !Social.diary(p).discoveries.contains("duet:"+charm.id))return false;
        book(p).path().band=charm==null?0:charm.ordinal()+1;
        refresh(p);
        return true;
    }
    static void bands(Desk d){
        var p=d.player();var base=current(p);
        if(base==null){OriginBook.open(d);return;}
        int worn=book(p).path().band;
        d.page("Friendship bands","avatar",worn==0?"Choose a keepsake":ALL.get(worn-1).title,
            "Share a duet with a friend to collect their colors. Wear a band with any origin. It stays with your outfit here.","Your collection");
        if(worn!=0)d.button("home","Take off band","Keep it in your collection",()->band(p,base,null));
        int total=0;
        for(var o:ALL){
            if(!d.diary().discoveries.contains("duet:"+o.id))continue;
            total++;
            d.button(o.seal(),o.title,worn==o.ordinal()+1?"Wearing now":o.duet,()->band(p,base,o));
        }
        if(total==0)d.note("note","Your first band","Meet a friend with another origin");
        d.link("friends","Origin duets","Together with a friend",Harmony::open);
    }
    static void bless(ServerPlayer p,Origin origin,int t){
        switch(origin){
            case FAIRY -> {Passage.gentle(p,MobEffects.SLOW_FALLING,t);Passage.gentle(p,MobEffects.LUCK,t);}
            case FELINE -> {Passage.gentle(p,MobEffects.NIGHT_VISION,t);Passage.gentle(p,MobEffects.SPEED,t);}
            case SIREN -> {Passage.gentle(p,MobEffects.WATER_BREATHING,t);Passage.gentle(p,MobEffects.DOLPHINS_GRACE,t);}
            case SPRITE -> {Passage.gentle(p,MobEffects.HASTE,t);Passage.gentle(p,MobEffects.REGENERATION,t/10);}
            case CELESTIAL -> {Passage.gentle(p,MobEffects.LUCK,t);Passage.gentle(p,MobEffects.REGENERATION,t/5);}
            case DREAM -> {Passage.gentle(p,MobEffects.SLOW_FALLING,t);Passage.gentle(p,MobEffects.ABSORPTION,t);}
            case SUGAR -> {p.getFoodData().eat(4,.5f);Passage.gentle(p,MobEffects.JUMP_BOOST,t);}
            case KITSUNE -> {Passage.gentle(p,MobEffects.SPEED,t);Passage.gentle(p,MobEffects.LUCK,t);}
            case HONEY -> {p.getFoodData().eat(4,.7f);Passage.gentle(p,MobEffects.ABSORPTION,t);}
            case CRYSTAL -> {Passage.gentle(p,MobEffects.NIGHT_VISION,t);Passage.gentle(p,MobEffects.HASTE,t);}
            case CLOUD -> {Passage.gentle(p,MobEffects.SLOW_FALLING,t);Passage.gentle(p,MobEffects.JUMP_BOOST,t);}
            case WITCH -> {p.removeEffect(MobEffects.POISON);Passage.gentle(p,MobEffects.RESISTANCE,t);}
            case HUMAN -> {Passage.gentle(p,MobEffects.HASTE,t);Passage.gentle(p,MobEffects.SPEED,t);}
            case MOTH -> {Passage.gentle(p,MobEffects.NIGHT_VISION,t);Passage.gentle(p,MobEffects.SLOW_FALLING,t);}
            case OTTER -> {Passage.gentle(p,MobEffects.DOLPHINS_GRACE,t);Passage.gentle(p,MobEffects.SPEED,t);}
            case STAG -> {Passage.gentle(p,MobEffects.SPEED,t);Passage.gentle(p,MobEffects.JUMP_BOOST,t);}
        }
    }
    private static boolean suitable(ServerPlayer p,BlockPos pad){
        return Surroundings.loaded(p,pad.above()) && Tides.water(p,pad) && p.level().getFluidState(pad).isSource()
            && p.level().getBlockState(pad).getCollisionShape(p.level(),pad).isEmpty() && p.level().getBlockState(pad.above()).isAir();
    }
    static List<BlockPos> water(ServerPlayer p,ServerPlayer q){
        var center=BlockPos.containing(p.position().lerp(q.position(),.5));
        var occupied=new HashSet<BlockPos>();
        for(var other:PONDS.values())if(other.world==p.level())occupied.addAll(other.pads);
        List<BlockPos> options=new ArrayList<>();
        for(var pos:BlockPos.withinManhattan(center,6)){
            if(!occupied.contains(pos) && suitable(p,pos) && Surroundings.near(p,pos,8) && Surroundings.near(q,pos,8))
                options.add(pos.immutable());
            if(options.size()>=72)break;
        }
        // Prefer spaced blossoms on the same surface. A tiny pond is welcome, too.
        for(int gap:new int[]{4,1})for(var first:options){
            var chosen=new ArrayList<BlockPos>();chosen.add(first);
            for(var pos:options){
                if(first.getY()!=pos.getY() || first.distSqr(pos)>32)continue;
                if(chosen.stream().anyMatch(x->x.distSqr(pos)<gap))continue;
                chosen.add(pos);
                if(chosen.size()==3)return List.copyOf(chosen);
            }
        }
        return List.of();
    }
    static final class Pond {
        final ServerPlayer fairy,siren;
        final List<BlockPos> pads;
        final net.minecraft.server.level.ServerLevel world;
        final long until;
        long next,pulse;
        int beat;
        boolean done;
        Pond(ServerPlayer a,ServerPlayer b,List<BlockPos> pads){
            fairy=a;siren=b;this.pads=pads;world=a.level();until=world.getGameTime()+2400;
        }
        private boolean okay(){
            return !done && fairy.level()==world && siren.level()==world && friends(fairy,siren)
                && current(fairy)==FAIRY && current(siren)==SIREN && world.getGameTime()<until
                && Surroundings.near(fairy,pads.getFirst(),15) && Surroundings.near(siren,pads.getFirst(),15)
                && pads.stream().allMatch(pos->suitable(fairy,pos));
        }
        ServerPlayer turn(){return beat%2==0?fairy:siren;}
        Vec3 pad(int i){return Vec3.atBottomCenterOf(pads.get(i)).add(0,.90,0);}
        String instruction(ServerPlayer p){
            if(done)return "The dance has ended";
            if(p==turn())return (beat%2==0?"Open lily ":"Sing to lily ")+(beat/2+1)+" / 3";
            return (beat%2==0?"The fairy opens":"The siren sings to")+" lily "+(beat/2+1)+" / 3";
        }
        void prompt(){
            for(var p:List.of(fairy,siren)){
                var line=Component.literal(instruction(p));
                if(p==turn()){
                    line.append("  ·  ").append(Component.keybind("key.pastelpetal.gift"));
                    if(p.position().distanceTo(pad(beat/2))>4.5)line.append("  ·  Move closer");
                }
                p.sendOverlayMessage(line.withColor(0xffe7c4));
            }
        }
        void tick(){
            if(!okay()){finish(false);return;}
            if(world.getGameTime()>=pulse){draw();prompt();}
        }
        void draw(){
            pulse=world.getGameTime()+40;
            for(int k=0;k<3;k++){
                int state=k<beat/2?3:k==beat/2?1+beat%2:0;
                Spirit.scene(fairy,Scene.LILY,state,pad(k),51);
            }
        }
        void play(ServerPlayer p){
            if(!okay()){finish(false);return;}
            long now=world.getGameTime();
            if(p!=turn() || p.position().distanceTo(pad(beat/2))>4.5){prompt();return;}
            if(now<next)return;
            next=now+6;
            var at=pad(beat/2);
            Spirit.scene(p,Scene.RIPPLE,1,at,32);
            MagicNotes.turn(fairy,siren,at,beat);
            beat++;
            if(beat==6){finish(true);return;}
            draw();prompt();
        }
        void page(Desk d){
            d.page("Moonpool dance","origins/pond",instruction(d.player()),
                "Follow the star to the next lily. Stand or swim within four blocks. Pink is the fairy’s turn. Blue is the siren’s turn.","Your dance");
            d.button("flower","Use my gift",instruction(d.player()),()->{if(!done){d.close();play(d.player());}else d.back();});
            d.button("home","Leave dance","End for both of you",()->{finish(false);d.back();});
        }
        void finish(boolean success){
            if(done)return;
            done=true;
            PONDS.remove(fairy.getUUID(),this);PONDS.remove(siren.getUUID(),this);
            if(fairy.level()==world)for(int i=0;i<3;i++)Spirit.scene(fairy,Scene.LILY,success?3:4,pad(i),success?240:1);
            if(success){
                grant(fairy,siren);
                for(var p:List.of(fairy,siren)){
                    var c=book(p);long day=Social.day(p);
                    var diary=Social.diary(p);
                    if(diary.collect("moonpool"))diary.remember("A butterfly rose from a lily at the Moonpool dance.");
                    if(c.lilyDay<day){
                        c.lilyDay=day;CozyProfileManager.markDirty();
                        Supplies.deliver(p,new ItemStack(OriginItems.LILY));
                        Social.notify(p,"Moonpool Lily  ·  A light to take home");
                    }else Social.notify(p,"Three flowers open  ·  Dance again tomorrow for a lily");
                }
            }else for(var p:List.of(fairy,siren))if(!p.isRemoved())Social.notify(p,"The pond grows still");
        }
    }
}
