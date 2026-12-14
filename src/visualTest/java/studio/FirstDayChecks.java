package studio;

import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.client.journal.JournalScreen;
import ca.defnotean.pastelpetal.entity.CorgiPupEntity;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.journal.DayTrips;
import ca.defnotean.pastelpetal.season.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import java.util.List;
import static studio.VisualChecks.*;

/** A new survival world. No inventory grants, block writes, teleports, or server-side progress hooks. */
final class FirstDayChecks {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext game;
    FirstDayChecks(ClientGameTestContext ctx,TestSingleplayerContext game){this.ctx=ctx;this.game=game;}
    private static void need(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    private void close(){
        ctx.runOnClient(mc->mc.gui.screen().onClose());
        ctx.waitFor(mc->mc.gui.screen()==null,80);
        ctx.waitTicks(4);
    }
    private void book(){
        ctx.getInput().pressKey(InputConstants.KEY_J);
        ctx.waitForScreen(JournalScreen.class);ctx.waitTicks(5);
    }
    private void hold(Item item){
        ctx.runOnClient(mc->{
            var inv=mc.player.getInventory();
            int slot=-1;
            for(int i=0;i<36;i++){
                var stack=inv.getItem(i);
                if(item==null?stack.isEmpty():stack.is(item)){
                    slot=i;
                    break;
                }
            }
            need(slot!=-1,"Starter basket missing "+item);
            if(slot>=9){
                var menu=mc.player.inventoryMenu;
                mc.gameMode.handleContainerInput(menu.containerId,menu.findSlot(inv,slot).orElseThrow(),0,ContainerInput.SWAP,mc.player);
                slot=0;
            }
            inv.setSelectedSlot(slot);
        });
        ctx.waitTicks(4);
        ctx.runOnClient(mc->{
            var stack=mc.player.getMainHandItem();
            need(item==null?stack.isEmpty():stack.is(item),"Survival inventory swap failed");
        });
    }
    private void use(BlockPos pos, Direction face){
        ctx.runOnClient(mc->{
            var center=Vec3.atCenterOf(pos).relative(face,.5);
            mc.gameMode.useItemOn(mc.player,HAND,new BlockHitResult(center,face,pos,false));
        });
        ctx.waitTicks(7);
    }
    private static List<CorgiPupEntity> dogs(Minecraft mc){
        return mc.level.getEntitiesOfClass(CorgiPupEntity.class,mc.player.getBoundingBox().inflate(7));
    }
    private void interact(){
        ctx.runOnClient(mc->{
            var dog=dogs(mc).getFirst();
            mc.gameMode.interact(mc.player,dog,new EntityHitResult(dog,dog.getBoundingBox().getCenter()),HAND);
        });
        ctx.waitTicks(7);
    }
    private static List<PlayPiece> tiles(Minecraft mc){
        return mc.level.getEntitiesOfClass(PlayPiece.class,mc.player.getBoundingBox().inflate(9));
    }
    private void stage(String name){
        System.out.println("First day test: "+name);
    }
    void run(){
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            need(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL && p.getInventory().isEmpty(),"Expected fresh survival start");
            need(!CozyProfileManager.get(p).kitClaimed,"Already claimed");
        });
        stage("Claim basket and try the first look");
        choose(ctx,"Profile");choose(ctx,"Starter Basket");choose(ctx,"Claim my basket");click(ctx,"Index");
        choose(ctx,"Wardrobe");choose(ctx,"Collections");choose(ctx,"Matcha Cafe");
        close();
        ctx.runOnClient(mc->{mc.player.setYRot(0);mc.player.setXRot(23);});
        ctx.waitTicks(6);
        var origin=ctx.computeOnClient(mc->mc.player.blockPosition());
        var seat=origin.offset(0,0,2);var plush=origin.offset(-1,0,2);
        stage("Decorate using the actual basket");
        hold(ModItems.PASTEL_SOFA);use(seat.below(),Direction.UP);
        hold(ModItems.BUNNY_PLUSHIE);use(plush.below(),Direction.UP);
        hold(null);use(plush,Direction.NORTH);
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();var inv=p.getInventory();
            need(p.level().getBlockState(seat).is(ModBlocks.PASTEL_SOFA) && p.level().getBlockState(plush).is(ModBlocks.BUNNY_PLUSHIE),
                "Starter basket decor was not placed");
            need(inv.countItem(ModItems.PASTEL_SOFA)==0 && inv.countItem(ModItems.BUNNY_PLUSHIE)==0,"Placing did not spend items");
            var profile=CozyProfileManager.get(p);
            need(profile.kitClaimed && profile.questsCompleted==2 && DayTrips.ALL.getFirst().count(profile.diary)==3,
                "First quest rewards missing after placement and a hug");
        });
        ctx.takeScreenshot("firstcorner");book();
        click(ctx,"Day trips");choose(ctx,"A soft landing");choose(ctx,"Open souvenir");close();
        stage("Hatch, adopt, pet, name and dress a new companion");
        hold(ModItems.CORGI_PUP_SPAWN_EGG);use(origin.offset(1,-1,1),Direction.UP);
        ctx.waitFor(mc->dogs(mc).size()==1,80);
        hold(ModItems.BOBA_TEA);interact();
        ctx.waitFor(mc->dogs(mc).getFirst().isOwnedBy(mc.player),80);
        hold(null);ctx.getInput().holdKey(o->o.keyShift);
        try{
            ctx.waitTicks(5);interact();
        }finally{ctx.getInput().releaseKey(o->o.keyShift);}
        ctx.waitTicks(4);
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            var diary=CozyProfileManager.get(p).diary;
            need(p.getInventory().countItem(ModItems.BOBA_TEA)==0 && p.getInventory().countItem(ModItems.CORGI_PUP_SPAWN_EGG)==0,
                "Adoption did not consume the egg and treat");
            need(diary.pets.size()==1 && diary.discoveries.contains("pet:cuddled"),"Adoption or cuddle missing");
        });
        ctx.waitTicks(40);
        book();choose(ctx,"Pets");choose(ctx,"Corgi Pup");
        ctx.takeScreenshot("firstpetcard");choose(ctx,"Name your pet");ctx.waitTicks(44);
        caption(ctx,"Pebble");choose(ctx,"Save name");choose(ctx,"Dress up");choose(ctx,"Raincoat");
        ctx.waitTicks(25);ctx.takeScreenshot("pebblescoat");click(ctx,"< Back");ctx.takeScreenshot("pebble");
        click(ctx,"Index");choose(ctx,"Day trips");choose(ctx,"Pawprints");choose(ctx,"Open souvenir");
        ctx.takeScreenshot("pawprintsday");close();
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            var diary=CozyProfileManager.get(p).diary;
            var card=diary.pets.values().iterator().next();
            need(card.name.equals("Pebble") && card.accessory==9,"Name or coat not saved");
            need(DayTrips.frames(diary)==3,"Expected two camera frames");
        });
        stage("Finish the third introductory quest in a lantern game");
        ctx.runOnClient(mc->{mc.player.setYRot(180);mc.player.setXRot(33);});ctx.waitTicks(6);
        book();choose(ctx,"Quests");choose(ctx,"Out to the Fair");choose(ctx,"Choose a festival");
        choose(ctx,"Harvest Moon");choose(ctx,"Play solo");
        ctx.waitFor(mc->tiles(mc).size()==6,80);
        ctx.takeScreenshot("dayfair");
        ctx.getInput().holdKey(o->o.keyUp);
        try{ctx.waitTicks(12);}finally{ctx.getInput().releaseKey(o->o.keyUp);}
        ctx.waitTicks(6);
        for(var glyph:List.of(Board.Glyph.ONE,Board.Glyph.TWO,Board.Glyph.THREE,Board.Glyph.FOUR,Board.Glyph.FIVE,Board.Glyph.SIX)){
            ctx.runOnClient(mc->{
                var part=tiles(mc).stream().filter(t->t.face().glyph()==glyph).findFirst().orElseThrow();
                need(mc.player.isWithinEntityInteractionRange(part,0),"Out of reach of "+glyph);
                mc.gameMode.interact(mc.player,part,new EntityHitResult(part,part.getBoundingBox().getCenter()),HAND);
            });
            ctx.waitTicks(8);
        }
        ctx.waitFor(mc->tiles(mc).isEmpty(),80);
        game.getServer().runOnServer(s->{
            var p=game.getConnection().getServerPlayer();
            var profile=CozyProfileManager.get(p);
            need(!FestivalGames.playing(p) && profile.diary.discoveries.contains(Festival.LANTERNS.stamp()),"Incomplete lantern game");
            need(profile.questsCompleted==3 && profile.petals>=107,"Missing first set rewards");
        });
        book();choose(ctx,"Quests");ctx.takeScreenshot("nextset");
        stage("Complete");
    }
}
