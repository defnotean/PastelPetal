package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.studio.Workshop;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Woodlander extends PathfinderMob {
    private static final EntityDataAccessor<Integer> ID=SynchedEntityData.defineId(Woodlander.class,EntityDataSerializers.INT);
    public static EntityType<Woodlander> TYPE;
    private int lifetime=2800;
    private Vec3 nest;
    private java.util.UUID guide;
    public boolean availableTo(ServerPlayer owner){return guide==null || walksWith(owner);}
    public void follow(ServerPlayer owner){
        if(!availableTo(owner))return;
        guide=owner.getUUID();lifetime=4800;nest=owner.position();
    }
    public boolean walksWith(ServerPlayer owner){return owner.getUUID().equals(guide);}
    public Woodlander(EntityType<? extends Woodlander> t,Level level){super(t,level);setPersistenceRequired();}
    static void register() {
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Workshop.id("woodlander"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(Woodlander::new,MobCategory.MISC)
            .sized(.58f,.54f).eyeHeight(.37f).noSave().noSummon().noLootTable().clientTrackingRange(4).build(key));
        FabricDefaultAttributeRegistry.register(TYPE,createMobAttributes().add(Attributes.MAX_HEALTH,8)
            .add(Attributes.MOVEMENT_SPEED,.18).add(Attributes.FOLLOW_RANGE,10));
    }
    public static Woodlander visit(ServerLevel level,FieldKind kind,Vec3 pos) {
        if(kind.winged())return null;
        var animal=TYPE.create(level,EntitySpawnReason.TRIGGERED);
        if(animal==null)return null;
        animal.entityData.set(ID,FieldKind.WOODS.indexOf(kind));
        animal.setCustomName(Component.literal(kind.title));
        animal.setPos(pos);animal.nest=pos;
        return level.addFreshEntity(animal)?animal:null;
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(1,new FloatGoal(this));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,6f,.8f));
        goalSelector.addGoal(3,new RandomLookAroundGoal(this));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(ID,0);}
    public FieldKind kind(){return FieldKind.WOODS.get(Math.floorMod(entityData.get(ID),FieldKind.WOODS.size()));}
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel world))return;
        if(guide!=null){
            var owner=world.getServer().getPlayerList().getPlayer(guide);
            if(owner==null || owner.level()!=world || !owner.isAlive() || owner.isSpectator() || distanceToSqr(owner)>32*32
                    || !ca.defnotean.pastelpetal.petalborn.GreenMagic.walking(owner,this)
                    || --lifetime<=0){discard();return;}
            if(lifetime%10==0){
                if(distanceToSqr(owner)>5)getNavigation().moveTo(owner,1.15);
                else getNavigation().stop();
            }
            return;
        }
        if(nest==null || --lifetime<=0 || position().distanceToSqr(nest)>49
            || lifetime%80==0 && world.getNearestPlayer(this,40)==null){discard();return;}
        if(lifetime%16!=0)return;
        var player=world.getNearestPlayer(this,6);
        if(player!=null) {
            if(player.isHolding(kind().favorite) && position().distanceToSqr(nest)<25 && distanceToSqr(player)>2.5)
                getNavigation().moveTo(player,.98);
            else getNavigation().stop();
        } else if(getNavigation().isDone() && getRandom().nextInt(4)==0) {
            var destination=ca.defnotean.pastelpetal.item.SafeLanding.find(world,
                net.minecraft.core.BlockPos.containing(nest).offset(getRandom().nextInt(5)-2,0,getRandom().nextInt(5)-2),false);
            if(destination!=null)getNavigation().moveTo(destination.x,destination.y,destination.z,.82);
        }
    }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(player instanceof ServerPlayer p)FieldGuide.observe(p,this,kind(),hand);
        return InteractionResult.SUCCESS;
    }
    @Override public boolean isPushable(){return false;}
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean isAttackable(){return false;}
    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){return false;}
}
