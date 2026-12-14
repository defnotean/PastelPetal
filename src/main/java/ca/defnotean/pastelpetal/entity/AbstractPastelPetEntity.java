package ca.defnotean.pastelpetal.entity;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.CozyQuestManager;
import ca.defnotean.pastelpetal.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Base class for all tameable, recolorable PastelPetal companion pets.
 */
public abstract class AbstractPastelPetEntity extends TamableAnimal {
    public static final int CUDDLE_COOLDOWN_TICKS = 600;
    public static final int TRICK_COOLDOWN_TICKS = 200;
    private static final int AURA_INTERVAL_TICKS = 100;
    private static final double AURA_RANGE_SQR = 100.0;

    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(
        AbstractPastelPetEntity.class,
        EntityDataSerializers.INT
    );

    private int bondExp = 0;
    private static final EntityDataAccessor<Integer> ACCESSORY = SynchedEntityData.defineId(AbstractPastelPetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTIVITY = SynchedEntityData.defineId(AbstractPastelPetEntity.class, EntityDataSerializers.INT);
    public final PetLife life = new PetLife(this);
    private long lastCuddleTick = -1L;
    private long lastTrickTick = -1L;

    protected AbstractPastelPetEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        this.setTame(false, false);
    }

    /** Wild companions share the light and footing rules of other passive animals. */
    static boolean wildSpawn(EntityType<? extends AbstractPastelPetEntity> type, ServerLevelAccessor level,
                             EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (type == ModEntities.PEACH_FOX || type == ModEntities.MOCHI_MOOSE) {
            return level.getBlockState(pos.below()).is(BlockTags.FOXES_SPAWNABLE_ON)
                && (EntitySpawnReason.ignoresLightRequirements(reason) || isBrightEnoughToSpawn(level, pos));
        }
        return Animal.checkAnimalSpawnRules(type, level, reason, pos, random);
    }

