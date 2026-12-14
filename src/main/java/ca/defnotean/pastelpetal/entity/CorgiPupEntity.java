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
 * A loyal pastel-bandana corgi pup that trots happily beside its owner with an energetic wagging tail.
 */
public class CorgiPupEntity extends AbstractPastelPetEntity {
    public CorgiPupEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBasePetAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.32);
    }

    @Override
    protected void applyBondAura(ServerLevel serverLevel, ServerPlayer owner, int bondLevel) {
        if (bondLevel >= 3 && this.getRandom().nextInt(14) == 0) {
            this.spawnAtLocation(serverLevel, new ItemStack(ModItems.STAR_COOKIE));
            this.spawnHeartBurst(serverLevel, 6);
            WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.65f, 1.25f);
            owner.sendOverlayMessage(Component.literal(
                "§e★ " + Labels.pet(this) + " §ffetched a §eStar Cookie §ffor you!"
            ));
        }
    }

    @Override
    protected String getTrickName() {
        return "Happy Paw Spin";
    }

    @Override
    protected void spawnTrickParticles(ServerLevel serverLevel) {
        super.spawnTrickParticles(serverLevel);
        WorldEffects.particles(serverLevel,
            ParticleTypes.NOTE,
            this.getX(),
            this.getY() + 0.85,
            this.getZ(),
            4,
            0.3,
            0.2,
            0.3,
            0.4
        );
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (this.isTame() && this.getRandom().nextInt(3) == 0) {
            return SoundEvents.BABY_WOLF_SOUND_SET.pantSound().map(Holder::value).orElse(null);
        }
        return SoundEvents.BABY_WOLF_SOUND_SET.ambientSound().map(Holder::value).orElse(null);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BABY_WOLF_SOUND_SET.hurtSound().map(Holder::value).orElse(null);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BABY_WOLF_SOUND_SET.deathSound().map(Holder::value).orElse(null);
    }

    @Override
    public float getVoicePitch() {
        return 1.05f + (this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.1f;
    }

    @Override
    public String getPastelTextureName() {
        return "corgi_pup";
    }
}
