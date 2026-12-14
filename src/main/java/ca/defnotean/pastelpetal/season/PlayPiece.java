package ca.defnotean.pastelpetal.season;

import ca.defnotean.pastelpetal.studio.Workshop;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Nonpersistent, nonblocking pieces, tracked only by the players in this round. */
public final class PlayPiece extends Entity {
    public static EntityType<PlayPiece> TYPE;
    private static final EntityDataAccessor<Integer> FACE=SynchedEntityData.defineId(PlayPiece.class,EntityDataSerializers.INT);
    FestivalGames.Round round;
    int index;
    public PlayPiece(EntityType<? extends PlayPiece> type,Level world) {
        super(type,world);
        noPhysics=true;
        setNoGravity(true);
    }
    public static void register() {
        var key=ResourceKey.create(Registries.ENTITY_TYPE,Workshop.id("festival_piece"));
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,key,EntityType.Builder.of(PlayPiece::new,MobCategory.MISC)
            .sized(.85f,.92f).noSave().noSummon().noLootTable().clientTrackingRange(3).build(key));
    }
    public Board.Tile face(){return Board.Tile.read(entityData.get(FACE));}
    void setFace(Board.Tile face) {
        if(entityData.get(FACE)!=face.pack() || !hasCustomName()) {
            entityData.set(FACE,face.pack());
            setCustomName(Component.literal(face.glyph().name));
        }
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){builder.define(FACE,0);}
    @Override public boolean isAttackable(){return false;}
    @Override public boolean isPickable(){return true;}
    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){return false;}
    @Override public boolean broadcastToPlayer(ServerPlayer viewer){return round!=null && round.includes(viewer);}
    @Override protected void readAdditionalSaveData(ValueInput input){}
    @Override protected void addAdditionalSaveData(ValueOutput output){}
    @Override public void tick() {
        super.tick();
        if(!level().isClientSide() && (round==null || round.closed))discard();
    }
    @Override public InteractionResult interact(Player player,InteractionHand hand,Vec3 at) {
        if(player instanceof ServerPlayer p && round!=null && hand==InteractionHand.MAIN_HAND)round.tap(p,this,p.isShiftKeyDown());
        return InteractionResult.SUCCESS;
    }
}
