package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.social.Social;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.DREAM;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

/** A dream waits in the journal until chosen. Never open a screen on wake or interrupt sleep. */
final class Dreaming {
    private Dreaming(){}
    static void register(){
        EntitySleepEvents.START_SLEEPING.register((entity,pos)->{
            if(!(entity instanceof ServerPlayer p) || p.isSpectator())return;
            if(current(p)==DREAM)weave(p,pos);
            for(var friend:p.level().players()){
                if(!friend.isSleeping() || !Social.near(p,friend,10) || !Social.mutual(p,friend))continue;
                if(current(p)==DREAM || current(friend)==DREAM)sleepover(p,friend);
            }
        });
    }
    static boolean sleepover(ServerPlayer a,ServerPlayer b){
        if(!a.isSleeping() || !b.isSleeping() || !Social.near(a,b,10) || !Social.mutual(a,b)
                || current(a)!=DREAM && current(b)!=DREAM)return false;
        long today=Social.day(a);
        if(book(a).sleepoverDay>=today || book(b).sleepoverDay>=today)return false;
        for(var p:java.util.List.of(a,b)){
            book(p).sleepoverDay=today;
            Social.diary(p).remember("Shared a butterfly dream at a sleepover.");
            CozyProfileManager.addPetals(p,4,"Butterfly dream");
            Passage.gentle(p,MobEffects.REGENERATION,210);
            Spirit.scene(p,Scene.DREAM,1,p.position().add(0,1,0),150);
        }
        Social.activity(a,b,"dream");
        return true;
    }
    private static boolean restingPlace(ServerPlayer p,BlockPos pos){
        return Surroundings.near(p,pos,4.5) && p.level().getBlockState(pos).getBlock() instanceof BedBlock;
    }
    static String weave(ServerPlayer p,BlockPos pos){
        if(current(p)!=DREAM || !restingPlace(p,pos))return "Stand by a bed to weave a dream";
        var c=book(p);
        if(c.path().weakness && !Surroundings.sheltered(p,pos.above()))return "Find a quiet bed under a roof";
        if(c.dream!=0)return "Read Last dream before starting another";
        if(Journey.waiting(p.level().getGameTime(),c.dreamAfter))return "Your butterfly is still on the way home";
        c.dream=1;CozyProfileManager.markDirty();
        Spirit.scene(p,Scene.DREAM,0,net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0,.1,0),115);
        moment(p,DREAM,1);
        return "A folded dream  ·  Open Last dream";
    }
    private static boolean destination(ServerPlayer p,int page){
        var feet=p.blockPosition();
        for(var at:BlockPos.betweenClosed(feet.offset(-3,-1,-3),feet.offset(3,2,3))){
            if(!Surroundings.loaded(p,at))continue;
            var state=p.level().getBlockState(at);
            if(page==2 && (state.is(BlockTags.FLOWERS) || state.getBlock() instanceof FlowerBlock))return true;
            if(page==3 && Tides.water(p,at))return true;
        }
        return false;
    }
    static String act(ServerPlayer p,Journey j,boolean alt){
        var c=book(p);
        if(alt){
            var here=Surroundings.point(p);
            if(!restingPlace(p,here)){
                for(var pos:BlockPos.withinManhattan(p.blockPosition(),4))
                    if(restingPlace(p,pos)){here=pos.immutable();break;}
            }
            if(!restingPlace(p,here))return "Face a bed or stand beside one";
            boolean free=c.dream==0;
            var result=weave(p,here);
            if(free && c.dream==1)j.pause(p,true,23);
            return result;
        }
        j.pause(p,false,18);
        j.buddyUntil=j.now(p)+3600;
        moment(p,DREAM,0);
        Spirit.scene(p,Scene.DREAM,2,p.position().add(0,1,0),34);
        if(c.dream>1 && destination(p,c.dream)){
            boolean flower=c.dream==2;
            Passage.gentle(p,flower?MobEffects.SLOW_FALLING:MobEffects.WATER_BREATHING,520);
            Social.diary(p).collect(flower?"dream:flower":"dream:river");
            Epilogue.mark(p,DREAM,flower?0:1);
            c.dream=0;c.dreamAfter=j.now(p)+600;
            CozyProfileManager.markDirty();moment(p,DREAM,3);
            return flower?"A dream of floating":"A dream of deep water";
        }
        return c.dream==2?"Carry the dream to a flower":c.dream==3?"Carry the dream to water":"A butterfly has joined you";
    }
    static boolean choose(ServerPlayer p,int route){
        if(!ready(p) || current(p)!=DREAM || book(p).dream!=1 || route<2 || route>3)return false;
        book(p).dream=route;CozyProfileManager.markDirty();
        moment(p,DREAM,2);
        return true;
    }
    static void page(Desk d){
        int which=d.diary().origins.dream;
        if(d.diary().origins.current()!=DREAM){OriginBook.open(d);return;}
        String story=switch(which){
            case 1->"The moon has two doors. A vine wraps around the first handle. The other one drips on the carpet. Which door do you open?";
            case 2->"Beyond the vine, a flower is dreaming of flying. Call your butterfly beside a real flower to deliver the letter.";
            case 3->"A paper boat has a letter for the reeds. Call your butterfly near water to carry the letter the rest of the way.";
            default->"Weave beside a bed or sleep through the night. Your next dream will wait here.";
        };
        d.page("Last dream","origins/dream_"+which,"The butterfly post",story,"Two doors");
        if(which==1){
            d.button("flower","The vine","A little more time in the air",()->choose(d.player(),2));
            d.button("field/azure","The river","A little more time underwater",()->choose(d.player(),3));
        }
        if(which==2 || which==3)d.link("pets","Call my butterfly","Deliver the letter",OriginBook::powers);
        d.note("friends","Sleepover","Sleep nearby for 4 Petals each");
        d.link("note","My story","Review your discoveries",OriginBook::story);
    }
}
