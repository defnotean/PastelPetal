package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.studio.Workshop;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** Small, transient butterflies and other bugs. Smooth stops at a flower, easy to point to. */
public final class Flutter extends Entity {
    private static final EntityDataAccessor<Integer> ID=SynchedEntityData.defineId(Flutter.class,EntityDataSerializers.INT);
    public static EntityType<Flutter> TYPE;
    private Vec3 flower;
    private int life=2600;
    private boolean watched;
    public Flutter(EntityType<? extends Flutter> type,Level level){
        super(type,level);setNoGravity(true);
    }
    static void register() {
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Workshop.id("flutter"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(Flutter::new,MobCategory.MISC)
            .sized(.52f,.48f).eyeHeight(.26f).noSave().noSummon().noLootTable().clientTrackingRange(4).updateInterval(2).build(key));
    }
    public static Flutter visit(ServerLevel world,Vec3 pos,FieldKind kind) {
        if(!kind.winged())return null;
        var entity=TYPE.create(world,EntitySpawnReason.TRIGGERED);
        if(entity==null)return null;
        entity.entityData.set(ID,kind.ordinal());
        entity.setCustomName(Component.literal(kind.title));
        entity.flower=pos;
        entity.setPos(pos);
        return world.addFreshEntity(entity)?entity:null;
    }
    public FieldKind kind(){return FieldKind.WINGS.get(Math.floorMod(entityData.get(ID),FieldKind.WINGS.size()));}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(ID,0);}
    @Override public boolean isAttackable(){return false;}
    @Override public boolean isPickable(){return true;}
    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){return false;}
    @Override protected void readAdditionalSaveData(ValueInput input){}
    @Override protected void addAdditionalSaveData(ValueOutput output){}
    @Override public void tick() {
        super.tick();
        if(!(level() instanceof ServerLevel world))return;
        if(flower==null || --life<=0 || position().distanceToSqr(flower)>9 || isInWater()){
            discard();return;
        }
        int age=2600-life;
        if(age%80==0 && world.getNearestPlayer(this,40)==null){discard();return;}
        // A figure eight with a pause at the flower, and a slower hover near an observer.
        double u=(age+getId()*13L)*.033;
        double x=Math.cos(u),z=Math.sin(2*u)*.68;
        double drift=.75*(1-Math.cos(age*.037))*.5;
        var target=flower.add(x*drift,Math.sin(2.8*u)*.12*drift+.22*drift,z*drift);
        if(age%6==1)watched=world.getNearestPlayer(this,2.6)!=null;
        if(age<27 || watched)target=position();
        Vec3 change=target.subtract(position()).scale(.094);
        if(change.lengthSqr()>.000001 && world.isLoaded(blockPosition()) && world.getWorldBorder().isWithinBounds(getBoundingBox().move(change))) {
            move(MoverType.SELF,change);
            float goal=(float)Math.toDegrees(Math.atan2(-change.x,change.z));
            setYRot(getYRot()+net.minecraft.util.Mth.wrapDegrees(goal-getYRot())*.12f);
        }
    }
    @Override public InteractionResult interact(Player player,InteractionHand hand,Vec3 at) {
        if(player instanceof ServerPlayer p)FieldGuide.observe(p,this,kind(),hand);
        return InteractionResult.SUCCESS;
    }
}
