package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.item.ModItems;
import net.minecraft.core.Holder;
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
 * A gentle sakura-patterned kitty wearing a pastel collar and bell, swirling cherry petals as it strolls.
 */
public class SakuraKittyEntity extends AbstractPastelPetEntity {
    public SakuraKittyEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBasePetAttributes()
            .add(Attributes.MAX_HEALTH, 16.0)
            .add(Attributes.MOVEMENT_SPEED, 0.30);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() && this.getRandom().nextInt(14) == 0 && WorldEffects.ambient(this.getRandom())) {
            double angle = this.tickCount * 0.18 + this.getRandom().nextDouble() * Math.PI * 2.0;
            double radius = 0.35 + this.getRandom().nextDouble() * 0.3;
            this.level().addParticle(
                ParticleTypes.CHERRY_LEAVES,
                this.getX() + Math.cos(angle) * radius,
                this.getY() + 0.35 + this.getRandom().nextDouble() * 0.35,
                this.getZ() + Math.sin(angle) * radius,
                -Math.sin(angle) * 0.02,
                0.01,
                Math.cos(angle) * 0.02
            );
        }
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageMultiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void applyBondAura(ServerLevel serverLevel, ServerPlayer owner, int bondLevel) {
        if (bondLevel >= 3) {
            if (this.getRandom().nextInt(3) == 0) {
                WorldEffects.particles(serverLevel,
                    ParticleTypes.CHERRY_LEAVES,
                    this.getX(),
                    this.getY() + 0.55,
                    this.getZ(),
                    6,
                    0.35,
                    0.25,
                    0.35,
                    0.02
                );
            }
            if (this.getRandom().nextInt(15) == 0) {
                this.spawnAtLocation(serverLevel, new ItemStack(ModItems.BOBA_TEA));
                this.spawnHeartBurst(serverLevel, 6);
                WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.65f, 1.3f);
                owner.sendOverlayMessage(Component.literal(
                    "§d✿ " + Labels.pet(this) + " §fgifted you a sweet §dBoba Tea§f!"
                ));
            }
        }
    }

    @Override
    protected String getTrickName() {
        return "Sakura Blossom Leap";
    }

    @Override
    protected void spawnTrickParticles(ServerLevel serverLevel) {
        super.spawnTrickParticles(serverLevel);
        WorldEffects.particles(serverLevel,
            ParticleTypes.CHERRY_LEAVES,
            this.getX(),
            this.getY() + 0.6,
            this.getZ(),
            14,
            0.4,
            0.3,
            0.4,
            0.02
        );
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (this.isTame()) {
            return (this.getRandom().nextBoolean()
                ? SoundEvents.BABY_CAT_SOUND_SET.purrSound()
                : SoundEvents.BABY_CAT_SOUND_SET.purreowSound())
                .map(Holder::value)
                .orElse(null);
        }
        return SoundEvents.BABY_CAT_SOUND_SET.ambientSound().map(Holder::value).orElse(null);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BABY_CAT_SOUND_SET.hurtSound().map(Holder::value).orElse(null);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BABY_CAT_SOUND_SET.deathSound().map(Holder::value).orElse(null);
    }

    @Override
    public float getVoicePitch() {
        return 1.1f + (this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.1f;
    }

    @Override
    public String getPastelTextureName() {
        return "sakura_kitty";
    }
}