    public static AttributeSupplier.Builder createBasePetAttributes() {
        return Animal.createAnimalAttributes()
            .add(Attributes.MAX_HEALTH, 16.0)
            .add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.FOLLOW_RANGE, 24.0)
            .add(Attributes.TEMPT_RANGE, 10.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOR, 0);
        builder.define(ACCESSORY, 0);
        builder.define(ACTIVITY, 0);
    }

    public int accessory() { return entityData.get(ACCESSORY); }
    public void accessory(int value) { entityData.set(ACCESSORY, Math.clamp(value,0,PetLife.ACCESSORIES.size()-1)); }
    public int activity() { return entityData.get(ACTIVITY); }
    void activity(int value) { entityData.set(ACTIVITY, value); }

    @Override public void die(net.minecraft.world.damagesource.DamageSource damage) {
        if (level() instanceof ServerLevel && getOwner() instanceof ServerPlayer owner) {
            PetJournal.track(this, owner, true);
        }
        super.die(damage);
    }

    public PastelColor getPastelColor() {
        return PastelColor.byIndex(this.entityData.get(DATA_COLOR));
    }

    public void setPastelColor(PastelColor color) {
        this.entityData.set(DATA_COLOR, color.ordinal());
    }

    public int getBondExp() {
        return this.bondExp;
    }

    public static int getBondLevelForExp(int exp) {
        if (exp >= 250) {
            return 5;
        }
        if (exp >= 150) {
            return 4;
        }
        if (exp >= 80) {
            return 3;
        }
        if (exp >= 30) {
            return 2;
        }
        return 1;
    }

    public int getBondLevel() {
        return getBondLevelForExp(this.bondExp);
    }

    protected int getNextBondThreshold() {
        return switch (this.getBondLevel()) {
            case 1 -> 30;
            case 2 -> 80;
            case 3 -> 150;
            case 4 -> 250;
            default -> 250;
        };
    }

    protected String formatBondLabel() {
        int lv = this.getBondLevel();
        if (lv >= 5) {
            return "Bond Lv.5 MAX (" + this.bondExp + " EXP)";
        }
        return "Bond Lv." + lv + " (" + this.bondExp + "/" + this.getNextBondThreshold() + " EXP)";
    }

    protected boolean addBondExp(ServerPlayer owner, int amount) {
        int oldLevel = this.getBondLevel();
        this.bondExp = Math.max(0, this.bondExp + amount);
        int newLevel = this.getBondLevel();
        if (newLevel > oldLevel) {
            PetJournal.memory(this,owner,"Reached bond level " + newLevel + " together");
            if (this.level() instanceof ServerLevel serverLevel) {
                this.spawnHeartBurst(serverLevel, 12);
                WorldEffects.particles(serverLevel,
                    ParticleTypes.END_ROD,
                    this.getX(),
                    this.getY() + this.getBbHeight() * 0.7,
                    this.getZ(),
                    14,
                    0.4,
                    0.35,
                    0.4,
                    0.04
                );
                WorldEffects.particles(serverLevel,
                    ParticleTypes.CHERRY_LEAVES,
                    this.getX(),
                    this.getY() + this.getBbHeight() + 0.3,
                    this.getZ(),
                    14,
                    0.45,
                    0.3,
                    0.45,
                    0.02
                );
            }
            WorldEffects.creature(this, SoundEvents.PLAYER_LEVELUP, 0.65f, 1.25f);
            WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.4f);
            owner.sendSystemMessage(Component.literal(
                "§d✿ §lBond Level Up! §r§d" + Labels.pet(this) + " §freached §eLv." + newLevel + "§f!"
            ));
            return true;
        }
        return false;
    }

    @Override
    public SpawnGroupData finalizeSpawn(
        ServerLevelAccessor level,
        DifficultyInstance difficulty,
        EntitySpawnReason reason,
        SpawnGroupData spawnData
    ) {
        this.setPastelColor(PastelColor.byIndex(this.getRandom().nextInt(PastelColor.values().length)));
        return super.finalizeSpawn(level, difficulty, reason, spawnData);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("PastelColor", this.getPastelColor().ordinal());
        output.putInt("BondExp", this.bondExp);
        output.putLong("LastCuddleTick", this.lastCuddleTick);
        output.putLong("LastTrickTick",lastTrickTick);
        output.putInt("Accessory",accessory());
        life.save(output);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setPastelColor(PastelColor.byIndex(input.getIntOr("PastelColor", 0)));
        this.bondExp = Math.max(0, input.getIntOr("BondExp", 0));
        this.lastCuddleTick = input.getLongOr("LastCuddleTick", -1L);
        lastTrickTick = input.getLongOr("LastTrickTick", -1L);
        accessory(input.getIntOr("Accessory",0));
        life.load(input);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        if (this instanceof CorgiPupEntity) this.goalSelector.addGoal(3, new PetLife.Fetch(this));
        this.goalSelector.addGoal(3, new PetLife.Listen(this));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.15, this::isTamingTreat, false));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.15, 6.0f, 2.0f));
        this.goalSelector.addGoal(4, new PetLife.Routine(this));
        this.goalSelector.addGoal(5, this.createStrollGoal());
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    protected Goal createStrollGoal() {
        return new WaterAvoidingRandomStrollGoal(this, 1.0);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModItems.STRAWBERRY) || stack.is(ModItems.STAR_COOKIE);
    }

    public boolean isTamingTreat(ItemStack stack) {
        return this.isFood(stack) || stack.is(ModItems.BOBA_TEA);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!this.isTame()) {
            if (this.isTamingTreat(stack)) {
                if (!this.level().isClientSide()) {
                    if (!player.hasInfiniteMaterials()) {
                        stack.shrink(1);
                    }
                    this.tame(player);
                    if (player instanceof ServerPlayer owner) PetJournal.memory(this,owner,"Our first day together");
                    this.navigation.stop();
                    this.setTarget(null);
                    this.setOrderedToSit(false);
                    life.listen(200);
                    this.level().broadcastEntityEvent(this, (byte) 7);
                    if (this.level() instanceof ServerLevel serverLevel) {
                        this.spawnHeartBurst(serverLevel, 8);
                    }
                    WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.25f);
                }
                return InteractionResult.SUCCESS;
            }
            return super.mobInteract(player, hand);
        }

        if (this.isOwnedBy(player)) {
            if (PetCarry.held(player)==getId()) {
                if (player instanceof ServerPlayer owner) PetJournal.putDown(this, owner);
                return InteractionResult.SUCCESS;
            }
            if (this instanceof CorgiPupEntity && stack.is(net.minecraft.world.item.Items.STICK)) {
                if (player instanceof ServerPlayer owner) life.fetch(owner);
                return InteractionResult.SUCCESS;
            }
            if (stack.is(net.minecraft.world.item.Items.NAME_TAG)) return InteractionResult.PASS;
            if (player.isShiftKeyDown() && stack.isEmpty()) {
                if (this.level() instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
                    life.pose(PetLife.PETTED, 45);
                    life.listen(180);
                    long gameTime = serverLevel.getGameTime();
                    if (this.lastCuddleTick >= 0 && gameTime - this.lastCuddleTick < CUDDLE_COOLDOWN_TICKS) {
                        long remainingSec = Math.max(1L, (CUDDLE_COOLDOWN_TICKS - (gameTime - this.lastCuddleTick) + 19L) / 20L);
                        this.spawnHeartBurst(serverLevel, 2);
                        sp.sendOverlayMessage(Component.literal(
                            "§d♡ " + Labels.pet(this) + " §7is still cozy from cuddles (" + remainingSec + "s) §8| §f" + this.formatBondLabel()
                        ));
                    } else {
                        this.lastCuddleTick = gameTime;
                        PetJournal.milestone(this,sp,"cuddles","cuddles");
                        this.spawnHeartBurst(serverLevel, 10);
                        WorldEffects.particles(serverLevel,
                            ParticleTypes.CHERRY_LEAVES,
                            this.getX(),
                            this.getY() + this.getBbHeight() * 0.7,
                            this.getZ(),
                            10,
                            0.35,
                            0.25,
                            0.35,
                            0.02
                        );
                        WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.85f, 1.2f);
                        boolean leveledUp = this.addBondExp(sp, 15);
                        CozyProfileManager.addPetals(sp, 5, "Companion Cuddle");
                        CozyQuestManager.recordProgress(sp, "cuddle", 1);
                        if (leveledUp) {
                            sp.sendOverlayMessage(Component.literal(
                                "§d★ BOND LEVEL UP! §f" + Labels.pet(this) + " §e" + this.formatBondLabel() + " §d(+5 Petals)"
                            ));
                        } else {
                            sp.sendOverlayMessage(Component.literal(
                                "§d♡ Cuddled " + Labels.pet(this) + "! §f" + this.formatBondLabel() + " §d(+5 Petals)"
                            ));
                        }
                    }
                }
                return InteractionResult.SUCCESS;
            }

            DyeColor dye = stack.get(DataComponents.DYE);
            if (dye != null) {
                PastelColor targetColor = PastelColor.fromDye(dye);
                if (!this.level().isClientSide()) {
                    this.setPastelColor(targetColor);
                    if (!player.hasInfiniteMaterials()) {
                        stack.shrink(1);
                    }
                    if (this.level() instanceof ServerLevel serverLevel) {
                        this.spawnHeartBurst(serverLevel, 5);
                        WorldEffects.particles(serverLevel,
                            ParticleTypes.HAPPY_VILLAGER,
                            this.getX(),
                            this.getY() + this.getBbHeight() * 0.6,
                            this.getZ(),
                            6,
                            0.25,
                            0.25,
                            0.25,
                            0.02
                        );
                    }
                    WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
                }
                return InteractionResult.SUCCESS;
            }

            if (stack.is(ModItems.SPARKLE_WAND)) {
                if (!this.level().isClientSide()) {
                    this.setPastelColor(this.getPastelColor().next());
                    if (this.level() instanceof ServerLevel serverLevel) {
                        this.spawnHeartBurst(serverLevel, 6);
                        WorldEffects.particles(serverLevel,
                            ParticleTypes.END_ROD,
                            this.getX(),
                            this.getY() + this.getBbHeight() * 0.6,
                            this.getZ(),
                            8,
                            0.3,
                            0.3,
                            0.3,
                            0.03
                        );
                    }
                    WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.35f);
                }
                return InteractionResult.SUCCESS;
            }

            if (this.isTamingTreat(stack) && this.getHealth() < this.getMaxHealth()) {
                if (!this.level().isClientSide()) {
                    if (!player.hasInfiniteMaterials()) {
                        stack.shrink(1);
                    }
                    this.heal(4.0f);
                    this.playEatingSound();
                    if (this.level() instanceof ServerLevel serverLevel) {
                        this.spawnHeartBurst(serverLevel, 6);
                    }
                }
                return InteractionResult.SUCCESS;
            }

            if (this.isFood(stack)) {
                return super.mobInteract(player, hand);
            }

            if (!this.level().isClientSide()) {
                this.setOrderedToSit(!this.isOrderedToSit());
                this.setJumping(false);
                this.navigation.stop();
                if (this.level() instanceof ServerLevel serverLevel) {
                    this.spawnHeartBurst(serverLevel, 5);
                }
            }
            return InteractionResult.SUCCESS;
        }

        return super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        if (level() instanceof ServerLevel && PetCarry.isHeld(this)) return;
        super.aiStep();
        if (level() instanceof ServerLevel && this.isTame()) life.tick();
        if (this.level() instanceof ServerLevel serverLevel
                && this.isTame()
                && this.getBondLevel() >= 2
                && (this.tickCount + Math.abs(this.getId())) % AURA_INTERVAL_TICKS == 0) {
            LivingEntity ownerEntity = this.getOwner();
            if (ownerEntity instanceof ServerPlayer owner
                    && owner.level() == serverLevel
                    && owner.isAlive()
                    && this.distanceToSqr(owner) <= AURA_RANGE_SQR) {
                this.applyBondAura(serverLevel, owner, this.getBondLevel());
            }
        }
    }

    protected void applyBondAura(ServerLevel serverLevel, ServerPlayer owner, int bondLevel) {
        // Subclasses provide companion-specific Lv.2+ passive aura buffs and Lv.3+ lucky gifts.
    }

    /**
     * Triggers a playful trick animation, themed particle burst, bond EXP, and Petal/quest rewards.
     */
    public void performSparkleTrick(ServerPlayer owner) {
        if (!this.isOwnedBy(owner) || owner.isSpectator()) return;
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        long gameTime = serverLevel.getGameTime();
        if (this.lastTrickTick >= 0 && gameTime - this.lastTrickTick < TRICK_COOLDOWN_TICKS) {
            long remainingSec = Math.max(1L, (TRICK_COOLDOWN_TICKS - (gameTime - this.lastTrickTick) + 19L) / 20L);
            owner.sendOverlayMessage(Component.literal(
                "§e✦ " + Labels.pet(this) + " §7is catching its breath (" + remainingSec + "s)"
            ));
            return;
        }
        this.lastTrickTick = gameTime;
        life.pose(PetLife.PLAY, 28);
        PetJournal.milestone(this,owner,"tricks","sparkle tricks");
        this.setJumping(true);
        this.push(0.0, 0.35, 0.0);
        this.spawnTrickParticles(serverLevel);
        WorldEffects.creature(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.35f);
        WorldEffects.creature(this, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.55f, 1.3f);

        boolean leveledUp = this.addBondExp(owner, 10);
        CozyQuestManager.recordProgress(owner, "cuddle", 1);
        CozyProfileManager.addPetals(owner, 4, "Sparkle Trick");

        String trickName = this.getTrickName();
        if (leveledUp) {
            owner.sendOverlayMessage(Component.literal(
                "§d★ " + Labels.pet(this) + " performed §e" + trickName + "§d! Bond Level Up! §f" + this.formatBondLabel()
            ));
        } else {
            owner.sendOverlayMessage(Component.literal(
                "§e✦ " + Labels.pet(this) + " performed §d" + trickName + "§e! §f" + this.formatBondLabel() + " §d(+4 Petals)"
            ));
        }
    }

    protected String getTrickName() {
        return "Sparkle Hop";
    }

    protected void spawnTrickParticles(ServerLevel serverLevel) {
        this.spawnHeartBurst(serverLevel, 8);
        WorldEffects.particles(serverLevel,
            ParticleTypes.END_ROD,
            this.getX(),
            this.getY() + this.getBbHeight() * 0.7,
            this.getZ(),
            10,
            0.35,
            0.3,
            0.35,
            0.03
        );
    }

    protected void spawnHeartBurst(ServerLevel serverLevel, int count) {
        WorldEffects.particles(serverLevel,
            ParticleTypes.HEART,
            this.getX(),
            this.getY() + this.getBbHeight() + 0.2,
            this.getZ(),
            count,
            0.3,
            0.2,
            0.3,
            0.02
        );
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        Entity created = this.getType().create(level, EntitySpawnReason.BREEDING);
        if (created instanceof AbstractPastelPetEntity child) {
            if (partner instanceof AbstractPastelPetEntity other && this.getRandom().nextBoolean()) {
                child.setPastelColor(other.getPastelColor());
            } else {
                child.setPastelColor(this.getPastelColor());
            }
            EntityReference<LivingEntity> ownerRef = this.getOwnerReference();
            if (ownerRef != null) {
                child.setTame(true, true);
                child.setOwnerReference(ownerRef);
            }
            return child;
        }
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    public abstract String getPastelTextureName();
}
