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
 * A nimble peach-blossom fox companion with a fluffy curled tail, sweet treats, and swift lucky aura.
 */
public class PeachFoxEntity extends AbstractPastelPetEntity {
    public PeachFoxEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBasePetAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.34);
    }

    @Override
    protected void applyBondAura(ServerLevel serverLevel, ServerPlayer owner, int bondLevel) {
        if (bondLevel >= 3 && this.getRandom().nextInt(14) == 0) {
            boolean dropMacaron = this.getRandom().nextBoolean();
            ItemStack gift = new ItemStack(dropMacaron ? ModItems.MACARON_BOX : ModItems.STRAWBERRY);
            this.spawnAtLocation(serverLevel, gift);
            this.spawnHeartBurst(serverLevel, 6);
            WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.65f, 1.3f);
            owner.sendOverlayMessage(Component.literal(
                dropMacaron
                    ? "§6✿ " + Labels.pet(this) + " §fdiscovered a sweet §dMacaron Box §ffor you!"
                    : "§6✿ " + Labels.pet(this) + " §fforged a juicy §dStrawberry §ffor you!"
            ));
        }
    }

    @Override
    protected String getTrickName() {
        return "Fluffy Tail Pounce";
    }

    @Override
    protected void spawnTrickParticles(ServerLevel serverLevel) {
        super.spawnTrickParticles(serverLevel);
        WorldEffects.particles(serverLevel,
            ParticleTypes.CHERRY_LEAVES,
            this.getX(),
            this.getY() + 0.55,
            this.getZ(),
            12,
            0.38,
            0.28,
            0.38,
            0.02
        );
        WorldEffects.particles(serverLevel,
            ParticleTypes.END_ROD,
            this.getX(),
            this.getY() + 0.65,
            this.getZ(),
            8,
            0.3,
            0.25,
            0.3,
            0.03
        );
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isInSittingPose() ? SoundEvents.FOX_SLEEP : SoundEvents.FOX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.12f + (this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.1f;
    }

    @Override
    public String getPastelTextureName() {
        return "peach_fox";
    }
}
