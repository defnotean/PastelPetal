package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.SafeLanding;
import ca.defnotean.pastelpetal.nature.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static ca.defnotean.pastelpetal.petalborn.Surroundings.*;
import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;
import static ca.defnotean.pastelpetal.petalborn.Origin.*;
import static ca.defnotean.pastelpetal.petalborn.Spirit.*;

public final class GreenMagic {
    private GreenMagic(){}
    static final List<Block> FLOWERS=List.of(Blocks.POPPY,Blocks.OXEYE_DAISY,Blocks.CORNFLOWER,
        Blocks.PINK_TULIP,Blocks.ALLIUM,Blocks.AZURE_BLUET,Blocks.BLUE_ORCHID,Blocks.ORANGE_TULIP);
    private static boolean soil(ServerPlayer p,BlockPos pos){
        if(!loaded(p,pos))return false;
        var floor=p.level().getBlockState(pos);
        return floor.is(Blocks.GRASS_BLOCK)||floor.is(Blocks.MOSS_BLOCK)||floor.is(BlockTags.DIRT)
            ||floor.is(Blocks.PODZOL)||floor.is(Blocks.MYCELIUM);
    }
    static String flower(ServerPlayer p,Journey j){
        var at=point(p);
        if(!soil(p,at))return "Aim at grass, moss or soil";
        int choice=book(p).path().choice;
        Block bloom=FLOWERS.get(choice);
        if(!plant(p,at.above(),bloom.defaultBlockState()))return "Pick an empty, buildable spot";
        var c=book(p);
        c.blooms|=1<<choice;
        CozyProfileManager.markDirty();
        Epilogue.mark(p,FAIRY,choice);
        moment(p,FAIRY,1);
        if(Integer.bitCount(c.blooms)>=3)moment(p,FAIRY,3);
        j.pause(p,true,90);
        Spirit.scene(p,Scene.POLLEN,FAIRY.ordinal(),Vec3.atCenterOf(at).add(0,1,0),40);
        return "Garden colors  ·  "+Integer.bitCount(c.blooms)+" / 8";
    }
    static boolean grow(ServerPlayer p,BlockPos pos,int amount){
        if(!writable(p,pos) || amount<1)return false;
        var w=p.level();
        var state=w.getBlockState(pos);
        boolean changed=false;
        if(state.getBlock() instanceof WindowBox)changed=WindowBox.grow(w,pos,state,amount);
        else if(state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)){
            int age=crop.getAge(state);
            int target=Math.min(crop.getMaxAge(),age+amount);
            var next=crop.getStateForAge(target);
            if(next.getBlock()!=state.getBlock() || state.hasBlockEntity())return false;
            // Only advance the crop's age. Other mods can attach orientation or variety properties.
            for(var field:state.getProperties()){
                if(!(field instanceof net.minecraft.world.level.block.state.properties.IntegerProperty integer)
                        || state.getValue(integer)!=age || next.getValue(integer)!=target)continue;
                var grown=state.setValue(integer,target);
                if(crop.getAge(grown)==target && grown.canSurvive(w,pos)){
                    changed=w.setBlockAndUpdate(pos,grown);
                    break;
                }
            }
        }else if(state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE)<3)
            changed=w.setBlockAndUpdate(pos,state.setValue(SweetBerryBushBlock.AGE,Math.min(3,state.getValue(SweetBerryBushBlock.AGE)+amount)));
        else if(state.getBlock() instanceof SaplingBlock && state.hasProperty(SaplingBlock.STAGE) && state.getValue(SaplingBlock.STAGE)==0)
            changed=w.setBlockAndUpdate(pos,state.setValue(SaplingBlock.STAGE,1));
        if(changed)WorldEffects.particles(w,ParticleTypes.HAPPY_VILLAGER,pos.getX()+.5,pos.getY()+.7,pos.getZ()+.5,8,.28,.16,.28,.025);
        return changed;
    }
    static String tend(ServerPlayer p,Journey j,boolean blessing){
        var at=point(p);
        if(!grow(p,at,blessing?1:2))return "Aim at an unripe crop, sapling or window box";
        j.pause(p,true,blessing?160:66);
        if(blessing){
            j.plant=at;j.planted=p.level().getBlockState(at).getBlock();j.buds=3;
            j.plantUntil=j.now(p)+40;
            moment(p,WITCH,1);
            if(j.hearth!=null && j.hearthUntil>j.now(p) && at.distSqr(j.hearth)<=25 && loaded(p,j.hearth)
                    && p.level().getBlockState(j.hearth).is(((BlockItem)OriginItems.KNOT).getBlock()))
                Epilogue.mark(p,WITCH);
            Spirit.scene(p,Scene.CHARM,WITCH.ordinal(),Vec3.atCenterOf(at),128);
        }else{
            moment(p,SPRITE,2);
            if(j.guide!=null && p.level().getEntity(j.guide) instanceof Woodlander friend &&
                    friend.isAlive() && friend.walksWith(p) && p.distanceToSqr(friend)<=36)Epilogue.mark(p,SPRITE);
        }
        return blessing?"Garden charm  ·  Stay nearby for three more pulses":"A little growth";
    }
    static void tick(ServerPlayer p,Journey j){
        long now=j.now(p);
        if(j.origin==WITCH && j.plant!=null && now>=j.plantUntil){
            if(near(p,j.plant,6) && p.level().getBlockState(j.plant).is(j.planted)
                    && grow(p,j.plant,1) && --j.buds>0)j.plantUntil=now+40;
            else j.plant=null;
        }
        if(j.origin==SPRITE && j.hidden!=null && now>=j.sporesUntil){
            j.hidden=null;j.caps.clear();
        }
    }
    static String act(ServerPlayer p,Journey j,boolean alt){
        if(j.origin==HONEY)return bee(p,j,alt);
        return alt?tend(p,j,false):listen(p,j);
    }
    private static boolean tree(ServerPlayer p,BlockPos root){
        if(!soil(p,root))return false;
        var floor=p.level().getBlockState(root);
        if(floor.is(Blocks.MYCELIUM) || floor.is(Blocks.PODZOL))return true;
        for(int i=0;i<6;i++)for(Direction dir:Direction.Plane.HORIZONTAL){
            var q=root.above(i+1).relative(dir,i==5?0:1);
            if(loaded(p,q) && (p.level().getBlockState(q).is(BlockTags.LOGS)||p.level().getBlockState(q).is(BlockTags.LEAVES)))
                return true;
        }
        return false;
    }
    private static String listen(ServerPlayer p,Journey j){
        long now=j.now(p);
        var c=book(p);
        if(j.hidden!=null && now<j.sporesUntil){
            if(p.distanceToSqr(j.hidden)>2.35)return "Follow the gold sparks to the little cap";
            var gift=new ItemStack(OriginItems.MOREL);
            if(!Supplies.fits(p,gift))return "Leave space in your bag";
            Supplies.deliver(p,gift);
            Spirit.scene(p,Scene.SHIMMER,SPRITE.ordinal(),j.hidden,22);
            Spirit.only(p,Scene.SPORES,0,j.hidden,j.hidden,1);
            j.hidden=null;j.caps.clear();
            c.forageAfter=now+600;CozyProfileManager.markDirty();
            j.pause(p,false,12);moment(p,SPRITE,1);
            return "A little Glow Morel for your basket";
        }
        if(Journey.waiting(now,c.forageAfter))return "Mushrooms return in "+Math.ceilDiv(c.forageAfter-now,20)+"s";
        var root=point(p);
        if(!tree(p,root)){
            if(c.path().weakness && !soil(p,p.blockPosition().below()))return "Walk on soft earth to hear the roots";
            root=p.blockPosition().below();
        }
        if(!tree(p,root))return "Try soil by a tree, podzol or mycelium";
        if(c.path().weakness && !soil(p,p.blockPosition().below()))return "Stand on soil or grass to listen";
        j.caps.clear();
        for(var q:BlockPos.betweenClosed(root.offset(-3,0,-3),root.offset(3,0,3))){
            var spot=q.above();
            if(soil(p,q) && loaded(p,spot) && p.level().getBlockState(spot).isAir() && near(p,spot,5.8)
                    && p.distanceToSqr(Vec3.atBottomCenterOf(spot))>2.2)j.caps.add(spot.immutable());
        }
        if(j.caps.isEmpty())return "Leave some open ground around the tree";
        Collections.shuffle(j.caps,new Random(p.getRandom().nextLong()));
        while(j.caps.size()>4)j.caps.removeLast();
        j.hidden=Vec3.atBottomCenterOf(j.caps.getFirst());
        j.sporesUntil=now+360;
        for(int k=0;k<j.caps.size();k++){
            var at=Vec3.atBottomCenterOf(j.caps.get(k));
            Spirit.only(p,Scene.SPORES,k==0?1:0,at,at,360);
        }
        j.pause(p,false,10);moment(p,SPRITE,0);
        return "Find the golden mushroom  ·  Listen beside it";
    }
    public static boolean walking(ServerPlayer owner,Woodlander guest){
        return current(owner)==SPRITE && guest.getUUID().equals(active(owner).guide);
    }
    public static void befriend(ServerPlayer p,Woodlander guest){
        if(current(p)!=SPRITE || !guest.isAlive() || !guest.availableTo(p) || guest.level()!=p.level())return;
        int id=FieldKind.WOODS.indexOf(guest.kind());
        if(id<0)return;
        var pals=p.level().getEntitiesOfClass(Woodlander.class,p.getBoundingBox().inflate(34),w->w.walksWith(p));
        for(var pal:pals)if(pal!=guest)pal.discard();
        guest.follow(p);
        active(p).guide=guest.getUUID();
        book(p).friend=id;
        CozyProfileManager.markDirty();moment(p,SPRITE,3);
    }
    static String visit(ServerPlayer p){
        var c=book(p);
        if(current(p)!=SPRITE || c.friend<0)return "Feed a woodland friend to invite one";
        var landing=SafeLanding.find(p.level(),p.blockPosition(),false);
        if(landing==null)return "Find a little open ground";
        var current=p.level().getEntitiesOfClass(Woodlander.class,p.getBoundingBox().inflate(34),w->w.walksWith(p));
        if(!current.isEmpty())return "Already walking together";
        if(p.level().getEntitiesOfClass(Woodlander.class,p.getBoundingBox().inflate(12)).size()>=6)return "Already a crowd here";
        var guest=Woodlander.visit(p.level(),FieldKind.WOODS.get(c.friend),landing);
        if(guest==null)return "Try an open spot";
        guest.follow(p);
        active(p).guide=guest.getUUID();
        return "Going for a walk with "+guest.kind().title;
    }
    private static String bee(ServerPlayer p,Journey j,boolean alt){
        var c=book(p);var w=p.level();
        var at=point(p);
        var target=at==null?null:w.getBlockState(at);
        if(c.path().weakness && p.isInWaterOrRain())return "Your bee is sheltering from the rain";
        boolean flower=target!=null && (target.is(BlockTags.FLOWERS) || target.getBlock() instanceof FlowerBlock);
        long now=j.now(p);
        if(!alt){
            j.buddyUntil=now+20*180;
            moment(p,HONEY,0);
            if(!flower){
                j.pause(p,false,14);
                return "Your bee is here  ·  Face a flower";
            }
            var id=BuiltInRegistries.BLOCK.getKey(target.getBlock()).toString();
            j.pollen=true;
            if(c.pollen.size()<3 && c.pollen.add(id)){
                c.nectar=c.pollen.size();CozyProfileManager.markDirty();
            }
            j.pause(p,false,16);
            Spirit.scene(p,Scene.POLLEN,HONEY.ordinal(),Vec3.atCenterOf(at),28);
            moment(p,HONEY,1);
            return c.nectar==3?"Honey ready  ·  Bring a glass bottle":"Nectar  ·  "+c.nectar+" / 3 flower varieties";
        }
        boolean hive=target!=null && target.getBlock() instanceof BeehiveBlock && target.hasProperty(BeehiveBlock.HONEY_LEVEL);
        boolean harvest=hive || c.nectar==3 && !flower && (target==null || !(target.getBlock() instanceof CropBlock
            || target.getBlock() instanceof WindowBox || target.is(Blocks.SWEET_BERRY_BUSH) || target.getBlock() instanceof SaplingBlock));
        if(harvest){
            if(hive){
                if(!writable(p,at))return "Find a hive you can tend";
                if(target.getValue(BeehiveBlock.HONEY_LEVEL)<5)return "Wait for the hive to fill";
            }else if(Journey.waiting(now,c.honeyAfter))return "Fresh honey in "+Math.ceilDiv(c.honeyAfter-now,20)+"s";
            var cost=List.of(Items.GLASS_BOTTLE);
            if(!Supplies.enough(p,cost))return "Bring a glass bottle";
            var jar=new ItemStack(Items.HONEY_BOTTLE);
            if(!Supplies.fits(p,jar))return "Leave room for honey";
            if(hive && !w.setBlockAndUpdate(at,target.setValue(BeehiveBlock.HONEY_LEVEL,0)))return "Try another hive";
            if(!Supplies.take(p,cost))return "Bring a glass bottle";
            if(!hive){
                c.pollen.clear();c.nectar=0;c.honeyAfter=now+600;
                CozyProfileManager.markDirty();
            }
            Supplies.deliver(p,jar);j.pollen=false;
            j.pause(p,true,24);
            moment(p,HONEY,3);
            return "A bottle of honey";
        }
        if(!j.pollen)return "Gather pollen from a flower first";
        boolean success=false;
        if(flower && target.is(BlockTags.SMALL_FLOWERS) && !target.hasBlockEntity() && writable(p,at)){
            for(var direction:Direction.Plane.HORIZONTAL){
                var nearby=at.relative(direction);
                if(soil(p,nearby.below()) && plant(p,nearby,target.getBlock().defaultBlockState())){success=true;break;}
            }
        }else success=grow(p,at,1);
        if(!success)return "Try an unripe crop or a small flower with space beside it";
        j.pollen=false;j.pause(p,true,63);
        Spirit.scene(p,Scene.POLLEN,HONEY.ordinal(),Vec3.atCenterOf(at),36);
        moment(p,HONEY,2);
        if(c.nectar>=3)Epilogue.mark(p,HONEY);
        return "Pollinated  ·  Your bee did a little dance";
    }

    static String weather(ServerPlayer p,Journey j){
        int mode=Math.min(book(p).path().choice,2);
        var hit=point(p);
        var spot=hit==null?p.blockPosition():hit;
        if(!p.level().canSeeSky(spot.above()))return "Choose somewhere under open sky";
        var at=Vec3.atBottomCenterOf(spot).add(0,.2,0);
        boolean bright=mode==1;
        int grew=0;
        if(mode!=2 && hit!=null){
            for(var q:BlockPos.betweenClosed(hit.offset(-1,0,-1),hit.offset(1,0,1)))
                if(grow(p,q,bright?1:2))grew++;
        }
        if(mode==0 && grew>0)moment(p,CLOUD,2);
        if(bright){
            p.clearFire();
            Passage.gentle(p,MobEffects.SPEED,120);
            moment(p,CLOUD,3);
        }
        if(mode==2){
            p.clearFire();
            Passage.gentle(p,MobEffects.SLOW_FALLING,160);
        }
        j.pause(p,true,140);
        Epilogue.mark(p,CLOUD,mode);
        Spirit.scene(p,mode==0?Scene.RAIN:bright?Scene.SUN:Scene.SNOW,CLOUD.ordinal(),at,125);
        return mode==2?"Flurry  ·  A gentle fall":bright?"Sunbreak  ·  A breeze at your back":
                grew>0?"Shower  ·  "+grew+" plants watered":"Shower  ·  Try it over your garden";
    }
    static String arch(ServerPlayer p,Journey j){
        if(!Passage.sky(p))return "Choose a patch under open sky";
        var aimed=point(p);
        var at=aimed==null?p.position().add(Passage.forward(p).scale(3)):Vec3.atBottomCenterOf(aimed);
        if(!loaded(p,BlockPos.containing(at)))return "Stay close to the clearing";
        var weak=book(p).path().weakness && !Passage.night(p);
        boolean grew=grow(p,aimed,weak?1:2);
        if(aimed!=null && !grew && p.level().getBlockState(aimed).is(BlockTags.SAPLINGS) && writable(p,aimed))grew=true;
        j.sapling=grew && aimed!=null && p.level().getBlockState(aimed).is(BlockTags.SAPLINGS);
        j.arch=at;j.archUntil=j.now(p)+(weak?110:240);
        j.pause(p,true,126);
        Spirit.scene(p,Scene.ARCH,STAG.ordinal(),at,Passage.forward(p),weak?110:240);
        moment(p,STAG,1);
        if(grew)moment(p,STAG,2);
        return grew?"A leaf full of stars":"Bound through at night";
    }
}
