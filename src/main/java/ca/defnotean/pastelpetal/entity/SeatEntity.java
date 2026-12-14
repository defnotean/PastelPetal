package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.block.SeatBlock;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Invisible marker entity used so players can sit on {@link SeatBlock} furniture.
 */
public class SeatEntity extends Entity {
    private boolean mobile;
    public void forPiggyback() { mobile=true; }
    public boolean mobile() { return mobile; }
    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (mobile) {
                if (getPassengers().isEmpty() || !ca.defnotean.pastelpetal.social.Gestures.validSeat(this)) discard();
                return;
            }
            var block = this.level().getBlockState(this.blockPosition()).getBlock();
            var piece = ca.defnotean.pastelpetal.studio.Workshop.piece(block);
            if (this.getPassengers().isEmpty() || (!(block instanceof SeatBlock) && (piece == null || !piece.seat()))) {
                this.discard();
            }
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide() && this.getPassengers().isEmpty()) {
            this.discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return Vec3.ZERO;
    }
}
