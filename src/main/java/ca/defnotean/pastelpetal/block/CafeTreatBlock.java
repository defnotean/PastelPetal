package ca.defnotean.pastelpetal.block;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.CozyQuestManager;
import ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Placeable café treats and drinks with multi-bite consumption, cozy buffs, and heart/sparkle feedback.
 */
public class CafeTreatBlock extends Block {
    public static final IntegerProperty BITES_2 = IntegerProperty.create("bites", 0, 2);
    public static final IntegerProperty BITES_3 = IntegerProperty.create("bites", 0, 3);

    public enum TreatType {
        BOBA_TEA(true, 4, 0.4f, MobEffects.SPEED, 300, Block.box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0)),
        MATCHA_LATTE(true, 4, 0.5f, MobEffects.HASTE, 400, Block.box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0)),
        STRAWBERRY_CAKE(false, 5, 0.6f, MobEffects.REGENERATION, 160, Block.box(2.0, 0.0, 2.0, 14.0, 8.0, 14.0)),
        MACARON_BOX(false, 4, 0.5f, MobEffects.JUMP_BOOST, 300, Block.box(3.0, 0.0, 3.0, 13.0, 5.0, 13.0));

        private final boolean drink;
        private final int nutrition;
        private final float saturation;
        private final Holder<MobEffect> effect;
        private final int durationTicks;
        private final VoxelShape shape;

        TreatType(
            boolean drink,
            int nutrition,
            float saturation,
            Holder<MobEffect> effect,
            int durationTicks,
            VoxelShape shape
        ) {
            this.drink = drink;
            this.nutrition = nutrition;
            this.saturation = saturation;
            this.effect = effect;
            this.durationTicks = durationTicks;
            this.shape = shape;
        }
    }

    private final TreatType treatType;

    public CafeTreatBlock(TreatType treatType, Properties properties) {
        super(properties);
        this.treatType = treatType;
        this.registerDefaultState(this.stateDefinition.any().setValue(this.getBitesProperty(), 0));
    }

    /**
     * Returns a static {@link IntegerProperty} so {@link #createBlockStateDefinition} never reads uninitialized fields.
     */
    public IntegerProperty getBitesProperty() {
        return BITES_3;
    }

    public int getMaxBites() {
        return 3;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(this.getBitesProperty());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (this.treatType == TreatType.STRAWBERRY_CAKE) {
            int bites = state.getValue(this.getBitesProperty());
            return Block.box(2.0 + bites * 2.0, 0.0, 2.0, 14.0, 8.0, 14.0);
        }
        return this.treatType.shape;
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        if (level instanceof ServerLevel serverLevel) {
            boolean cafeRush = CozyWorldEventManager.isEventActive(CozyWorldEventManager.EventType.CAFE_RUSH);
            int duration = cafeRush ? this.treatType.durationTicks * 2 : this.treatType.durationTicks;

            player.getFoodData().eat(this.treatType.nutrition, this.treatType.saturation);
            player.addEffect(new MobEffectInstance(this.treatType.effect, duration, 0));

            double cx = pos.getX() + 0.5;
            double cy = pos.getY() + 0.6;
            double cz = pos.getZ() + 0.5;
            Holder<SoundEvent> sound = this.treatType.drink ? SoundEvents.GENERIC_DRINK : SoundEvents.GENERIC_EAT;
            WorldEffects.sound(serverLevel, Comfort.Option.HOME, cx,
                cy,
                cz,
                sound,
                SoundSource.PLAYERS,
                0.8f,
                0.95f + serverLevel.getRandom().nextFloat() * 0.15f
            );
            WorldEffects.particles(serverLevel, ParticleTypes.HEART, cx, cy + 0.2, cz, 3, 0.2, 0.15, 0.2, 0.02);
            WorldEffects.particles(serverLevel, ParticleTypes.HAPPY_VILLAGER, cx, cy + 0.15, cz, 5, 0.25, 0.15, 0.25, 0.02);

            if (player instanceof ServerPlayer sp) {
                if (cafeRush) {
                    AABB shareBox = new AABB(pos).inflate(6.0);
                    for (ServerPlayer nearby : serverLevel.getEntitiesOfClass(ServerPlayer.class, shareBox)) {
                        if (Social.canShare(sp,nearby)
                                && !nearby.isSpectator()
                                && nearby.distanceToSqr(cx, cy, cz) <= 36.0
                                && (sp.getTeam() == null || nearby.getTeam() == null || sp.isAlliedTo(nearby))) {
                            nearby.addEffect(new MobEffectInstance(this.treatType.effect, duration, 0));
                            if(!Social.diary(nearby).quietEvents && !Social.book(nearby).quiet)nearby.sendOverlayMessage(Component.literal(
                                "§d☕ Café Rush Tea Party! §fShared a cozy buff from §d" + sp.getName().getString() + "§f!"
                            ));
                            WorldEffects.particles(serverLevel,
                                ParticleTypes.HEART,
                                nearby.getX(),
                                nearby.getY() + nearby.getBbHeight() + 0.2,
                                nearby.getZ(),
                                3,
                                0.25,
                                0.2,
                                0.25,
                                0.02
                            );
                        }
                    }
                }
                CozyQuestManager.recordProgress(sp, "treat", 1);
                CozyProfileManager.addPetals(sp, 4, "Café Treat");
            }

            IntegerProperty bitesProp = this.getBitesProperty();
            int bites = state.getValue(bitesProp);
            if (bites < this.getMaxBites()) {
                serverLevel.setBlock(pos, state.setValue(bitesProp, bites + 1), Block.UPDATE_ALL);
            } else {
                serverLevel.removeBlock(pos, false);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Drinkable café treat variant with 3 sips ({@code bites} 0..2).
     */
    public static class Drink extends CafeTreatBlock {
        public Drink(TreatType treatType, Properties properties) {
            super(treatType, properties);
        }

        @Override
        public IntegerProperty getBitesProperty() {
            return BITES_2;
        }

        @Override
        public int getMaxBites() {
            return 2;
        }
    }
}
