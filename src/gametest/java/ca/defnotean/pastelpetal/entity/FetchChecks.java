package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.tests.Players;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Exercise the whole ground path, including a throw made before the first entity tick. */
public final class FetchChecks {
    private static final class Lawn {
        final GameTestHelper h;
        final ServerPlayer owner;
        final CorgiPupEntity pup;
        final Vec3 center;
        Lawn(GameTestHelper h){
            this.h=h;
            for(int x=0;x<=6;x++)for(int z=0;z<=6;z++)h.setBlock(x,0,z,Blocks.BIRCH_PLANKS);
            owner=Players.survival(h);
            center=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,1,3)));
            owner.setPos(center);
            owner.setYRot(0);
            pup=ModEntities.CORGI_PUP.create(h.getLevel(),EntitySpawnReason.TRIGGERED);
            pup.setPos(center.add(1,0,0));
            h.getLevel().addFreshEntity(pup);
            owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.BOBA_TEA));
            pup.mobInteract(owner,InteractionHand.MAIN_HAND);
            h.assertTrue(pup.isOwnedBy(owner),"Adopt the puppy");
        }
        void walls(boolean close){
            for(int x=1;x<=5;x++)for(int z=1;z<=5;z++)if(x==1||x==5||z==1||z==5)
                for(int y=1;y<=3;y++) h.setBlock(x,y,z,close?Blocks.GLASS:Blocks.AIR);
        }
        void play(){
            owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));
            for(int i=0;i<5;i++)pup.mobInteract(owner,InteractionHand.MAIN_HAND);
        }
        int count(){return Social.diary(owner).count("fetches:"+pup.getStringUUID());}
        void finish(){pup.discard();Players.disconnect(owner);h.succeed();}
        void watch(){
            class Journey {
                boolean out,pickup,twig;
                int frames=0;
                void next(){
                    int action=pup.activity();
                    out|=pup.distanceToSqr(owner)>4;
                    pickup|=out && action==PetLife.SNIFF;
                    twig|=pickup && action==PetLife.TWIG;
                    if(count()==0){
                        h.assertTrue(++frames<=210,"Fetch stalled. Out "+out+", pickup "+pickup+", twig "+twig);
                        h.runAfterDelay(1,this::next);
                        return;
                    }
                    h.assertTrue(twig && count()==1 && pup.distanceToSqr(owner)<4 && action!=PetLife.TWIG,
                        "A real return after finding and carrying the twig earns exactly one reward");
                    play();
                    h.runAfterDelay(90,()->{
                        h.assertTrue(count()==1,"Expected one return during cooldown. Count "+count()+" alive "+pup.isAlive()+" owner "+owner.isAlive());
                        h.assertTrue(owner.getMainHandItem().is(Items.STICK),"The stick stays in hand. Found "+owner.getMainHandItem()+" alive "+owner.isAlive());
                        finish();
                    });
                }
            }
            new Journey().next();
        }
    }
    @GameTest(maxTicks=350) public void returnFromFirstThrow(GameTestHelper h){
        Lawn lawn=new Lawn(h);
        lawn.pup.getRandom().setSeed(7);
        lawn.play();
        lawn.watch();
    }
    @GameTest(maxTicks=390) public void openTheGardenGate(GameTestHelper h){
        Lawn lawn=new Lawn(h);
        lawn.walls(true);
        lawn.play();
        h.runAfterDelay(70,()->{
            h.assertTrue(lawn.count()==0 && lawn.pup.distanceToSqr(lawn.owner)<5,"No gift in a closed pen");
            lawn.walls(false);
            lawn.owner.setYRot(135);
            lawn.pup.life.fetch(lawn.owner);
            lawn.watch();
        });
    }
    @GameTest(maxTicks=260) public void stopDuringPickup(GameTestHelper h){
        Lawn lawn=new Lawn(h);
        lawn.play();
        class WaitForTwig {
            void next(){
                if(lawn.pup.activity()!=PetLife.TWIG){h.runAfterDelay(1,this::next);return;}
                lawn.owner.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                lawn.pup.mobInteract(lawn.owner,InteractionHand.MAIN_HAND);
                h.runAfterDelay(95,()->{
                    h.assertTrue(lawn.pup.isOrderedToSit() && lawn.count()==0
                        && lawn.pup.activity()!=PetLife.TWIG,"Sitting cancels the game and removes the prop");
                    lawn.finish();
                });
            }
        }
        new WaitForTwig().next();
    }
}
