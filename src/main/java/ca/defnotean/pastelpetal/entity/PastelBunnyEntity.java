package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.item.ModItems;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A fluffy pastel-ribboned bunny companion that does joyful little hops and puffs happy particles.
 */
public class PastelBunnyEntity extends AbstractPastelPetEntity {
    private int hopCooldown = 20;

    public PastelBunnyEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBasePetAttributes()
            .add(Attributes.MAX_HEALTH, 14.0)
            .add(Attributes.MOVEMENT_SPEED, 0.30);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            if (this.onGround() && !this.isInSittingPose() && !this.isInWater()) {
                if (this.hopCooldown > 0) {
                    this.hopCooldown--;
                } else if (this.getDeltaMovement().horizontalDistanceSqr() > 0.001 || this.getRandom().nextInt(32) == 0) {
                    this.setJumping(true);
                    this.push(0.0, 0.24, 0.0);
                    WorldEffects.creature(this, SoundEvents.RABBIT_JUMP, 0.35f, 1.15f + this.getRandom().nextFloat() * 0.15f);
                    this.hopCooldown = 16 + this.getRandom().nextInt(24);
                }
            }
        } else if (this.getRandom().nextInt(45) == 0 && WorldEffects.ambient(this.getRandom())) {
            this.level().addParticle(
                this.isTame() ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER,
                this.getRandomX(0.5),
                this.getY() + 0.5 + this.getRandom().nextDouble() * 0.3,
                this.getRandomZ(0.5),
                0.0,
                0.03,
                0.0
            );
        }
    }

    @Override
    protected void applyBondAura(ServerLevel serverLevel, ServerPlayer owner, int bondLevel) {
        if (bondLevel >= 3) {
            if (this.getRandom().nextInt(3) == 0) {
                WorldEffects.particles(serverLevel,
                    ParticleTypes.HAPPY_VILLAGER,
                    this.getX(),
                    this.getY() + 0.55,
                    this.getZ(),
                    4,
                    0.28,
                    0.2,
                    0.28,
                    0.02
                );
                WorldEffects.particles(serverLevel,
                    ParticleTypes.HEART,
                    this.getX(),
                    this.getY() + 0.75,
                    this.getZ(),
                    2,
                    0.2,
                    0.15,
                    0.2,
                    0.02
                );
            }
            if (this.getRandom().nextInt(12) == 0) {
                this.spawnAtLocation(serverLevel, new ItemStack(ModItems.STRAWBERRY));
                WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 1.35f);
                owner.sendOverlayMessage(Component.literal(
                    "§d✿ " + Labels.pet(this) + " §ffound a fresh §dStrawberry §ffor you!"
                ));
            }
        }
    }

    @Override
    protected String getTrickName() {
        return "Cotton-Tail Twirl";
    }

    @Override
    protected void spawnTrickParticles(ServerLevel serverLevel) {
        super.spawnTrickParticles(serverLevel);
        WorldEffects.particles(serverLevel,
            ParticleTypes.HAPPY_VILLAGER,
            this.getX(),
            this.getY() + 0.5,
            this.getZ(),
            10,
            0.35,
            0.25,
            0.35,
            0.03
        );
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.15f + (this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.15f;
    }

    @Override
    public String getPastelTextureName() {
        return "pastel_bunny";
    }
}
