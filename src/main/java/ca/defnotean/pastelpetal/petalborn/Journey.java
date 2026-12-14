package ca.defnotean.pastelpetal.petalborn;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

/** Short-lived interactions. A new identity, dimension, death or ritual ends them. */
final class Journey {
    final ResourceKey<Level> level;
    final int actor;
    final Origin origin;
    long mainAt,secondAt,nextNote,awakenUntil,castUntil,buddyUntil,liftUntil,trailUntil,bondUntil;
    long echoUntil,archUntil,sporesUntil,plantUntil;
    int flags,drifting,immersed,climbing,basking,rest,groundTicks;
    int buds;
    private int sentGuide=-1,sentChapter;
    private long sentMain,sentExtra;
    boolean usedLift,away,pollen,pounced,longTrail,sapling;
    BlockPos hearth;
    long hearthUntil;
    double peak,climbStart,lastY;
    Vec3 curlStart,flight,echo,arch,hidden;
    UUID guide;
    BlockPos plant;
    net.minecraft.world.level.block.Block planted;
    boolean lastGround;
    final List<BlockPos> caps=new ArrayList<>();
    Tides.Pebble pebble;
    Journey(ServerPlayer p,Origin o){
        level=p.level().dimension();actor=p.getId();origin=o;
        var book=Petalborn.book(p);
        var path=book.path(o);
        if(path!=null){
            mainAt=path.nextGift;
            secondAt=path.nextExtra;
        }
        usedLift=book.airStepSpent;
        peak=lastY=climbStart=p.getY();lastGround=p.onGround();
    }
    boolean fits(ServerPlayer p,Origin o){
        return origin==o && actor==p.getId() && level==p.level().dimension();
    }
    boolean is(int bit){return (flags&bit)!=0;}
    void set(int bit,boolean show){if(show)flags|=bit;else flags&=~bit;}
    long now(ServerPlayer p){return p.level().getGameTime();}
    void paint(ServerPlayer p,Chronicle.Path path){
        long t=now(p);
        set(BUDDY,t<buddyUntil);
        set(CEREMONY,t<awakenUntil);
        set(CAST,t<castUntil);
        set(FLY,t<liftUntil || drifting>0);
        set(TRAIL,t<trailUntil);
        set(CHORUS,t<bondUntil);
        set(FORM,path.radiant && path.stage()>=3);
        set(WEAK,path.weakness);
        var look=Spirit.pack(origin,path.stage(),path.traits,flags);
        if(origin==Origin.DREAM)look|=(long)(path.choice&7)<<39;
        if(path.band>0 && path.band<=Origin.ALL.size())look|=(long)path.band<<42;
        Spirit.wear(p,look);
        updateGuide(p,path);
    }
    private void updateGuide(ServerPlayer p,Chronicle.Path path){
        var diary=ca.defnotean.pastelpetal.social.Social.diary(p);
        int mode=diary.origins.guidance;
        if(mode==0 && sentGuide==0)return;
        if(mode!=0 && Harmony.pond(p)!=null)mode=0;
        int chapter=(mode&2)==0?0:path.tracked()+1;
        if(chapter==5 && Epilogue.earned(diary,origin))chapter=0;
        long main=(mode&1)==0?0:mainAt,second=(mode&1)==0?0:secondAt;
        if(sentGuide==mode && sentChapter==chapter && sentMain==main && sentExtra==second)return;
        sentGuide=mode;sentChapter=chapter;sentMain=main;sentExtra=second;
        Spirit.guide(p,origin,mode,chapter,main,second);
    }
    void pause(ServerPlayer p,boolean alt,int ticks){
        var path=Petalborn.book(p).path();
        var t=now(p);
        int wait=path.stage()>=4 ? (ticks*3+3)/4:ticks;
        if(alt)path.nextExtra=secondAt=t+wait;
        else path.nextGift=mainAt=t+wait;
        ca.defnotean.pastelpetal.gameplay.CozyProfileManager.markDirty();
        castUntil=t+15;
        MagicNotes.gift(p,this);
    }
    static boolean waiting(long now,long then){
        return then>now && then-now<=24000L*2;
    }
}
