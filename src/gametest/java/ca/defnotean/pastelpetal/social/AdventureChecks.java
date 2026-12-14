package ca.defnotean.pastelpetal.social;

import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.cafe.*;
import ca.defnotean.pastelpetal.entity.*;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.studio.Workshop;
import ca.defnotean.pastelpetal.tests.Players;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class AdventureChecks {
    private static void begin(GameTestHelper h,ServerPlayer a,ServerPlayer b,Adventures.Task task){
        for(int x=0;x<7;x++)for(int z=0;z<7;z++)h.setBlock(x,0,z,Blocks.BIRCH_PLANKS);
        Vec3 pos=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,1,3)));
        a.setPos(pos);b.setPos(pos.add(0,0,1));
        h.assertTrue(Social.befriend(a,b)==null,"Make friends first");
        h.assertTrue(Invitations.send(a,b,task.label,task.description,(p,q)->Adventures.start(p,q,task))==null,"Offer");
        h.assertTrue(Adventures.current(Social.book(a).friends.get(b.getStringUUID()))==null,"Not started without consent");
        h.assertTrue(Invitations.reply(b,Invitations.outgoing(a),true)==null,"Accept");
    }
    private static void done(GameTestHelper h,ServerPlayer a,ServerPlayer b,Adventures.Task task,int rounds){
        for(var p:List.of(a,b)){
            var entry=Social.book(p).friends.get((p==a?b:a).getStringUUID());
            h.assertTrue(Adventures.current(entry)==null && entry.myProgress==0 && entry.theirProgress==0,"Clear paired task");
            h.assertTrue(entry.firsts.containsKey("team:"+task.name()),"Task earned a quilt patch");
            h.assertTrue(Social.diary(p).discoveries.contains("team:"+task.name()) &&
                Social.diary(p).count("coquests")==rounds,"Shared stamp "+task+" "+rounds);
        }
    }
    private static void put(ServerPlayer p,BlockPos pos,Block block){
        var state=block.defaultBlockState();
        p.level().setBlock(pos,state,Block.UPDATE_CLIENTS);
        block.setPlacedBy(p.level(),pos,state,p,new ItemStack(block.asItem()));
    }
    @GameTest public void firsts(GameTestHelper h){
        var a=Players.survival(h);var b=Players.survival(h);var stranger=Players.survival(h);
        h.assertTrue(Social.befriend(a,b)==null,"Friends");
        var x=Social.book(a).friends.get(b.getStringUUID());
        var y=Social.book(b).friends.get(a.getStringUUID());
        h.assertTrue(FriendshipQuilt.mask(x)==1 && FriendshipQuilt.mask(y)==1,"First patch on both sides");
        Social.activity(a,stranger,"picnic");
        h.assertTrue(FriendshipQuilt.mask(x)==1,"No crossovers");
        for(String key:List.of("gesture","dance","gift","beacons","tea_party","picnic","photo","movie","mail","match","festival","high_five")){
            Social.activity(a,b,key);
            Social.activity(b,a,key);
        }
        h.assertTrue(x.points==20 && y.points==20 && FriendshipQuilt.mask(x)==4095 && FriendshipQuilt.mask(y)==4095,
            "All firsts count after the daily points cap");
        var me=CozyProfileManager.get(a);var friend=CozyProfileManager.get(b);
        for(var task:Adventures.Task.values()){
            FriendshipQuilt.record(me,friend,"team:"+task.name(),123);
            FriendshipQuilt.record(friend,me,"team:"+task.name(),456);
            h.assertTrue(x.firsts.get("team:"+task.name())==123,"First date kept");
        }
        FriendshipQuilt.record(me,friend,"not_a_patch",0);
        h.assertTrue(FriendshipQuilt.mask(x)==65535 && x.firsts.size()==15 && x.firsts.equals(y.firsts),
            "Only the fixed set of moments goes in a quilt");
        var copy=ca.defnotean.pastelpetal.journal.Spread.JSON.fromJson(
            ca.defnotean.pastelpetal.journal.Spread.JSON.toJson(Social.book(a)),FriendBook.class);
        h.assertTrue(copy.valid() && FriendshipQuilt.mask(copy.friends.get(b.getStringUUID()))==65535,"Restored quilt");
        var old=ca.defnotean.pastelpetal.journal.Spread.JSON.fromJson("{\"points\":70}",FriendBook.Bond.class);
        h.assertTrue(old.firsts.isEmpty() && FriendshipQuilt.mask(old)==1,"Older friendship still works");
        Social.remove(a,b.getStringUUID());
        h.assertTrue(Social.book(a).friends.isEmpty() && Social.book(b).friends.isEmpty(),"No lingering shared record");
        h.assertTrue(Social.befriend(a,b)==null && FriendshipQuilt.mask(Social.book(a).friends.get(b.getStringUUID()))==1,
            "Reconnecting starts a new story");
        h.succeed();
    }
    @GameTest public void redecorate(GameTestHelper h){
        var a=Players.survival(h);var b=Players.survival(h);
        var task=Adventures.Task.STUDIO;
        begin(h,a,b,task);
        var x=Social.book(a).friends.get(b.getStringUUID());
        var y=Social.book(b).friends.get(a.getStringUUID());
        var base=h.absolutePos(new BlockPos(1,1,1));
        var saved=b.position();
        b.setPos(saved.add(26,0,0));
        put(a,base.south(),ModBlocks.PASTEL_CHAIR);
        h.assertTrue(x.myProgress==0,"Only count activities close by");
        b.setPos(saved);
        var choices=List.of(ModBlocks.PASTEL_SOFA,ModBlocks.BUNNY_PLUSHIE,Workshop.get("dining_table").block(),
            ModBlocks.PASTEL_CHAIR,Workshop.get("gingham_rug").block());
        for(int i=0;i<choices.size();i++){
            put(a,base.east(i),choices.get(i));
            h.assertTrue(x.myProgress==i+1 && y.theirProgress==i+1 && y.myProgress==0,"One per piece, original and new");
        }
        for(int i=0;i<choices.size();i++)put(b,base.south(4).east(i),choices.get(i));
        done(h,a,b,task,1);
        h.succeed();
    }
    @GameTest public void bakeTogether(GameTestHelper h){
        var a=Players.survival(h);var b=Players.survival(h);
        var task=Adventures.Task.BAKERY;
        begin(h,a,b,task);
        var pos=h.absolutePos(new BlockPos(2,1,3));
        var oven=Workshop.get("baking_station");
        put(a,pos,oven.block());
        var site=new Workshop.Site(a.level().dimension(),pos,oven);
        var recipe=Recipes.BOOK.get("butter_croissant");
        int before=CozyProfileManager.get(a).petals;
        for(int run=1;run<=2;run++){
            if(run==2)h.assertTrue(Adventures.start(a,b,task)==null,"Repeat");
            for(var p:List.of(a,b,a,b)){
                p.getInventory().clearContent();
                h.assertFalse(Cookbook.bake(p,recipe,site),"No empty orders");
                int slot=0;
                for(var item:recipe.needs())p.getInventory().setItem(slot++,new ItemStack(item));
                h.assertTrue(Cookbook.bake(p,recipe,site),"Make a croissant");
            }
            done(h,a,b,task,run);
            h.assertTrue(CozyProfileManager.get(a).petals==before+20,"First win paid once only");
        }
        h.succeed();
    }
    @GameTest public void sleepTogether(GameTestHelper h){
        var a=Players.survival(h);var b=Players.survival(h);
        var task=Adventures.Task.SLEEPOVER;
        begin(h,a,b,task);
        var pos=h.absolutePos(new BlockPos(2,1,2));
        var quilt=Workshop.get("star_bed").block();
        for(var foot:List.of(pos,pos.south(2))){
            var state=quilt.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST);
            a.level().setBlock(foot,state,Block.UPDATE_CLIENTS);
            quilt.setPlacedBy(a.level(),foot,state,a,new ItemStack(quilt.asItem()));
        }
        a.startSleeping(pos.east());
        h.assertTrue(a.isSleeping() && Social.diary(a).count("coquests")==0,"Wait for a friend");
        b.startSleeping(pos.south(2).east());
        h.assertTrue(a.isSleeping() && b.isSleeping(),"Two beds");
        done(h,a,b,task,1);
        a.stopSleeping();b.stopSleeping();
        h.succeed();
    }
    private static CorgiPupEntity puppy(GameTestHelper h,ServerPlayer owner){
        var pet=ModEntities.CORGI_PUP.create(h.getLevel(),EntitySpawnReason.TRIGGERED);
        pet.setPos(owner.position().add(1,0,0));h.getLevel().addFreshEntity(pet);
        owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.BOBA_TEA));
        pet.mobInteract(owner,InteractionHand.MAIN_HAND);
        h.assertTrue(pet.isOwnedBy(owner),"Adoption");
        owner.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        owner.setShiftKeyDown(true);
        pet.mobInteract(owner,InteractionHand.MAIN_HAND);
        owner.setShiftKeyDown(false);
        return pet;
    }
    @GameTest(maxTicks=260) public void playTogether(GameTestHelper h){
        var a=Players.survival(h);var b=Players.survival(h);
        var task=Adventures.Task.RESCUE;
        begin(h,a,b,task);
        var dog=puppy(h,a);var friend=puppy(h,b);
        var bond=Social.book(a).friends.get(b.getStringUUID());
        h.assertTrue(bond.myProgress==1 && bond.theirProgress==1,"Both cuddles count");
        friend.performSparkleTrick(b);
        h.assertTrue(bond.myProgress==1 && bond.theirProgress==2,"Trick counts once");
        a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));
        for(int n=0;n<5;n++)dog.mobInteract(a,InteractionHand.MAIN_HAND);
        h.assertTrue(bond.myProgress==1,"Wait for an actual return");
        h.succeedWhen(()->{
            h.assertTrue(Social.diary(a).count("fetches:"+dog.getStringUUID())==1,"Fetch return");
            done(h,a,b,task,1);
        });
    }
}
