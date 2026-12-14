package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.journal.Diary;
import ca.defnotean.pastelpetal.season.*;
import ca.defnotean.pastelpetal.social.Social;
import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;

/** Authoritative player lifecycle and origin progression. Never awakens on its own. */
public final class Petalborn {
    private Petalborn(){}
    private static final Map<UUID,Journey> ACTIVE=new HashMap<>();
    private static final Map<UUID,Long> LAST_INPUT=new HashMap<>();

    public static void register(){
        Spirit.register();
        Dreaming.register();
        Harmony.register();
        ServerPlayConnectionEvents.JOIN.register((h,sender,server)->restore(h.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->{
            var p=h.getPlayer();
            LAST_INPUT.remove(p.getUUID());
            ACTIVE.remove(p.getUUID());
            Passage.reset(p);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((p,fresh,alive)->restore(fresh));
        ServerLifecycleEvents.SERVER_STOPPING.register(s->{ACTIVE.clear();LAST_INPUT.clear();});
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for(var p:server.getPlayerList().getPlayers())tick(p);
        });
    }
    public static Chronicle book(ServerPlayer p){return Social.diary(p).origins;}
    public static Origin current(ServerPlayer p){return book(p).current();}
    static boolean ready(ServerPlayer p){
        return p!=null && p.isAlive() && !p.isSpectator() && !p.isRemoved() && !p.isSleeping();
    }
    static Journey active(ServerPlayer p,Origin o){
        if(o==null)return null;
        var here=ACTIVE.get(p.getUUID());
        if(here==null || !here.fits(p,o)){
            here=new Journey(p,o);
            ACTIVE.put(p.getUUID(),here);
        }
        return here;
    }
    static Journey active(ServerPlayer p){return active(p,current(p));}

    static void restore(ServerPlayer p){
        ACTIVE.remove(p.getUUID());
        var o=current(p);
        Passage.reset(p);
        if(o==null){Spirit.wear(p,0);return;}
        var journey=active(p,o);
        Passage.setup(p,o);
        journey.paint(p,book(p).path());
    }
    /** Leave existing outfits, progress, and all other origin histories intact. */
    static String awaken(ServerPlayer p,Origin origin,boolean twilight){
        var d=Social.diary(p);
        var c=d.origins;
        if(!ready(p))return "Come back after resting";
        if(origin!=null && !c.unlocked(origin))return "That chapter is still hidden";
        if(origin==c.current())return origin==null?"Already resting":"Already awake";
        Harmony.leave(p);
        if(origin==null){
            c.active="";
            CozyProfileManager.markDirty();
            d.remember("Let my origin rest by the wishing pool.");
            restore(p);
            return "Origin resting";
        }
        boolean first=!c.paths.containsKey(origin.id);
        var chosen=c.paths.computeIfAbsent(origin.id,k->{
            var path=new Chronicle.Path();
            path.twilight=twilight;
            path.traits=Traits.preset(origin,twilight);
            return path;
        });
        c.active=origin.id;
        CozyProfileManager.markDirty();
        d.remember((first?"Awoke as ":"Returned to ")+origin.title+".");
        restore(p);
        var j=active(p,origin);
        j.awakenUntil=j.now(p)+66;
        MagicNotes.ritual(p);
        j.paint(p,chosen);
        Spirit.scene(p,Spirit.Scene.AWAKEN,origin.ordinal(),p.position(),72);
        return (first?"Awakened":"Welcome back")+"  ·  "+origin.title;
    }
    static void refresh(ServerPlayer p){
        CozyProfileManager.markDirty();
        var j=active(p);
        if(j!=null)j.paint(p,book(p).path());
    }
    public static boolean moment(ServerPlayer p,Origin o,int index){
        if(p==null || o==null || current(p)!=o || !p.isAlive() || p.isSpectator() || p.isRemoved())return false;
        var path=book(p).path();
        if(path==null || !path.earn(index))return false;
        String stage=Origin.STAGES.get(path.stage()-1);
        Social.diary(p).remember(o.title+"  ·  "+o.leaves.get(index).story());
        if(path.stage()==5){
            Social.diary(p).collect("origin:"+o.id);
            Epilogue.finish(p,o);
            ca.defnotean.pastelpetal.collection.CardBook.refresh(p);
        }
        refresh(p);
        Spirit.scene(p,Spirit.Scene.SHIMMER,o.ordinal(),p.position(),40);
        Spirit.milestone(p,o,path.stage());
        Social.notify(p,o.leaves.get(index).title()+"  ·  "+stage+"  "+path.stage()+" / 5");
        return true;
    }
    public static void hospitality(ServerPlayer p){moment(p,Origin.HUMAN,3);}
    public static void madeHome(ServerPlayer p){moment(p,Origin.HUMAN,2);Epilogue.settle(p);}
    static boolean metNightVisitor(Diary d){
        return d.discoveries.contains("wild:dusk") || d.discoveries.contains("wild:moon") || d.discoveries.contains("wild:lantern");
    }
    static boolean riverSwim(ServerPlayer p){
        if(!p.isUnderWater() || p.level().dimension()!=Level.OVERWORLD)return false;
        var biome=p.level().getBiome(p.blockPosition());
        return biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_OCEAN);
    }
    public static void examine(ServerPlayer p){
        var d=Social.diary(p);
        var c=d.origins;
        if(c.secretCount()==3 || p.level().dimension()!=Level.OVERWORLD)return;
        long clock=p.level().getOverworldClockTime();
        if(!c.butterflies && SkyDates.night(clock) && d.count("released")>0 && metNightVisitor(d)){
            c.butterflies=true;found(p,Origin.MOTH);
        }
        if(!c.river && d.count("fish")>=2 && riverSwim(p)){
            c.river=true;found(p,Origin.OTTER);
        }
        if(!c.aurora && d.count("fed")>=1 && SkyDates.night(clock) && SkyDates.lights(clock)
                && Stargazing.count(d)>=3 && Stargazing.conditions(p)==null){
            c.aurora=true;found(p,Origin.STAG);
        }
    }
    private static void found(ServerPlayer p,Origin o){
        CozyProfileManager.markDirty();
        Social.diary(p).remember("Found a hidden origin. "+o.title+".");
        Spirit.milestone(p,o,0);
        Social.notify(p,"Petalborn  ·  "+o.title+" discovered");
        Spirit.only(p,Spirit.Scene.SHIMMER,o.ordinal(),p.position(),p.position(),56);
    }
    static void tick(ServerPlayer p){
        if(!p.isAlive() || p.isRemoved() || p.isSpectator()){
            if(ACTIVE.remove(p.getUUID())!=null){
                Spirit.wear(p,0);
                Passage.reset(p);
            }
            return;
        }
        if(p.tickCount%20==0)examine(p);
        var o=current(p);
        if(o==null){
            if(book(p).airStepSpent && Passage.grounded(p)){
                book(p).airStepSpent=false;
                CozyProfileManager.markDirty();
            }
            return;
        }
        var j=ACTIVE.get(p.getUUID());
        if(j==null || !j.fits(p,o)){
            restore(p);j=active(p,o);
        }
        var path=book(p).path();
        if(!p.isSleeping()){
            Passage.tick(p,j,path);
            switch(o){
                case SPRITE, HONEY, WITCH, CLOUD, STAG -> GreenMagic.tick(p,j);
                case CELESTIAL, KITSUNE, CRYSTAL, MOTH -> LightMagic.tick(p,j);
                default -> {}
            }
        }
        j.paint(p,path);
    }

