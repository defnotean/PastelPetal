package ca.defnotean.pastelpetal.entity;

import java.util.*;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.social.Social;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.server.level.ServerPlayer;
import ca.defnotean.pastelpetal.block.PastelColor;
import static ca.defnotean.pastelpetal.entity.ModEntities.*;

public final class CuddleChecks {
    public static final List<String> NAMES=List.of("Taffy","Clover","Chai","Marmalade","Pippin","Halo");
    public static void gather(ServerPlayer player) {
        var species=List.of(PASTEL_BUNNY,SAKURA_KITTY,CORGI_PUP,PEACH_FOX,MOCHI_MOOSE,STAR_FAIRY);
        var w=player.level();
        player.setXRot(19);
        for(int i=0;i<species.size();i++){
            var pet=(AbstractPastelPetEntity)species.get(i).create(w,EntitySpawnReason.TRIGGERED);
            pet.setPos(player.position().add(2.5-i,0,3));
            pet.setPastelColor(PastelColor.byIndex(i));
            pet.tame(player);
            pet.setYRot(180);pet.setYHeadRot(180);pet.setYBodyRot(180);
            pet.setNoAi(true);
            pet.setCustomName(net.minecraft.network.chat.Component.literal(NAMES.get(i)));
            w.addFreshEntity(pet);
            PetJournal.memory(pet,player,"Playing together");
        }
    }
    public static void fetch(ClientGameTestContext ctx,TestSingleplayerContext game){
        ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);
        var server=game.getServer();
        int id=server.computeOnServer(s->{
            var owner=game.getConnection().getServerPlayer();
            var level=owner.level();
            for(var pet:level.getEntitiesOfClass(AbstractPastelPetEntity.class,owner.getBoundingBox().inflate(10)))
                if(pet.isOwnedBy(owner))pet.discard();
            owner.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            owner.teleportTo(level,owner.getX(),owner.getY(),owner.getZ(),Set.of(),0f,43f,false);
            var dog=CORGI_PUP.create(level,EntitySpawnReason.TRIGGERED);
            dog.setPos(owner.position().add(.9,0,1));
            dog.setPastelColor(PastelColor.byIndex(2));
            level.addFreshEntity(dog);
            owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.BOBA_TEA));
            dog.mobInteract(owner,InteractionHand.MAIN_HAND);
            owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));
            dog.mobInteract(owner,InteractionHand.MAIN_HAND);
            return dog.getId();
        });
        boolean away=false,pickup=false,returning=false;
        for(int frame=0;frame<235;frame++){
            int state=ctx.computeOnClient(mc->{
                if(!(mc.level.getEntity(id) instanceof CorgiPupEntity pup))return -1;
                return pup.activity()+(pup.distanceToSqr(mc.player)>5?100:0);
            });
            if(state>=100)away=true;
            if(away && !pickup && state%100==PetLife.SNIFF){pickup=true;ctx.takeScreenshot("fetchpickup");}
            if(pickup && !returning && state==PetLife.TWIG){returning=true;ctx.waitTicks(6);ctx.takeScreenshot("fetchtwig");}
            if(returning && server.computeOnServer(s->{
                var owner=game.getConnection().getServerPlayer();
                return owner.level().getEntity(id) instanceof CorgiPupEntity pup &&
                    Social.diary(owner).count("fetches:"+pup.getStringUUID())==1 &&
                    pup.activity()!=PetLife.TWIG && pup.distanceToSqr(owner)<4;
            })){
                ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);
                ctx.waitTicks(6);
                ctx.takeScreenshot("fetchhome");
                System.out.println("Corgi ran out, picked up a twig and brought it back for a single reward");
                return;
            }
            ctx.waitTicks(1);
        }
        throw new AssertionError("Fetch. Away "+away+", pickup "+pickup+", home "+returning);
    }
    public static void pose(ServerPlayer p,int id) {
        for(var pet:p.level().getEntitiesOfClass(AbstractPastelPetEntity.class,p.getBoundingBox().inflate(9))){
            if(pet.isOwnedBy(p))pet.life.pose(id,100);
        }
    }
}
