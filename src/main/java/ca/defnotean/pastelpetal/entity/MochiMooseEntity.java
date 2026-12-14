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
 * A gentle, blossom-antlered mochi moose companion that grants cozy resilience and shares cafe treats.
 */
public class MochiMooseEntity extends AbstractPastelPetEntity {
    public MochiMooseEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBasePetAttributes()
            .add(Attributes.MAX_HEALTH, 26.0)
            .add(Attributes.MOVEMENT_SPEED, 0.28);
    }

    @Override
    protected void applyBondAura(ServerLevel serverLevel, ServerPlayer owner, int bondLevel) {
        if (bondLevel >= 3 && this.getRandom().nextInt(14) == 0) {
            boolean dropMatcha = this.getRandom().nextBoolean();
            ItemStack gift = new ItemStack(dropMatcha ? ModItems.MATCHA_LATTE : ModItems.STAR_COOKIE);
            this.spawnAtLocation(serverLevel, gift);
            this.spawnHeartBurst(serverLevel, 6);
            WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.65f, 1.25f);
            owner.sendOverlayMessage(Component.literal(
                dropMatcha
                    ? "§a✿ " + Labels.pet(this) + " §fbrewed a cozy §aMatcha Latte §ffor you!"
                    : "§e★ " + Labels.pet(this) + " §foffered a warm §eStar Cookie §ffor you!"
            ));
        }
    }

    @Override
    protected String getTrickName() {
        return "Blossom Antler Bow";
    }

    @Override
    protected void spawnTrickParticles(ServerLevel serverLevel) {
        super.spawnTrickParticles(serverLevel);
        WorldEffects.particles(serverLevel,
            ParticleTypes.CHERRY_LEAVES,
            this.getX(),
            this.getY() + 0.85,
            this.getZ(),
            12,
            0.42,
            0.32,
            0.42,
            0.02
        );
        WorldEffects.particles(serverLevel,
            ParticleTypes.HAPPY_VILLAGER,
            this.getX(),
            this.getY() + 0.75,
            this.getZ(),
            10,
            0.4,
            0.3,
            0.4,
            0.03
        );
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CAMEL_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAMEL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAMEL_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.22f + (this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.1f;
    }

    @Override
    public String getPastelTextureName() {
        return "mochi_moose";
    }
}
