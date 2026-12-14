package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.journal.*;
import ca.defnotean.pastelpetal.nature.*;
import ca.defnotean.pastelpetal.collection.CardBook;
import ca.defnotean.pastelpetal.studio.MusicBox;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.studio.FurnitureEntity;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

/** Isolated survival accounts. Exercise the shipped implementations without a client or operator powers. */
public final class OriginChecks {
    static BlockPos floor(GameTestHelper h){return h.absolutePos(new BlockPos(3,1,3));}
    static void stand(ServerPlayer p,BlockPos floor){
        p.setPos(Vec3.atBottomCenterOf(floor.above()));
        p.setOnGround(true);
        p.setYRot(0);p.setXRot(90);
    }
    static ServerPlayer start(GameTestHelper h,Origin o){
        var p=Players.survival(h);
        var floor=floor(h);
        p.level().setBlockAndUpdate(floor,Blocks.GRASS_BLOCK.defaultBlockState());
        stand(p,floor);
        awaken(p,o,false);
        h.assertTrue(current(p)==o && origin(of(p))==o,"Awaken "+o);
        return p;
    }
    static void stage(GameTestHelper h,ServerPlayer p,int expected,String message){
        var c=book(p);
        h.assertTrue(c.valid() && c.path().stage()==expected && Spirit.stage(of(p))==expected,
            message+" expected "+expected+" got "+c.path().stage()+" leaves="+c.path().leaves);
    }
    static void aim(ServerPlayer p,BlockPos target){
        var shape=p.level().getBlockState(target).getShape(p.level(),target);
        Vec3 point=shape.isEmpty()?Vec3.atCenterOf(target):Vec3.atLowerCornerOf(target).add(shape.bounds().getCenter());
        Vec3 d=point.subtract(p.getEyePosition());
        p.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        p.setYHeadRot(p.getYRot());
        p.setXRot((float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())));
        if(!target.equals(Surroundings.point(p)))System.out.println("Test aim at "+target+" from "+p.getEyePosition(1)+" dir="+p.getViewVector(1)+" actually reached="+Surroundings.point(p)+" current="+p.level().getBlockState(target));
    }
    static int count(ServerPlayer p,Item item){
        return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
    @GameTest public void followAChapter(GameTestHelper h){
        var p=start(h,FAIRY);
        var c=book(p);
        var path=c.path();
        h.assertTrue(c.guidance==0 && path.bookmark==0 && path.tracked()==0,"No HUD until requested");
        c.guidance=3;path.bookmark=4;
        h.assertTrue(path.tracked()==3 && c.valid(),"Choose a later chapter");
        moment(p,FAIRY,1);
        h.assertTrue(path.tracked()==3,"An unrelated discovery keeps the pinned chapter");
        awaken(p,HUMAN,false);
        h.assertTrue(c.guidance==3 && c.path().tracked()==0 && c.path().bookmark==0,"Independent chapters");
        awaken(p,FAIRY,false);
        h.assertTrue(path==c.path() && path.tracked()==3,"Return to the pinned path");
        moment(p,FAIRY,3);
        h.assertTrue(path.bookmark==0 && path.tracked()==0,"Continue with first open chapter");
        moment(p,FAIRY,0);
        h.assertTrue(path.tracked()==2,"Skip completed chapter");
        moment(p,FAIRY,2);
        h.assertTrue(path.tracked()==4,"Continue into epilogue");
        path.bookmark=-1;
        h.assertFalse(c.valid(),"Invalid chapter");
        path.bookmark=0;c.guidance=4;
        h.assertFalse(c.valid(),"Invalid mode");
        c.guidance=0;
        h.succeed();
    }
    @GameTest public void wishes(GameTestHelper h){
        var p=Players.survival(h);
        var q=Players.survival(h);
        var world=p.level();
        var base=floor(h);
        stand(p,base);stand(q,base.west());
        var pool=Workshop.get("wishing_pool");
        var spot=base.above().south(2);
        var site=new Workshop.Site(world.dimension(),spot,pool);
        var c=book(p);
        h.assertTrue(c.lanternSong==-1 && c.current()==null && WishingPool.release(p,site,42)!=null,"Missing pool");
        world.setBlockAndUpdate(spot,pool.block().defaultBlockState());
        var f=(FurnitureEntity)world.getBlockEntity(spot);
        for(int i=1;i<=3;i++){
            world.setBlockAndUpdate(spot.above(i),Blocks.STONE.defaultBlockState());
            h.assertTrue(WishingPool.release(p,site,42)!=null && f.selection()==-1 && c.lanternSong==-1,"Overhang "+i);
            world.setBlockAndUpdate(spot.above(i),Blocks.AIR.defaultBlockState());
        }
        stand(p,base.east(8));
        h.assertTrue(WishingPool.release(p,site,42)!=null,"Walking away");
        stand(p,base);
        h.assertTrue(WishingPool.release(p,new Workshop.Site(net.minecraft.world.level.Level.NETHER,spot,pool),42)!=null
            && WishingPool.release(p,site,256)!=null && WishingPool.release(p,site,-1)!=null && c.lanternSong==-1,"Stale ritual and invalid songs");
        var tunes=new HashSet<String>();
        for(int i=0;i<256;i++){
            String keys="";
            for(int j=0;j<4;j++)keys+=WishingPool.wish(i,j);
            h.assertTrue(tunes.add(keys) && keys.matches("[0-3]{4}"),"Four unique wishes "+i);
        }
        h.assertTrue(WishingPool.release(p,site,228)==null && f.selection()==228 && f.started()>world.getGameTime()
            && c.lanternSong==228 && c.current()==null && c.paths.isEmpty() && c.valid(),"Wish without awakening");
        h.assertTrue(WishingPool.release(q,site,0)!=null && book(q).lanternSong==-1 && f.selection()==228,"One performance per pool");
        world.setBlockAndUpdate(spot,Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(spot,pool.block().defaultBlockState());
        h.assertTrue(WishingPool.release(p,site,255)!=null && WishingPool.release(q,site,0)==null
            && book(q).lanternSong==0 && c.lanternSong==228,"Replacing the pool does not reset personal cooldown");
        awaken(p,HUMAN,false);
        h.assertTrue(c.lanternSong==228 && c.valid() && Social.diary(p).discoveries.contains("wish_lanterns"),"Song stays through a change");
        c.lanternSong=256;
        h.assertFalse(c.valid(),"Reject out-of-range song on load");
        c.lanternSong=228;
        h.succeed();
    }
    @GameTest public void unchosenAndHidden(GameTestHelper h){
        ServerPlayer p=Players.survival(h);
        var c=book(p);
        h.assertTrue(c.valid() && of(p)==0 && c.paths.isEmpty() && c.current()==null,"No forced awakening");
        h.assertTrue(ALL.size()==16 && ALL.stream().filter(c::unlocked).count()==13,"Thirteen paths by default");
        for(var secret:List.of(MOTH,OTTER,STAG)){
            awaken(p,secret,false);h.assertTrue(c.paths.isEmpty() && c.current()==null,"Locked "+secret);
        }
        p.setGameMode(GameType.SPECTATOR);
        awaken(p,FAIRY,false);
        h.assertTrue(c.current()==null,"Spectator does not awaken");
        p.setGameMode(GameType.SURVIVAL);
        awaken(p,HUMAN,false);
        h.assertTrue(c.current()==HUMAN && traits(of(p))==Traits.preset(HUMAN,false)
            && (traits(of(p))&32767)==0 && !has(of(p),WEAK),"Classic human");
        h.assertFalse(moment(p,SPRITE,0) || moment(p,HUMAN,-1) || moment(p,HUMAN,4),"No progress in another story");
        awaken(p,null,false);
        h.assertTrue(c.current()==null && of(p)==0 && c.paths.size()==1,"Rest and retain");
        h.succeed();
    }

    @GameTest public void allFiveStagesAndColors(GameTestHelper h){
        var p=start(h,FAIRY);
        var c=book(p);
        c.butterflies=c.river=c.aurora=true;
        var names=new HashSet<String>();
        var ids=new HashSet<String>();
        for(var o:ALL){
            h.assertTrue(ids.add(o.id) && names.add(o.form()) && Origin.find(o.id)==o && Origin.at(o.ordinal())==o,"Unique identity "+o);
            awaken(p,o,false);
            stage(h,p,1,"First light "+o);
            var style=Traits.preset(o,false);
            h.assertTrue(Traits.preset(o,true)!=style && traits(of(p))==style && Traits.valid(style),"Starting light "+o);
            h.assertFalse(has(of(p),FORM|WEAK),"Weakness and radiant form are opt-in");
            var path=c.path();
            int n=1;
            for(int step:new int[]{2,0,3,1}){
                h.assertTrue(moment(p,o,step) && !moment(p,o,step) && path.earned(step),"Each chapter once "+o);
                stage(h,p,++n,o+" chapter "+step);
                if(n==3){path.radiant=true;refresh(p);h.assertTrue(has(of(p),FORM),"Form at three");}
            }
            h.assertTrue(path.next()==4 && path.leaves==15,"Complete "+o);
            for(var field:Traits.Slot.values()){
                for(int id=0;id<field.choices.size();id++){
                    int next=field.with(style,id);
                    h.assertTrue(field.index(next)==id && Traits.valid(next),"Choice "+field+" "+id);
                    for(var other:Traits.Slot.values())if(other!=field)
                        h.assertTrue(other.index(next)==other.index(style),"Choices remain independent");
                    long bits=pack(o,5,next,FOX|CURL|WEAK|FORM);
                    h.assertTrue(origin(bits)==o && Spirit.stage(bits)==5 && traits(bits)==next && has(bits,WEAK)
                        && has(bits,FORM) && !has(bits,FLY),"Appearance round trip");
                }
            }
            path.weakness=true;path.traits=Traits.Slot.COLOR.with(style,15-o.ordinal());
            refresh(p);
            var j=active(p);
            j.pause(p,true,40);
            h.assertTrue(j.secondAt-j.now(p)==30,"Recovery at stage four and above");
            awaken(p,null,false);
            h.assertTrue(of(p)==0 && current(p)==null,"Clean exit");
            awaken(p,o,true);
            h.assertTrue(path==c.path() && !path.twilight && has(of(p),FORM) && has(of(p),WEAK)
                && traits(of(p))==path.traits && active(p).secondAt==j.secondAt,"Restore a path, no free cooldown");
        }
        h.assertTrue(c.paths.size()==16 && c.valid() && c.secretCount()==3,"Complete chronicle");
        var saved=Spread.JSON.fromJson(Spread.JSON.toJson(c),Chronicle.class);
        h.assertTrue(saved.valid() && saved.paths.size()==16 && saved.current()==STAG,"Persist all paths");
        saved.path().leaves=63;
        h.assertFalse(saved.valid(),"Reject malformed stage bits");
        h.succeed();
    }

    @GameTest public void keepsakeShelf(GameTestHelper h){
        var p=Players.survival(h);
        var c=book(p);
        var d=Social.diary(p);
        var songs=new HashSet<String>();
        c.aurora=c.river=c.butterflies=true;
        for(var o:ALL){
            awaken(p,o,false);
            var card=CardBook.cards().get(CardBook.CLASSIC+o.ordinal());
            for(int k=0;k<3;k++)moment(p,o,k);
            h.assertTrue(MusicBox.storyTune(d,o)==null && !card.owned(d) && !CardBook.mayStamp(d,card.sticker()),
                "Keep the finale locked "+o);
            moment(p,o,3);
            awaken(p,null,false);
            var tune=MusicBox.storyTune(d,o);
            h.assertTrue(tune!=null && tune.valid() && songs.add(tune.notes()) &&
                tune.equals(MusicBox.Song.read(tune.sheet())) && MusicBox.duration(MusicBox.CUSTOM,tune.notes())>100,
                "Original score for "+o);
            h.assertTrue(card.owned(d) && card.visible(CardBook.mask(d)) && CardBook.mayStamp(d,card.sticker()) &&
                CardBook.read(card.print())==card && o.form().equals(card.title()),"Story card "+o);
        }
        h.assertTrue(d.songs.isEmpty() && !d.discoveries.contains("secret:cards"),"Separate from player tunes and first album");
        h.succeed();
    }

    @GameTest public void allEpilogues(GameTestHelper h){
        var p=start(h,FAIRY);var d=Social.diary(p);var c=book(p);
        c.butterflies=c.river=c.aurora=true;
        h.assertTrue(Epilogue.FIRST_FRAME==6+DayTrips.ALL.size() && Epilogue.frames(d)==0,"No starting story frames");
        var names=new HashSet<String>();
        for(var trip:DayTrips.ALL)names.add(trip.frame());
        for(var o:ALL){
            awaken(p,o,false);
            var page=Epilogue.of(o);
            int n=Math.max(1,page.parts().size());
            h.assertTrue(n<=8 && names.add(page.frame()),"Distinct frame "+o);
            Epilogue.mark(p,o,-1);Epilogue.mark(p,o,n);
            h.assertTrue(c.path().epilogue==0,"No unrelated credit "+o);
            if(o.ordinal()%2==0)for(int i=0;i<4;i++)moment(p,o,i);
            for(int part=n-1;part>=0;part--){
                h.assertFalse(Epilogue.earned(d,o),"No unfinished reward "+o);
                Epilogue.mark(p,o,part);Epilogue.mark(p,o,part);
            }
            if(o.ordinal()%2!=0){
                h.assertFalse(Epilogue.earned(d,o),"Wait for Radiant "+o);
                for(int i=0;i<4;i++)moment(p,o,i);
            }
            h.assertTrue(Epilogue.earned(d,o) && d.discoveries.contains("epilogue:"+o.id),"Credit either order "+o);
            int memories=d.memories.size();
            var latest=List.copyOf(d.memories);
            Epilogue.mark(p,o,0);Epilogue.finish(p,o);
            h.assertTrue(d.memories.size()==memories && latest.equals(d.memories),"Do not repeat the reward "+o);
        }
        awaken(p,null,false);
        h.assertTrue(c.valid() && Epilogue.frames(d)==65535 && DayTrips.frames(d)==0,"All frames while resting");
        var prefs=new Comfort.Preferences(0,(Epilogue.frames(d)<<16)|0x554a,0L);
        for(int i=-1;i<=16;i++)h.assertTrue(prefs.storyFrame(i)==(i>=0 && i<16),"Story bit "+i);
        for(int i=0;i<8;i++)h.assertTrue(prefs.souvenir(i)==(i%2==0),"Classic bit "+i);
        h.assertTrue(prefs.contrast() && prefs.theme()==2 && prefs.guideStars() && !prefs.silent(),"Other preferences unchanged");
        c.path(FAIRY).epilogue=256;h.assertFalse(c.valid(),"Invalid extra flag");
        c.path(FAIRY).epilogue=255;
        h.succeed();
    }
    @GameTest public void graceAndSwitching(GameTestHelper h){
        var p=start(h,HUMAN);
        double safe=p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        awaken(p,FELINE,false);
        h.assertTrue(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)==safe+10,"Soft feet");
        restore(p);
        h.assertTrue(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)==safe+10,"Cannot stack landing distance");
        var j=active(p);
        p.setOnGround(false);p.setPos(p.position().add(0,3.4,0));tick(p);
        stand(p,floor(h));tick(p);
        h.assertTrue(book(p).path().earned(1),"Three-block landing");
        invoke(p,j,false);
        for(int i=0;i<61;i++)tick(p);
        h.assertTrue(has(of(p),CURL) && book(p).path().earned(2),"Doze");
        p.setPos(p.position().add(.89,0,0));tick(p);
        h.assertFalse(has(of(p),CURL),"Move to stretch");
        awaken(p,null,false);
        h.assertTrue(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)==safe && of(p)==0,"No stale fall bonus");
        awaken(p,FAIRY,false);
        p.setGameMode(GameType.SPECTATOR);tick(p);
        h.assertTrue(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)==safe && of(p)==0,"Spectating pauses gifts");
        p.setGameMode(GameType.SURVIVAL);tick(p);
        h.assertTrue(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)==safe+4 && origin(of(p))==FAIRY,"Back in survival");
        h.succeed();
    }
    @GameTest public void flutterAndFlowers(GameTestHelper h){
        var p=start(h,FAIRY);var j=active(p);
        var root=floor(h);var w=h.getLevel();
        h.assertTrue(invoke(p,j,false)!=null && !j.usedLift,"No launch on ground");
        p.setOnGround(false);p.setPos(p.position().add(0,1,0));
        String why=invoke(p,j,false);
        h.assertTrue(j.usedLift && p.getDeltaMovement().y>0 && book(p).path().earned(0),"Flutter "+why);
        h.assertTrue(invoke(p,j,false)!=null,"No second flutter");
        p.setPos(p.position().add(4.21,0,0));tick(p);
        h.assertTrue(book(p).path().earned(2),"Cross the garden");
        awaken(p,CLOUD,false);
        h.assertTrue(active(p).usedLift && !book(p).path().earned(0),"Switching midair preserves the jump");
        invoke(p,active(p),false);
        h.assertFalse(book(p).path().earned(0),"Cannot chain leaps by switching");
        stand(p,root);tick(p);tick(p);
        h.assertFalse(active(p).usedLift,"A landing restores the leap");
        awaken(p,FAIRY,true);j=active(p);
        for(int i=0;i<8;i++){
            var soil=root.offset(i%3-1,0,i/3+1);
            w.setBlockAndUpdate(soil,(i%2==0?Blocks.MOSS_BLOCK:Blocks.GRASS_BLOCK).defaultBlockState());
            p.setPos(Vec3.atBottomCenterOf(soil.above().north()));
            aim(p,soil);book(p).path().choice=i;
            why=invoke(p,j,true);
            h.assertTrue(w.getBlockState(soil.above()).is(GreenMagic.FLOWERS.get(i)),"Flower choice "+i+" "+why);
            h.assertFalse(GreenMagic.grow(p,soil.above(),3),"Never overwrite the bloom");
            w.removeBlock(soil.above(),false);
        }
        h.assertTrue(book(p).blooms==255,"All flower colors");
        stage(h,p,5,"Full fairy story");
        var target=root.south();p.setPos(Vec3.atBottomCenterOf(root.above()));
        w.setBlockAndUpdate(target.above(),Blocks.GLASS.defaultBlockState());
        aim(p,target.above());invoke(p,j,true);
        h.assertTrue(w.getBlockState(target.above()).is(Blocks.GLASS) && w.getBlockState(target.above(2)).isAir(),"Honor occupied spaces");
        p.setGameMode(GameType.ADVENTURE);
        w.removeBlock(target.above(),false);aim(p,target);
        invoke(p,j,true);
        h.assertTrue(w.getBlockState(target.above()).isAir(),"Adventure cannot place flowers");
        h.succeed();
    }

    @GameTest public void spriteMushroomsAndFriends(GameTestHelper h){
        var p=start(h,SPRITE);var j=active(p);
        var w=p.level();var root=floor(h);
        for(var q:BlockPos.betweenClosed(root.offset(-2,0,-2),root.offset(2,0,2)))
            w.setBlockAndUpdate(q,Blocks.PODZOL.defaultBlockState());
        var result=invoke(p,j,false);
        h.assertTrue(j.hidden!=null && j.caps.size()==4,"Mushroom hunt "+result);
        invoke(p,j,false);
        h.assertTrue(j.hidden!=null && count(p,OriginItems.MOREL)==0,"Approach the right mushroom");
        p.setPos(j.hidden);invoke(p,j,false);
        h.assertTrue(count(p,OriginItems.MOREL)==1 && j.hidden==null && j.caps.isEmpty(),"Pick just one");
        invoke(p,j,false);
        h.assertTrue(j.hidden==null,"Respect forage cooldown");
        stand(p,root);
        var plant=root.south().above();
        w.setBlockAndUpdate(plant.below(),Blocks.FARMLAND.defaultBlockState());
        w.setBlockAndUpdate(plant,Blocks.WHEAT.defaultBlockState());
        aim(p,plant);
        result=invoke(p,j,true);
        h.assertTrue(w.getBlockState(plant).getValue(CropBlock.AGE)==2,"Tend crop "+result);
        var animal=Woodlander.visit(w,FieldKind.MOUSE,p.position().add(1,0,0));
        h.assertTrue(animal!=null,"Woodlander visit");
        GreenMagic.befriend(p,animal);
        h.assertTrue(GreenMagic.walking(p,animal) && animal.walksWith(p),"New friend");
        var q=Players.survival(h);awaken(q,SPRITE,false);
        GreenMagic.befriend(q,animal);
        h.assertTrue(GreenMagic.walking(p,animal) && !animal.walksWith(q) && book(q).friend==-1,"Never redirect a friend's guest");
        stage(h,p,5,"Woodland story");
        var next=Woodlander.visit(w,FieldKind.SQUIRREL,p.position().add(-1,0,0));
        GreenMagic.befriend(p,next);
        h.assertTrue(animal.isRemoved() && GreenMagic.walking(p,next),"One walking buddy");
        awaken(p,HUMAN,false);next.tick();
        h.assertTrue(next.isRemoved() && book(p).friend==0,"Walk ends, friend remembered");
        h.succeed();
    }
}