    static void use(ServerPlayer p,boolean alt){
        if(!ready(p) || p.containerMenu!=p.inventoryMenu)return;
        long now=p.level().getGameTime();
        if(Journey.waiting(now,LAST_INPUT.getOrDefault(p.getUUID(),0L)))return;
        LAST_INPUT.put(p.getUUID(),now+4);
        if(Harmony.tap(p))return;
        var o=current(p);
        if(o==null){Desk.open(p,OriginBook::open);return;}
        if(p.isPassenger() || p.isFallFlying() || p.getAbilities().flying && Passage.movement(o,alt)){
            hint(p,"Set both feet down first");return;
        }
        var j=active(p,o);
        long until=alt?j.secondAt:j.mainAt;
        if(Journey.waiting(now,until)){
            hint(p,"Ready in "+Math.ceilDiv(until-now,20)+"s");
            return;
        }
        String message=invoke(p,j,alt);
        j.paint(p,book(p).path());
        if(message!=null && !message.isBlank())hint(p,message);
    }
    static String invoke(ServerPlayer p,Journey j,boolean alt){
        return switch(j.origin){
            case FAIRY,FELINE,SIREN,CLOUD,OTTER,STAG -> Passage.act(p,j,alt);
            case SPRITE,HONEY -> GreenMagic.act(p,j,alt);
            case CELESTIAL,KITSUNE,MOTH,CRYSTAL -> LightMagic.act(p,j,alt);
            case DREAM -> Dreaming.act(p,j,alt);
            case HUMAN,SUGAR,WITCH -> CraftMagic.act(p,j,alt);
        };
    }
    static void hint(ServerPlayer p,String line){
        p.sendOverlayMessage(Component.literal(line).withColor(0xffe6a7));
    }
}
