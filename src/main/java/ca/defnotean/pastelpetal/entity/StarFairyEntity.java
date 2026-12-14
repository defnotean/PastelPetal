package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;

/**
 * A glowing pastel star fairy that hovers gently and sheds stardust and firefly sparkles.
 */
public class StarFairyEntity extends AbstractPastelPetEntity {
    private static final int PETAL_GIFT_INTERVALS = 24; // 24 * 100 ticks = 2400 ticks (~2 min)
    private int fairyPetalCounter = 0;

    public StarFairyEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl<>(this, 20, true);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBasePetAttributes()
            .add(Attributes.MAX_HEALTH, 16.0)
            .add(Attributes.FLYING_SPEED, 0.45)
            .add(Attributes.MOVEMENT_SPEED, 0.30);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected Goal createStrollGoal() {
        return new WaterAvoidingRandomFlyingGoal(this, 1.0);
    }

    @Override
    protected boolean canFlyToOwner() {
        return true;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageMultiplier, DamageSource source) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.isInSittingPose()) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.6));
        }
        if (this.level().isClientSide() && WorldEffects.ambient(this.getRandom())) {
            if (this.getRandom().nextInt(10) == 0) {
                this.level().addParticle(
                    ParticleTypes.END_ROD,
                    this.getRandomX(0.6),
                    this.getY() + 0.25 + this.getRandom().nextDouble() * 0.45,
                    this.getRandomZ(0.6),
                    0.0,
                    0.015,
                    0.0
                );
            }
            if (this.getRandom().nextInt(18) == 0) {
                this.level().addParticle(
                    ParticleTypes.FIREFLY,
                    this.getRandomX(0.8),
                    this.getY() + 0.2 + this.getRandom().nextDouble() * 0.5,
                    this.getRandomZ(0.8),
                    (this.getRandom().nextDouble() - 0.5) * 0.02,
                    0.01,
                    (this.getRandom().nextDouble() - 0.5) * 0.02
                );
            }
        }
    }

    @Override
    protected void applyBondAura(ServerLevel serverLevel, ServerPlayer owner, int bondLevel) {
        if (bondLevel >= 3) {
            this.fairyPetalCounter++;
            if (this.fairyPetalCounter >= PETAL_GIFT_INTERVALS) {
                this.fairyPetalCounter = 0;
                CozyProfileManager.addPetals(owner, 3, "Starlight Fairy Gift");
                WorldEffects.particles(serverLevel,
                    ParticleTypes.END_ROD,
                    this.getX(),
                    this.getY() + 0.5,
                    this.getZ(),
                    10,
                    0.35,
                    0.3,
                    0.35,
                    0.03
                );
                WorldEffects.particles(serverLevel,
                    ParticleTypes.FIREFLY,
                    this.getX(),
                    this.getY() + 0.5,
                    this.getZ(),
                    8,
                    0.4,
                    0.3,
                    0.4,
                    0.02
                );
                WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.65f, 1.45f);
                owner.sendOverlayMessage(Component.literal(
                    "§b✦ " + Labels.pet(this) + " §fsparkled §d+3 Petals §finto your pouch!"
                ));
            }
        }
    }

    @Override
    protected String getTrickName() {
        return "Stardust Pirouette";
    }

    @Override
    protected void spawnTrickParticles(ServerLevel serverLevel) {
        super.spawnTrickParticles(serverLevel);
        WorldEffects.particles(serverLevel,
            ParticleTypes.FIREFLY,
            this.getX(),
            this.getY() + 0.5,
            this.getZ(),
            12,
            0.4,
            0.35,
            0.4,
            0.03
        );
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.2f + (this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.1f;
    }

    @Override
    public String getPastelTextureName() {
        return "star_fairy";
    }
}
