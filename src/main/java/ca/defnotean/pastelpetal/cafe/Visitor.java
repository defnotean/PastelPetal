package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Short visits are invitations, not saved mobs. No loot, naming, breeding, or chunk tickets. */
public final class Visitor extends PathfinderMob {
    private static final EntityDataAccessor<Integer> GUEST=SynchedEntityData.defineId(Visitor.class,EntityDataSerializers.INT);
    public static final List<String> NAMES=List.of("Mallow","Maple","Nori","Clover","Pip","Juniper","Marigold");
    public static EntityType<Visitor> TYPE;
    private int lifetime=20*180;
    private Consumer<ServerPlayer> conversation;
    private Vec3 anchor;
    public Visitor(EntityType<? extends Visitor> type,Level level) {
        super(type,level);
        setPersistenceRequired();
    }
    public static void register() {
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Workshop.id("visitor"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(Visitor::new,MobCategory.MISC)
            .sized(.62f,1.35f).eyeHeight(1.06f).noSave().noSummon().noLootTable().build(key));
        FabricDefaultAttributeRegistry.register(TYPE,createMobAttributes().add(Attributes.MAX_HEALTH,18)
            .add(Attributes.MOVEMENT_SPEED,.21).add(Attributes.FOLLOW_RANGE,12));
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(1,new FloatGoal(this));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,7f,1f));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);b.define(GUEST,0);
    }
    public int style() {return Math.floorMod(entityData.get(GUEST),NAMES.size());}
    public static Visitor invite(ServerLevel level,int style,Vec3 pos,Consumer<ServerPlayer> talk) {
        return meet(level,style,pos,(visitor,player)->talk.accept(player));
    }
    public static Visitor meet(ServerLevel level,int style,Vec3 pos,java.util.function.BiConsumer<Visitor,ServerPlayer> talk) {
        Visitor v=TYPE.create(level,EntitySpawnReason.TRIGGERED);
        if(v==null)return null;
        v.entityData.set(GUEST,Math.floorMod(style,NAMES.size()));
        v.setPos(pos);v.anchor=pos;
        v.setCustomName(Component.literal(NAMES.get(v.style())));
        v.setCustomNameVisible(true);
        v.conversation=p->talk.accept(v,p);
        return level.addFreshEntity(v)?v:null;
    }
    public boolean nearby(ServerPlayer p) {
        return isAlive() && !isRemoved() && p.level()==level() && p.distanceToSqr(this)<=36;
    }
    @Override public void tick() {
        super.tick();
        if(level() instanceof ServerLevel && (--lifetime<=0 || anchor==null || position().distanceToSqr(anchor)>16))discard();
        else if(level() instanceof ServerLevel world && style()==6 && lifetime%140==0 && getNavigation().isDone()
                && world.getNearestPlayer(this,5)==null) {
            var next=ca.defnotean.pastelpetal.item.SafeLanding.find(world,net.minecraft.core.BlockPos.containing(anchor),false);
            if(next!=null) {
                var point=position().distanceToSqr(next)<.6?anchor:next;
                getNavigation().moveTo(point.x,point.y,point.z,.7);
            }
        }
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(player instanceof ServerPlayer p && conversation!=null && nearby(p))conversation.accept(p);
        return InteractionResult.SUCCESS;
    }
    @Override public boolean isPushable(){return false;}
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){return false;}
}
